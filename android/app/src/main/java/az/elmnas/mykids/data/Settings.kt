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
    /** Вкладки нижней панели (как в MyWallet): порядок и «-» — выключена. */
    val tabs: String = Panels.TABS_DEFAULT,
    /** Блоки главной под карточкой ребёнка. */
    val homeBlocks: String = Panels.BLOCKS_DEFAULT,
)

/** Список «включено/выключено + порядок» в одной строке: «a,b,-c». */
object Toggles {
    fun parse(s: String, all: List<String>): List<Pair<String, Boolean>> {
        val list = s.split(',').map { it.trim() }.filter { it.isNotEmpty() }
            .map { if (it.startsWith("-")) it.drop(1) to false else it to true }
            .filter { it.first in all }.distinctBy { it.first }.toMutableList()
        all.forEach { id -> if (list.none { it.first == id }) list += id to false }
        return list
    }

    fun format(list: List<Pair<String, Boolean>>): String =
        list.joinToString(",") { (id, on) -> if (on) id else "-$id" }
}

/** Нижняя панель и блоки главной (как «Главный экран и меню» в MyWallet). */
object Panels {
    const val HOME = "home"
    const val GROWTH = "growth"
    const val VACCINES = "vaccines"
    const val MOMENTS = "moments"
    val ALL_TABS = listOf(HOME, GROWTH, VACCINES, MOMENTS)
    const val TABS_DEFAULT = "home,growth,vaccines,moments"
    const val MIN_TABS = 2

    const val B_TILES = "tiles"
    const val B_NEXT_VACCINE = "next_vaccine"
    const val B_RECENT = "recent"
    /** 1.1.0: «Школа» — уроки на завтра и домашка. */
    const val B_SCHOOL = "school"
    val ALL_BLOCKS = listOf(B_TILES, B_SCHOOL, B_NEXT_VACCINE, B_RECENT)
    const val BLOCKS_DEFAULT = "tiles,school,next_vaccine,recent"

    /** Вкладки с поправками: главная первой и включена, включённых не меньше двух. */
    fun tabs(s: String): List<Pair<String, Boolean>> {
        val list = Toggles.parse(s, ALL_TABS).filter { it.first != HOME }.toMutableList()
        list.add(0, HOME to true)
        var on = list.count { it.second }
        for (i in list.indices) if (on < MIN_TABS && !list[i].second) { list[i] = list[i].first to true; on++ }
        return list
    }

    fun visibleTabs(s: String): List<String> = tabs(s).filter { it.second }.map { it.first }

    /** Блоки главной; «Школа», которой нет в настройке, сохранённой до 1.1.0, — включена и стоит после кнопок разделов. */
    fun blocks(s: String): List<Pair<String, Boolean>> {
        val list = Toggles.parse(s, ALL_BLOCKS).toMutableList()
        val mentioned = s.split(',').any { it.trim().removePrefix("-") == B_SCHOOL }
        if (!mentioned) {
            list.removeAll { it.first == B_SCHOOL }
            val at = list.indexOfFirst { it.first == B_TILES }
            list.add(if (at >= 0) at + 1 else 0, B_SCHOOL to true)
        }
        return list
    }
}

/** Кнопки верхней панели: до [MAX_ICONS] значков, «Настройки» закреплены справа, остальные — в меню «⋮». */
object TopButtons {
    const val VISITS = "visits"
    const val ILLNESSES = "illnesses"
    const val PDF = "pdf"
    const val BACKUP = "backup"
    const val SETTINGS = "settings"
    const val ACTIVITIES = "activities"
    const val SCHOOL = "school"
    const val DEFAULT = "visits,illnesses,settings,-pdf,-backup"
    const val MAX_ICONS = 3
    private val ALL = listOf(VISITS, ILLNESSES, ACTIVITIES, SCHOOL, PDF, BACKUP, SETTINGS)

    /** Все кнопки по порядку с признаком «включена»; «Настройки» всегда последние и включены. */
    fun parse(s: String): List<Pair<String, Boolean>> =
        Toggles.parse(s, ALL).filter { it.first != SETTINGS } + (SETTINGS to true)

    fun format(list: List<Pair<String, Boolean>>): String =
        list.joinToString(",") { (id, on) -> if (on) id else "-$id" }

    data class Layout(val icons: List<String>, val menu: List<String>)

    /** «Настройки» — всегда самый правый значок; перед ними до [MAX_ICONS] − 1 кнопок, остальные — в «⋮». */
    fun layout(s: String): Layout {
        val on = parse(s).filter { it.second && it.first != SETTINGS }.map { it.first }
        val icons = on.take(MAX_ICONS - 1) + SETTINGS
        val menu = on.drop(MAX_ICONS - 1)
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
        tabs = sp.getString("tabs", Panels.TABS_DEFAULT) ?: Panels.TABS_DEFAULT,
        homeBlocks = sp.getString("home_blocks", Panels.BLOCKS_DEFAULT) ?: Panels.BLOCKS_DEFAULT,
    )

    private fun refresh() { _flow.value = read() }

    fun setTheme(v: String) { sp.edit().putString("theme", v).apply(); refresh() }
    fun setBiometric(v: Boolean) { sp.edit().putBoolean("biometric", v).apply(); refresh() }
    fun setRemindHour(v: Int) { sp.edit().putInt("remind_hour", v).apply(); refresh() }
    fun setLockDelay(v: Int) { sp.edit().putInt("lock_delay", v).apply(); refresh() }
    fun setTopButtons(v: String) { sp.edit().putString("top_buttons", v).apply(); refresh() }
    fun setTabs(v: String) { sp.edit().putString("tabs", v).apply(); refresh() }
    fun setHomeBlocks(v: String) { sp.edit().putString("home_blocks", v).apply(); refresh() }

    /** «Вернуть как было»: нижняя панель, блоки главной и кнопки вверху. */
    fun resetLook() {
        sp.edit().remove("tabs").remove("home_blocks").remove("top_buttons").apply()
        refresh()
    }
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
