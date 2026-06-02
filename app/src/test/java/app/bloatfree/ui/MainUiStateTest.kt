package app.bloatfree.ui

import app.bloatfree.data.AppPackage
import app.bloatfree.data.ShizukuState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for the derived (computed) properties of [MainUiState]. These are
 * the read-side of the MVVM state reduction and are pure functions of the held
 * data, so they are tested directly with no ViewModel/coroutine machinery.
 */
class MainUiStateTest {

    private fun pkg(name: String, isProtected: Boolean = false) = AppPackage(
        packageName = name,
        label = name,
        isSystem = false,
        isEnabled = true,
        isBloat = false,
        isProtected = isProtected,
    )

    @Test
    fun `default state is not ready and has no selection`() {
        val state = MainUiState()
        assertEquals(ShizukuState.NOT_RUNNING, state.shizukuState)
        assertFalse(state.isReady)
        assertFalse(state.hasSelection)
        assertEquals(0, state.selectedCount)
        // Default filter is BLOAT (the safest, most useful starting view).
        assertEquals(PackageFilter.BLOAT, state.filter)
    }

    @Test
    fun `isReady reflects the Shizuku state`() {
        assertTrue(MainUiState(shizukuState = ShizukuState.READY).isReady)
        assertFalse(MainUiState(shizukuState = ShizukuState.NOT_AUTHORIZED).isReady)
        assertFalse(MainUiState(shizukuState = ShizukuState.NOT_RUNNING).isReady)
    }

    @Test
    fun `selection counters track the selected set`() {
        val state = MainUiState(selected = setOf("a", "b", "c"))
        assertTrue(state.hasSelection)
        assertEquals(3, state.selectedCount)
    }

    @Test
    fun `selectionTouchesProtected is true when a selected package is protected`() {
        val state = MainUiState(
            allPackages = listOf(pkg("com.example.app"), pkg("com.android.systemui", isProtected = true)),
            selected = setOf("com.android.systemui"),
        )
        assertTrue(state.selectionTouchesProtected)
    }

    @Test
    fun `selectionTouchesProtected is false when no selected package is protected`() {
        val state = MainUiState(
            allPackages = listOf(pkg("com.example.app"), pkg("com.android.systemui", isProtected = true)),
            selected = setOf("com.example.app"),
        )
        assertFalse(state.selectionTouchesProtected)
    }

    @Test
    fun `selectionTouchesProtected is false for an empty selection`() {
        val state = MainUiState(
            allPackages = listOf(pkg("com.android.systemui", isProtected = true)),
            selected = emptySet(),
        )
        assertFalse(state.selectionTouchesProtected)
    }
}
