package az.elmnas.mykids.ui

import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.elmnas.mykids.R
import az.elmnas.mykids.data.Child
import az.elmnas.mykids.data.Homework
import az.elmnas.mykids.data.School
import az.elmnas.mykids.data.SchoolLesson
import az.elmnas.mykids.util.Texts
import java.time.DayOfWeek
import java.time.LocalDate

/** Школа (1.1.0): расписание уроков с днём «на завтра», домашка и оценки одного ребёнка. */
@Composable
fun SchoolScreen(vm: MainViewModel, child: Child, onBack: () -> Unit, onEdit: (Editor) -> Unit) {
    val ctx = LocalContext.current
    val lessons by vm.lessons.collectAsStateWithLifecycle()
    val homework by vm.homework.collectAsStateWithLifecycle()
    val grades by vm.grades.collectAsStateWithLifecycle()
    val menu = LocalItemMenu.current
    val today = LocalDate.now().toEpochDay()
    val next = School.nextSchoolDay(lessons, today)
    // 0 — расписание, 1 — домашка, 2 — оценки
    var section by rememberSaveable { mutableIntStateOf(0) }
    var day by rememberSaveable { mutableIntStateOf(School.dayOfWeek(next ?: (today + 1))) }

    OverlayScreen(
        stringResource(R.string.school_screen_title, child.name), onBack,
        floating = {
            AddFab {
                onEdit(
                    when (section) {
                        0 -> Editor.LessonE(null, day)
                        1 -> Editor.HomeworkE(null)
                        else -> Editor.GradeE(null)
                    },
                )
            }
        },
    ) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(R.string.school_timetable, R.string.school_homework, R.string.school_grades).forEachIndexed { i, res ->
                        FilterChip(selected = section == i, onClick = { section = i }, label = { Text(stringResource(res)) })
                    }
                }
            }
            when (section) {
                0 -> {
                    if (lessons.isEmpty()) {
                        item {
                            EmptyHint(stringResource(R.string.school_empty), Icons.AutoMirrored.Filled.MenuBook, stringResource(R.string.lesson_add)) {
                                onEdit(Editor.LessonE(null, day))
                            }
                        }
                    } else if (next != null) {
                        item { NextDayCard(ctx, lessons, homework, next, today) }
                    }
                    item {
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            DayOfWeek.entries.forEach { d ->
                                FilterChip(selected = day == d.value, onClick = { day = d.value }, label = { Text(dayShort(ctx, d)) })
                            }
                        }
                    }
                    val onDay = School.lessonsOn(lessons, day)
                    if (onDay.isEmpty() && lessons.isNotEmpty()) item { EmptyText(stringResource(R.string.school_day_empty)) }
                    items(onDay, key = { "l-${it.id}" }) { l ->
                        val title = lessonTitle(l)
                        val sub = lessonSub(l)
                        ItemCard(
                            title, sub,
                            onLongClick = { menu(ItemMenu(Editor.LessonE(l), title, sub ?: "")) },
                            onClick = { onEdit(Editor.LessonE(l)) },
                        )
                    }
                }
                1 -> {
                    val pending = School.pending(homework)
                    if (homework.isEmpty()) {
                        item {
                            EmptyHint(stringResource(R.string.hw_empty), Icons.AutoMirrored.Filled.MenuBook, stringResource(R.string.hw_add)) {
                                onEdit(Editor.HomeworkE(null))
                            }
                        }
                    } else if (pending.isEmpty()) {
                        item { EmptyText(stringResource(R.string.hw_all_done)) }
                    }
                    items(pending, key = { "h-${it.id}" }) { h -> HomeworkCard(ctx, vm, h, today, onEdit) }
                    val done = homework.filter { it.done }.sortedWith(compareByDescending<Homework> { it.dueDay }.thenByDescending { it.id }).take(30)
                    if (done.isNotEmpty()) {
                        item { SectionTitle(stringResource(R.string.hw_done_section)) }
                        items(done, key = { "hd-${it.id}" }) { h -> HomeworkCard(ctx, vm, h, today, onEdit) }
                    }
                }
                else -> {
                    if (grades.isEmpty()) {
                        item {
                            EmptyHint(stringResource(R.string.grade_empty), Icons.AutoMirrored.Filled.MenuBook, stringResource(R.string.grade_add)) {
                                onEdit(Editor.GradeE(null))
                            }
                        }
                    } else {
                        val avg = School.averages(grades)
                        item {
                            SummaryCard {
                                Text(stringResource(R.string.grade_averages), style = MaterialTheme.typography.titleMedium)
                                avg.forEach { a ->
                                    Row(Modifier.fillMaxWidth()) {
                                        Text(a.subject, Modifier.weight(1f))
                                        Text(
                                            (a.average?.let { Texts.number(ctx, it, 2) } ?: "—") + "  (" + a.count + ")",
                                            color = Color(0xFFE3E8FF),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    items(grades, key = { "g-${it.id}" }) { g ->
                        val sub = listOf(Texts.date(ctx, g.day), g.note).filter { it.isNotBlank() }.joinToString(" · ")
                        ItemCard(
                            g.subject, sub,
                            trailing = { StatusPill(g.value, StatusColors.soon(), StatusColors.soonBg()) },
                            onLongClick = { menu(ItemMenu(Editor.GradeE(g), g.subject + " · " + g.value, sub)) },
                            onClick = { onEdit(Editor.GradeE(g)) },
                        )
                    }
                }
            }
            item { Spacer(Modifier.size(88.dp)) }
        }
    }
}

private fun hm(m: Int) = "%02d:%02d".format(m / 60, m % 60)

private fun lessonTitle(l: SchoolLesson) = "${l.number}. ${l.subject}"

private fun lessonSub(l: SchoolLesson): String? {
    val time = if (l.startMinute != null && l.endMinute != null) hm(l.startMinute) + "–" + hm(l.endMinute) else null
    return listOfNotNull(time, l.note.ifBlank { null }).joinToString(" · ").ifBlank { null }
}

/** «Завтра, пт, 26 декабря» или «Пн, 28 декабря · через 3 дня». */
fun schoolDayTitle(ctx: Context, day: Long, today: Long): String {
    val d = LocalDate.ofEpochDay(day)
    val name = dayShort(ctx, d.dayOfWeek) + ", " + Texts.date(ctx, day)
    return if (day == today + 1) ctx.getString(R.string.tomorrow).replaceFirstChar { it.titlecase() } + " · " + name
    else name + " · " + Texts.inDays(ctx, day - today)
}

/** Карточка «следующий учебный день»: уроки по порядку и домашка к ним. */
@Composable
private fun NextDayCard(ctx: Context, lessons: List<SchoolLesson>, homework: List<Homework>, next: Long, today: Long) {
    val list = School.lessonsOn(lessons, School.dayOfWeek(next))
    SummaryCard {
        Text(schoolDayTitle(ctx, next, today), style = MaterialTheme.typography.titleMedium)
        list.forEach { l ->
            val time = if (l.startMinute != null) "  " + hm(l.startMinute) else ""
            Text(lessonTitle(l) + time)
            School.homeworkFor(homework, next, l.subject).filter { !it.done }.forEach { h ->
                Text("   " + stringResource(R.string.hw_short, h.text), color = Color(0xFFE3E8FF), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun HomeworkCard(ctx: Context, vm: MainViewModel, h: Homework, today: Long, onEdit: (Editor) -> Unit) {
    val menu = LocalItemMenu.current
    val due = Texts.date(ctx, h.dueDay) + ", " + Texts.inDays(ctx, h.dueDay - today)
    ItemCard(
        h.subject, h.text + "\n" + stringResource(R.string.hw_due_on, due),
        leading = { Checkbox(checked = h.done, onCheckedChange = { vm.save(h.copy(done = it)) }) },
        trailing = if (!h.done && h.dueDay < today) {
            { StatusPill(stringResource(R.string.hw_overdue), StatusColors.overdue(), StatusColors.overdueBg()) }
        } else null,
        onLongClick = { menu(ItemMenu(Editor.HomeworkE(h), h.subject, h.text)) },
        onClick = { onEdit(Editor.HomeworkE(h)) },
    )
}
