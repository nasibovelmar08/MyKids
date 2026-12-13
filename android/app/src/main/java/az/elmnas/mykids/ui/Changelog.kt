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
            1, "1.0.1", "13.12.2026",
            ru = listOf(
                "Вкладки листаются свайпом влево-вправо, «Назад» возвращает на Главную",
                "Верхняя панель с меню «⋮»: врачи, болезни, PDF для врача, бэкап, настройки",
                "Долгое нажатие на запись — меню «Изменить / Удалить»",
                "Смахните синюю карточку на Главной, чтобы переключить ребёнка",
                "Настройки как в MyWallet: разделы, выбор языка и темы в окне, защита с задержкой блокировки",
                "Смена и выключение PIN — только после ввода текущего PIN",
                "Лёгкая вибрация при сохранении и удалении",
            ),
            az = listOf(
                "Tablar sağa-sola sürüşdürməklə dəyişir, «Geri» Əsas ekrana qaytarır",
                "«⋮» menyusu ilə yuxarı panel: həkimlər, xəstəliklər, həkim üçün PDF, ehtiyat nüsxə, ayarlar",
                "Qeydə uzun basma — «Redaktə et / Sil» menyusu",
                "Uşağı dəyişmək üçün Əsas ekrandakı mavi kartı sürüşdürün",
                "MyWallet kimi ayarlar: bölmələr, dil və mövzu seçimi pəncərədə, bağlanma gecikməsi ilə qoruma",
                "PIN-i dəyişmək və söndürmək — yalnız cari PIN daxil edildikdən sonra",
                "Yadda saxlayanda və siləndə yüngül vibrasiya",
            ),
            en = listOf(
                "Swipe left and right between tabs, Back returns to Home",
                "Top bar with a ⋮ menu: doctors, illnesses, PDF for the doctor, backup, settings",
                "Long-press a record for Edit / Delete",
                "Swipe the blue card on Home to switch child",
                "Settings like in MyWallet: sections, language and theme in a dialog, security with lock delay",
                "Changing or turning off the PIN asks for the current PIN",
                "Light vibration on save and delete",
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
