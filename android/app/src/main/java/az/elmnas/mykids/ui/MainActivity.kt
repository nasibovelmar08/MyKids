package az.elmnas.mykids.ui

import android.Manifest
import android.content.Context
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import az.elmnas.mykids.KidsApp
import az.elmnas.mykids.notify.Reminders
import az.elmnas.mykids.util.Lang
import az.elmnas.mykids.widget.NextVaccineWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** FragmentActivity — нужна системному диалогу отпечатка (BiometricPrompt). */
class MainActivity : FragmentActivity() {

    private val app get() = application as KidsApp

    private val notifPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(Lang.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 33 && !app.settings.askedNotifications()) {
            app.settings.setAskedNotifications()
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        // Будильники могли пропасть (обновление приложения, смена времени) — ставим заново
        lifecycleScope.launch(Dispatchers.IO) {
            Reminders.rescheduleAll(this@MainActivity)
            NextVaccineWidget.refresh(this@MainActivity)
        }
        setContent {
            val settings by app.settings.flow.collectAsStateWithLifecycle()
            val locked by app.lock.locked.collectAsStateWithLifecycle()
            val dark = when (settings.theme) {
                "light" -> false
                "system" -> isSystemInDarkTheme()
                else -> true
            }
            DisposableEffect(dark) {
                val bars = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
                onDispose {}
            }
            KidsTheme(dark) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                        // Пока заблокировано, данные вообще не показываются
                        if (locked && settings.lockEnabled) LockScreen(app.lock, settings.biometric) else KidsRoot()
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        app.lock.onAppStarted()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) app.lock.onAppStopped()
    }
}
