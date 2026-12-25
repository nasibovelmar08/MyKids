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
import az.elmnas.mykids.data.ActivityPlan
import az.elmnas.mykids.ui.MainActivity
import az.elmnas.mykids.ui.dayShort
import az.elmnas.mykids.util.Lang
import az.elmnas.mykids.util.Texts
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Виджет «Занятия сегодня» (1.1.0): доп. занятия всех детей на сегодня по времени.
 * Обновляется при изменении занятий и сам раз в 30 минут — так после полуночи показывает уже новый день.
 */
class TodayWidget : AppWidgetProvider() {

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
        private const val MAX_LINES = 6

        fun refresh(context: Context) {
            val app = context.applicationContext
            val ids = AppWidgetManager.getInstance(app).getAppWidgetIds(ComponentName(app, TodayWidget::class.java))
            if (ids.isEmpty()) return
            app.sendBroadcast(
                Intent(app, TodayWidget::class.java)
                    .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids),
            )
        }

        private fun hm(m: Int) = "%02d:%02d".format(m / 60, m % 60)

        private suspend fun build(ctx: Context): RemoteViews {
            val app = ctx as KidsApp
            val c = Lang.wrap(ctx)
            val children = app.db.children().all().associateBy { it.id }
            val today = LocalDate.now().toEpochDay()
            val list = ActivityPlan.onDay(app.db.activities().all().filter { it.childId in children }, today)
            val v = RemoteViews(ctx.packageName, R.layout.widget_today)
            val dow = LocalDate.ofEpochDay(today).dayOfWeek
            v.setTextViewText(R.id.wt_label, c.getString(R.string.widget_today_title) + " · " + dayShort(c, dow) + ", " + Texts.date(c, today))
            val text = if (list.isEmpty()) {
                c.getString(R.string.widget_today_none)
            } else {
                val lines = list.take(MAX_LINES).map { (a, slot) ->
                    val who = if (children.size > 1) " · " + (children[a.childId]?.name ?: "") else ""
                    hm(slot.start) + "–" + hm(slot.end) + "  " + a.name + who
                }
                val more = list.size - MAX_LINES
                (if (more > 0) lines + c.getString(R.string.widget_today_more, more) else lines).joinToString("\n")
            }
            v.setTextViewText(R.id.wt_list, text)
            val open = PendingIntent.getActivity(
                ctx, 1, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            v.setOnClickPendingIntent(R.id.wt_root, open)
            return v
        }
    }
}
