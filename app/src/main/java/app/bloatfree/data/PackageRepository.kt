package app.bloatfree.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager

/**
 * Immutable view of an installed package, enriched with debloat-relevant flags.
 */
data class AppPackage(
    val packageName: String,
    val label: String,
    /** True if installed in the system partition (cannot be fully uninstalled). */
    val isSystem: Boolean,
    /** True if the package is currently enabled for the user. */
    val isEnabled: Boolean,
    /** Heuristic: looks like vendor/OEM/third-party bloatware. */
    val isBloat: Boolean,
    /** Heuristic: critical to device operation — disabling may brick / break it. */
    val isProtected: Boolean,
)

/**
 * Reads the installed-package list and applies bloat / protection heuristics.
 *
 * Heuristics are intentionally conservative and prefix-based. They are *hints*
 * for the UI filter, not authoritative verdicts — the real decision (and the
 * risk) stays with the user.
 */
class PackageRepository(private val context: Context) {

    private val pm: PackageManager get() = context.packageManager

    /**
     * Known bloatware package-name prefixes from common OEMs / pre-installed
     * apps. Curated from public debloat lists (UAD-NG and similar). Matching is
     * by `startsWith`, case-insensitive.
     */
    private val bloatPrefixes = listOf(
        // Samsung
        "com.samsung.android.bixby", "com.samsung.android.app.spage",
        "com.samsung.android.game", "com.samsung.android.app.tips",
        "com.samsung.android.bixbyvision", "com.samsung.android.kidsinstaller",
        // Xiaomi / MIUI
        "com.miui.analytics", "com.miui.msa", "com.xiaomi.mipicks",
        "com.miui.player", "com.miui.video", "com.miui.cloudservice",
        // Facebook / Meta pre-installs (often disable-only stubs)
        "com.facebook.appmanager", "com.facebook.services",
        "com.facebook.system", "com.facebook.katana",
        // Google add-ons frequently considered bloat
        "com.google.android.apps.tachyon",   // Duo / Meet
        "com.google.android.googlequicksearchbox",
        "com.google.android.apps.subscriptions.red", // Google One
        // Carrier / misc
        "com.dti.", "com.aura.", "com.ironsource.", "com.appcloud",
    )

    /**
     * Packages that are dangerous to disable/remove — telephony, system UI,
     * core providers, the active launcher, Shizuku itself, and this app.
     * Anything matching is flagged [AppPackage.isProtected] and the UI warns hard.
     */
    private val protectedPrefixes = listOf(
        "com.android.systemui",
        "com.android.settings",
        "com.android.phone",
        "com.android.server.telecom",
        "com.android.providers.",       // contacts / settings / media providers
        "com.android.permissioncontroller",
        "com.android.shell",
        "com.google.android.gms",        // Play services
        "com.google.android.gsf",        // Google services framework
        "android",                       // framework
        "com.android.systemui.",
        "rikka.shizuku",
        "moe.shizuku",
        "app.bloatfree",                 // never let the user nuke us
    )

    /**
     * Load all installed packages on the current user, sorted by label.
     *
     * Blocking call (touches PackageManager) — run on a background dispatcher.
     */
    fun loadInstalledPackages(): List<AppPackage> {
        val flags = PackageManager.GET_META_DATA
        val installed = pm.getInstalledApplications(flags)
        return installed
            .map { it.toAppPackage() }
            .sortedBy { it.label.lowercase() }
    }

    private fun ApplicationInfo.toAppPackage(): AppPackage {
        val name = packageName
        val isSystem = (flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
            (flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
        val label = runCatching { loadLabel(pm).toString() }
            .getOrDefault(name)
        val protectedPkg = protectedPrefixes.any { name.startsWith(it, ignoreCase = true) }
        val bloat = !protectedPkg &&
            bloatPrefixes.any { name.startsWith(it, ignoreCase = true) }

        return AppPackage(
            packageName = name,
            label = label,
            isSystem = isSystem,
            isEnabled = enabled,
            isBloat = bloat,
            isProtected = protectedPkg,
        )
    }
}
