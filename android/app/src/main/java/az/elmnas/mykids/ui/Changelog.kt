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
            10, "1.1.0", "25.12.2026",
            ru = listOf(
                "Раздел «Школа»: расписание уроков по дням недели и карточка «Завтра» — какие уроки на следующий учебный день и что по ним задано",
                "Домашка: что задали и к какому дню, отметка «Сделано»; срок сам ставится на ближайший урок по предмету",
                "Оценки по предметам и средний балл",
                "Виджет «Занятия сегодня» для главного экрана телефона: все занятия детей на сегодня по времени",
                "В отчёте «Расходы на занятия» можно добавить оплату вручную кнопкой «+», например старые оплаты до 1.0.8, и исправить любую оплату",
            ),
            az = listOf(
                "«Məktəb» bölməsi: həftənin günləri üzrə dərs cədvəli və «Sabah» kartı — növbəti dərs günündə hansı dərslər var və nə tapşırılıb",
                "Ev tapşırığı: nə verilib və hansı günə, «Edilib» qeydi; müddət özü fənn üzrə ən yaxın dərsə qoyulur",
                "Fənlər üzrə qiymətlər və orta bal",
                "Telefonun əsas ekranı üçün «Bu günün məşğələləri» vidceti: uşaqların bu günkü bütün məşğələləri vaxta görə",
                "«Məşğələ xərcləri» hesabatında «+» ilə ödənişi əl ilə əlavə etmək olar, məsələn 1.0.8-dən əvvəlki ödənişləri, və istənilən ödənişi düzəltmək olar",
            ),
            en = listOf(
                "School: a weekly timetable and a Tomorrow card showing the next school day's lessons and what was assigned for them",
                "Homework: what was assigned and for which day, with a Done mark; the due date is set to the next lesson of that subject",
                "Grades by subject with the average",
                "Classes today home screen widget: all your children's classes for today, by time",
                "In Class expenses you can add a payment by hand with +, for example old payments from before 1.0.8, and fix any payment",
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
