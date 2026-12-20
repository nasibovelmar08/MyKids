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
            4, "1.0.4", "20.12.2026",
            ru = listOf(
                "Дополнительные занятия у каждого ребёнка: название, дни и время, оплата раз в месяц (число оплаты) или за количество уроков",
                "Посещения: у каждого занятия отметка «Был» или «Пропустил», при пропуске можно написать причину",
                "Сдвиг оплаты: отметка «Пропуск сдвигает оплату» для педагогов, которые берут за посещение, дата оплаты переносится сама",
                "Кнопка «Оплачено» начинает новый оплаченный период; занятия входят в бэкап",
            ),
            az = listOf(
                "Hər uşaq üçün əlavə məşğələlər: adı, günləri və saatı, ödəniş ayda bir dəfə (ödəniş günü) və ya dərs sayına görə",
                "Davamiyyət: hər məşğələ üçün «İştirak etdi» və ya «Buraxdı» qeydi, buraxanda səbəbini yazmaq olar",
                "Ödənişin sürüşməsi: iştiraka görə pul alan müəllimlər üçün «Buraxılmış dərs ödənişi sürüşdürür» qeydi, ödəniş tarixi özü keçir",
                "«Ödənildi» düyməsi yeni ödənilmiş dövrü başladır; məşğələlər ehtiyat nüsxəyə daxildir",
            ),
            en = listOf(
                "Extra classes for each child: name, days and time, payment once a month (payment day) or per number of lessons",
                "Attendance: mark each lesson as Attended or Missed, with a reason for a missed one",
                "Payment shift: the option A missed lesson moves the payment, for teachers who charge per visit; the payment date moves by itself",
                "The Paid button starts a new paid period; classes are included in backups",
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
