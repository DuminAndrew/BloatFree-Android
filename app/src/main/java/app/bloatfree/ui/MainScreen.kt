package app.bloatfree.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.bloatfree.ui.components.PackageRow
import app.bloatfree.ui.components.ShizukuStatusCard

/**
 * Top-level stateful screen. Collects [MainUiState] and forwards user intents
 * to [MainViewModel]; all child Composables are stateless (state hoisting).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    uiState: MainUiState,
    onRequestPermission: () -> Unit,
    onRefreshShizuku: () -> Unit,
    onReload: () -> Unit,
    onQueryChange: (String) -> Unit,
    onFilterChange: (PackageFilter) -> Unit,
    onToggle: (String) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onRunAction: (BloatAction) -> Unit,
    onMessageShown: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingAction by remember { mutableStateOf<BloatAction?>(null) }

    // Surface status messages via snackbar.
    LaunchedEffect(uiState.message) {
        uiState.message?.let { msg ->
            snackbarHostState.showSnackbar(msg.text)
            onMessageShown()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("BloatFree") },
                actions = {
                    IconButton(onClick = onReload, enabled = uiState.isReady && !uiState.isLoading) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Обновить список")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (uiState.isReady) {
                ActionBar(
                    selectedCount = uiState.selectedCount,
                    enabled = uiState.hasSelection && !uiState.isWorking,
                    onDisable = { pendingAction = BloatAction.DISABLE },
                    onUninstall = { pendingAction = BloatAction.UNINSTALL },
                )
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
        ) {
            ShizukuStatusCard(
                state = uiState.shizukuState,
                onRequestPermission = onRequestPermission,
                onRefresh = onRefreshShizuku,
                modifier = Modifier.padding(vertical = 12.dp),
            )

            if (uiState.isReady) {
                SearchField(uiState.query, onQueryChange)
                FilterRow(uiState.filter, onFilterChange)
                SelectionToolbar(
                    visibleCount = uiState.visiblePackages.size,
                    selectedCount = uiState.selectedCount,
                    onSelectAll = onSelectAll,
                    onClear = onClearSelection,
                )
                HorizontalDivider()
                PackageList(uiState, onToggle)
            }
        }
    }

    pendingAction?.let { action ->
        ConfirmActionDialog(
            action = action,
            count = uiState.selectedCount,
            touchesProtected = uiState.selectionTouchesProtected,
            onConfirm = {
                onRunAction(action)
                pendingAction = null
            },
            onDismiss = { pendingAction = null },
        )
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        placeholder = { Text("Поиск по имени или пакету") },
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterRow(selected: PackageFilter, onFilterChange: (PackageFilter) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PackageFilter.entries.forEach { filter ->
            FilterChip(
                selected = filter == selected,
                onClick = { onFilterChange(filter) },
                label = { Text(filter.label) },
            )
        }
    }
}

@Composable
private fun SelectionToolbar(
    visibleCount: Int,
    selectedCount: Int,
    onSelectAll: () -> Unit,
    onClear: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            "Показано: $visibleCount • Выбрано: $selectedCount",
            style = MaterialTheme.typography.labelLarge,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = onSelectAll) { Text("Все") }
            TextButton(onClick = onClear) { Text("Сброс") }
        }
    }
}

@Composable
private fun PackageList(uiState: MainUiState, onToggle: (String) -> Unit) {
    Box(Modifier.fillMaxSize()) {
        when {
            uiState.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            uiState.visiblePackages.isEmpty() -> Text(
                "Ничего не найдено для текущего фильтра.",
                modifier = Modifier.align(Alignment.Center),
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                items(
                    items = uiState.visiblePackages,
                    key = { it.packageName },
                ) { pkg ->
                    PackageRow(
                        pkg = pkg,
                        checked = pkg.packageName in uiState.selected,
                        onCheckedChange = { onToggle(pkg.packageName) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionBar(
    selectedCount: Int,
    enabled: Boolean,
    onDisable: () -> Unit,
    onUninstall: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Button(
            onClick = onDisable,
            enabled = enabled,
            modifier = Modifier.weight(1f),
        ) {
            Icon(Icons.Filled.Block, contentDescription = null)
            Text("  Отключить ($selectedCount)")
        }
        OutlinedButton(
            onClick = onUninstall,
            enabled = enabled,
            modifier = Modifier.weight(1f),
        ) {
            Icon(Icons.Filled.Delete, contentDescription = null)
            Text("  Удалить")
        }
    }
}

@Composable
private fun ConfirmActionDialog(
    action: BloatAction,
    count: Int,
    touchesProtected: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val title: String
    val body: String
    when (action) {
        BloatAction.DISABLE -> {
            title = "Отключить $count пакет(ов)?"
            body = "Будет выполнено: pm disable-user --user 0. Это обратимо — приложения " +
                "можно включить обратно (pm enable). Данные и APK сохраняются."
        }
        BloatAction.UNINSTALL -> {
            title = "Удалить $count пакет(ов) для пользователя?"
            body = "Будет выполнено: pm uninstall -k --user 0 (данные сохраняются, " +
                "удаление только для текущего пользователя). На большинстве устройств " +
                "восстановимо: cmd package install-existing <pkg>."
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(body)
                if (touchesProtected) {
                    Text(
                        "ВНИМАНИЕ: среди выбранных есть КРИТИЧНЫЕ системные компоненты. " +
                            "Их отключение/удаление может привести к сбоям, бутлупу или потере " +
                            "функций. Продолжайте только если понимаете последствия.",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Продолжить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}
