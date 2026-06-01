package app.bloatfree.ui

import app.bloatfree.data.AppPackage
import app.bloatfree.data.ShizukuState

/**
 * Which subset of packages the list is currently showing.
 */
enum class PackageFilter(val label: String) {
    ALL("Все"),
    SYSTEM("Системные"),
    BLOAT("Bloat"),
    USER("Пользовательские"),
}

/**
 * A transient message shown to the user after an operation (snackbar/banner).
 */
data class StatusMessage(
    val text: String,
    val isError: Boolean,
)

/**
 * Single immutable source of truth for the main screen (MVVM).
 *
 * [visiblePackages] is derived (search + filter applied) so the Composable just
 * renders it — no filtering logic in the UI layer.
 */
data class MainUiState(
    val shizukuState: ShizukuState = ShizukuState.NOT_RUNNING,
    val isLoading: Boolean = false,
    val isWorking: Boolean = false,
    val allPackages: List<AppPackage> = emptyList(),
    val visiblePackages: List<AppPackage> = emptyList(),
    val selected: Set<String> = emptySet(),
    val query: String = "",
    val filter: PackageFilter = PackageFilter.BLOAT,
    val message: StatusMessage? = null,
) {
    val isReady: Boolean get() = shizukuState == ShizukuState.READY
    val selectedCount: Int get() = selected.size
    val hasSelection: Boolean get() = selected.isNotEmpty()

    /** True if any currently selected package is protected (critical). */
    val selectionTouchesProtected: Boolean
        get() = allPackages.any { it.packageName in selected && it.isProtected }
}
