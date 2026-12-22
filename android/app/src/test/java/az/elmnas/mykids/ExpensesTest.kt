package az.elmnas.mykids

import az.elmnas.mykids.data.Expenses
import az.elmnas.mykids.data.Payment
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ExpensesTest {
    private fun day(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).toEpochDay()

    @Test
    fun monthGroupsByChildWithTotals() {
        val pays = listOf(
            Payment(1, childId = 2, activityId = 10, name = "Swim", day = day(2026, 12, 3), amount = 40.0),
            Payment(2, childId = 1, activityId = 11, name = "English", day = day(2026, 12, 5), amount = 60.0),
            Payment(3, childId = 1, activityId = 12, name = "Chess", day = day(2026, 12, 20), amount = null),
            Payment(4, childId = 1, activityId = 11, name = "English", day = day(2027, 1, 5), amount = 60.0),
            Payment(5, childId = 2, activityId = 10, name = "Swim", day = day(2026, 11, 30), amount = 40.0),
        )
        val m = Expenses.month(pays, day(2026, 12, 1), listOf(1, 2))
        assertEquals(listOf(1L, 2L), m.children.map { it.childId })
        assertEquals(listOf(2L, 3L), m.children[0].payments.map { it.id })
        assertEquals(60.0, m.children[0].total, 0.001) // без суммы — не в итоге
        assertEquals(40.0, m.children[1].total, 0.001)
        assertEquals(100.0, m.total, 0.001)
    }

    @Test
    fun monthStartAndShift() {
        assertEquals(day(2026, 12, 1), Expenses.monthStart(day(2026, 12, 22)))
        assertEquals(day(2027, 1, 1), Expenses.shiftMonth(day(2026, 12, 1), 1))
        assertEquals(day(2026, 11, 1), Expenses.shiftMonth(day(2026, 12, 1), -1))
    }

    @Test
    fun emptyMonth() {
        val m = Expenses.month(emptyList(), day(2026, 12, 1), listOf(1))
        assertEquals(0, m.children.size)
        assertEquals(0.0, m.total, 0.001)
    }
}
