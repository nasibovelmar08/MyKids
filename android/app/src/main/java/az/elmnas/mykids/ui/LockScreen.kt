package az.elmnas.mykids.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import az.elmnas.mykids.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import az.elmnas.mykids.security.AppLock
import az.elmnas.mykids.security.Biometric
import az.elmnas.mykids.security.PinCheck
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Экран блокировки поверх приложения: PIN-клавиатура и кнопка отпечатка. */
@Composable
fun LockScreen(lock: AppLock, biometricEnabled: Boolean) {
    val activity = LocalContext.current as FragmentActivity
    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var length by remember { mutableIntStateOf(4) }
    var error by remember { mutableStateOf<String?>(null) }
    var blockedUntil by remember { mutableLongStateOf(0L) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var checking by remember { mutableStateOf(false) }
    val canBio = biometricEnabled && remember { Biometric.available(activity) }

    LaunchedEffect(Unit) {
        length = lock.pinLength()
        if (canBio) Biometric.prompt(activity) { lock.unlockedByBiometric() }
    }
    // отсчёт паузы после неверных попыток
    LaunchedEffect(blockedUntil) {
        while (blockedUntil > System.currentTimeMillis()) {
            now = System.currentTimeMillis()
            delay(1000)
        }
        now = System.currentTimeMillis()
    }
    val blocked = blockedUntil > now

    fun submit(value: String) {
        checking = true
        scope.launch {
            when (val r = lock.check(value)) {
                PinCheck.Ok -> Unit
                is PinCheck.Wrong -> error = if (r.attemptsBeforePause in 1..2) activity.getString(R.string.lock_attempts_left, r.attemptsBeforePause) else activity.getString(R.string.lock_wrong)
                is PinCheck.Blocked -> { blockedUntil = r.untilMillis; error = null }
            }
            pin = ""
            checking = false
        }
    }

    fun press(d: Char) {
        if (blocked || checking || pin.length >= length) return
        error = null
        pin += d
        if (pin.length == length) submit(pin)
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                repeat(length) { i ->
                    Box(
                        Modifier.size(14.dp).clip(CircleShape).background(
                            if (i < pin.length) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                when {
                    blocked -> stringResource(R.string.lock_too_many, ((blockedUntil - now) / 1000).coerceAtLeast(1))
                    error != null -> error!!
                    else -> stringResource(R.string.lock_enter)
                },
                color = if (blocked || error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            val rows = listOf("123", "456", "789")
            rows.forEach { r ->
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) { r.forEach { d -> Key(d.toString(), !blocked) { press(d) } } }
                Spacer(Modifier.height(14.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
                    if (canBio) {
                        IconButton(onClick = { Biometric.prompt(activity) { lock.unlockedByBiometric() } }, modifier = Modifier.size(72.dp)) {
                            Icon(Icons.Filled.Fingerprint, stringResource(R.string.lock_fingerprint), modifier = Modifier.size(36.dp))
                        }
                    }
                }
                Key("0", !blocked) { press('0') }
                Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
                    IconButton(onClick = { if (pin.isNotEmpty()) pin = pin.dropLast(1) }, modifier = Modifier.size(72.dp)) {
                        Icon(Icons.AutoMirrored.Filled.Backspace, stringResource(R.string.lock_erase))
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            Text(
                stringResource(R.string.lock_forgot),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun Key(label: String, enabled: Boolean, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick, enabled = enabled, shape = CircleShape, modifier = Modifier.size(72.dp)) {
        Text(label, fontSize = 26.sp)
    }
}
