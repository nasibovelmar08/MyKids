package az.elmnas.mykids.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import kotlin.math.min

/**
 * Дополнительное занятие ребёнка (английский, плавание…).
 * [days] — дни недели битами: пн = 1, вт = 2, ср = 4 … вс = 64.
 */
@Entity(
    tableName = "activities",
    foreignKeys = [ForeignKey(entity = Child::class, parentColumns = ["id"], childColumns = ["childId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("childId")],
)
data class Activity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val childId: Long,
    val name: String,
    val days: Int = 0,
    /** Время занятия: минуты от начала дня (17:00 → 1020). */
    val minuteOfDay: Int = 17 * 60,
    /** [ActivityPlan.PAY_MONTHLY] или [ActivityPlan.PAY_LESSONS]. */
    val payType: Int = ActivityPlan.PAY_MONTHLY,
    /** Число месяца для оплаты раз в месяц (1–31). */
    val payDay: Int = 1,
    /** Сколько уроков в одной оплате (для оплаты за количество уроков). */
    val lessons: Int = 8,
    /** Пропуск сдвигает оплату: педагог берёт за посещение. */
    val shiftOnMiss: Boolean = false,
    /** Начало текущего оплаченного периода (epochDay). */
    val paidFrom: Long,
)

/** Отметка занятия: был или пропустил, при пропуске — причина. */
@Entity(
    tableName = "attendance",
    foreignKeys = [ForeignKey(entity = Activity::class, parentColumns = ["id"], childColumns = ["activityId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("activityId")],
)
data class Attendance(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val activityId: Long,
    val day: Long,
    val attended: Boolean,
    val comment: String = "",
)

/** Расписание и дата следующей оплаты — без Android, проверяется тестами. */
object ActivityPlan {
    const val PAY_MONTHLY = 0
    const val PAY_LESSONS = 1
    private const val ALL_DAYS = 0x7F

    /** День недели 1 (пн) … 7 (вс) → бит. */
    fun bit(dayOfWeek: Int): Int = 1 shl (dayOfWeek - 1)

    fun isLessonDay(days: Int, epochDay: Long): Boolean =
        days and bit(LocalDate.ofEpochDay(epochDay).dayOfWeek.value) != 0

    /** Ближайший день занятия начиная с [from] (включительно); null — дни не выбраны. */
    fun nextLessonDay(days: Int, from: Long): Long? {
        if (days and ALL_DAYS == 0) return null
        var d = from
        repeat(7) {
            if (isLessonDay(days, d)) return d
            d++
        }
        return null
    }

    /** Последний день недели занятия не позже [day] — для отметки «сегодня или последнее занятие». */
    fun lastLessonDay(days: Int, day: Long): Long {
        if (days and ALL_DAYS == 0) return day
        var d = day
        repeat(7) {
            if (isLessonDay(days, d)) return d
            d--
        }
        return day
    }

    private fun LocalDate.withPayDay(payDay: Int): LocalDate = withDayOfMonth(min(payDay.coerceIn(1, 31), lengthOfMonth()))

    /** Последнее число оплаты не позже [today] — начало периода для нового занятия. */
    fun lastPayDate(payDay: Int, today: Long): Long {
        val t = LocalDate.ofEpochDay(today)
        val inMonth = t.withPayDay(payDay)
        return (if (!inMonth.isAfter(t)) inMonth else t.minusMonths(1).withPayDay(payDay)).toEpochDay()
    }

    /**
     * Следующая оплата.
     * [shiftedBy] — на сколько уроков сдвинулась оплата из-за пропусков (раз в месяц);
     * [lessonsLeft] — сколько уроков осталось в оплаченном пакете (за количество уроков).
     */
    data class Due(val day: Long?, val shiftedBy: Int = 0, val lessonsLeft: Int? = null)

    fun due(a: Activity, marks: List<Attendance>, today: Long): Due {
        val own = marks.filter { it.activityId == a.id && it.day >= a.paidFrom }
        return if (a.payType == PAY_LESSONS) dueByLessons(a, own, today) else dueMonthly(a, own)
    }

    private fun dueMonthly(a: Activity, marks: List<Attendance>): Due {
        val start = LocalDate.ofEpochDay(a.paidFrom)
        // Без сдвига — всегда в своё число месяца; со сдвигом — через месяц от начала периода
        val nominal = if (a.shiftOnMiss) {
            start.plusMonths(1)
        } else {
            val inMonth = start.withPayDay(a.payDay)
            if (inMonth.isAfter(start)) inMonth else start.plusMonths(1).withPayDay(a.payDay)
        }.toEpochDay()
        if (!a.shiftOnMiss || a.days and ALL_DAYS == 0) return Due(nominal)
        // Каждый пропуск переносит оплату на следующее занятие; пропуски в перенесённые дни — тоже
        var due = nominal
        var missed = 0
        repeat(12) {
            val m = marks.count { !it.attended && it.day < due }
            if (m == missed) return Due(due, missed)
            missed = m
            var d = nominal
            repeat(missed) { d = nextLessonDay(a.days, d + 1) ?: (d + 1) }
            due = d
        }
        return Due(due, missed)
    }

    private fun dueByLessons(a: Activity, marks: List<Attendance>, today: Long): Due {
        val n = a.lessons.coerceAtLeast(1)
        val byDay = marks.groupBy { it.day }.mapValues { (_, l) -> l.last() }
        val lastMark = marks.maxOfOrNull { it.day } ?: a.paidFrom
        val hasDays = a.days and ALL_DAYS != 0
        if (!hasDays && marks.isEmpty()) return Due(null, lessonsLeft = n)
        val end = maxOf(lastMark, today) + 7L * (n + 1) + 400
        var counted = 0
        var used = 0
        var d = a.paidFrom
        while (d <= end) {
            val mark = byDay[d]
            val counts = when {
                mark == null -> hasDays && isLessonDay(a.days, d)
                mark.attended -> true
                else -> !a.shiftOnMiss // педагог берёт и за пропуск
            }
            if (counts) {
                counted++
                if (d < today || mark != null) used++
                if (counted == n) {
                    val next = if (hasDays) nextLessonDay(a.days, d + 1) else d
                    return Due(next, lessonsLeft = (n - used).coerceAtLeast(0))
                }
            }
            if (!hasDays && d >= lastMark) break
            d++
        }
        return Due(null, lessonsLeft = (n - used).coerceAtLeast(0))
    }
}
