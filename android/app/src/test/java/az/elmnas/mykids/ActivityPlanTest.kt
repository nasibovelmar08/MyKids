package az.elmnas.mykids

import az.elmnas.mykids.data.Activity
import az.elmnas.mykids.data.ActivityPlan
import az.elmnas.mykids.data.Attendance
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ActivityPlanTest {
    private fun day(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).toEpochDay()

    // Пн и Ср (2026-12-21 — понедельник)
    private val monWed = ActivityPlan.bit(1) or ActivityPlan.bit(3)

    @Test
    fun monthlyPaysOnItsDay() {
        val a = Activity(id = 1, childId = 1, name = "English", days = monWed, payDay = 5, paidFrom = day(2026, 12, 5))
        val miss = listOf(Attendance(activityId = 1, day = day(2026, 12, 14), attended = false))
        assertEquals(day(2027, 1, 5), ActivityPlan.due(a, miss, day(2026, 12, 20)).day)
    }

    @Test
    fun lastPayDateIsNotInFuture() {
        assertEquals(day(2026, 12, 5), ActivityPlan.lastPayDate(5, day(2026, 12, 20)))
        assertEquals(day(2026, 11, 25), ActivityPlan.lastPayDate(25, day(2026, 12, 20)))
        assertEquals(day(2027, 2, 28), ActivityPlan.lastPayDate(31, day(2027, 3, 10)))
    }

    @Test
    fun missedLessonShiftsMonthlyPayment() {
        // Период с пн 7 декабря, номинальная оплата 7 января (чт) → два пропуска: пн 11 и ср 13 января
        val a = Activity(id = 1, childId = 1, name = "English", days = monWed, payDay = 7, shiftOnMiss = true, paidFrom = day(2026, 12, 7))
        val miss = listOf(
            Attendance(activityId = 1, day = day(2026, 12, 9), attended = false),
            Attendance(activityId = 1, day = day(2026, 12, 14), attended = false),
        )
        val due = ActivityPlan.due(a, miss, day(2026, 12, 20))
        assertEquals(2, due.shiftedBy)
        assertEquals(day(2027, 1, 13), due.day)
    }

    @Test
    fun lessonsPackageSkipsMissedWhenShifting() {
        // 4 урока с пн 7 декабря: 7, 9, 14, 16; пропуск 9-го сдвигает — пакет до 21-го, оплата 23-го
        val a = Activity(id = 1, childId = 1, name = "Swim", days = monWed, payType = ActivityPlan.PAY_LESSONS, lessons = 4, shiftOnMiss = true, paidFrom = day(2026, 12, 7))
        val miss = listOf(Attendance(activityId = 1, day = day(2026, 12, 9), attended = false))
        val due = ActivityPlan.due(a, miss, day(2026, 12, 15))
        assertEquals(day(2026, 12, 23), due.day)
        assertEquals(2, due.lessonsLeft) // 7 и 14 уже прошли, 9-й не считается
    }

    @Test
    fun lessonsPackageCountsMissedWithoutShift() {
        val a = Activity(id = 1, childId = 1, name = "Swim", days = monWed, payType = ActivityPlan.PAY_LESSONS, lessons = 4, paidFrom = day(2026, 12, 7))
        val miss = listOf(Attendance(activityId = 1, day = day(2026, 12, 9), attended = false))
        assertEquals(day(2026, 12, 21), ActivityPlan.due(a, miss, day(2026, 12, 15)).day)
    }

    @Test
    fun slotsUseOwnTimeOrOldStart() {
        // Вт и Чт; своё время только у вторника, четверг — прежние 17:00 и плюс час
        val a = Activity(
            id = 1, childId = 1, name = "English", days = ActivityPlan.bit(2) or ActivityPlan.bit(4),
            minuteOfDay = 17 * 60, times = "2=900-960", paidFrom = 0,
        )
        assertEquals(
            listOf(ActivityPlan.Slot(2, 900, 960), ActivityPlan.Slot(4, 1020, 1080)),
            ActivityPlan.slots(a),
        )
        assertEquals("2=900-960,4=1020-1080", ActivityPlan.formatTimes(ActivityPlan.slots(a)))
    }

    @Test
    fun freeClassHasNoPayment() {
        val a = Activity(id = 1, childId = 1, name = "Chess", days = monWed, free = true, paidFrom = day(2026, 12, 1))
        assertEquals(null, ActivityPlan.due(a, emptyList(), day(2026, 12, 20)).day)
    }
}
