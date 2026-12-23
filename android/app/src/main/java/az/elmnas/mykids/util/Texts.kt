package az.elmnas.mykids.util

import android.content.Context
import az.elmnas.mykids.R
import az.elmnas.mykids.data.Growth
import az.elmnas.mykids.data.Vaccination
import az.elmnas.mykids.data.VaccineSchedule
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Тексты, которые зависят от данных: названия прививок, возраст, даты, числа. */
object Texts {

    fun vaccineName(ctx: Context, code: String, title: String): String = when (code) {
        VaccineSchedule.HEPB -> ctx.getString(R.string.vac_hepb)
        VaccineSchedule.BCG -> ctx.getString(R.string.vac_bcg)
        VaccineSchedule.PENTA -> ctx.getString(R.string.vac_penta)
        VaccineSchedule.OPV -> ctx.getString(R.string.vac_opv)
        VaccineSchedule.IPV -> ctx.getString(R.string.vac_ipv)
        VaccineSchedule.PCV -> ctx.getString(R.string.vac_pcv)
        VaccineSchedule.MMR -> ctx.getString(R.string.vac_mmr)
        VaccineSchedule.DTP -> ctx.getString(R.string.vac_dtp)
        VaccineSchedule.DT -> ctx.getString(R.string.vac_dt)
        else -> title
    }

    fun doseText(ctx: Context, dose: Int): String = when {
        dose == VaccineSchedule.BOOSTER -> ctx.getString(R.string.vac_booster)
        dose > 0 -> ctx.getString(R.string.vac_dose, dose)
        else -> ""
    }

    /** «Корь, паротит, краснуха · Доза 1». */
    fun vaccineFull(ctx: Context, v: Vaccination): String {
        val name = vaccineName(ctx, v.code, v.title)
        val dose = doseText(ctx, v.dose)
        return if (dose.isEmpty()) name else "$name · $dose"
    }

    /** «2 года 4 месяца», для младенцев — «3 недели» / «5 дней». */
    fun age(ctx: Context, birthDay: Long, day: Long = LocalDate.now().toEpochDay()): String {
        val r = ctx.resources
        val p = Growth.age(birthDay, day)
        return when {
            p.years > 0 && p.months > 0 ->
                r.getQuantityString(R.plurals.years, p.years, p.years) + " " + r.getQuantityString(R.plurals.months, p.months, p.months)
            p.years > 0 -> r.getQuantityString(R.plurals.years, p.years, p.years)
            p.months > 0 -> r.getQuantityString(R.plurals.months, p.months, p.months)
            else -> {
                val d = (day - birthDay).toInt().coerceAtLeast(0)
                if (d >= 7) r.getQuantityString(R.plurals.weeks, d / 7, d / 7) else r.getQuantityString(R.plurals.days, d, d)
            }
        }
    }

    fun inDays(ctx: Context, days: Long): String = when {
        days == 0L -> ctx.getString(R.string.today)
        days == 1L -> ctx.getString(R.string.tomorrow)
        days > 0 -> ctx.resources.getQuantityString(R.plurals.in_days, days.toInt(), days.toInt())
        else -> ctx.resources.getQuantityString(R.plurals.days_ago, (-days).toInt(), (-days).toInt())
    }

    private fun locale(ctx: Context): Locale = ctx.resources.configuration.locales[0]

    fun date(ctx: Context, epochDay: Long): String {
        val d = LocalDate.ofEpochDay(epochDay)
        val pattern = if (d.year == LocalDate.now().year) "d MMMM" else "d MMMM yyyy"
        return d.format(DateTimeFormatter.ofPattern(pattern, locale(ctx)))
    }

    fun dateShort(epochDay: Long): String =
        LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))

    fun dateTime(ctx: Context, millis: Long): String {
        val dt = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
        val pattern = if (dt.year == LocalDate.now().year) "d MMMM, HH:mm" else "d MMMM yyyy, HH:mm"
        return dt.format(DateTimeFormatter.ofPattern(pattern, locale(ctx)))
    }

    fun monthTitle(ctx: Context, epochDay: Long): String {
        val d = LocalDate.ofEpochDay(epochDay)
        val s = d.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale(ctx)))
        return s.replaceFirstChar { it.titlecase(locale(ctx)) }
    }

    fun number(ctx: Context, v: Double, digits: Int = 1): String {
        val f = NumberFormat.getNumberInstance(locale(ctx))
        f.minimumFractionDigits = 0
        f.maximumFractionDigits = digits
        return f.format(v)
    }

    /** Размеры для списков: «обувь 28, одежда 110»; пусто — размеров нет. */
    fun sizes(ctx: Context, shoe: String, clothes: String): String = listOfNotNull(
        shoe.takeIf { it.isNotBlank() }?.let { ctx.getString(R.string.shoe_short) + " " + it },
        clothes.takeIf { it.isNotBlank() }?.let { ctx.getString(R.string.clothes_short) + " " + it },
    ).joinToString(", ")

    /** Изменение со знаком: «+3 см», «−0,2 кг», «0 см». */
    fun signed(ctx: Context, v: Double, unit: String): String {
        val r = Math.round(v * 10) / 10.0
        val sign = when { r > 0 -> "+"; r < 0 -> "−"; else -> "" }
        return sign + number(ctx, kotlin.math.abs(r)) + " " + unit
    }

    /** Разбор числа с запятой или точкой: «12,6» → 12.6. */
    fun parseNumber(s: String): Double? = s.trim().replace(',', '.').replace(" ", "").toDoubleOrNull()

    fun numberInput(v: Double?): String =
        if (v == null) "" else if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()
}
