package az.elmnas.mykids.ui

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import az.elmnas.mykids.R

/**
 * Последний релиз (как в MyWallet): его показывают «О приложении» и окно «Что нового» после обновления.
 * При каждом релизе запись заменяется, [Release.id] — на 1 больше прежнего, version — как в version.properties.
 */
object Changelog {
    data class Release(
        val id: Int,
        val version: String,
        val date: String,
        val ru: List<String>,
        val az: List<String>,
        val en: List<String>,
    ) {
        fun items(ctx: Context): List<String> = when (ctx.resources.configuration.locales[0].language) {
            "ru" -> ru
            "az" -> az
            else -> en
        }
    }

    val all: List<Release> = listOf(
        Release(
            8, "1.0.8", "22.12.2026",
            ru = listOf(
                "Напоминание о дне оплаты: в день оплаты доп. занятия приходит уведомление, в тот же час, что и о прививках. Для бесплатных занятий напоминания нет",
                "Отчёт «Расходы на занятия»: значок в экране занятий, оплаты за месяц по каждому ребёнку и итог",
                "Каждое нажатие «Оплачено» записывается в отчёт с суммой занятия; ошибочную запись можно удалить нажатием на неё",
            ),
            az = listOf(
                "Ödəniş günü xatırlatması: əlavə məşğələnin ödəniş günü bildiriş gəlir, peyvənd xatırlatması ilə eyni saatda. Pulsuz məşğələlər üçün xatırlatma yoxdur",
                "«Məşğələ xərcləri» hesabatı: məşğələlər ekranındakı nişan, hər uşaq üzrə ayın ödənişləri və cəmi",
                "Hər «Ödənildi» basılanda ödəniş məşğələnin məbləği ilə hesabata yazılır; səhv qeydi üzərinə basıb silmək olar",
            ),
            en = listOf(
                "Payment day reminder: on a class payment day you get a notification, at the same hour as vaccine reminders. Free classes get no reminder",
                "New Class expenses report: the icon on the classes screen shows each child's payments for the month and the total",
                "Every tap on Paid is saved to the report with the class amount; tap a wrong record to delete it",
            ),
        ),
    )

    val LATEST: Int get() = all.first().id
}

@Composable
private fun ReleaseItems(r: Changelog.Release) {
    val ctx = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        r.items(ctx).forEach { line ->
            Row {
                Text("•  ", color = MaterialTheme.colorScheme.primary)
                Text(line, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** Окно после обновления — один раз. */
@Composable
fun WhatsNewDialog(onClose: () -> Unit) {
    val r = Changelog.all.first()
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.whats_new)) },
        text = {
            Column(
                Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(stringResource(R.string.release_title, r.version, r.date), style = MaterialTheme.typography.labelLarge)
                ReleaseItems(r)
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.whats_new_ok)) } },
    )
}

/** Последний релиз внутри «Настройки → О приложении». */
@Composable
fun ChangelogList() {
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(stringResource(R.string.whats_new), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Changelog.all.forEach { r ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.release_title, r.version, r.date), style = MaterialTheme.typography.titleMedium)
                ReleaseItems(r)
            }
        }
    }
}
