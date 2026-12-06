package az.elmnas.mykids.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import az.elmnas.mykids.KidsApp
import az.elmnas.mykids.R
import az.elmnas.mykids.data.VaccineStatus
import az.elmnas.mykids.ui.MainActivity
import az.elmnas.mykids.util.Lang
import az.elmnas.mykids.util.Texts
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Виджет «Следующая прививка»: ближайшая прививка среди всех детей. */
class NextVaccineWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        scope.launch {
            try {
                val views = build(context.applicationContext)
                ids.forEach { manager.updateAppWidget(it, views) }
            } catch (_: Exception) {
                // обновится в следующий раз
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun refresh(context: Context) {
            val app = context.applicationContext
            val ids = AppWidgetManager.getInstance(app).getAppWidgetIds(ComponentName(app, NextVaccineWidget::class.java))
            if (ids.isEmpty()) return
            app.sendBroadcast(
                Intent(app, NextVaccineWidget::class.java)
                    .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids),
            )
        }

        private suspend fun build(ctx: Context): RemoteViews {
            val app = ctx as KidsApp
            val c = Lang.wrap(ctx)
            val children = app.db.children().all().associateBy { it.id }
            val next = VaccineStatus.next(app.db.vaccinations().all().filter { it.childId in children })
            val v = RemoteViews(ctx.packageName, R.layout.widget_next)
            v.setTextViewText(R.id.w_label, c.getString(R.string.widget_title))
            if (next == null) {
                v.setTextViewText(R.id.w_when, "—")
                v.setTextViewText(R.id.w_name, c.getString(R.string.widget_none))
                v.setTextViewText(R.id.w_child, "")
            } else {
                val today = LocalDate.now().toEpochDay()
                v.setTextViewText(R.id.w_when, Texts.inDays(c, next.plannedDay!! - today))
                v.setTextViewText(R.id.w_name, Texts.vaccineFull(c, next))
                v.setTextViewText(R.id.w_child, children[next.childId]?.name + " · " + Texts.date(c, next.plannedDay))
            }
            val open = PendingIntent.getActivity(
                ctx, 0, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            v.setOnClickPendingIntent(R.id.w_root, open)
            return v
        }
    }
}
