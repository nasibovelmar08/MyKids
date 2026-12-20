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
            5, "1.0.5", "20.12.2026",
            ru = listOf(
                "Дополнительные занятия у каждого ребёнка (плитка «Занятия»): название, дни недели и для каждого дня своё время начала и конца",
                "Оплата занятия: сумма, раз в месяц (число оплаты) или за количество уроков; галочка «Бесплатное занятие» убирает оплату",
                "Посещения: «Был» или «Пропустил», при пропуске можно написать причину",
                "«Пропуск сдвигает оплату» — для педагогов, которые берут за посещение; кнопка «Оплачено» начинает новый период",
            ),
            az = listOf(
                "Hər uşaq üçün əlavə məşğələlər («Məşğələlər» düyməsi): adı, həftənin günləri və hər gün üçün ayrıca başlanğıc və bitmə vaxtı",
                "Məşğələnin ödənişi: məbləğ, ayda bir dəfə (ödəniş günü) və ya dərs sayına görə; «Pulsuz məşğələ» qeydi ödənişi götürür",
                "Davamiyyət: «İştirak etdi» və ya «Buraxdı», buraxanda səbəbini yazmaq olar",
                "«Buraxılmış dərs ödənişi sürüşdürür» — iştiraka görə pul alan müəllimlər üçün; «Ödənildi» düyməsi yeni dövrü başladır",
            ),
            en = listOf(
                "Extra classes for each child (Classes tile): name, days of the week and its own start and end time for each day",
                "Class payment: amount, once a month (payment day) or per number of lessons; the Free class option removes payment",
                "Attendance: Attended or Missed, with a reason for a missed lesson",
                "A missed lesson moves the payment, for teachers who charge per visit; the Paid button starts a new period",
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
