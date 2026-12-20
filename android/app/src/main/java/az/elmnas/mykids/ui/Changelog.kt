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
            6, "1.0.6", "20.12.2026",
            ru = listOf(
                "Бэкап: новая кнопка «Отправить бэкап» — файл сразу уходит в WhatsApp, Telegram или почту, как в MyWallet",
                "Полученный бэкап можно открыть прямо из WhatsApp или Telegram: «Открыть в MyKids» или «Поделиться → MyKids»",
                "Восстановление на другом телефоне стало надёжнее, а при ошибке видна её причина",
                "Занятия: своё время начала и конца для каждого дня, сумма оплаты и бесплатные занятия (из 1.0.5)",
            ),
            az = listOf(
                "Ehtiyat nüsxə: yeni «Ehtiyat nüsxəni göndər» düyməsi — fayl dərhal WhatsApp, Telegram və ya poçta gedir, MyWallet-dəki kimi",
                "Alınmış ehtiyat nüsxəni birbaşa WhatsApp və ya Telegram-dan açmaq olar: «MyKids-də aç» və ya «Paylaş → MyKids»",
                "Başqa telefonda bərpa daha etibarlıdır, xəta olanda onun səbəbi görünür",
                "Məşğələlər: hər gün üçün ayrıca başlanğıc və bitmə vaxtı, ödəniş məbləği və pulsuz məşğələlər (1.0.5-dən)",
            ),
            en = listOf(
                "Backup: new Send backup button sends the file straight to WhatsApp, Telegram or email, like in MyWallet",
                "A received backup opens right from WhatsApp or Telegram: Open with MyKids or Share to MyKids",
                "Restoring on another phone is more reliable, and an error now shows its reason",
                "Classes: own start and end time for each day, payment amount and free classes (from 1.0.5)",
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
