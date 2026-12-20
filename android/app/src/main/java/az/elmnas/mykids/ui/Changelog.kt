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
            7, "1.0.7", "20.12.2026",
            ru = listOf(
                "В настройках раздел «Главный экран и меню», как в MyWallet: блоки главной, нижняя панель и кнопки вверху — включить, выключить и расставить по порядку",
                "Выключенные вкладки нижней панели открываются из меню ⋮",
                "Кнопка «Настройки» закреплена: всегда самая правая в верхней панели",
                "Бэкап можно сразу отправить в WhatsApp или Telegram и открыть на другом телефоне (из 1.0.6)",
            ),
            az = listOf(
                "Ayarlarda «Əsas ekran və menyu» bölməsi, MyWallet-dəki kimi: əsas ekranın blokları, aşağı panel və yuxarı düymələr — yandırmaq, söndürmək və sıraya düzmək",
                "Aşağı paneldə söndürülmüş bölmələr ⋮ menyusundan açılır",
                "«Ayarlar» düyməsi bərkidilib: yuxarı paneldə həmişə ən sağdadır",
                "Ehtiyat nüsxəni dərhal WhatsApp və ya Telegram-a göndərib başqa telefonda açmaq olar (1.0.6-dan)",
            ),
            en = listOf(
                "New Home screen and menu section in Settings, like in MyWallet: home blocks, bottom bar and top buttons can be turned on, off and reordered",
                "Tabs turned off in the bottom bar open from the ⋮ menu",
                "The Settings button is pinned: always the rightmost in the top bar",
                "A backup can be sent straight to WhatsApp or Telegram and opened on another phone (from 1.0.6)",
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
