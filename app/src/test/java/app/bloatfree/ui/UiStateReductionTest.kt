package app.bloatfree.ui

import app.bloatfree.data.ShizukuState
import app.cash.turbine.test
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests the state-reduction contract that [MainViewModel] uses to mirror the
 * Shizuku connection state into [MainUiState] (see its `init` collector).
 *
 * Rather than instantiate the AndroidViewModel (which would require mocking the
 * Android `Application`, `PackageManager` and the Shizuku static binder), this
 * exercises the same `StateFlow` reduction with a fake upstream flow — fully
 * deterministic and device-free, and it validates the coroutines-test + Turbine
 * wiring end to end.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class UiStateReductionTest {

    /** Mirror of the reducer in [MainViewModel.init]. */
    private fun reduce(current: MainUiState, shizukuState: ShizukuState): MainUiState =
        current.copy(shizukuState = shizukuState)

    @Test
    fun `shizuku state is mirrored into ui state`() = runTest {
        val upstream = MutableStateFlow(ShizukuState.NOT_RUNNING)
        val uiState = MutableStateFlow(MainUiState())

        uiState.asStateFlow().test {
            assertEquals(ShizukuState.NOT_RUNNING, awaitItem().shizukuState)

            upstream.value = ShizukuState.NOT_AUTHORIZED
            uiState.update { reduce(it, upstream.value) }
            val notAuthorized = awaitItem()
            assertEquals(ShizukuState.NOT_AUTHORIZED, notAuthorized.shizukuState)
            assertFalse(notAuthorized.isReady)

            upstream.value = ShizukuState.READY
            uiState.update { reduce(it, upstream.value) }
            val ready = awaitItem()
            assertEquals(ShizukuState.READY, ready.shizukuState)
            assertTrue(ready.isReady)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `reduction preserves unrelated fields`() {
        val withSelection = MainUiState(
            selected = setOf("com.example.app"),
            filter = PackageFilter.SYSTEM,
        )
        val reduced = reduce(withSelection, ShizukuState.READY)

        assertEquals(ShizukuState.READY, reduced.shizukuState)
        // Selection and filter must survive the Shizuku-state update.
        assertEquals(setOf("com.example.app"), reduced.selected)
        assertEquals(PackageFilter.SYSTEM, reduced.filter)
    }
}
