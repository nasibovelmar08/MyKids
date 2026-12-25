package az.elmnas.mykids.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/** Урок в школьном расписании (с 1.1.0): день недели 1 (пн) … 7 (вс), номер урока, предмет. */
@Entity(
    tableName = "school_lessons",
    foreignKeys = [ForeignKey(entity = Child::class, parentColumns = ["id"], childColumns = ["childId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("childId")],
)
data class SchoolLesson(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val childId: Long,
    val dayOfWeek: Int,
    /** Номер урока по порядку (1, 2, 3…). */
    val number: Int,
    val subject: String,
    /** Начало и конец в минутах от начала дня; null — время не указано. */
    val startMinute: Int? = null,
    val endMinute: Int? = null,
    /** Кабинет, учитель — как удобно. */
    val note: String = "",
)

/** Домашнее задание (с 1.1.0). */
@Entity(
    tableName = "homework",
    foreignKeys = [ForeignKey(entity = Child::class, parentColumns = ["id"], childColumns = ["childId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("childId")],
)
data class Homework(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val childId: Long,
    val subject: String,
    /** К какому дню задано (epochDay). */
    val dueDay: Long,
    val text: String,
    val done: Boolean = false,
)

/** Оценка (с 1.1.0): значение — как ставит школа («5», «10», «A», «зачёт»). */
@Entity(
    tableName = "grades",
    foreignKeys = [ForeignKey(entity = Child::class, parentColumns = ["id"], childColumns = ["childId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("childId")],
)
data class Grade(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val childId: Long,
    val subject: String,
    val day: Long,
    val value: String,
    val note: String = "",
)

/** Расписание уроков, домашка и оценки — без Android, проверяется тестами. */
object School {
    fun dayOfWeek(epochDay: Long): Int = LocalDate.ofEpochDay(epochDay).dayOfWeek.value

    /** Уроки одного дня недели по порядку. */
    fun lessonsOn(lessons: List<SchoolLesson>, dayOfWeek: Int): List<SchoolLesson> =
        lessons.filter { it.dayOfWeek == dayOfWeek }.sortedWith(compareBy({ it.number }, { it.startMinute ?: 0 }, { it.id }))

    /**
     * Следующий учебный день после [today]: завтра, а если завтра уроков нет (выходной) —
     * ближайший день с уроками. null — расписание пустое.
     */
    fun nextSchoolDay(lessons: List<SchoolLesson>, today: Long): Long? {
        if (lessons.isEmpty()) return null
        for (d in today + 1..today + 7) if (lessons.any { it.dayOfWeek == dayOfWeek(d) }) return d
        return null
    }

    /** Ближайший день после [today], когда по расписанию есть [subject] — срок для новой домашки. */
    fun nextDayWithSubject(lessons: List<SchoolLesson>, subject: String, today: Long): Long? {
        val days = lessons.filter { it.subject.trim().equals(subject.trim(), ignoreCase = true) }.map { it.dayOfWeek }.toSet()
        if (days.isEmpty()) return null
        for (d in today + 1..today + 7) if (dayOfWeek(d) in days) return d
        return null
    }

    /** Номер для нового урока в день недели: следующий после последнего. */
    fun nextNumber(lessons: List<SchoolLesson>, dayOfWeek: Int): Int =
        (lessons.filter { it.dayOfWeek == dayOfWeek }.maxOfOrNull { it.number } ?: 0) + 1

    /** Предметы из расписания и записей — для подсказок в формах, без повторов. */
    fun subjects(lessons: List<SchoolLesson>, homework: List<Homework> = emptyList(), grades: List<Grade> = emptyList()): List<String> =
        (lessons.sortedWith(compareBy({ it.dayOfWeek }, { it.number })).map { it.subject } + homework.map { it.subject } + grades.map { it.subject })
            .map { it.trim() }.filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }

    /** Невыполненная домашка по сроку: сначала просроченная и ближайшая. */
    fun pending(homework: List<Homework>): List<Homework> =
        homework.filter { !it.done }.sortedWith(compareBy({ it.dueDay }, { it.id }))

    /** Домашка к дню [day] по предмету (без учёта регистра). */
    fun homeworkFor(homework: List<Homework>, day: Long, subject: String): List<Homework> =
        homework.filter { it.dueDay == day && it.subject.trim().equals(subject.trim(), ignoreCase = true) }

    /** Оценка как число: «5», «4.5», «4,5»; иначе null («A», «зачёт»). */
    fun numeric(value: String): Double? = value.trim().replace(',', '.').toDoubleOrNull()

    /** Средний балл по предметам: только числовые оценки; предметы — по порядку первой встречи. */
    data class SubjectAverage(val subject: String, val average: Double?, val count: Int)

    fun averages(grades: List<Grade>): List<SubjectAverage> =
        grades.sortedWith(compareBy({ it.day }, { it.id })).groupBy { it.subject.trim().lowercase() }.values.map { list ->
            val nums = list.mapNotNull { numeric(it.value) }
            SubjectAverage(list.first().subject.trim(), if (nums.isEmpty()) null else nums.average(), list.size)
        }.sortedBy { it.subject.lowercase() }
}
