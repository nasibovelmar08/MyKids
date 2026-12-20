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
    /** Кнопки верхней панели (как в MyWallet): «-» перед id — выключена. */
    val topButtons: String = TopButtons.DEFAULT,
)

/** Кнопки верхней панели: до [MAX_ICONS] значков, остальные и «Настройки» (если выключены) — в меню «⋮». */
object TopButtons {
    const val VISITS = "visits"
    const val ILLNESSES = "illnesses"
    const val PDF = "pdf"
    const val BACKUP = "backup"
    const val SETTINGS = "settings"
    const val ACTIVITIES = "activities"
    const val DEFAULT = "visits,illnesses,settings,-pdf,-backup"
    const val MAX_ICONS = 3
    private val ALL = listOf(VISITS, ILLNESSES, ACTIVITIES, PDF, BACKUP, SETTINGS)

    /** Все кнопки по порядку с признаком «включена». */
    fun parse(s: String): List<Pair<String, Boolean>> {
        val list = s.split(',').map { it.trim() }.filter { it.isNotEmpty() }
            .map { if (it.startsWith("-")) it.drop(1) to false else it to true }
            .filter { it.first in ALL }.distinctBy { it.first }.toMutableList()
        ALL.forEach { id -> if (list.none { it.first == id }) list += id to false }
        return list
    }

    fun format(list: List<Pair<String, Boolean>>): String =
        list.joinToString(",") { (id, on) -> if (on) id else "-$id" }

    data class Layout(val icons: List<String>, val menu: List<String>)

    fun layout(s: String): Layout {
        val on = parse(s).filter { it.second }.map { it.first }
        val icons = on.take(MAX_ICONS)
        val menu = on.drop(MAX_ICONS) + (if (SETTINGS !in on) listOf(SETTINGS) else emptyList())
        return Layout(icons, menu)
    }
}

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
        topButtons = sp.getString("top_buttons", TopButtons.DEFAULT) ?: TopButtons.DEFAULT,
    )

    private fun refresh() { _flow.value = read() }

    fun setTheme(v: String) { sp.edit().putString("theme", v).apply(); refresh() }
    fun setBiometric(v: Boolean) { sp.edit().putBoolean("biometric", v).apply(); refresh() }
    fun setRemindHour(v: Int) { sp.edit().putInt("remind_hour", v).apply(); refresh() }
    fun setLockDelay(v: Int) { sp.edit().putInt("lock_delay", v).apply(); refresh() }
    fun setTopButtons(v: String) { sp.edit().putString("top_buttons", v).apply(); refresh() }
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
