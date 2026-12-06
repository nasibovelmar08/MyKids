package az.elmnas.mykids.util

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * Язык приложения: как в телефоне ("") или en / ru / az.
 * Всё, что строит текст вне Activity (уведомления, виджет, PDF), берёт контекст через [wrap].
 */
object Lang {
    val SUPPORTED = listOf("en", "ru", "az")
    private const val FILE = "settings"
    private const val KEY = "language"

    fun saved(ctx: Context): String =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, "") ?: ""

    fun save(ctx: Context, lang: String) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(KEY, lang).commit()
    }

    fun wrap(ctx: Context): Context {
        val lang = saved(ctx)
        if (lang.isBlank()) {
            Locale.setDefault(android.content.res.Resources.getSystem().configuration.locales[0])
            return ctx
        }
        val locale = Locale(lang)
        Locale.setDefault(locale)
        val cfg = Configuration(ctx.resources.configuration)
        cfg.setLocale(locale)
        return ctx.createConfigurationContext(cfg)
    }

    fun locale(ctx: Context): Locale = wrap(ctx).resources.configuration.locales[0]

    fun nativeName(lang: String): String = when (lang) {
        "ru" -> "Русский"
        "az" -> "Azərbaycanca"
        "en" -> "English"
        else -> lang
    }
}
