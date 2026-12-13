package az.elmnas.mykids.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import az.elmnas.mykids.R

/** Запись, по которой долго нажали: что открыть для изменения и как её назвать в окне. */
data class ItemMenu(val editor: Editor, val title: String, val subtitle: String = "")

/** Долгое нажатие на строку списка открывает меню (как в MyWallet); его показывает KidsRoot. */
val LocalItemMenu = compositionLocalOf<(ItemMenu) -> Unit> { {} }

/**
 * Меню записи: «Изменить» и «Удалить» (красным), удаление — с подтверждением.
 */
@Composable
fun ItemMenuDialog(item: ItemMenu, onDismiss: () -> Unit, onEdit: (Editor) -> Unit, onDelete: (Editor) -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    val view = LocalView.current
    if (!confirm) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(item.title) },
            text = {
                Column {
                    if (item.subtitle.isNotBlank()) Text(item.subtitle, style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = { onDismiss(); onEdit(item.editor) }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.edit))
                    }
                    TextButton(onClick = { confirm = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
        )
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.delete_confirm)) },
            text = { Text(listOf(item.title, item.subtitle).filter { it.isNotBlank() }.joinToString("\n")) },
            confirmButton = {
                TextButton(onClick = { Haptics.confirm(view); onDismiss(); onDelete(item.editor) }) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
