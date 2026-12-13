package az.elmnas.mykids.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppSettings(
    /** dark / light / system */
    val theme: String = "dark",
    val lockEnabled: Boolean = false,
    val biometric: Boolean = true,
    /** Час напоминания о прививке накануне (0–23). */
    val remindHour: Int = 10,
    val selectedChildId: Long = 0,
    /** Через сколько секунд в фоне закрывать приложение PIN-ом: 0, 60, 300 (как в MyWallet). */
    val lockDelaySec: Int = 0,
    /** Последний релиз, для которого показано «Что нового». */
    val seenRelease: Int = 0,
)

data class PinState(val hash: String?, val length: Int, val fails: Int, val blockedUntil: Long)

/** Настройки в SharedPreferences: читаются мгновенно, экраны подписаны на [flow]. */
class Settings(ctx: Context) {
    private val sp = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _flow = MutableStateFlow(read())
    val flow: StateFlow<AppSettings> = _flow.asStateFlow()
    val current: AppSettings get() = _flow.value

    private fun read() = AppSettings(
        theme = sp.getString("theme", "dark") ?: "dark",
        lockEnabled = sp.getString("pin_hash", null) != null,
        biometric = sp.getBoolean("biometric", true),
        remindHour = sp.getInt("remind_hour", 10),
        selectedChildId = sp.getLong("child", 0),
        lockDelaySec = sp.getInt("lock_delay", 0),
        seenRelease = sp.getInt("seen_release", 0),
    )

    private fun refresh() { _flow.value = read() }

    fun setTheme(v: String) { sp.edit().putString("theme", v).apply(); refresh() }
    fun setBiometric(v: Boolean) { sp.edit().putBoolean("biometric", v).apply(); refresh() }
    fun setRemindHour(v: Int) { sp.edit().putInt("remind_hour", v).apply(); refresh() }
    fun setLockDelay(v: Int) { sp.edit().putInt("lock_delay", v).apply(); refresh() }
    fun markReleaseSeen(id: Int) { sp.edit().putInt("seen_release", id).apply(); refresh() }
    fun selectChild(id: Long) { sp.edit().putLong("child", id).apply(); refresh() }

    fun pinState() = PinState(
        sp.getString("pin_hash", null),
        sp.getInt("pin_len", 4),
        sp.getInt("pin_fails", 0),
        sp.getLong("pin_blocked", 0),
    )

    fun setPin(hash: String, length: Int) {
        sp.edit().putString("pin_hash", hash).putInt("pin_len", length).putInt("pin_fails", 0).putLong("pin_blocked", 0).commit()
        refresh()
    }

    fun clearPin() {
        sp.edit().remove("pin_hash").remove("pin_len").remove("pin_fails").remove("pin_blocked").commit()
        refresh()
    }

    fun pinOk() { sp.edit().putInt("pin_fails", 0).putLong("pin_blocked", 0).apply() }
    fun pinFailed(fails: Int, blockedUntil: Long) {
        sp.edit().putInt("pin_fails", fails).putLong("pin_blocked", blockedUntil).apply()
    }

    fun askedNotifications(): Boolean = sp.getBoolean("asked_notif", false)
    fun setAskedNotifications() { sp.edit().putBoolean("asked_notif", true).apply() }
}
