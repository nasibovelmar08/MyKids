package az.elmnas.mykids.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.elmnas.mykids.BuildConfig
import az.elmnas.mykids.KidsApp
import az.elmnas.mykids.R
import az.elmnas.mykids.backup.Backup
import az.elmnas.mykids.data.Child
import az.elmnas.mykids.data.TopButtons
import az.elmnas.mykids.notify.Reminders
import az.elmnas.mykids.security.Biometric
import az.elmnas.mykids.security.PinHasher
import az.elmnas.mykids.util.Lang
import az.elmnas.mykids.util.Texts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * Настройки как в MyWallet: разделы-карточки (открыт только один), выбор в окнах,
 * «Защита» и «Напоминания» — строкой со сводкой и окном.
 */
@Composable
fun SettingsScreen(
    children: List<Child>,
    onBack: () -> Unit,
    onEditor: (Editor) -> Unit,
    snack: (String) -> Unit,
    /** Раздел, открытый сразу (например, «backup» из меню). */
    startSection: String = "",
) {
    val ctx = LocalContext.current
    val app = ctx.applicationContext as KidsApp
    val s by app.settings.flow.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var open by rememberSaveable { mutableStateOf(startSection) }
    var pinDialog by remember { mutableStateOf<PinDialogMode?>(null) }
    var confirmRestore by remember { mutableStateOf<Uri?>(null) }
    var langDialog by remember { mutableStateOf(false) }
    var themeDialog by remember { mutableStateOf(false) }
    var securityDialog by remember { mutableStateOf(false) }
    var remindDialog by remember { mutableStateOf(false) }
    val lang = remember { Lang.saved(ctx) }
    val biometricAvailable = remember { Biometric.available(ctx) }

    fun toggle(k: String) { open = if (open == k) "" else k }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) scope.launch {
            val r = runCatching { withContext(Dispatchers.IO) { Backup.export(ctx, uri) } }
            snack(r.fold({ ctx.getString(R.string.backup_saved, it.children, it.records) }, { ctx.getString(R.string.backup_error) }))
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) confirmRestore = uri
    }

    val langTitle = if (lang.isBlank()) stringResource(R.string.set_system) else Lang.nativeName(lang)
    val themeTitle = when (s.theme) {
        "light" -> stringResource(R.string.set_light)
        "system" -> stringResource(R.string.set_system)
        else -> stringResource(R.string.set_dark)
    }

    OverlayScreen(stringResource(R.string.settings), onBack) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState())) {
            // 1. Дети — то, что открывают чаще всего
            Fold(
                stringResource(R.string.set_children),
                children.joinToString(", ") { it.name }.ifEmpty { "—" },
                Icons.Filled.ChildCare, open == "children", { toggle("children") },
            ) {
                children.forEach { c -> Item(c.name, Texts.age(ctx, c.birthDay)) { onEditor(Editor.ChildE(c)) } }
                Item(stringResource(R.string.child_add), null) { onEditor(Editor.ChildE(null)) }
            }

            // 2. Язык и тема — по строке, выбор в окне
            Fold(
                stringResource(R.string.set_lang_theme), "$langTitle · $themeTitle",
                Icons.Filled.Language, open == "lang", { toggle("lang") },
            ) {
                Item(stringResource(R.string.set_language), langTitle) { langDialog = true }
                Item(stringResource(R.string.set_theme), themeTitle) { themeDialog = true }
            }

            // 3. Верхняя панель — какие кнопки видны значками (как «Главный экран и меню» в MyWallet)
            val top = TopButtons.parse(s.topButtons)
            Fold(
                stringResource(R.string.set_top_bar),
                top.filter { it.second }.map { topLabel(it.first) }.joinToString(", ").ifEmpty { "—" },
                Icons.Filled.Dashboard, open == "top", { toggle("top") },
            ) {
                Text(
                    stringResource(R.string.set_top_bar_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
                top.forEachIndexed { i, (id, on) ->
                    ListItem(
                        colors = clear(),
                        leadingContent = { Icon(topIcon(id), null, tint = MaterialTheme.colorScheme.primary) },
                        headlineContent = { Text(topLabel(id)) },
                        trailingContent = {
                            Switch(checked = on, onCheckedChange = { v ->
                                val list = top.toMutableList()
                                list[i] = id to v
                                app.settings.setTopButtons(TopButtons.format(list))
                            })
                        },
                    )
                }
            }

            // 4. Напоминания — строка со сводкой, настройки в окне
            NavRow(
                stringResource(R.string.set_reminders),
                stringResource(R.string.set_remind_summary, "%02d:00".format(s.remindHour)),
                Icons.Filled.Notifications,
            ) { remindDialog = true }

            // 4. Защита
            val lockSummary = when {
                !s.lockEnabled -> stringResource(R.string.sec_off)
                s.biometric && biometricAvailable -> stringResource(R.string.sec_pin_finger) + " · " + lockDelayLabel(s.lockDelaySec)
                else -> stringResource(R.string.sec_pin) + " · " + lockDelayLabel(s.lockDelaySec)
            }
            NavRow(stringResource(R.string.set_security), lockSummary, Icons.Filled.Lock) { securityDialog = true }

            // 5. Бэкап
            Fold(
                stringResource(R.string.set_backup), stringResource(R.string.backup_summary),
                Icons.Filled.Backup, open == "backup", { toggle("backup") },
            ) {
                Text(
                    stringResource(R.string.set_backup_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
                Item(stringResource(R.string.backup_export), null) {
                    app.lock.allowExternalOnce()
                    exportLauncher.launch("MyKids_${LocalDate.now()}.zip")
                }
                // Как «Отправить копию…» в MyWallet: готовый файл сразу в WhatsApp, Telegram, почту
                Item(stringResource(R.string.backup_share), stringResource(R.string.backup_share_hint)) {
                    scope.launch {
                        val f = runCatching { withContext(Dispatchers.IO) { Backup.exportForShare(ctx) } }.getOrNull()
                        if (f == null) {
                            snack(ctx.getString(R.string.backup_error))
                        } else {
                            app.lock.allowExternalOnce()
                            shareBackup(ctx, f)
                        }
                    }
                }
                Item(stringResource(R.string.backup_import), null) {
                    app.lock.allowExternalOnce()
                    importLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                }
            }

            // 6. О приложении: версия на самой строке, внутри — «Что нового»
            Fold(
                stringResource(R.string.set_about), "MyKids ${BuildConfig.VERSION_NAME}",
                Icons.Filled.Info, open == "about", { toggle("about") },
            ) {
                Text(
                    stringResource(R.string.set_about_text),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
                HorizontalDivider()
                ChangelogList()
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (langDialog) {
        ChoiceDialog(
            title = stringResource(R.string.set_language),
            options = listOf("" to stringResource(R.string.set_system)) + Lang.SUPPORTED.map { it to Lang.nativeName(it) },
            selected = lang,
            onDismiss = { langDialog = false },
        ) { code ->
            langDialog = false
            if (code != lang) {
                Lang.save(ctx, code)
                Reminders.createChannel(ctx)
                (ctx as? Activity)?.recreate()
            }
        }
    }
    if (themeDialog) {
        ChoiceDialog(
            title = stringResource(R.string.set_theme),
            options = listOf(
                "dark" to stringResource(R.string.set_dark),
                "light" to stringResource(R.string.set_light),
                "system" to stringResource(R.string.set_system),
            ),
            selected = s.theme,
            onDismiss = { themeDialog = false },
        ) { id -> themeDialog = false; app.settings.setTheme(id) }
    }
    if (remindDialog) {
        AlertDialog(
            onDismissRequest = { remindDialog = false },
            title = { Text(stringResource(R.string.set_reminders)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.set_remind_hour))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(8, 9, 10, 12, 18, 20).forEach { h ->
                            FilterChip(
                                selected = s.remindHour == h,
                                onClick = {
                                    app.settings.setRemindHour(h)
                                    scope.launch(Dispatchers.IO) { Reminders.rescheduleAll(ctx) }
                                },
                                label = { Text("%02d:00".format(h)) },
                            )
                        }
                    }
                    Text(
                        stringResource(R.string.set_remind_dialog_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (Build.VERSION.SDK_INT >= 31 && !Reminders.canExact(ctx)) {
                        TextButton(onClick = {
                            app.lock.allowExternalOnce()
                            runCatching {
                                ctx.startActivity(Intent(AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + ctx.packageName)))
                            }
                        }) { Text(stringResource(R.string.set_exact_alarms)) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { remindDialog = false }) { Text(stringResource(R.string.done)) } },
        )
    }
    if (securityDialog) {
        AlertDialog(
            onDismissRequest = { securityDialog = false },
            title = { Text(stringResource(R.string.set_security)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    if (!s.lockEnabled) {
                        Item(stringResource(R.string.sec_enable), stringResource(R.string.sec_enable_hint)) {
                            securityDialog = false; pinDialog = PinDialogMode.Enable
                        }
                    } else {
                        ListItem(
                            colors = clear(),
                            headlineContent = { Text(stringResource(R.string.set_fingerprint)) },
                            supportingContent = {
                                Text(stringResource(if (biometricAvailable) R.string.sec_finger_hint else R.string.sec_no_finger))
                            },
                            trailingContent = {
                                Switch(
                                    checked = s.biometric && biometricAvailable,
                                    onCheckedChange = { app.settings.setBiometric(it) },
                                    enabled = biometricAvailable,
                                )
                            },
                        )
                        LockDelayRow(s.lockDelaySec) { app.settings.setLockDelay(it) }
                        Item(stringResource(R.string.set_change_pin), null) { securityDialog = false; pinDialog = PinDialogMode.Change }
                        Item(stringResource(R.string.sec_disable), null) { securityDialog = false; pinDialog = PinDialogMode.Disable }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { securityDialog = false }) { Text(stringResource(R.string.done)) } },
        )
    }
    pinDialog?.let { mode ->
        PinDialog(mode, onDismiss = { pinDialog = null }) { current, new ->
            scope.launch {
                if (current != null && !app.lock.verify(current)) {
                    snack(ctx.getString(R.string.pin_wrong))
                    return@launch
                }
                pinDialog = null
                if (mode == PinDialogMode.Disable) {
                    app.lock.disable()
                    snack(ctx.getString(R.string.pin_off))
                } else {
                    app.lock.setPin(new)
                    snack(ctx.getString(R.string.pin_set))
                }
            }
        }
    }
    confirmRestore?.let { uri ->
        ConfirmDialog(
            text = stringResource(R.string.backup_restore_confirm),
            confirm = stringResource(R.string.backup_restore),
            onConfirm = {
                confirmRestore = null
                scope.launch {
                    val r = runCatching { withContext(Dispatchers.IO) { Backup.restore(ctx, uri) } }
                    snack(restoreMessage(ctx, r))
                }
            },
            onDismiss = { confirmRestore = null },
        )
    }
}

@Composable
private fun lockDelayLabel(sec: Int): String = stringResource(
    when {
        sec >= 300 -> R.string.lock_5m
        sec >= 60 -> R.string.lock_1m
        else -> R.string.lock_now
    },
)

@Composable
internal fun clear() = ListItemDefaults.colors(containerColor = Color.Transparent)

/** Раздел настроек: заголовок с текущим значением, по нажатию раскрывается (как в MyWallet). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun Fold(
    title: String,
    summary: String,
    icon: ImageVector,
    open: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val rotation by animateFloatAsState(if (open) 180f else 0f, label = "chevron")
    val bring = remember { BringIntoViewRequester() }
    LaunchedEffect(open) {
        if (open) {
            delay(320) // дождаться, пока свернётся прежний раздел и развернётся этот
            bring.bringIntoView()
        }
    }
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).bringIntoViewRequester(bring),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        ListItem(
            colors = clear(),
            modifier = Modifier.clickable(onClick = onToggle),
            leadingContent = { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            headlineContent = { Text(title, style = MaterialTheme.typography.titleMedium) },
            supportingContent = {
                Text(summary, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
            },
            trailingContent = { Icon(Icons.Filled.ExpandMore, contentDescription = null, modifier = Modifier.rotate(rotation)) },
        )
        AnimatedVisibility(visible = open) {
            Column {
                HorizontalDivider()
                content()
            }
        }
    }
}

@Composable
internal fun Item(title: String, subtitle: String?, onClick: () -> Unit) {
    ListItem(
        colors = clear(),
        modifier = Modifier.clickable(onClick = onClick),
        headlineContent = { Text(title) },
        supportingContent = { if (subtitle != null) Text(subtitle) },
    )
}

/** Строка-раздел без раскрытия: название, текущее состояние, по нажатию — окно. */
@Composable
internal fun NavRow(title: String, summary: String, icon: ImageVector, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        ListItem(
            colors = clear(),
            modifier = Modifier.clickable(onClick = onClick),
            leadingContent = { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            headlineContent = { Text(title, style = MaterialTheme.typography.titleMedium) },
            supportingContent = {
                Text(summary, maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
            },
            trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
        )
    }
}

/** Выбор одного варианта в окне (язык, тема). */
@Composable
internal fun ChoiceDialog(title: String, options: List<Pair<String, String>>, selected: String, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { (key, label) ->
                    ListItem(
                        colors = clear(),
                        modifier = Modifier.selectable(selected = key == selected, role = Role.RadioButton) { onPick(key) },
                        leadingContent = { RadioButton(selected = key == selected, onClick = null) },
                        headlineContent = { Text(label) },
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun LockDelayRow(value: Int, onChange: (Int) -> Unit) {
    ListItem(
        colors = clear(),
        headlineContent = { Text(stringResource(R.string.lock_delay)) },
        supportingContent = {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0, 60, 300).forEach { v ->
                    FilterChip(selected = value == v, onClick = { onChange(v) }, label = { Text(lockDelayLabel(v)) })
                }
            }
        },
    )
}

enum class PinDialogMode { Enable, Change, Disable }

/** PIN: включить, сменить (нужен текущий), выключить (нужен текущий) — как в MyWallet. */
@Composable
private fun PinDialog(mode: PinDialogMode, onDismiss: () -> Unit, onSubmit: (current: String?, new: String) -> Unit) {
    var current by remember { mutableStateOf("") }
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    val needCurrent = mode != PinDialogMode.Enable
    val needNew = mode != PinDialogMode.Disable
    val newOk = PinHasher.isValidPin(first) && first == second
    val valid = (!needCurrent || PinHasher.isValidPin(current)) && (!needNew || newOk)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    when (mode) {
                        PinDialogMode.Enable -> R.string.pin_new
                        PinDialogMode.Change -> R.string.set_change_pin
                        PinDialogMode.Disable -> R.string.sec_disable
                    },
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (needCurrent) PinField(current, { current = it }, stringResource(R.string.pin_current))
                if (needNew) {
                    PinField(first, { first = it }, stringResource(R.string.pin_new) + " · " + stringResource(R.string.pin_hint))
                    PinField(second, { second = it }, stringResource(R.string.pin_repeat), isError = second.isNotEmpty() && second != first)
                }
                if (mode == PinDialogMode.Enable) {
                    Text(
                        stringResource(R.string.pin_forgot),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = { onSubmit(current.takeIf { needCurrent }, first) }) {
                Text(stringResource(if (mode == PinDialogMode.Disable) R.string.turn_off else R.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun PinField(value: String, onChange: (String) -> Unit, label: String, isError: Boolean = false) {
    OutlinedTextField(
        value = value,
        onValueChange = { v -> if (v.length <= PinHasher.MAX_LENGTH && v.all { it in '0'..'9' }) onChange(v) },
        label = { Text(label) },
        singleLine = true,
        isError = isError,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Системное меню «Поделиться» для готового файла бэкапа. */
fun shareBackup(ctx: android.content.Context, f: java.io.File) {
    val uri = androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
    val send = Intent(Intent.ACTION_SEND)
        .setType("application/zip")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .putExtra(Intent.EXTRA_SUBJECT, f.name)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    ctx.startActivity(Intent.createChooser(send, ctx.getString(R.string.backup_share)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

/** Итог восстановления: «не бэкап» — только когда файл действительно не наш; иначе — причина. */
fun restoreMessage(ctx: android.content.Context, r: kotlin.Result<Backup.Result>): String = r.fold(
    { ctx.getString(R.string.backup_restored, it.children, it.records) },
    { e ->
        if (e is Backup.BadFile) ctx.getString(R.string.backup_bad_file)
        else ctx.getString(R.string.backup_restore_failed, e.message ?: e.javaClass.simpleName)
    },
)
