package app.bloatfree.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import app.bloatfree.data.ShizukuState

/**
 * Banner card summarizing the Shizuku connection and offering the next action
 * (request permission / retry). Stateless: state in, callbacks out.
 */
@Composable
fun ShizukuStatusCard(
    state: ShizukuState,
    onRequestPermission: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (icon: ImageVector, title: String, detail: String) = when (state) {
        ShizukuState.READY -> Triple(
            Icons.Filled.CheckCircle,
            "Shizuku подключён",
            "Привилегированные команды доступны.",
        )
        ShizukuState.NOT_AUTHORIZED -> Triple(
            Icons.Filled.Lock,
            "Нужно разрешение",
            "Shizuku запущен, но доступ не выдан этому приложению.",
        )
        ShizukuState.NOT_RUNNING -> Triple(
            Icons.Filled.Error,
            "Shizuku не запущен",
            "Установите и запустите Shizuku (через ADB или беспроводную отладку).",
        )
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = when (state) {
                ShizukuState.READY -> MaterialTheme.colorScheme.secondaryContainer
                else -> MaterialTheme.colorScheme.errorContainer
            },
        ),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null)
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
            if (state != ShizukuState.READY) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (state == ShizukuState.NOT_AUTHORIZED) {
                        Button(onClick = onRequestPermission) { Text("Выдать разрешение") }
                    }
                    Button(onClick = onRefresh) { Text("Обновить статус") }
                }
            }
        }
    }
}
