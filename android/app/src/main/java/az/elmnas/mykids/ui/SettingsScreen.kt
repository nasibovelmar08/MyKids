package az.elmnas.mykids.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.elmnas.mykids.BuildConfig
import az.elmnas.mykids.KidsApp
import az.elmnas.mykids.R
import az.elmnas.mykids.backup.Backup
import az.elmnas.mykids.notify.Reminders
import az.elmnas.mykids.security.Biometric
import az.elmnas.mykids.security.PinHasher
import az.elmnas.mykids.util.Lang
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val app = ctx.applicationContext as KidsApp
    val s by app.settings.flow.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var pinDialog by remember { mutableStateOf(false) }
    var confirmRestore by remember { mutableStateOf<Uri?>(null) }
    val lang = remember { Lang.saved(ctx) }

    fun toast(text: String) = Toast.makeText(ctx, text, Toast.LENGTH_LONG).show()

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) scope.launch {
            val r = runCatching { withContext(Dispatchers.IO) { Backup.export(ctx, uri) } }
            toast(r.fold({ ctx.getString(R.string.backup_saved, it.children, it.records) }, { ctx.getString(R.string.backup_error) }))
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) confirmRestore = uri
    }

    Column(Modifier.fillMaxSize()) {
        BackHeader(stringResource(R.string.settings), onBack)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Group(stringResource(R.string.set_language)) {
                Chips(
                    listOf("" to stringResource(R.string.set_system)) + Lang.SUPPORTED.map { it to Lang.nativeName(it) },
                    lang,
                ) {
                    Lang.save(ctx, it)
                    Reminders.createChannel(ctx)
                    (ctx as? Activity)?.recreate()
                }
            }
            Group(stringResource(R.string.set_theme)) {
                Chips(
                    listOf("dark" to stringResource(R.string.set_dark), "light" to stringResource(R.string.set_light), "system" to stringResource(R.string.set_system)),
                    s.theme,
                ) { app.settings.setTheme(it) }
            }
            Group(stringResource(R.string.set_reminders)) {
                Text(stringResource(R.string.set_remind_hour), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Chips(listOf(8, 9, 10, 12, 18, 20).map { it.toString() to "%02d:00".format(it) }, s.remindHour.toString()) {
                    app.settings.setRemindHour(it.toInt())
                    scope.launch(Dispatchers.IO) { Reminders.rescheduleAll(ctx) }
                }
                if (!Reminders.canExact(ctx) && Build.VERSION.SDK_INT >= 31) {
                    TextButton(onClick = {
                        app.lock.allowExternalOnce()
                        runCatching {
                            ctx.startActivity(Intent(AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + ctx.packageName)))
                        }
                    }) { Text(stringResource(R.string.set_exact_alarms)) }
                }
            }
            Group(stringResource(R.string.set_security)) {
                SwitchRow(stringResource(R.string.set_pin), s.lockEnabled) { on ->
                    if (on) pinDialog = true else app.lock.disable()
                }
                if (s.lockEnabled) {
                    TextButton(onClick = { pinDialog = true }) { Text(stringResource(R.string.set_change_pin)) }
                    if (Biometric.available(ctx)) {
                        SwitchRow(stringResource(R.string.set_fingerprint), s.biometric) { app.settings.setBiometric(it) }
                    }
                }
            }
            Group(stringResource(R.string.set_backup)) {
                Text(stringResource(R.string.set_backup_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = {
                    app.lock.allowExternalOnce()
                    exportLauncher.launch("MyKids_${LocalDate.now()}.zip")
                }) { Text(stringResource(R.string.backup_export)) }
                TextButton(onClick = {
                    app.lock.allowExternalOnce()
                    importLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                }) { Text(stringResource(R.string.backup_import)) }
            }
            Group(stringResource(R.string.set_about)) {
                Text("MyKids " + BuildConfig.VERSION_NAME)
                Text(stringResource(R.string.set_about_text), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.size(24.dp))
        }
    }

    if (pinDialog) PinSetupDialog(onDismiss = { pinDialog = false }) { pin ->
        scope.launch {
            app.lock.setPin(pin)
            pinDialog = false
            toast(ctx.getString(R.string.pin_set))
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
                    toast(r.fold({ ctx.getString(R.string.backup_restored, it.children, it.records) }, { ctx.getString(R.string.backup_bad_file) }))
                }
            },
            onDismiss = { confirmRestore = null },
        )
    }
}

@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun Chips(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (id, label) ->
            FilterChip(selected = id == selected, onClick = { if (id != selected) onSelect(id) }, label = { Text(label) })
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun PinSetupDialog(onDismiss: () -> Unit, onSet: (String) -> Unit) {
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    val mismatch = second.length == first.length && second.isNotEmpty() && first != second
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.pin_new)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.pin_hint), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = first, onValueChange = { v -> first = v.filter { it.isDigit() }.take(PinHasher.MAX_LENGTH) },
                    label = { Text(stringResource(R.string.pin_enter)) }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                )
                OutlinedTextField(
                    value = second, onValueChange = { v -> second = v.filter { it.isDigit() }.take(PinHasher.MAX_LENGTH) },
                    label = { Text(stringResource(R.string.pin_repeat)) }, singleLine = true,
                    isError = mismatch,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                )
                if (mismatch) Text(stringResource(R.string.pin_mismatch), color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(enabled = PinHasher.isValidPin(first) && first == second, onClick = { onSet(first) }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
