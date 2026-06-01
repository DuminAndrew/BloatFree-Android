package app.bloatfree.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.bloatfree.data.AppPackage
import app.bloatfree.data.CommandResult
import app.bloatfree.data.PackageRepository
import app.bloatfree.data.ShizukuManager
import app.bloatfree.data.ShizukuState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The operation requested by the user for the current selection.
 */
enum class BloatAction { DISABLE, UNINSTALL }

/**
 * MVVM ViewModel for the main screen. Owns [ShizukuManager] and
 * [PackageRepository], exposes a single [MainUiState] flow, and runs all
 * blocking work (PackageManager queries, `pm` commands) on [Dispatchers.IO].
 */
class MainViewModel(app: Application) : AndroidViewModel(app) {

    val shizuku = ShizukuManager()
    private val repository = PackageRepository(app)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        // Mirror Shizuku connection state into the UI state.
        viewModelScope.launch {
            shizuku.state.collect { state ->
                _uiState.update { it.copy(shizukuState = state) }
                if (state == ShizukuState.READY && _uiState.value.allPackages.isEmpty()) {
                    loadPackages()
                }
            }
        }
    }

    fun onShizukuRegistered() = shizuku.refreshState()

    fun requestShizukuPermission() {
        val issued = shizuku.requestPermission()
        if (!issued) {
            postMessage(
                "Не удалось запросить разрешение. Откройте приложение Shizuku и " +
                    "выдайте доступ вручную.",
                isError = true,
            )
        }
    }

    fun loadPackages() {
        if (_uiState.value.shizukuState != ShizukuState.READY) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val packages = withContext(Dispatchers.IO) { repository.loadInstalledPackages() }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    allPackages = packages,
                    // Drop selections that no longer exist.
                    selected = it.selected.filter { pkg -> packages.any { p -> p.packageName == pkg } }.toSet(),
                )
            }
            recomputeVisible()
        }
    }

    // --- UI events -------------------------------------------------------------------

    fun onQueryChange(query: String) {
        _uiState.update { it.copy(query = query) }
        recomputeVisible()
    }

    fun onFilterChange(filter: PackageFilter) {
        _uiState.update { it.copy(filter = filter) }
        recomputeVisible()
    }

    fun toggleSelection(packageName: String) {
        _uiState.update { state ->
            val newSelection = state.selected.toMutableSet().apply {
                if (!add(packageName)) remove(packageName)
            }
            state.copy(selected = newSelection)
        }
    }

    fun selectAllVisible() {
        _uiState.update { state ->
            state.copy(selected = state.selected + state.visiblePackages.map { it.packageName })
        }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selected = emptySet()) }
    }

    fun dismissMessage() {
        _uiState.update { it.copy(message = null) }
    }

    /**
     * Run [action] over every selected package. Each command is executed
     * sequentially on IO; results are aggregated into one status message, then
     * the package list is refreshed to reflect new enabled/installed state.
     */
    fun runActionOnSelection(action: BloatAction) {
        val state = _uiState.value
        if (!state.isReady || !state.hasSelection || state.isWorking) return
        val targets = state.selected.toList()

        viewModelScope.launch {
            _uiState.update { it.copy(isWorking = true) }
            val results: List<CommandResult> = withContext(Dispatchers.IO) {
                targets.map { pkg ->
                    runCatching {
                        when (action) {
                            BloatAction.DISABLE -> shizuku.disablePackage(pkg)
                            BloatAction.UNINSTALL -> shizuku.uninstallForUser(pkg)
                        }
                    }.getOrElse { e ->
                        CommandResult(
                            command = "$action $pkg",
                            exitCode = -1,
                            stdout = "",
                            stderr = e.message ?: e.javaClass.simpleName,
                        )
                    }
                }
            }

            val ok = results.count { it.isSuccess }
            val failed = results.size - ok
            val verb = if (action == BloatAction.DISABLE) "отключено" else "удалено (для пользователя)"
            val msg = buildString {
                append("Готово: $verb $ok из ${results.size}.")
                if (failed > 0) {
                    append(" Ошибок: $failed.")
                    results.firstOrNull { !it.isSuccess }?.let { f ->
                        val detail = f.stderr.ifBlank { f.stdout }.ifBlank { "код ${f.exitCode}" }
                        append(" Напр.: $detail")
                    }
                }
            }
            postMessage(msg, isError = failed > 0)
            _uiState.update { it.copy(isWorking = false, selected = emptySet()) }
            // Refresh enabled/installed flags.
            loadPackages()
        }
    }

    // --- Derived state ---------------------------------------------------------------

    private fun recomputeVisible() {
        _uiState.update { state ->
            val q = state.query.trim().lowercase()
            val visible = state.allPackages.filter { pkg ->
                matchesFilter(pkg, state.filter) && matchesQuery(pkg, q)
            }
            state.copy(visiblePackages = visible)
        }
    }

    private fun matchesFilter(pkg: AppPackage, filter: PackageFilter): Boolean = when (filter) {
        PackageFilter.ALL -> true
        PackageFilter.SYSTEM -> pkg.isSystem
        PackageFilter.BLOAT -> pkg.isBloat
        PackageFilter.USER -> !pkg.isSystem
    }

    private fun matchesQuery(pkg: AppPackage, q: String): Boolean =
        q.isEmpty() ||
            pkg.label.lowercase().contains(q) ||
            pkg.packageName.lowercase().contains(q)

    private fun postMessage(text: String, isError: Boolean) {
        _uiState.update { it.copy(message = StatusMessage(text, isError)) }
    }
}
