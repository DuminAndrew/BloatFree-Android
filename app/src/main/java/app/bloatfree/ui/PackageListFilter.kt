package app.bloatfree.ui

import app.bloatfree.data.AppPackage

/**
 * Pure search + filter reduction for the package list.
 *
 * Kept free of Android types and side effects so the most important piece of
 * UI state derivation can be unit-tested deterministically on the JVM.
 * [MainViewModel] delegates to this object when recomputing
 * [MainUiState.visiblePackages].
 */
object PackageListFilter {

    /**
     * Return the subset of [packages] that satisfies both the active [filter]
     * and the free-text [query] (matched against label and package name,
     * case-insensitively). Input order is preserved.
     */
    fun visible(
        packages: List<AppPackage>,
        filter: PackageFilter,
        query: String,
    ): List<AppPackage> {
        val normalizedQuery = query.trim().lowercase()
        return packages.filter { pkg ->
            matchesFilter(pkg, filter) && matchesQuery(pkg, normalizedQuery)
        }
    }

    fun matchesFilter(pkg: AppPackage, filter: PackageFilter): Boolean = when (filter) {
        PackageFilter.ALL -> true
        PackageFilter.SYSTEM -> pkg.isSystem
        PackageFilter.BLOAT -> pkg.isBloat
        PackageFilter.USER -> !pkg.isSystem
    }

    /** [normalizedQuery] must already be trimmed and lower-cased. */
    fun matchesQuery(pkg: AppPackage, normalizedQuery: String): Boolean =
        normalizedQuery.isEmpty() ||
            pkg.label.lowercase().contains(normalizedQuery) ||
            pkg.packageName.lowercase().contains(normalizedQuery)
}
