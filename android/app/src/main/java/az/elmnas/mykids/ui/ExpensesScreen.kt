package az.elmnas.mykids.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.elmnas.mykids.R
import az.elmnas.mykids.data.Child
import az.elmnas.mykids.data.Expenses
import az.elmnas.mykids.data.Payment
import az.elmnas.mykids.util.Texts
import java.time.LocalDate

/** Отчёт по расходам на занятия за месяц: оплаты по каждому ребёнку, итог по ребёнку и общий. */
@Composable
fun ExpensesScreen(vm: MainViewModel, children: List<Child>, onBack: () -> Unit, onEdit: (Editor) -> Unit) {
    val ctx = LocalContext.current
    val payments by vm.payments.collectAsStateWithLifecycle()
    var month by rememberSaveable { mutableLongStateOf(Expenses.monthStart(LocalDate.now().toEpochDay())) }
    var toDelete by remember { mutableStateOf<Payment?>(null) }
    val report = Expenses.month(payments, month, children.map { it.id })
    val names = children.associate { it.id to it.name }
    fun money(v: Double) = Texts.number(ctx, v, 2)

    // «+» — добавить оплату вручную (например, старые оплаты до 1.0.8)
    OverlayScreen(stringResource(R.string.exp_title), onBack, floating = { AddFab { onEdit(Editor.PaymentE(null)) } }) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                SummaryCard {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { month = Expenses.shiftMonth(month, -1) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.exp_prev_month), tint = Color.White)
                        }
                        Text(
                            Texts.monthTitle(ctx, month),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                        IconButton(onClick = { month = Expenses.shiftMonth(month, 1) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.exp_next_month), tint = Color.White)
                        }
                    }
                    Text(
                        stringResource(R.string.exp_total, money(report.total)),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Medium,
                    )
                    if (report.children.size > 1) {
                        Text(stringResource(R.string.exp_all_children), color = Color(0xFFE3E8FF))
                    }
                }
            }
            if (report.children.isEmpty()) item {
                EmptyHint(stringResource(R.string.exp_empty), Icons.AutoMirrored.Filled.ReceiptLong)
            }
            report.children.forEach { c ->
                item(key = "child-${c.childId}") {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                        SectionTitle(names[c.childId] ?: "", Modifier.weight(1f))
                        Text(stringResource(R.string.exp_total, money(c.total)), style = MaterialTheme.typography.titleSmall)
                    }
                }
                items(c.payments, key = { "pay-${it.id}" }) { p ->
                    ItemCard(
                        p.name,
                        Texts.date(ctx, p.day),
                        trailing = {
                            Text(
                                p.amount?.let { money(it) } ?: stringResource(R.string.exp_no_amount),
                                style = if (p.amount != null) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodySmall,
                                color = if (p.amount != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        onLongClick = { toDelete = p },
                        onClick = { onEdit(Editor.PaymentE(p)) },
                    )
                }
            }
            item { Spacer(Modifier.size(88.dp)) }
        }
    }

    toDelete?.let { p ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text(stringResource(R.string.exp_delete_title)) },
            text = { Text(stringResource(R.string.exp_delete_text, p.name, Texts.date(ctx, p.day))) },
            confirmButton = { TextButton(onClick = { vm.delete(p); toDelete = null }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
