package app.bloatfree

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.bloatfree.ui.MainScreen
import app.bloatfree.ui.MainViewModel
import app.bloatfree.ui.theme.BloatFreeTheme

/**
 * Single-activity Compose host.
 *
 * The [MainViewModel] is obtained via the [viewModels] delegate so it is
 * available in lifecycle callbacks (`onStart`/`onStop`) independent of Compose
 * timing. Shizuku binder listeners are registered/unregistered with the
 * Activity lifecycle; the ViewModel owns the [app.bloatfree.data.ShizukuManager].
 */
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            BloatFreeTheme {
                val uiState by viewModel.uiState.collectAsState()

                MainScreen(
                    uiState = uiState,
                    onRequestPermission = viewModel::requestShizukuPermission,
                    onRefreshShizuku = viewModel.shizuku::refreshState,
                    onReload = viewModel::loadPackages,
                    onQueryChange = viewModel::onQueryChange,
                    onFilterChange = viewModel::onFilterChange,
                    onToggle = viewModel::toggleSelection,
                    onSelectAll = viewModel::selectAllVisible,
                    onClearSelection = viewModel::clearSelection,
                    onRunAction = viewModel::runActionOnSelection,
                    onMessageShown = viewModel::dismissMessage,
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.shizuku.register()
        viewModel.onShizukuRegistered()
    }

    override fun onStop() {
        super.onStop()
        viewModel.shizuku.unregister()
    }
}
