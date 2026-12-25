package az.elmnas.mykids.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import az.elmnas.mykids.R
import az.elmnas.mykids.data.AppSettings
import az.elmnas.mykids.data.Panels
import az.elmnas.mykids.data.Settings
import az.elmnas.mykids.data.Toggles
import az.elmnas.mykids.data.TopButtons

/** «Главный экран и меню» (как в MyWallet): блоки главной, нижняя панель, кнопки вверху, сброс. */
@Composable
fun LookContent(s: AppSettings, settings: Settings) {
    var editBlocks by remember { mutableStateOf(false) }
    var editTabs by remember { mutableStateOf(false) }
    var editButtons by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }

    val blocks = Panels.blocks(s.homeBlocks)
    val tabs = Panels.tabs(s.tabs)
    val layout = TopButtons.layout(s.topButtons)
    Item(
        stringResource(R.string.look_blocks),
        blocks.filter { it.second }.map { blockLabel(it.first) }.joinToString(" · ").ifEmpty { "—" },
    ) { editBlocks = true }
    Item(stringResource(R.string.look_bottom_bar), tabs.filter { it.second }.map { tabLabel(it.first) }.joinToString(" · ")) { editTabs = true }
    Item(
        stringResource(R.string.set_top_bar),
        (layout.icons.filter { it != TopButtons.SETTINGS }.map { topLabel(it) } +
            (if (layout.menu.isNotEmpty()) listOf("⋮") else emptyList()) + topLabel(TopButtons.SETTINGS)).joinToString(" · "),
    ) { editButtons = true }
    Item(stringResource(R.string.look_reset), stringResource(R.string.look_reset_hint)) { confirmReset = true }

    if (editBlocks) {
        ToggleListDialog(
            title = stringResource(R.string.look_blocks),
            hint = stringResource(R.string.look_blocks_hint),
            initial = blocks,
            label = { blockLabel(it) },
            onDismiss = { editBlocks = false },
            onSave = { list -> editBlocks = false; settings.setHomeBlocks(Toggles.format(list)) },
        )
    }
    if (editTabs) {
        ToggleListDialog(
            title = stringResource(R.string.look_bottom_bar),
            hint = stringResource(R.string.look_bottom_bar_hint),
            initial = tabs,
            label = { tabLabel(it) },
            fixed = { it == Panels.HOME },
            canTurnOff = { list -> list.count { it.second } > Panels.MIN_TABS },
            onDismiss = { editTabs = false },
            onSave = { list -> editTabs = false; settings.setTabs(Toggles.format(list)) },
        )
    }
    if (editButtons) {
        ToggleListDialog(
            title = stringResource(R.string.set_top_bar),
            hint = stringResource(R.string.set_top_bar_hint),
            initial = TopButtons.parse(s.topButtons),
            label = { topLabel(it) },
            // «Настройки» закреплены: всегда включены и всегда самые правые
            fixed = { it == TopButtons.SETTINGS },
            onDismiss = { editButtons = false },
            onSave = { list -> editButtons = false; settings.setTopButtons(TopButtons.format(list)) },
        )
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(stringResource(R.string.look_reset)) },
            text = { Text(stringResource(R.string.look_reset_q)) },
            confirmButton = {
                TextButton(onClick = { confirmReset = false; settings.resetLook() }) { Text(stringResource(R.string.look_reset)) }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun blockLabel(id: String): String = stringResource(
    when (id) {
        Panels.B_TILES -> R.string.look_block_tiles
        Panels.B_NEXT_VACCINE -> R.string.home_next_vaccine
        Panels.B_SCHOOL -> R.string.school_title
        else -> R.string.home_recent
    },
)

@Composable
private fun tabLabel(id: String): String = stringResource(Tab.of(id).title)

/**
 * Список «включить/выключить + порядок» (как в MyWallet). [fixed] — строку нельзя ни выключить, ни сдвинуть,
 * и через неё нельзя перешагнуть; [canTurnOff] — ограничение на число включённых.
 */
@Composable
fun ToggleListDialog(
    title: String,
    hint: String,
    initial: List<Pair<String, Boolean>>,
    label: @Composable (String) -> String,
    fixed: (String) -> Boolean = { false },
    canTurnOff: (List<Pair<String, Boolean>>) -> Boolean = { true },
    onDismiss: () -> Unit,
    onSave: (List<Pair<String, Boolean>>) -> Unit,
) {
    var list by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                list.forEachIndexed { i, (id, on) ->
                    val pinned = fixed(id)
                    val upOk = i > 0 && !pinned && !fixed(list[i - 1].first)
                    val downOk = i < list.lastIndex && !pinned && !fixed(list[i + 1].first)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(
                            checked = on,
                            enabled = !pinned && (!on || canTurnOff(list)),
                            onCheckedChange = { v -> list = list.toMutableList().also { it[i] = id to v } },
                        )
                        Text(label(id), Modifier.weight(1f).padding(horizontal = 12.dp))
                        if (pinned) {
                            Icon(
                                Icons.Filled.PushPin, stringResource(R.string.look_pinned),
                                tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 12.dp).size(20.dp),
                            )
                        } else {
                            IconButton(enabled = upOk, onClick = {
                                list = list.toMutableList().also { val x = it[i]; it[i] = it[i - 1]; it[i - 1] = x }
                            }) { Icon(Icons.Filled.ArrowUpward, stringResource(R.string.look_move_up)) }
                            IconButton(enabled = downOk, onClick = {
                                list = list.toMutableList().also { val x = it[i]; it[i] = it[i + 1]; it[i + 1] = x }
                            }) { Icon(Icons.Filled.ArrowDownward, stringResource(R.string.look_move_down)) }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(list) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
