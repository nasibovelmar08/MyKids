package az.elmnas.mykids.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.elmnas.mykids.R
import az.elmnas.mykids.data.Child
import az.elmnas.mykids.data.Moment
import az.elmnas.mykids.util.Texts
import java.time.LocalDate

@Composable
fun MomentsScreen(vm: MainViewModel, child: Child, onEdit: (Editor) -> Unit) {
    val ctx = LocalContext.current
    val list by vm.moments.collectAsStateWithLifecycle()
    val menu = LocalItemMenu.current
    // Группы по месяцам
    val groups = list.groupBy { LocalDate.ofEpochDay(it.day).withDayOfMonth(1).toEpochDay() }.toSortedMap(compareByDescending { it })

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(bottom = 96.dp),
    ) {
        if (list.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
            EmptyHint(stringResource(R.string.mom_empty), Icons.Filled.PhotoLibrary, stringResource(R.string.mom_empty_action)) {
                onEdit(Editor.MomentE(null))
            }
        }
        groups.forEach { (month, group) ->
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    Texts.monthTitle(ctx, month),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            items(group, key = { it.id }) { m ->
                MomentTile(
                    m,
                    onLongClick = { menu(ItemMenu(Editor.MomentE(m), m.title.ifBlank { ctx.getString(R.string.kind_moment) }, Texts.date(ctx, m.day))) },
                ) { onEdit(Editor.MomentE(m)) }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                stringResource(R.string.mom_private),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun MomentTile(m: Moment, onLongClick: () -> Unit, onClick: () -> Unit) {
    val bmp = rememberPhoto(m.photo, 400)
    Box(
        Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh).combinedClickable(onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.BottomStart,
    ) {
        if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        if (m.title.isNotBlank()) {
            Box(
                Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xB3000000)))),
            ) {
                Text(
                    m.title, color = Color.White, style = MaterialTheme.typography.labelSmall,
                    maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(6.dp),
                )
            }
        }
    }
}
