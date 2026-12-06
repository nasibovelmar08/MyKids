package az.elmnas.mykids.data

import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Нормы роста и веса ВОЗ (WHO Child Growth Standards) для 0–5 лет: 3-й, 50-й и 97-й перцентили
 * в контрольных точках, между ними — линейно. Перцентиль считается приближённо (не LMS),
 * для домашнего дневника этого достаточно.
 */
object Growth {

    enum class Kind { HEIGHT, WEIGHT }

    /** Возраст в месяцах контрольных точек. */
    private val AGES = doubleArrayOf(0.0, 1.0, 2.0, 3.0, 4.0, 6.0, 9.0, 12.0, 18.0, 24.0, 36.0, 48.0, 60.0)

    const val MAX_MONTHS = 60.0

    private class Ref(val p3: DoubleArray, val p50: DoubleArray, val p97: DoubleArray)

    private val BOY_HEIGHT = Ref(
        doubleArrayOf(46.3, 51.1, 54.7, 57.6, 60.0, 63.6, 67.7, 71.3, 77.2, 81.7, 89.1, 95.4, 101.2),
        doubleArrayOf(49.9, 54.7, 58.4, 61.4, 63.9, 67.6, 72.0, 75.7, 82.3, 87.8, 96.1, 103.3, 110.0),
        doubleArrayOf(53.4, 58.4, 62.2, 65.3, 67.8, 71.6, 76.2, 80.2, 87.3, 93.9, 103.1, 111.2, 118.7),
    )
    private val GIRL_HEIGHT = Ref(
        doubleArrayOf(45.6, 50.0, 53.2, 55.8, 58.0, 61.5, 65.6, 69.2, 75.2, 80.0, 88.0, 94.6, 100.5),
        doubleArrayOf(49.1, 53.7, 57.1, 59.8, 62.1, 65.7, 70.1, 74.0, 80.7, 86.4, 95.1, 102.7, 109.4),
        doubleArrayOf(52.7, 57.4, 61.1, 64.0, 66.4, 70.0, 74.7, 78.9, 86.2, 92.9, 102.2, 110.7, 118.4),
    )
    private val BOY_WEIGHT = Ref(
        doubleArrayOf(2.5, 3.4, 4.4, 5.1, 5.6, 6.4, 7.2, 7.8, 8.9, 9.8, 11.4, 12.9, 14.3),
        doubleArrayOf(3.3, 4.5, 5.6, 6.4, 7.0, 7.9, 8.9, 9.6, 10.9, 12.2, 14.3, 16.3, 18.3),
        doubleArrayOf(4.3, 5.7, 7.0, 7.9, 8.6, 9.7, 10.9, 11.8, 13.5, 15.1, 17.8, 20.5, 23.2),
    )
    private val GIRL_WEIGHT = Ref(
        doubleArrayOf(2.4, 3.2, 4.0, 4.6, 5.1, 5.8, 6.6, 7.1, 8.2, 9.2, 11.0, 12.5, 13.9),
        doubleArrayOf(3.2, 4.2, 5.1, 5.8, 6.4, 7.3, 8.2, 8.9, 10.2, 11.5, 13.9, 16.1, 18.2),
        doubleArrayOf(4.2, 5.4, 6.6, 7.5, 8.2, 9.3, 10.5, 11.3, 13.0, 14.6, 17.8, 20.9, 23.5),
    )

    private fun ref(kind: Kind, girl: Boolean): Ref = when (kind) {
        Kind.HEIGHT -> if (girl) GIRL_HEIGHT else BOY_HEIGHT
        Kind.WEIGHT -> if (girl) GIRL_WEIGHT else BOY_WEIGHT
    }

    private fun interp(values: DoubleArray, months: Double): Double {
        val m = months.coerceIn(0.0, MAX_MONTHS)
        var i = 0
        while (i < AGES.size - 2 && AGES[i + 1] < m) i++
        val t = (m - AGES[i]) / (AGES[i + 1] - AGES[i])
        return values[i] + (values[i + 1] - values[i]) * t.coerceIn(0.0, 1.0)
    }

    data class Band(val p3: Double, val p50: Double, val p97: Double)

    /** Нормы для возраста [months]; null — старше 5 лет (данных нет). */
    fun band(kind: Kind, girl: Boolean, months: Double): Band? {
        if (months < 0 || months > MAX_MONTHS) return null
        val r = ref(kind, girl)
        return Band(interp(r.p3, months), interp(r.p50, months), interp(r.p97, months))
    }

    /** Перцентиль 1–99 для значения [value] в возрасте [months]; null — вне диапазона норм. */
    fun percentile(kind: Kind, girl: Boolean, months: Double, value: Double): Int? {
        val b = band(kind, girl, months) ?: return null
        // P3 и P97 — это ±1,881 стандартного отклонения
        val sd = if (value >= b.p50) (b.p97 - b.p50) / 1.881 else (b.p50 - b.p3) / 1.881
        if (sd <= 0) return null
        val z = (value - b.p50) / sd
        return (normalCdf(z) * 100).roundToInt().coerceIn(1, 99)
    }

    fun normalCdf(z: Double): Double {
        // Abramowitz–Stegun 7.1.26
        val x = abs(z) / sqrt(2.0)
        val t = 1.0 / (1.0 + 0.3275911 * x)
        val y = 1.0 - (((((1.061405429 * t - 1.453152027) * t) + 1.421413741) * t - 0.284496736) * t + 0.254829592) * t * exp(-x * x)
        return if (z >= 0) 0.5 * (1 + y) else 0.5 * (1 - y)
    }

    /** Возраст в месяцах (дробный) на дату [day]. */
    fun ageMonths(birthDay: Long, day: Long): Double = (day - birthDay) / 30.4375

    /** Возраст целыми годами, месяцами и днями. */
    fun age(birthDay: Long, day: Long): Period {
        val b = LocalDate.ofEpochDay(birthDay)
        val d = LocalDate.ofEpochDay(day)
        return if (d.isBefore(b)) Period.ZERO else Period.between(b, d)
    }

    fun daysBetween(from: Long, to: Long): Long =
        ChronoUnit.DAYS.between(LocalDate.ofEpochDay(from), LocalDate.ofEpochDay(to))
}
