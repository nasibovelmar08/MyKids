package az.elmnas.mykids.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.elmnas.mykids.R
import az.elmnas.mykids.data.Child
import az.elmnas.mykids.data.Panels
import az.elmnas.mykids.data.School
import az.elmnas.mykids.data.VaccineStatus
import az.elmnas.mykids.util.Texts
import java.time.LocalDate

@Composable
fun HomeScreen(
    vm: MainViewModel,
    children: List<Child>,
    child: Child,
    onEdit: (Editor) -> Unit,
    onTab: (Tab) -> Unit,
    onPage: (Page) -> Unit,
) {
    val ctx = LocalContext.current
    val measurements by vm.measurements.collectAsStateWithLifecycle()
    val vaccines by vm.vaccinations.collectAsStateWithLifecycle()
    val visits by vm.visits.collectAsStateWithLifecycle()
    val illnesses by vm.illnesses.collectAsStateWithLifecycle()
    val moments by vm.moments.collectAsStateWithLifecycle()
    val settings by vm.settings.flow.collectAsStateWithLifecycle()
    val lessons by vm.lessons.collectAsStateWithLifecycle()
    val homework by vm.homework.collectAsStateWithLifecycle()
    val today = LocalDate.now().toEpochDay()
    val menu = LocalItemMenu.current

    val lastHeight = measurements.firstOrNull { it.heightCm != null }?.heightCm
    val lastWeight = measurements.firstOrNull { it.weightKg != null }?.weightKg
    val next = VaccineStatus.next(vaccines)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(Modifier.size(2.dp))
        ChildChips(children, child, vm::select) { onEdit(Editor.ChildE(null)) }

        // Смахнуть карточку влево/вправо — соседний ребёнок (как полоска месяца в MyWallet)
        val idx = children.indexOfFirst { it.id == child.id }
        val swipe = if (children.size > 1) Modifier.stripSwipe(
            onPrev = { vm.select(children[(idx - 1 + children.size) % children.size]) },
            onNext = { vm.select(children[(idx + 1) % children.size]) },
        ) else Modifier
        SummaryCard(swipe.clickable { onEdit(Editor.ChildE(child)) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(child)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(child.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(Texts.age(ctx, child.birthDay), color = Color(0xFFE3E8FF))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Stat(stringResource(R.string.f_height), lastHeight?.let { Texts.number(ctx, it) + " " + ctx.getString(R.string.unit_cm) } ?: "—", Modifier.weight(1f))
                Stat(stringResource(R.string.f_weight), lastWeight?.let { Texts.number(ctx, it) + " " + ctx.getString(R.string.unit_kg) } ?: "—", Modifier.weight(1f))
                Stat(stringResource(R.string.home_vaccine), next?.plannedDay?.let { Texts.inDays(ctx, it - today) } ?: "—", Modifier.weight(1f))
            }
        }

        // Блоки главной — порядок и видимость из настроек (как в MyWallet)
        Panels.blocks(settings.homeBlocks).filter { it.second }.forEach { (block, _) ->
            when (block) {
                Panels.B_TILES -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Tile(Icons.AutoMirrored.Filled.ShowChart, stringResource(R.string.tile_growth), Modifier.weight(1f)) { onTab(Tab.GROWTH) }
                        Tile(Icons.Filled.Vaccines, stringResource(R.string.tab_vaccines), Modifier.weight(1f)) { onTab(Tab.VACCINES) }
                        Tile(Icons.Filled.LocalHospital, stringResource(R.string.tile_doctors), Modifier.weight(1f)) { onPage(Page.VISITS) }
                        Tile(Icons.Filled.Healing, stringResource(R.string.tile_illness), Modifier.weight(1f)) { onPage(Page.ILLNESSES) }
                        Tile(Icons.Filled.School, stringResource(R.string.tile_activities), Modifier.weight(1f)) { onPage(Page.ACTIVITIES) }
                    }
                }
                Panels.B_SCHOOL -> {
                    // Уроки следующего учебного дня и сколько домашки не сделано
                    val nextDay = School.nextSchoolDay(lessons, today)
                    val pending = School.pending(homework)
                    val sub = if (nextDay == null) {
                        stringResource(R.string.school_home_empty)
                    } else {
                        val subjects = School.lessonsOn(lessons, School.dayOfWeek(nextDay)).joinToString(", ") { it.subject }
                        schoolDayTitle(ctx, nextDay, today) + "\n" + subjects
                    }
                    ItemCard(
                        stringResource(R.string.school_title),
                        sub,
                        leading = { Icon(Icons.AutoMirrored.Filled.MenuBook, null, tint = MaterialTheme.colorScheme.primary) },
                        trailing = if (pending.isNotEmpty()) {
                            {
                                val late = pending.any { it.dueDay < today }
                                StatusPill(
                                    stringResource(R.string.school_home_hw, pending.size),
                                    if (late) StatusColors.overdue() else StatusColors.soon(),
                                    if (late) StatusColors.overdueBg() else StatusColors.soonBg(),
                                )
                            }
                        } else null,
                        onClick = { onPage(Page.SCHOOL) },
                    )
                }
                Panels.B_NEXT_VACCINE -> {
                    if (next != null) {
                        val state = VaccineStatus.of(next, today)
                        ItemCard(
                            title = Texts.vaccineFull(ctx, next),
                            subtitle = stringResource(R.string.home_next_vaccine) + " · " + Texts.date(ctx, next.plannedDay!!),
                            trailing = { VaccineStatePill(state) },
                            onClick = { onEdit(Editor.VaccineE(next)) },
                        )
                    }
                }
                Panels.B_RECENT -> {
                    SectionTitle(stringResource(R.string.home_recent))
                    val recent = buildList {
                        visits.forEach { v ->
                            val who = listOf(v.specialty, v.doctor).filter { it.isNotBlank() }.joinToString(", ").ifBlank { ctx.getString(R.string.visit_default) }
                            add(Recent(dayOf(v.time), who, Texts.dateTime(ctx, v.time), 0, Editor.VisitE(v)))
                        }
                        illnesses.forEach { i ->
                            val t = i.maxTemp?.let { ", " + Texts.number(ctx, it) + "°" } ?: ""
                            add(Recent(i.startDay, i.name + t, Texts.date(ctx, i.startDay), 1, Editor.IllnessE(i)))
                        }
                        moments.forEach { m ->
                            add(Recent(m.day, m.title.ifBlank { ctx.getString(R.string.tab_moments) }, Texts.date(ctx, m.day), 2, Editor.MomentE(m)))
                        }
                        measurements.forEach { m ->
                            val parts = listOfNotNull(
                                m.heightCm?.let { Texts.number(ctx, it) + " " + ctx.getString(R.string.unit_cm) },
                                m.weightKg?.let { Texts.number(ctx, it) + " " + ctx.getString(R.string.unit_kg) },
                                Texts.sizes(ctx, m.shoeSize, m.clothesSize).takeIf { it.isNotEmpty() },
                            )
                            add(Recent(m.day, parts.joinToString(" · "), Texts.date(ctx, m.day), 3, Editor.MeasurementE(m)))
                        }
                        vaccines.filter { it.doneDay != null }.forEach { v ->
                            add(Recent(v.doneDay!!, Texts.vaccineFull(ctx, v), Texts.date(ctx, v.doneDay), 4, Editor.VaccineE(v)))
                        }
                    }.filter { it.day <= today }.sortedByDescending { it.day }.take(6)

                    if (recent.isEmpty()) EmptyHint(stringResource(R.string.home_empty), Icons.Filled.ChildCare)
                    recent.forEach { r ->
                        val (label, color) = when (r.kind) {
                            0 -> stringResource(R.string.kind_visit) to MaterialTheme.colorScheme.primary
                            1 -> stringResource(R.string.kind_illness) to StatusColors.overdue()
                            2 -> stringResource(R.string.kind_moment) to StatusColors.done()
                            3 -> stringResource(R.string.kind_growth) to MaterialTheme.colorScheme.primary
                            else -> stringResource(R.string.kind_vaccine) to StatusColors.done()
                        }
                        ItemCard(
                            r.title, r.sub, trailing = { Text(label, color = color, style = MaterialTheme.typography.labelMedium) },
                            onLongClick = { menu(ItemMenu(r.editor, r.title, r.sub)) },
                            onClick = { onEdit(r.editor) },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.size(88.dp))
    }
}

private class Recent(val day: Long, val title: String, val sub: String, val kind: Int, val editor: Editor)

@Composable
private fun Stat(label: String, value: String, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).background(Color(0x1FFFFFFF)).padding(10.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFFE3E8FF))
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun Tile(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(onClick = onClick).padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, null, tint = MaterialTheme.colorScheme.primary) }
        Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, maxLines = 2)
    }
}
