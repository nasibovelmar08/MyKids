package az.elmnas.mykids.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.elmnas.mykids.R
import az.elmnas.mykids.data.Activity
import az.elmnas.mykids.data.ActivityPlan
import az.elmnas.mykids.data.Attendance
import az.elmnas.mykids.data.Child
import az.elmnas.mykids.data.Grade
import az.elmnas.mykids.data.Growth
import az.elmnas.mykids.data.GrowthLog
import az.elmnas.mykids.data.Homework
import az.elmnas.mykids.data.Illness
import az.elmnas.mykids.data.Measurement
import az.elmnas.mykids.data.Moment
import az.elmnas.mykids.data.Payment
import az.elmnas.mykids.data.School
import az.elmnas.mykids.data.SchoolLesson
import az.elmnas.mykids.data.Vaccination
import az.elmnas.mykids.data.Visit
import az.elmnas.mykids.util.Texts
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle

/** Что сейчас редактируется. null у записи — новая запись. */
sealed interface Editor {
    data class ChildE(val child: Child?) : Editor
    data class MeasurementE(val m: Measurement?) : Editor
    data class VaccineE(val v: Vaccination?) : Editor
    data class VisitE(val v: Visit?) : Editor
    data class IllnessE(val i: Illness?) : Editor
    data class MomentE(val m: Moment?) : Editor
    data class ActivityE(val a: Activity?) : Editor
    /** Отметка занятия [activity]: [m] == null — новая, [attended] — что выбрано сразу. */
    data class AttendanceE(val activity: Activity, val m: Attendance?, val attended: Boolean = true) : Editor
    /** Урок расписания; [dayOfWeek] — день, выбранный на экране, для нового урока. */
    data class LessonE(val l: SchoolLesson?, val dayOfWeek: Int = 1) : Editor
    data class HomeworkE(val h: Homework?) : Editor
    data class GradeE(val g: Grade?) : Editor
    /** Оплата в отчёте по расходам: добавленная вручную (старые оплаты до 1.0.8) или исправленная. */
    data class PaymentE(val p: Payment?) : Editor
}

private fun today() = LocalDate.now().toEpochDay()

@Composable
fun EditorHost(editor: Editor, child: Child?, vm: MainViewModel, close: () -> Unit) {
    when (editor) {
        is Editor.ChildE -> ChildForm(editor.child, vm, close)
        is Editor.MeasurementE -> child?.let { MeasurementForm(editor.m, it, vm, close) }
        is Editor.VaccineE -> child?.let { VaccineForm(editor.v, it, vm, close) }
        is Editor.VisitE -> child?.let { VisitForm(editor.v, it, vm, close) }
        is Editor.IllnessE -> child?.let { IllnessForm(editor.i, it, vm, close) }
        is Editor.MomentE -> child?.let { MomentForm(editor.m, it, vm, close) }
        is Editor.ActivityE -> child?.let { ActivityForm(editor.a, it, vm, close) }
        is Editor.AttendanceE -> AttendanceForm(editor, vm, close)
        is Editor.LessonE -> child?.let { LessonForm(editor, it, vm, close) }
        is Editor.HomeworkE -> child?.let { HomeworkForm(editor.h, it, vm, close) }
        is Editor.GradeE -> child?.let { GradeForm(editor.g, it, vm, close) }
        is Editor.PaymentE -> PaymentForm(editor.p, child, vm, close)
    }
}

@Composable
private fun ChildForm(child: Child?, vm: MainViewModel, close: () -> Unit) {
    var name by remember { mutableStateOf(child?.name ?: "") }
    var birth by remember { mutableStateOf<Long?>(child?.birthDay) }
    var sex by remember { mutableIntStateOf(child?.sex ?: 0) }
    var photo by remember { mutableStateOf(child?.photo) }
    var withSchedule by remember { mutableStateOf(true) }
    FormDialog(
        title = stringResource(if (child == null) R.string.child_add else R.string.child_edit),
        onDismiss = close,
        saveEnabled = name.isNotBlank() && birth != null,
        onSave = {
            val b = birth ?: return@FormDialog
            if (child == null) vm.addChild(Child(name = name.trim(), birthDay = b, sex = sex, photo = photo), withSchedule)
            else vm.updateChild(child.copy(name = name.trim(), birthDay = b, sex = sex, photo = photo))
            close()
        },
        onDelete = child?.let { { vm.deleteChild(it); close() } },
    ) {
        TextInput(stringResource(R.string.f_name), name, { name = it })
        DateField(stringResource(R.string.f_birth), birth, { birth = it })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = sex == 0, onClick = { sex = 0 }, label = { Text(stringResource(R.string.sex_boy)) })
            FilterChip(selected = sex == 1, onClick = { sex = 1 }, label = { Text(stringResource(R.string.sex_girl)) })
        }
        if (child == null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = withSchedule, onCheckedChange = { withSchedule = it })
                Column {
                    Text(stringResource(R.string.child_with_schedule))
                    Text(
                        stringResource(R.string.child_with_schedule_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Text(stringResource(R.string.f_photo), style = MaterialTheme.typography.labelLarge)
        PhotoField(photo) { photo = it }
    }
}

@Composable
private fun MeasurementForm(m: Measurement?, child: Child, vm: MainViewModel, close: () -> Unit) {
    val ctx = LocalContext.current
    val all by vm.measurements.collectAsStateWithLifecycle()
    var day by remember { mutableLongStateOf(m?.day ?: today()) }
    var height by remember { mutableStateOf(Texts.numberInput(m?.heightCm)) }
    var weight by remember { mutableStateOf(Texts.numberInput(m?.weightKg)) }
    var head by remember { mutableStateOf(Texts.numberInput(m?.headCm)) }
    var shoe by remember { mutableStateOf(m?.shoeSize ?: "") }
    var clothes by remember { mutableStateOf(m?.clothesSize ?: "") }
    var note by remember { mutableStateOf(m?.note ?: "") }
    val h = Texts.parseNumber(height)
    val w = Texts.parseNumber(weight)
    val hc = Texts.parseNumber(head)
    val valid = (h != null || w != null || hc != null || shoe.isNotBlank() || clothes.isNotBlank()) &&
        (height.isBlank() || (h != null && h in 20.0..250.0)) &&
        (weight.isBlank() || (w != null && w in 0.5..200.0)) &&
        (head.isBlank() || (hc != null && hc in 20.0..70.0))
    FormDialog(
        title = stringResource(if (m == null) R.string.m_add else R.string.m_edit),
        onDismiss = close,
        saveEnabled = valid,
        onSave = {
            vm.save(
                Measurement(
                    id = m?.id ?: 0, childId = child.id, day = day, heightCm = h, weightKg = w, headCm = hc, note = note.trim(),
                    shoeSize = shoe.trim(), clothesSize = clothes.trim(),
                ),
            )
            close()
        },
        onDelete = m?.let { { vm.delete(it); close() } },
    ) {
        DateField(stringResource(R.string.f_date), day, { if (it != null) day = it })
        // Прошлый замер — чтобы сразу видеть, насколько ребёнок вырос
        val id = m?.id ?: 0L
        val cm = stringResource(R.string.unit_cm)
        val kg = stringResource(R.string.unit_kg)
        GrowthLog.previous(all, day, id)?.let { p ->
            val parts = listOfNotNull(
                p.heightCm?.let { Texts.number(ctx, it) + " " + cm },
                p.weightKg?.let { Texts.number(ctx, it) + " " + kg },
                Texts.sizes(ctx, p.shoeSize, p.clothesSize).takeIf { it.isNotEmpty() },
            )
            if (parts.isNotEmpty()) {
                Text(
                    ctx.getString(R.string.growth_prev, Texts.date(ctx, p.day), parts.joinToString(" · ")),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        TextInput(stringResource(R.string.f_height), height, { height = it }, keyboard = KeyboardType.Decimal, suffix = cm)
        TextInput(stringResource(R.string.f_weight), weight, { weight = it }, keyboard = KeyboardType.Decimal, suffix = kg)
        val change = GrowthLog.change(all, day, id, h, w)
        val changeParts = listOfNotNull(change.heightCm?.let { Texts.signed(ctx, it, cm) }, change.weightKg?.let { Texts.signed(ctx, it, kg) })
        if (changeParts.isNotEmpty()) {
            Text(
                ctx.getString(R.string.growth_change, changeParts.joinToString(", ")),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        TextInput(stringResource(R.string.f_head), head, { head = it }, keyboard = KeyboardType.Decimal, suffix = cm)
        TextInput(stringResource(R.string.f_shoe), shoe, { if (it.length <= SIZE_MAX) shoe = it })
        TextInput(stringResource(R.string.f_clothes), clothes, { if (it.length <= SIZE_MAX) clothes = it })
        TextInput(stringResource(R.string.f_note), note, { note = it }, singleLine = false)
        // Подсказка: перцентиль по нормам ВОЗ прямо при вводе
        val months = Growth.ageMonths(child.birthDay, day)
        val hp = h?.let { Growth.percentile(Growth.Kind.HEIGHT, child.isGirl, months, it) }
        val wp = w?.let { Growth.percentile(Growth.Kind.WEIGHT, child.isGirl, months, it) }
        if (hp != null || wp != null) {
            Text(
                listOfNotNull(
                    hp?.let { ctx.getString(R.string.growth_height_p, it) },
                    wp?.let { ctx.getString(R.string.growth_weight_p, it) },
                ).joinToString(" · "),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Размер обуви и одежды — короткий текст: «28», «110», «4–5 лет». */
private const val SIZE_MAX = 12

@Composable
private fun VaccineForm(v: Vaccination?, child: Child, vm: MainViewModel, close: () -> Unit) {
    val ctx = LocalContext.current
    val fromSchedule = v != null && v.code.isNotEmpty()
    var title by remember { mutableStateOf(if (v == null) "" else Texts.vaccineName(ctx, v.code, v.title)) }
    var planned by remember { mutableStateOf<Long?>(v?.plannedDay ?: if (v == null) today() else null) }
    var done by remember { mutableStateOf<Long?>(v?.doneDay) }
    var batch by remember { mutableStateOf(v?.batch ?: "") }
    var place by remember { mutableStateOf(v?.place ?: "") }
    var reaction by remember { mutableStateOf(v?.reaction ?: "") }
    var note by remember { mutableStateOf(v?.note ?: "") }
    FormDialog(
        title = if (fromSchedule) Texts.vaccineFull(ctx, v!!) else stringResource(if (v == null) R.string.vac_add else R.string.vac_edit),
        onDismiss = close,
        saveEnabled = fromSchedule || title.isNotBlank(),
        onSave = {
            val base = v ?: Vaccination(childId = child.id)
            vm.save(
                base.copy(
                    title = if (fromSchedule) base.title else title.trim(),
                    plannedDay = planned, doneDay = done,
                    batch = batch.trim(), place = place.trim(), reaction = reaction.trim(), note = note.trim(),
                ),
            )
            close()
        },
        onDelete = v?.let { { vm.delete(it); close() } },
    ) {
        if (!fromSchedule) TextInput(stringResource(R.string.f_vaccine), title, { title = it })
        DateField(stringResource(R.string.f_planned), planned, { planned = it }, allowClear = true)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = done != null, onCheckedChange = { done = if (it) today() else null })
            Text(stringResource(R.string.vac_mark_done))
        }
        if (done != null) DateField(stringResource(R.string.f_done), done, { if (it != null) done = it })
        TextInput(stringResource(R.string.f_batch), batch, { batch = it })
        TextInput(stringResource(R.string.f_place), place, { place = it })
        TextInput(stringResource(R.string.f_reaction), reaction, { reaction = it }, singleLine = false)
        TextInput(stringResource(R.string.f_note), note, { note = it }, singleLine = false)
    }
}

@Composable
private fun VisitForm(v: Visit?, child: Child, vm: MainViewModel, close: () -> Unit) {
    var day by remember { mutableLongStateOf(v?.time?.let(::dayOf) ?: (today() + 1)) }
    var time by remember { mutableStateOf(v?.time?.let(::timeOf) ?: LocalTime.of(10, 0)) }
    var specialty by remember { mutableStateOf(v?.specialty ?: "") }
    var doctor by remember { mutableStateOf(v?.doctor ?: "") }
    var reason by remember { mutableStateOf(v?.reason ?: "") }
    var result by remember { mutableStateOf(v?.result ?: "") }
    var photo by remember { mutableStateOf(v?.photo) }
    var remind by remember { mutableIntStateOf(v?.remindMinutes ?: 60) }
    FormDialog(
        title = stringResource(if (v == null) R.string.visit_add else R.string.visit_edit),
        onDismiss = close,
        onSave = {
            val base = v ?: Visit(childId = child.id, time = 0)
            vm.save(
                base.copy(
                    time = millisOf(day, time), specialty = specialty.trim(), doctor = doctor.trim(),
                    reason = reason.trim(), result = result.trim(), photo = photo, remindMinutes = remind,
                ),
                v?.photo,
            )
            close()
        },
        onDelete = v?.let { { vm.delete(it); close() } },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DateField(stringResource(R.string.f_date), day, { if (it != null) day = it }, modifier = Modifier.weight(1.4f))
            TimeField(stringResource(R.string.f_time), time, { time = it }, modifier = Modifier.weight(1f))
        }
        TextInput(stringResource(R.string.f_specialty), specialty, { specialty = it })
        TextInput(stringResource(R.string.f_doctor), doctor, { doctor = it })
        TextInput(stringResource(R.string.f_reason), reason, { reason = it }, singleLine = false)
        TextInput(stringResource(R.string.f_result), result, { result = it }, singleLine = false)
        Text(stringResource(R.string.f_remind), style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            listOf(0 to R.string.remind_none, 60 to R.string.remind_1h, 180 to R.string.remind_3h, 1440 to R.string.remind_1d).forEach { (min, res) ->
                FilterChip(selected = remind == min, onClick = { remind = min }, label = { Text(stringResource(res)) })
            }
        }
        Text(stringResource(R.string.f_photo_doc), style = MaterialTheme.typography.labelLarge)
        PhotoField(photo) { photo = it }
    }
}

@Composable
private fun IllnessForm(i: Illness?, child: Child, vm: MainViewModel, close: () -> Unit) {
    var name by remember { mutableStateOf(i?.name ?: "") }
    var start by remember { mutableLongStateOf(i?.startDay ?: today()) }
    var end by remember { mutableStateOf<Long?>(i?.endDay) }
    var temp by remember { mutableStateOf(Texts.numberInput(i?.maxTemp)) }
    var meds by remember { mutableStateOf(i?.medicines ?: "") }
    var note by remember { mutableStateOf(i?.note ?: "") }
    val t = Texts.parseNumber(temp)
    val valid = name.isNotBlank() && (temp.isBlank() || (t != null && t in 34.0..43.0)) && (end == null || end!! >= start)
    FormDialog(
        title = stringResource(if (i == null) R.string.ill_add else R.string.ill_edit),
        onDismiss = close,
        saveEnabled = valid,
        onSave = {
            vm.save(
                Illness(
                    id = i?.id ?: 0, childId = child.id, name = name.trim(), startDay = start, endDay = end,
                    maxTemp = t, medicines = meds.trim(), note = note.trim(),
                ),
            )
            close()
        },
        onDelete = i?.let { { vm.delete(it); close() } },
    ) {
        TextInput(stringResource(R.string.f_diagnosis), name, { name = it })
        DateField(stringResource(R.string.f_start), start, { if (it != null) start = it })
        DateField(stringResource(R.string.f_end), end, { end = it }, allowClear = true)
        TextInput(stringResource(R.string.f_temp), temp, { temp = it }, keyboard = KeyboardType.Decimal, suffix = "°C")
        TextInput(stringResource(R.string.f_medicines), meds, { meds = it }, singleLine = false)
        TextInput(stringResource(R.string.f_note), note, { note = it }, singleLine = false)
    }
}

@Composable
private fun MomentForm(m: Moment?, child: Child, vm: MainViewModel, close: () -> Unit) {
    var title by remember { mutableStateOf(m?.title ?: "") }
    var day by remember { mutableLongStateOf(m?.day ?: today()) }
    var note by remember { mutableStateOf(m?.note ?: "") }
    var photo by remember { mutableStateOf(m?.photo) }
    val ideas = listOf(R.string.idea_smile, R.string.idea_tooth, R.string.idea_steps, R.string.idea_word, R.string.idea_birthday)
    FormDialog(
        title = stringResource(if (m == null) R.string.mom_add else R.string.mom_edit),
        onDismiss = close,
        saveEnabled = title.isNotBlank() || photo != null,
        onSave = {
            vm.save(Moment(id = m?.id ?: 0, childId = child.id, day = day, title = title.trim(), note = note.trim(), photo = photo), m?.photo)
            close()
        },
        onDelete = m?.let { { vm.delete(it); close() } },
    ) {
        PhotoField(photo) { photo = it }
        TextInput(stringResource(R.string.f_title), title, { title = it })
        if (m == null && title.isBlank()) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ideas.forEach { res ->
                    val s = stringResource(res)
                    FilterChip(selected = false, onClick = { title = s }, label = { Text(s) })
                }
            }
        }
        DateField(stringResource(R.string.f_date), day, { if (it != null) day = it })
        TextInput(stringResource(R.string.f_note), note, { note = it }, singleLine = false)
    }
}

@Composable
private fun ActivityForm(a: Activity?, child: Child, vm: MainViewModel, close: () -> Unit) {
    val ctx = LocalContext.current
    var name by remember { mutableStateOf(a?.name ?: "") }
    // Время по дням недели: день → начало и конец
    val times = remember {
        mutableStateMapOf<Int, Pair<LocalTime, LocalTime>>().apply {
            a?.let { ActivityPlan.slots(it) }?.forEach { sl -> put(sl.dayOfWeek, minutesToTime(sl.start) to minutesToTime(sl.end)) }
        }
    }
    var free by remember { mutableStateOf(a?.free ?: false) }
    var price by remember { mutableStateOf(Texts.numberInput(a?.price)) }
    var payType by remember { mutableIntStateOf(a?.payType ?: ActivityPlan.PAY_MONTHLY) }
    var payDay by remember { mutableStateOf((a?.payDay ?: LocalDate.now().dayOfMonth).toString()) }
    var lessons by remember { mutableStateOf((a?.lessons ?: 8).toString()) }
    var shift by remember { mutableStateOf(a?.shiftOnMiss ?: false) }
    var paidFrom by remember { mutableStateOf<Long?>(a?.paidFrom) }
    val pd = payDay.trim().toIntOrNull()
    val ls = lessons.trim().toIntOrNull()
    val pr = Texts.parseNumber(price)
    // Начало периода: пока не выбрано вручную — от числа оплаты (раз в месяц) или с сегодняшнего дня
    val start = paidFrom ?: if (payType == ActivityPlan.PAY_MONTHLY && pd != null && pd in 1..31) {
        ActivityPlan.lastPayDate(pd, today())
    } else today()
    val timesOk = times.values.all { (from, to) -> to.isAfter(from) }
    val payOk = free || (
        (price.isBlank() || (pr != null && pr >= 0)) && when (payType) {
            ActivityPlan.PAY_MONTHLY -> pd != null && pd in 1..31
            else -> ls != null && ls in 1..99
        }
        )
    FormDialog(
        title = stringResource(if (a == null) R.string.act_add else R.string.act_edit),
        onDismiss = close,
        saveEnabled = name.isNotBlank() && timesOk && payOk,
        onSave = {
            val base = a ?: Activity(childId = child.id, name = "", paidFrom = start)
            val slots = times.map { (dow, t) ->
                ActivityPlan.Slot(dow, t.first.hour * 60 + t.first.minute, t.second.hour * 60 + t.second.minute)
            }.sortedBy { it.dayOfWeek }
            vm.save(
                base.copy(
                    name = name.trim(),
                    days = slots.fold(0) { acc, sl -> acc or ActivityPlan.bit(sl.dayOfWeek) },
                    minuteOfDay = slots.firstOrNull()?.start ?: base.minuteOfDay,
                    times = ActivityPlan.formatTimes(slots),
                    free = free,
                    price = if (free) null else pr,
                    payType = payType, payDay = pd ?: base.payDay, lessons = ls ?: base.lessons,
                    shiftOnMiss = shift, paidFrom = start,
                ),
            )
            close()
        },
        onDelete = a?.let { { vm.delete(it); close() } },
    ) {
        TextInput(stringResource(R.string.f_act_name), name, { name = it })
        Text(stringResource(R.string.f_act_days), style = MaterialTheme.typography.labelLarge)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DayOfWeek.entries.forEach { d ->
                FilterChip(
                    selected = times.containsKey(d.value),
                    onClick = {
                        if (times.containsKey(d.value)) {
                            times.remove(d.value)
                        } else {
                            // Новый день — со временем последнего выбранного или 17:00–18:00
                            times[d.value] = times.entries.maxByOrNull { it.key }?.value ?: (LocalTime.of(17, 0) to LocalTime.of(18, 0))
                        }
                    },
                    label = { Text(dayShort(ctx, d)) },
                )
            }
        }
        // Своё время начала и конца для каждого выбранного дня
        times.keys.sorted().forEach { dow ->
            val (from, to) = times.getValue(dow)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(dayShort(ctx, DayOfWeek.of(dow)), style = MaterialTheme.typography.titleSmall, modifier = Modifier.width(40.dp))
                TimeField(stringResource(R.string.f_time_start), from, { times[dow] = it to times.getValue(dow).second }, modifier = Modifier.weight(1f))
                TimeField(stringResource(R.string.f_time_end), to, { times[dow] = times.getValue(dow).first to it }, modifier = Modifier.weight(1f))
            }
            if (!to.isAfter(from)) {
                Text(stringResource(R.string.act_time_error), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = free, onCheckedChange = { free = it })
            Text(stringResource(R.string.f_free))
        }
        if (!free) {
            TextInput(stringResource(R.string.f_price), price, { price = it }, keyboard = KeyboardType.Decimal)
            Text(stringResource(R.string.f_pay_type), style = MaterialTheme.typography.labelLarge)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = payType == ActivityPlan.PAY_MONTHLY,
                    onClick = { payType = ActivityPlan.PAY_MONTHLY },
                    label = { Text(stringResource(R.string.pay_monthly)) },
                )
                FilterChip(
                    selected = payType == ActivityPlan.PAY_LESSONS,
                    onClick = { payType = ActivityPlan.PAY_LESSONS },
                    label = { Text(stringResource(R.string.pay_lessons)) },
                )
            }
            if (payType == ActivityPlan.PAY_MONTHLY) {
                TextInput(stringResource(R.string.f_pay_day), payDay, { payDay = it.filter(Char::isDigit).take(2) }, keyboard = KeyboardType.Number)
            } else {
                TextInput(stringResource(R.string.f_lessons), lessons, { lessons = it.filter(Char::isDigit).take(2) }, keyboard = KeyboardType.Number)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = shift, onCheckedChange = { shift = it })
                Column {
                    Text(stringResource(R.string.f_shift))
                    Text(
                        stringResource(R.string.f_shift_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            DateField(stringResource(R.string.f_paid_from), start, { if (it != null) paidFrom = it })
        }
    }
}

private fun minutesToTime(m: Int): LocalTime = LocalTime.of((m / 60).coerceIn(0, 23), m % 60)

@Composable
private fun AttendanceForm(e: Editor.AttendanceE, vm: MainViewModel, close: () -> Unit) {
    val m = e.m
    var day by remember { mutableLongStateOf(m?.day ?: ActivityPlan.lastLessonDay(e.activity.days, today())) }
    var attended by remember { mutableStateOf(m?.attended ?: e.attended) }
    var comment by remember { mutableStateOf(m?.comment ?: "") }
    FormDialog(
        title = e.activity.name,
        onDismiss = close,
        onSave = {
            vm.save(
                Attendance(
                    id = m?.id ?: 0, activityId = e.activity.id, day = day, attended = attended,
                    comment = if (attended) "" else comment.trim(),
                ),
            )
            close()
        },
        onDelete = m?.let { { vm.delete(it); close() } },
    ) {
        DateField(stringResource(R.string.f_date), day, { if (it != null) day = it })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = attended, onClick = { attended = true }, label = { Text(stringResource(R.string.act_was)) })
            FilterChip(selected = !attended, onClick = { attended = false }, label = { Text(stringResource(R.string.act_missed)) })
        }
        if (!attended) {
            TextInput(stringResource(R.string.f_miss_reason), comment, { comment = it }, singleLine = false)
            if (e.activity.shiftOnMiss && !e.activity.free) {
                Text(
                    stringResource(R.string.act_miss_shifts),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** «Пн», «Вт»… на языке приложения. */
fun dayShort(ctx: android.content.Context, d: DayOfWeek): String {
    val locale = ctx.resources.configuration.locales[0]
    return d.getDisplayName(TextStyle.SHORT, locale).replaceFirstChar { it.titlecase(locale) }
}

/** Подсказки предметов чипами под полем: нажатие подставляет предмет. */
@Composable
private fun SubjectChips(subjects: List<String>, current: String, onPick: (String) -> Unit) {
    val shown = subjects.filter { !it.equals(current.trim(), ignoreCase = true) }
    if (shown.isEmpty()) return
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        shown.forEach { s -> FilterChip(selected = false, onClick = { onPick(s) }, label = { Text(s) }) }
    }
}

@Composable
private fun LessonForm(e: Editor.LessonE, child: Child, vm: MainViewModel, close: () -> Unit) {
    val ctx = LocalContext.current
    val l = e.l
    val all by vm.lessons.collectAsStateWithLifecycle()
    var dow by remember { mutableIntStateOf(l?.dayOfWeek ?: e.dayOfWeek) }
    var number by remember { mutableStateOf((l?.number ?: School.nextNumber(all, e.dayOfWeek)).toString()) }
    var subject by remember { mutableStateOf(l?.subject ?: "") }
    var withTime by remember { mutableStateOf(l?.startMinute != null) }
    var start by remember { mutableStateOf(minutesToTime(l?.startMinute ?: (8 * 60 + 30))) }
    var end by remember { mutableStateOf(minutesToTime(l?.endMinute ?: (9 * 60 + 15))) }
    var note by remember { mutableStateOf(l?.note ?: "") }
    val n = number.trim().toIntOrNull()
    val timeOk = !withTime || end.isAfter(start)
    FormDialog(
        title = stringResource(if (l == null) R.string.lesson_add else R.string.lesson_edit),
        onDismiss = close,
        saveEnabled = subject.isNotBlank() && n != null && n in 0..20 && timeOk,
        onSave = {
            vm.save(
                SchoolLesson(
                    id = l?.id ?: 0, childId = child.id, dayOfWeek = dow, number = n ?: 1, subject = subject.trim(),
                    startMinute = if (withTime) start.hour * 60 + start.minute else null,
                    endMinute = if (withTime) end.hour * 60 + end.minute else null,
                    note = note.trim(),
                ),
            )
            close()
        },
        onDelete = l?.let { { vm.delete(it); close() } },
    ) {
        Text(stringResource(R.string.f_lesson_day), style = MaterialTheme.typography.labelLarge)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DayOfWeek.entries.forEach { d ->
                FilterChip(
                    selected = dow == d.value,
                    onClick = {
                        if (l == null && dow != d.value) number = School.nextNumber(all, d.value).toString()
                        dow = d.value
                    },
                    label = { Text(dayShort(ctx, d)) },
                )
            }
        }
        TextInput(stringResource(R.string.f_lesson_number), number, { number = it.filter(Char::isDigit).take(2) }, keyboard = KeyboardType.Number)
        TextInput(stringResource(R.string.f_subject), subject, { subject = it })
        SubjectChips(School.subjects(all), subject) { subject = it }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = withTime, onCheckedChange = { withTime = it })
            Text(stringResource(R.string.f_lesson_with_time))
        }
        if (withTime) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TimeField(stringResource(R.string.f_time_start), start, { start = it }, modifier = Modifier.weight(1f))
                TimeField(stringResource(R.string.f_time_end), end, { end = it }, modifier = Modifier.weight(1f))
            }
            if (!timeOk) {
                Text(stringResource(R.string.act_time_error), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }
        TextInput(stringResource(R.string.f_lesson_note), note, { note = it })
    }
}

@Composable
private fun HomeworkForm(h: Homework?, child: Child, vm: MainViewModel, close: () -> Unit) {
    val lessons by vm.lessons.collectAsStateWithLifecycle()
    val hws by vm.homework.collectAsStateWithLifecycle()
    val grades by vm.grades.collectAsStateWithLifecycle()
    var subject by remember { mutableStateOf(h?.subject ?: "") }
    var due by remember { mutableLongStateOf(h?.dueDay ?: (School.nextSchoolDay(lessons, today()) ?: (today() + 1))) }
    var dueTouched by remember { mutableStateOf(h != null) }
    var text by remember { mutableStateOf(h?.text ?: "") }
    var done by remember { mutableStateOf(h?.done ?: false) }
    fun pick(s: String) {
        subject = s
        // Срок — ближайший урок по этому предмету, пока дату не выбрали вручную
        if (!dueTouched) School.nextDayWithSubject(lessons, s, today())?.let { due = it }
    }
    FormDialog(
        title = stringResource(if (h == null) R.string.hw_add else R.string.hw_edit),
        onDismiss = close,
        saveEnabled = subject.isNotBlank() && text.isNotBlank(),
        onSave = {
            vm.save(Homework(id = h?.id ?: 0, childId = child.id, subject = subject.trim(), dueDay = due, text = text.trim(), done = done))
            close()
        },
        onDelete = h?.let { { vm.delete(it); close() } },
    ) {
        TextInput(stringResource(R.string.f_subject), subject, { subject = it })
        SubjectChips(School.subjects(lessons, hws, grades), subject, ::pick)
        DateField(stringResource(R.string.f_hw_due), due, { if (it != null) { due = it; dueTouched = true } })
        TextInput(stringResource(R.string.f_hw_text), text, { text = it }, singleLine = false)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = done, onCheckedChange = { done = it })
            Text(stringResource(R.string.hw_done))
        }
    }
}

/** Оценка — короткий текст: «5», «10», «A», «зачёт». */
private const val GRADE_MAX = 10

@Composable
private fun GradeForm(g: Grade?, child: Child, vm: MainViewModel, close: () -> Unit) {
    val lessons by vm.lessons.collectAsStateWithLifecycle()
    val hws by vm.homework.collectAsStateWithLifecycle()
    val grades by vm.grades.collectAsStateWithLifecycle()
    var subject by remember { mutableStateOf(g?.subject ?: "") }
    var value by remember { mutableStateOf(g?.value ?: "") }
    var day by remember { mutableLongStateOf(g?.day ?: today()) }
    var note by remember { mutableStateOf(g?.note ?: "") }
    FormDialog(
        title = stringResource(if (g == null) R.string.grade_add else R.string.grade_edit),
        onDismiss = close,
        saveEnabled = subject.isNotBlank() && value.isNotBlank(),
        onSave = {
            vm.save(Grade(id = g?.id ?: 0, childId = child.id, subject = subject.trim(), day = day, value = value.trim(), note = note.trim()))
            close()
        },
        onDelete = g?.let { { vm.delete(it); close() } },
    ) {
        TextInput(stringResource(R.string.f_subject), subject, { subject = it })
        SubjectChips(School.subjects(lessons, hws, grades), subject) { subject = it }
        TextInput(stringResource(R.string.f_grade), value, { if (it.length <= GRADE_MAX) value = it })
        DateField(stringResource(R.string.f_date), day, { if (it != null) day = it })
        TextInput(stringResource(R.string.f_note), note, { note = it }, singleLine = false)
    }
}

@Composable
private fun PaymentForm(p: Payment?, current: Child?, vm: MainViewModel, close: () -> Unit) {
    val children by vm.children.collectAsStateWithLifecycle()
    val acts by vm.activities.collectAsStateWithLifecycle()
    val pays by vm.payments.collectAsStateWithLifecycle()
    val kids = children.orEmpty()
    var childId by remember { mutableLongStateOf(p?.childId ?: current?.id ?: kids.firstOrNull()?.id ?: 0L) }
    var name by remember { mutableStateOf(p?.name ?: "") }
    var day by remember { mutableLongStateOf(p?.day ?: today()) }
    var amount by remember { mutableStateOf(Texts.numberInput(p?.amount)) }
    val am = Texts.parseNumber(amount)
    // Подсказки: занятия выбранного ребёнка (если он открыт сейчас) и названия его прошлых оплат
    val ownActs = if (childId == current?.id) acts else emptyList()
    val names = (ownActs.filter { !it.free }.map { it.name } + pays.filter { it.childId == childId }.map { it.name })
        .map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }
    FormDialog(
        title = stringResource(if (p == null) R.string.exp_add else R.string.exp_edit),
        onDismiss = close,
        saveEnabled = childId != 0L && name.isNotBlank() && (amount.isBlank() || (am != null && am >= 0)),
        onSave = {
            val actId = ownActs.firstOrNull { it.name.trim().equals(name.trim(), ignoreCase = true) }?.id
                ?: p?.let { old -> old.activityId.takeIf { old.name.trim().equals(name.trim(), ignoreCase = true) } } ?: 0L
            vm.save(Payment(id = p?.id ?: 0, childId = childId, activityId = actId, name = name.trim(), day = day, amount = am))
            close()
        },
        onDelete = p?.let { { vm.delete(it); close() } },
    ) {
        if (kids.size > 1) {
            Text(stringResource(R.string.f_child), style = MaterialTheme.typography.labelLarge)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                kids.forEach { c -> FilterChip(selected = childId == c.id, onClick = { childId = c.id }, label = { Text(c.name) }) }
            }
        }
        TextInput(stringResource(R.string.f_act_name), name, { name = it })
        SubjectChips(names, name) { name = it }
        DateField(stringResource(R.string.f_pay_date), day, { if (it != null) day = it })
        TextInput(stringResource(R.string.f_price), amount, { amount = it }, keyboard = KeyboardType.Decimal)
        if (p == null) {
            Text(
                stringResource(R.string.exp_add_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
