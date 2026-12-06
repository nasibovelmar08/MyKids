package az.elmnas.mykids

import az.elmnas.mykids.data.Growth
import az.elmnas.mykids.data.Vaccination
import az.elmnas.mykids.data.VaccineSchedule
import az.elmnas.mykids.data.VaccineState
import az.elmnas.mykids.data.VaccineStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LogicTest {

    @Test
    fun medianIsFiftiethPercentile() {
        assertEquals(50, Growth.percentile(Growth.Kind.HEIGHT, girl = false, months = 12.0, value = 75.7))
        assertEquals(50, Growth.percentile(Growth.Kind.WEIGHT, girl = true, months = 24.0, value = 11.5))
    }

    @Test
    fun bordersAreThirdAndNinetySeventh() {
        assertEquals(3, Growth.percentile(Growth.Kind.HEIGHT, false, 12.0, 71.3))
        assertEquals(97, Growth.percentile(Growth.Kind.HEIGHT, false, 12.0, 80.2))
    }

    @Test
    fun noNormsAfterFiveYears() {
        assertNull(Growth.percentile(Growth.Kind.HEIGHT, false, 70.0, 115.0))
    }

    @Test
    fun scheduleDatesFollowBirth() {
        val birth = LocalDate.of(2024, 1, 31).toEpochDay()
        val plan = VaccineSchedule.planFor(1, birth)
        assertEquals(VaccineSchedule.AZ.size, plan.size)
        val mmr2 = plan.first { it.code == VaccineSchedule.MMR && it.dose == 2 }
        assertEquals(LocalDate.of(2030, 1, 31).toEpochDay(), mmr2.plannedDay)
        val penta1 = plan.first { it.code == VaccineSchedule.PENTA && it.dose == 1 }
        assertEquals(LocalDate.of(2024, 3, 31).toEpochDay(), penta1.plannedDay)
    }

    @Test
    fun statusAndNext() {
        val today = LocalDate.of(2026, 12, 6).toEpochDay()
        val overdue = Vaccination(id = 1, childId = 1, code = "x", plannedDay = today - 3)
        val soon = Vaccination(id = 2, childId = 1, code = "x", plannedDay = today + 9)
        val later = Vaccination(id = 3, childId = 1, code = "x", plannedDay = today + 60)
        val done = Vaccination(id = 4, childId = 1, code = "x", plannedDay = today - 100, doneDay = today - 99)
        assertEquals(VaccineState.OVERDUE, VaccineStatus.of(overdue, today))
        assertEquals(VaccineState.SOON, VaccineStatus.of(soon, today))
        assertEquals(VaccineState.PLANNED, VaccineStatus.of(later, today))
        assertEquals(VaccineState.DONE, VaccineStatus.of(done, today))
        assertEquals(1L, VaccineStatus.next(listOf(later, soon, overdue, done))?.id)
    }

    @Test
    fun shiftOnlyUndoneScheduleItems() {
        val list = listOf(
            Vaccination(id = 1, childId = 1, code = "bcg", plannedDay = 100, doneDay = 101),
            Vaccination(id = 2, childId = 1, code = "mmr", plannedDay = 400),
            Vaccination(id = 3, childId = 1, code = "", title = "Flu", plannedDay = 500),
        )
        val shifted = VaccineSchedule.shiftPlanned(list, 0, 10)
        assertEquals(1, shifted.size)
        assertEquals(410L, shifted[0].plannedDay)
        assertTrue(VaccineSchedule.shiftPlanned(list, 5, 5).isEmpty())
    }
}
