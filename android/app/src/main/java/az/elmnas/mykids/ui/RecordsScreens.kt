package az.elmnas.mykids.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.elmnas.mykids.R
import az.elmnas.mykids.data.Child
import az.elmnas.mykids.data.Growth
import az.elmnas.mykids.util.Texts
import java.time.LocalDate

@Composable
fun VisitsScreen(vm: MainViewModel, child: Child, onBack: () -> Unit, onEdit: (Editor) -> Unit) {
    val ctx = LocalContext.current
    val list by vm.visits.collectAsStateWithLifecycle()
    val now = System.currentTimeMillis()
    val upcoming = list.filter { it.time >= now }.sortedBy { it.time }
    val past = list.filter { it.time < now }
    Column(Modifier.fillMaxSize()) {
        BackHeader(stringResource(R.string.visits_title, child.name), onBack)
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (list.isEmpty()) item { EmptyText(stringResource(R.string.visits_empty)) }
            if (upcoming.isNotEmpty()) item { SectionTitle(stringResource(R.string.visits_upcoming)) }
            items(upcoming, key = { it.id }) { v ->
                val who = listOf(v.specialty, v.doctor).filter { it.isNotBlank() }.joinToString(", ").ifBlank { ctx.getString(R.string.visit_default) }
                ItemCard(
                    who, Texts.dateTime(ctx, v.time) + (if (v.reason.isNotBlank()) " · " + v.reason else ""),
                    trailing = if (v.remindMinutes > 0) {
                        { Icon(Icons.Filled.Notifications, stringResource(R.string.f_remind), tint = MaterialTheme.colorScheme.primary) }
                    } else null,
                    onClick = { onEdit(Editor.VisitE(v)) },
                )
            }
            if (past.isNotEmpty()) item { SectionTitle(stringResource(R.string.visits_past)) }
            items(past, key = { it.id }) { v ->
                val who = listOf(v.specialty, v.doctor).filter { it.isNotBlank() }.joinToString(", ").ifBlank { ctx.getString(R.string.visit_default) }
                val detail = v.result.ifBlank { v.reason }
                ItemCard(
                    who, Texts.dateTime(ctx, v.time) + (if (detail.isNotBlank()) " · " + detail else ""),
                    onClick = { onEdit(Editor.VisitE(v)) },
                )
            }
            item { Spacer(Modifier.size(88.dp)) }
        }
    }
}

@Composable
fun IllnessesScreen(vm: MainViewModel, child: Child, onBack: () -> Unit, onEdit: (Editor) -> Unit) {
    val ctx = LocalContext.current
    val list by vm.illnesses.collectAsStateWithLifecycle()
    val today = LocalDate.now().toEpochDay()
    val thisYear = list.filter { LocalDate.ofEpochDay(it.startDay).year == LocalDate.now().year }
    val sickDays = thisYear.sumOf { Growth.daysBetween(it.startDay, it.endDay ?: today) + 1 }
    Column(Modifier.fillMaxSize()) {
        BackHeader(stringResource(R.string.ill_title, child.name), onBack)
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (list.isNotEmpty()) item {
                SummaryCard {
                    Text(stringResource(R.string.ill_this_year), style = MaterialTheme.typography.labelLarge)
                    Text(
                        stringResource(R.string.ill_year_stats, thisYear.size, sickDays.toInt()),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
            if (list.isEmpty()) item { EmptyText(stringResource(R.string.ill_empty)) }
            items(list, key = { it.id }) { i ->
                val days = Growth.daysBetween(i.startDay, i.endDay ?: today) + 1
                val period = Texts.date(ctx, i.startDay) + " · " +
                    if (i.endDay == null) ctx.getString(R.string.ill_ongoing) else ctx.resources.getQuantityString(R.plurals.days, days.toInt(), days.toInt())
                val temp = i.maxTemp?.let { ", " + Texts.number(ctx, it) + "°" } ?: ""
                ItemCard(
                    i.name + temp,
                    period + (if (i.medicines.isNotBlank()) "\n" + i.medicines else ""),
                    trailing = if (i.endDay == null) {
                        { StatusPill(stringResource(R.string.ill_ongoing), StatusColors.overdue(), StatusColors.overdueBg()) }
                    } else null,
                    onClick = { onEdit(Editor.IllnessE(i)) },
                )
            }
            item { Spacer(Modifier.size(88.dp)) }
        }
    }
}
