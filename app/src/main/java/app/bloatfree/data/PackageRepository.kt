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
 * The actual classification rules live in [BloatHeuristics] (pure, framework-free
 * and unit-tested). This class only bridges Android's [PackageManager] to those
 * rules. Heuristics are intentionally conservative and prefix-based: they are
 * *hints* for the UI filter, not authoritative verdicts — the real decision (and
 * the risk) stays with the user.
 */
class PackageRepository(private val context: Context) {

    private val pm: PackageManager get() = context.packageManager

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
        val protectedPkg = BloatHeuristics.isProtected(name)
        val bloat = BloatHeuristics.isBloat(name)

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
