package az.elmnas.mykids.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Vaccines
import android.content.ActivityNotFoundException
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.elmnas.mykids.KidsApp
import az.elmnas.mykids.R
import az.elmnas.mykids.data.Child
import az.elmnas.mykids.data.VaccineState
import az.elmnas.mykids.data.VaccineStatus
import az.elmnas.mykids.report.ReportPdf
import az.elmnas.mykids.util.Texts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun VaccineStatePill(state: VaccineState) {
    when (state) {
        VaccineState.DONE -> StatusPill(stringResource(R.string.vs_done), StatusColors.done(), StatusColors.doneBg())
        VaccineState.OVERDUE -> StatusPill(stringResource(R.string.vs_overdue), StatusColors.overdue(), StatusColors.overdueBg())
        VaccineState.SOON -> StatusPill(stringResource(R.string.vs_soon), StatusColors.soon(), StatusColors.soonBg())
        VaccineState.PLANNED -> StatusPill(stringResource(R.string.vs_planned), StatusColors.planned(), StatusColors.plannedBg())
    }
}

@Composable
fun VaccinesScreen(vm: MainViewModel, child: Child, onEdit: (Editor) -> Unit) {
    val ctx = LocalContext.current
    val list by vm.vaccinations.collectAsStateWithLifecycle()
    val today = LocalDate.now().toEpochDay()
    val next = VaccineStatus.next(list)
    val states = list.map { it to VaccineStatus.of(it, today) }
    val scope = rememberCoroutineScope()
    val menu = LocalItemMenu.current
    // Порядок: просроченные, ближайшие, план, затем сделанные (свежие сверху)
    val ordered = states.filter { it.second != VaccineState.DONE }.sortedBy { it.first.plannedDay ?: Long.MAX_VALUE } +
        states.filter { it.second == VaccineState.DONE }.sortedByDescending { it.first.doneDay }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            SummaryCard(Modifier.padding(top = 8.dp)) {
                if (next == null) {
                    Text(stringResource(R.string.vac_all_done), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                } else {
                    Text(stringResource(R.string.home_next_vaccine), style = MaterialTheme.typography.labelLarge, color = Color(0xFFE3E8FF))
                    Text(Texts.vaccineFull(ctx, next), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        Texts.date(ctx, next.plannedDay!!) + " · " + Texts.inDays(ctx, next.plannedDay - today),
                        color = Color(0xFFE3E8FF),
                    )
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                val done = states.count { it.second == VaccineState.DONE }
                val planned = states.count { it.second == VaccineState.PLANNED || it.second == VaccineState.SOON }
                val overdue = states.count { it.second == VaccineState.OVERDUE }
                Text(stringResource(R.string.vac_count_done, done), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(R.string.vac_count_planned, planned), color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (overdue > 0) Text(stringResource(R.string.vac_count_overdue, overdue), color = StatusColors.overdue())
            }
        }
        if (list.isEmpty()) item { EmptyHint(stringResource(R.string.vac_empty), Icons.Filled.Vaccines) }
        items(ordered, key = { it.first.id }) { (v, st) ->
            val sub = when (st) {
                VaccineState.DONE -> Texts.date(ctx, v.doneDay!!) + (if (v.batch.isNotBlank()) " · " + ctx.getString(R.string.f_batch) + " " + v.batch else "")
                VaccineState.OVERDUE -> ctx.getString(R.string.vac_was_due, Texts.date(ctx, v.plannedDay!!))
                else -> v.plannedDay?.let { Texts.date(ctx, it) } ?: ctx.getString(R.string.vac_no_date)
            }
            ItemCard(
                Texts.vaccineFull(ctx, v), sub, trailing = { VaccineStatePill(st) },
                onLongClick = { menu(ItemMenu(Editor.VaccineE(v), Texts.vaccineFull(ctx, v), sub)) },
                onClick = { onEdit(Editor.VaccineE(v)) },
            )
        }
        item {
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = { scope.launch { openReport(ctx, child) } },
                colors = ButtonDefaults.buttonColors(containerColor = Lavender, contentColor = Color(0xFF101418)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) { Text(stringResource(R.string.pdf_button)) }
        }
        item {
            Text(stringResource(R.string.vac_source), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item { Spacer(Modifier.size(88.dp)) }
    }
}

/** PDF для врача: собрать и отдать системному меню «Поделиться». */
suspend fun openReport(ctx: android.content.Context, child: Child) {
    val intent = withContext(Dispatchers.IO) { ReportPdf.build(ctx, child) }
    (ctx.applicationContext as KidsApp).lock.allowExternalOnce()
    try { ctx.startActivity(intent) } catch (_: ActivityNotFoundException) { }
}
