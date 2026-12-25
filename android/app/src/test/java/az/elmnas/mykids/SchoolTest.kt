package az.elmnas.mykids

import az.elmnas.mykids.data.Activity
import az.elmnas.mykids.data.ActivityPlan
import az.elmnas.mykids.data.Grade
import az.elmnas.mykids.data.Homework
import az.elmnas.mykids.data.Panels
import az.elmnas.mykids.data.School
import az.elmnas.mykids.data.SchoolLesson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class SchoolTest {
    // 25.12.2026 — пятница
    private val fri = LocalDate.of(2026, 12, 25).toEpochDay()

    private fun lesson(dow: Int, n: Int, subject: String, id: Long = 0) =
        SchoolLesson(id = id, childId = 1, dayOfWeek = dow, number = n, subject = subject)

    @Test
    fun nextSchoolDaySkipsWeekend() {
        val week = (1..5).flatMap { d -> listOf(lesson(d, 1, "Математика"), lesson(d, 2, "Чтение")) }
        // В пятницу следующий учебный день — понедельник 28.12
        assertEquals(fri + 3, School.nextSchoolDay(week, fri))
        // В четверг — завтра, пятница
        assertEquals(fri, School.nextSchoolDay(week, fri - 1))
        assertNull(School.nextSchoolDay(emptyList(), fri))
    }

    @Test
    fun lessonsInOrderAndNextNumber() {
        val list = listOf(lesson(1, 3, "Музыка", 1), lesson(1, 1, "Математика", 2), lesson(2, 1, "Чтение", 3))
        assertEquals(listOf("Математика", "Музыка"), School.lessonsOn(list, 1).map { it.subject })
        assertEquals(4, School.nextNumber(list, 1))
        assertEquals(1, School.nextNumber(list, 5))
    }

    @Test
    fun homeworkDueOnNextLessonOfSubject() {
        val list = listOf(lesson(2, 1, "Английский"), lesson(4, 2, "английский "))
        // Из пятницы ближайший английский — во вторник 29.12
        assertEquals(fri + 4, School.nextDayWithSubject(list, "Английский", fri))
        assertNull(School.nextDayWithSubject(list, "Физкультура", fri))
    }

    @Test
    fun pendingHomeworkSortedByDue() {
        val hw = listOf(
            Homework(1, 1, "Математика", fri + 3, "№ 5"),
            Homework(2, 1, "Чтение", fri + 1, "стр. 10"),
            Homework(3, 1, "Музыка", fri, "песня", done = true),
        )
        assertEquals(listOf(2L, 1L), School.pending(hw).map { it.id })
        assertEquals(listOf(1L), School.homeworkFor(hw, fri + 3, "математика").map { it.id })
    }

    @Test
    fun averagesOnlyNumeric() {
        val g = listOf(
            Grade(1, 1, "Математика", fri, "5"),
            Grade(2, 1, "Математика", fri, "4"),
            Grade(3, 1, "математика ", fri, "зачёт"),
            Grade(4, 1, "Музыка", fri, "A"),
        )
        val avg = School.averages(g)
        assertEquals(2, avg.size)
        assertEquals(4.5, avg.first { it.subject == "Математика" }.average!!, 0.001)
        assertEquals(3, avg.first { it.subject == "Математика" }.count)
        assertNull(avg.first { it.subject == "Музыка" }.average)
    }

    @Test
    fun subjectsWithoutRepeats() {
        val list = listOf(lesson(1, 1, "Математика"), lesson(2, 1, "математика"), lesson(1, 2, "Чтение"))
        assertEquals(listOf("Математика", "Чтение"), School.subjects(list))
    }

    @Test
    fun todayClassesByTime() {
        // Пятница = 5 → бит 16
        val swim = Activity(id = 1, childId = 1, name = "Плавание", days = 16, times = "5=1080-1140", paidFrom = fri)
        val eng = Activity(id = 2, childId = 2, name = "Английский", days = 16, times = "5=900-960", paidFrom = fri)
        val mon = Activity(id = 3, childId = 1, name = "Рисование", days = 1, paidFrom = fri)
        val list = ActivityPlan.onDay(listOf(swim, eng, mon), fri)
        assertEquals(listOf("Английский", "Плавание"), list.map { it.first.name })
        assertEquals(900, list.first().second.start)
    }

    @Test
    fun schoolBlockAppearsForOldSettings() {
        // Настройка, сохранённая до 1.1.0: школы в ней нет — блок включён и стоит после кнопок
        assertEquals(
            listOf(Panels.B_TILES to true, Panels.B_SCHOOL to true, Panels.B_RECENT to true, Panels.B_NEXT_VACCINE to false),
            Panels.blocks("tiles,recent,-next_vaccine"),
        )
        // Выключенная вручную школа остаётся выключенной
        assertEquals(Panels.B_SCHOOL to false, Panels.blocks("tiles,-school,recent").first { it.first == Panels.B_SCHOOL })
    }
}
