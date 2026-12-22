package az.elmnas.mykids.ui

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.elmnas.mykids.R
import az.elmnas.mykids.data.Activity
import az.elmnas.mykids.data.ActivityPlan
import az.elmnas.mykids.data.Attendance
import az.elmnas.mykids.data.Child
import az.elmnas.mykids.util.Texts
import java.time.DayOfWeek
import java.time.LocalDate

/** Список доп. занятий ребёнка. */
@Composable
fun ActivitiesScreen(
    vm: MainViewModel,
    child: Child,
    onBack: () -> Unit,
    onOpen: (Activity) -> Unit,
    onExpenses: () -> Unit,
    onEdit: (Editor) -> Unit,
) {
    val ctx = LocalContext.current
    val list by vm.activities.collectAsStateWithLifecycle()
    val marks by vm.attendance.collectAsStateWithLifecycle()
    val today = LocalDate.now().toEpochDay()
    val menu = LocalItemMenu.current
    OverlayScreen(
        stringResource(R.string.act_title, child.name), onBack,
        actions = {
            IconButton(onClick = onExpenses) { Icon(Icons.AutoMirrored.Filled.ReceiptLong, stringResource(R.string.exp_title)) }
        },
        floating = { AddFab { onEdit(Editor.ActivityE(null)) } },
    ) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (list.isEmpty()) item {
                EmptyHint(stringResource(R.string.act_empty), Icons.Filled.School, stringResource(R.string.act_empty_action)) {
                    onEdit(Editor.ActivityE(null))
                }
            }
            items(list, key = { it.id }) { a ->
                val due = ActivityPlan.due(a, marks, today)
                val sub = scheduleText(ctx, a) + "\n" + payText(ctx, a, due, today)
                val label = dueLabel(due, today)
                ItemCard(
                    a.name, sub,
                    trailing = if (label != null) {
                        { StatusPill(stringResource(label), StatusColors.overdue(), StatusColors.overdueBg()) }
                    } else null,
                    onLongClick = { menu(ItemMenu(Editor.ActivityE(a), a.name, scheduleText(ctx, a))) },
                    onClick = { onOpen(a) },
                )
            }
            item { Spacer(Modifier.size(88.dp)) }
        }
    }
}

/** Одно занятие: расписание, оплата, отметки «был / пропустил». */
@Composable
fun ActivityScreen(vm: MainViewModel, activityId: Long, onBack: () -> Unit, onEdit: (Editor) -> Unit) {
    val ctx = LocalContext.current
    val list by vm.activities.collectAsStateWithLifecycle()
    val all by vm.attendance.collectAsStateWithLifecycle()
    val a = list.firstOrNull { it.id == activityId }
    if (a == null) {
        // Занятие удалили или выбран другой ребёнок
        OverlayScreen("", onBack) {}
        return
    }
    val today = LocalDate.now().toEpochDay()
    val marks = all.filter { it.activityId == a.id }
    val due = ActivityPlan.due(a, all, today)
    val menu = LocalItemMenu.current
    var confirmPaid by remember { mutableStateOf(false) }
    OverlayScreen(
        a.name, onBack,
        actions = { IconButton(onClick = { onEdit(Editor.ActivityE(a)) }) { Icon(Icons.Filled.Edit, stringResource(R.string.edit)) } },
        floating = { AddFab { onEdit(Editor.AttendanceE(a, null)) } },
    ) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                SummaryCard {
                    Text(scheduleText(ctx, a), style = MaterialTheme.typography.titleMedium)
                    Text(payText(ctx, a, due, today), color = Color(0xFFE3E8FF))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CardButton(stringResource(R.string.act_was), Modifier.weight(1f)) {
                            vm.save(Attendance(activityId = a.id, day = ActivityPlan.lastLessonDay(a.days, today), attended = true))
                        }
                        CardButton(stringResource(R.string.act_missed), Modifier.weight(1f)) {
                            onEdit(Editor.AttendanceE(a, null, attended = false))
                        }
                    }
                    if (due.day != null) {
                        CardButton(stringResource(R.string.act_mark_paid), Modifier.fillMaxWidth()) { confirmPaid = true }
                    }
                }
            }
            item { SectionTitle(stringResource(R.string.act_attendance)) }
            if (marks.isEmpty()) item { EmptyHint(stringResource(R.string.act_att_empty), Icons.Filled.School) }
            items(marks, key = { it.id }) { m ->
                val title = Texts.date(ctx, m.day)
                ItemCard(
                    title, m.comment.ifBlank { null },
                    trailing = {
                        if (m.attended) StatusPill(stringResource(R.string.act_was), StatusColors.done(), StatusColors.doneBg())
                        else StatusPill(stringResource(R.string.act_missed), StatusColors.overdue(), StatusColors.overdueBg())
                    },
                    onLongClick = { menu(ItemMenu(Editor.AttendanceE(a, m), title, m.comment)) },
                    onClick = { onEdit(Editor.AttendanceE(a, m)) },
                )
            }
            item { Spacer(Modifier.size(88.dp)) }
        }
    }
    val payDay = due.day
    if (confirmPaid && payDay != null) {
        AlertDialog(
            onDismissRequest = { confirmPaid = false },
            title = { Text(stringResource(R.string.act_mark_paid)) },
            text = { Text(stringResource(R.string.act_paid_confirm, Texts.date(ctx, payDay))) },
            confirmButton = {
                TextButton(onClick = { confirmPaid = false; vm.markPaid(a, payDay) }) { Text(stringResource(R.string.act_mark_paid)) }
            },
            dismissButton = { TextButton(onClick = { confirmPaid = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun CardButton(text: String, modifier: Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = Color(0x33FFFFFF), contentColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.height(44.dp),
    ) { Text(text, maxLines = 1) }
}

/** Пометка у занятия, когда пора платить: null — не пора. */
private fun dueLabel(due: ActivityPlan.Due, today: Long): Int? {
    val d = due.day ?: return null
    return when {
        d < today -> R.string.act_pay_overdue
        d == today -> R.string.act_pay_today
        else -> null
    }
}

/** «Вт 15:00–16:00, Чт 18:00–19:30». */
fun scheduleText(ctx: Context, a: Activity): String {
    val slots = ActivityPlan.slots(a)
    if (slots.isEmpty()) return ctx.getString(R.string.act_no_days)
    fun hm(m: Int) = "%02d:%02d".format(m / 60, m % 60)
    return slots.joinToString(", ") { dayShort(ctx, DayOfWeek.of(it.dayOfWeek)) + " " + hm(it.start) + "–" + hm(it.end) }
}

/** «Сумма: 60 · Оплата: 5 января, через 16 дней» + сдвиг или остаток уроков; «Бесплатно». */
fun payText(ctx: Context, a: Activity, due: ActivityPlan.Due, today: Long): String {
    if (a.free) return ctx.getString(R.string.act_free)
    val parts = mutableListOf<String>()
    a.price?.let { parts += ctx.getString(R.string.act_price, Texts.number(ctx, it, 2)) }
    if (due.lessonsLeft != null) parts += ctx.getString(R.string.act_lessons_left, due.lessonsLeft, a.lessons.coerceAtLeast(1))
    due.day?.let { d -> parts += ctx.getString(R.string.act_pay_on, Texts.date(ctx, d) + ", " + Texts.inDays(ctx, d - today)) }
    if (due.shiftedBy > 0) parts += ctx.resources.getQuantityString(R.plurals.act_shifted, due.shiftedBy, due.shiftedBy)
    if (parts.isEmpty()) parts += ctx.getString(if (a.payType == ActivityPlan.PAY_MONTHLY) R.string.pay_monthly else R.string.pay_lessons)
    return parts.joinToString(" · ")
}
