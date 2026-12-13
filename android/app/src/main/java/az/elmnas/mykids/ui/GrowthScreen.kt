package az.elmnas.mykids.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.elmnas.mykids.R
import az.elmnas.mykids.data.Child
import az.elmnas.mykids.data.Growth
import az.elmnas.mykids.data.Measurement
import az.elmnas.mykids.util.Texts
import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GrowthScreen(vm: MainViewModel, child: Child, onEdit: (Editor) -> Unit) {
    val ctx = LocalContext.current
    val list by vm.measurements.collectAsStateWithLifecycle()
    var weightTab by rememberSaveable { mutableStateOf(false) }
    val kind = if (weightTab) Growth.Kind.WEIGHT else Growth.Kind.HEIGHT
    val unit = stringResource(if (weightTab) R.string.unit_kg else R.string.unit_cm)
    val points = list.mapNotNull { m ->
        val v = if (weightTab) m.weightKg else m.heightCm
        v?.let { Growth.ageMonths(child.birthDay, m.day) to it }
    }.sortedBy { it.first }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                SegmentedButton(
                    selected = !weightTab, onClick = { weightTab = false },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                ) { Text(stringResource(R.string.f_height)) }
                SegmentedButton(
                    selected = weightTab, onClick = { weightTab = true },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                ) { Text(stringResource(R.string.f_weight)) }
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row {
                        Text(
                            (if (weightTab) stringResource(R.string.f_weight) else stringResource(R.string.f_height)) + ", " + unit,
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Text(stringResource(R.string.growth_norm), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    GrowthChart(kind, child.isGirl, points, Growth.ageMonths(child.birthDay, LocalDate.now().toEpochDay()))
                    Text(stringResource(R.string.growth_axis), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            val last = points.lastOrNull()
            val text = when {
                last == null -> stringResource(R.string.growth_no_data)
                else -> {
                    val p = Growth.percentile(kind, child.isGirl, last.first, last.second)
                    val value = Texts.number(ctx, last.second) + " " + unit
                    when {
                        p == null -> value
                        p < 3 -> ctx.getString(R.string.growth_low, value, p)
                        p > 97 -> ctx.getString(R.string.growth_high, value, p)
                        else -> ctx.getString(R.string.growth_ok, value, p)
                    }
                }
            }
            ItemCard(text, stringResource(R.string.growth_who_note))
        }
        item { SectionTitle(stringResource(R.string.growth_list)) }
        if (list.isEmpty()) item {
            EmptyHint(stringResource(R.string.growth_empty), Icons.AutoMirrored.Filled.ShowChart, stringResource(R.string.growth_empty_action)) {
                onEdit(Editor.MeasurementE(null))
            }
        }
        items(list, key = { it.id }) { m -> MeasurementRow(m, child) { onEdit(Editor.MeasurementE(m)) } }
        item { Spacer(Modifier.size(88.dp)) }
    }
}

@Composable
private fun MeasurementRow(m: Measurement, child: Child, onClick: () -> Unit) {
    val ctx = LocalContext.current
    val parts = listOfNotNull(
        m.heightCm?.let { Texts.number(ctx, it) + " " + ctx.getString(R.string.unit_cm) },
        m.weightKg?.let { Texts.number(ctx, it) + " " + ctx.getString(R.string.unit_kg) },
        m.headCm?.let { ctx.getString(R.string.head_short) + " " + Texts.number(ctx, it) },
    )
    val menu = LocalItemMenu.current
    ItemCard(
        title = Texts.date(ctx, m.day),
        subtitle = Texts.age(ctx, child.birthDay, m.day) + (if (m.note.isNotBlank()) " · " + m.note else ""),
        trailing = { Text(parts.joinToString(" · "), style = MaterialTheme.typography.bodyLarge) },
        onLongClick = { menu(ItemMenu(Editor.MeasurementE(m), Texts.date(ctx, m.day), parts.joinToString(" · "))) },
        onClick = onClick,
    )
}

/** График: коридор нормы ВОЗ (P3–P97), медиана пунктиром и точки ребёнка. */
@Composable
private fun GrowthChart(kind: Growth.Kind, girl: Boolean, points: List<Pair<Double, Double>>, ageNow: Double) {
    val band = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
    val median = MaterialTheme.colorScheme.outline
    val grid = MaterialTheme.colorScheme.outlineVariant
    val line = MaterialTheme.colorScheme.primary

    val maxX = run {
        val m = max(ageNow, points.maxOfOrNull { it.first } ?: 0.0)
        val withMargin = m + max(2.0, m * 0.15)
        if (withMargin <= Growth.MAX_MONTHS) ceil(withMargin) else ceil(m + 1)
    }.coerceAtLeast(6.0)
    val minX = 0.0
    val bandXs = (0..60).map { it.toDouble() * min(maxX, Growth.MAX_MONTHS) / 60.0 }
    val bands = bandXs.mapNotNull { x -> Growth.band(kind, girl, x)?.let { x to it } }
    val allY = bands.flatMap { listOf(it.second.p3, it.second.p97) } + points.map { it.second }
    val minY = floor((allY.minOrNull() ?: 0.0) * 0.95)
    val maxY = ceil((allY.maxOrNull() ?: 1.0) * 1.03)

    Canvas(Modifier.fillMaxWidth().height(220.dp)) {
        fun px(x: Double) = ((x - minX) / (maxX - minX) * size.width).toFloat()
        fun py(y: Double) = (size.height - (y - minY) / (maxY - minY) * size.height).toFloat()
        for (i in 1..3) {
            val y = size.height * i / 4f
            drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        }
        if (bands.size > 1) {
            val path = Path()
            bands.forEachIndexed { i, (x, b) -> if (i == 0) path.moveTo(px(x), py(b.p97)) else path.lineTo(px(x), py(b.p97)) }
            bands.asReversed().forEach { (x, b) -> path.lineTo(px(x), py(b.p3)) }
            path.close()
            drawPath(path, band)
            val med = Path()
            bands.forEachIndexed { i, (x, b) -> if (i == 0) med.moveTo(px(x), py(b.p50)) else med.lineTo(px(x), py(b.p50)) }
            drawPath(med, median, style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))))
        }
        if (points.size > 1) {
            val p = Path()
            points.forEachIndexed { i, (x, y) -> if (i == 0) p.moveTo(px(x), py(y)) else p.lineTo(px(x), py(y)) }
            drawPath(p, line, style = Stroke(width = 6f))
        }
        points.forEach { (x, y) -> drawCircle(line, radius = 9f, center = Offset(px(x), py(y))) }
    }
}
