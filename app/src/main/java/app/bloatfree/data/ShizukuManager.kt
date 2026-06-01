package app.bloatfree.data

import android.content.pm.PackageManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader
import java.lang.reflect.Method

/**
 * High-level state of the Shizuku connection, surfaced to the UI.
 */
enum class ShizukuState {
    /** Shizuku binder not received yet (service not installed / not running). */
    NOT_RUNNING,

    /** Binder is alive but this app has not been granted permission. */
    NOT_AUTHORIZED,

    /** Binder alive and permission granted — privileged commands can run. */
    READY,
}

/**
 * Result of a single privileged shell command.
 */
data class CommandResult(
    val command: String,
    val exitCode: Int,
    val stdout: String,
    val stderr: String,
) {
    val isSuccess: Boolean get() = exitCode == 0
}

/**
 * Wraps the Shizuku API: binder lifecycle, permission flow, and privileged
 * command execution.
 *
 * ## Why `Shizuku.newProcess` (reflection) instead of `IPackageManager`?
 * Binding `IPackageManager` via [rikka.shizuku.ShizukuBinderWrapper] is powerful
 * but requires hidden-API stubs whose method signatures drift across Android
 * versions, making it fragile. Running `pm ...` through Shizuku's privileged
 * process is the most portable, transparent approach (the same path used by
 * other on-device debloaters). `Shizuku.newProcess` is a `@hide` API, so it is
 * invoked reflectively to avoid depending on provider-internal stubs.
 *
 * This class is UI-framework agnostic: it exposes a [StateFlow] of [ShizukuState]
 * and suspending/blocking command helpers. Callers are expected to invoke command
 * execution off the main thread (the ViewModel does this on [kotlinx.coroutines.Dispatchers.IO]).
 */
class ShizukuManager {

    companion object {
        /** Arbitrary request code echoed back in the permission callback. */
        const val PERMISSION_REQUEST_CODE = 4711
    }

    private val _state = MutableStateFlow(ShizukuState.NOT_RUNNING)
    val state: StateFlow<ShizukuState> = _state.asStateFlow()

    // --- Shizuku lifecycle listeners ------------------------------------------------

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshState()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        _state.value = ShizukuState.NOT_RUNNING
    }

    private val permissionResultListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, _ ->
            if (requestCode == PERMISSION_REQUEST_CODE) {
                refreshState()
            }
        }

    /**
     * Register Shizuku listeners. Call from `Activity.onCreate` (or onStart).
     * Safe to call once per lifecycle owner.
     */
    fun register() {
        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(permissionResultListener)
        refreshState()
    }

    /** Unregister listeners to avoid leaks. Call from `Activity.onDestroy`. */
    fun unregister() {
        Shizuku.removeBinderReceivedListener(binderReceivedListener)
        Shizuku.removeBinderDeadListener(binderDeadListener)
        Shizuku.removeRequestPermissionResultListener(permissionResultListener)
    }

    /** Recompute [state] from the current binder + permission status. */
    fun refreshState() {
        _state.value = when {
            !Shizuku.pingBinder() -> ShizukuState.NOT_RUNNING
            isPermissionGranted() -> ShizukuState.READY
            else -> ShizukuState.NOT_AUTHORIZED
        }
    }

    private fun isPermissionGranted(): Boolean {
        // Pre-v11 Shizuku used a Binder; v11+ uses runtime-permission semantics.
        if (!Shizuku.pingBinder()) return false
        if (Shizuku.isPreV11()) return false
        return Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Request the Shizuku permission. The result arrives asynchronously in
     * [permissionResultListener], which refreshes [state].
     *
     * @return true if a request was issued, false if it could not be (e.g. the
     *         dialog cannot be shown because the user already permanently denied).
     */
    fun requestPermission(): Boolean {
        if (!Shizuku.pingBinder() || Shizuku.isPreV11()) return false
        if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            refreshState()
            return true
        }
        if (Shizuku.shouldShowRequestPermissionRationale()) {
            // User permanently denied — caller should guide them to the Shizuku app.
            return false
        }
        Shizuku.requestPermission(PERMISSION_REQUEST_CODE)
        return true
    }

    // --- Privileged command execution -----------------------------------------------

    // Cached reflective handle to the @hide API: Shizuku.newProcess(String[], String[], String)
    private val newProcessMethod: Method? by lazy {
        runCatching {
            Shizuku::class.java
                .getDeclaredMethod(
                    "newProcess",
                    Array<String>::class.java,
                    Array<String>::class.java,
                    String::class.java,
                )
                .apply { isAccessible = true }
        }.getOrNull()
    }

    /**
     * Execute a single shell command with Shizuku (ADB-level) privileges and
     * collect its output. Blocking — run on a background dispatcher.
     *
     * @throws IllegalStateException if Shizuku is not [ShizukuState.READY] or the
     *         hidden `newProcess` API is unavailable on this build.
     */
    fun exec(command: List<String>): CommandResult {
        check(_state.value == ShizukuState.READY) { "Shizuku is not ready" }
        val method = newProcessMethod
            ?: throw IllegalStateException("Shizuku.newProcess is unavailable on this version")

        val cmdArray = command.toTypedArray()
        // process is rikka.shizuku.ShizukuRemoteProcess (extends Process).
        val process = method.invoke(null, cmdArray, null, null) as Process

        val stdout = readStream(process.inputStream)
        val stderr = readStream(process.errorStream)
        val exit = process.waitFor()

        return CommandResult(
            command = command.joinToString(" "),
            exitCode = exit,
            stdout = stdout,
            stderr = stderr,
        )
    }

    /**
     * Disable a package for user 0. This is the **safe, reversible** default:
     * the app is hidden/stopped but its APK and data remain, and it can be
     * re-enabled with `pm enable`.
     */
    fun disablePackage(packageName: String): CommandResult =
        exec(listOf("pm", "disable-user", "--user", "0", packageName))

    /** Re-enable a previously disabled package for user 0. */
    fun enablePackage(packageName: String): CommandResult =
        exec(listOf("pm", "enable", "--user", "0", packageName))

    /**
     * Uninstall a package **for the current user only** (`--user 0`) while
     * keeping its data/cache (`-k`). This is reversible on most devices via
     * `cmd package install-existing <pkg>` and never touches other users.
     */
    fun uninstallForUser(packageName: String): CommandResult =
        exec(listOf("pm", "uninstall", "-k", "--user", "0", packageName))

    private fun readStream(stream: java.io.InputStream): String =
        BufferedReader(InputStreamReader(stream)).use { it.readText().trim() }
}
