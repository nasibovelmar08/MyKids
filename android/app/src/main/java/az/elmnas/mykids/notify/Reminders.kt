package az.elmnas.mykids.notify

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import az.elmnas.mykids.KidsApp
import az.elmnas.mykids.R
import az.elmnas.mykids.data.ActivityPlan
import az.elmnas.mykids.ui.MainActivity
import az.elmnas.mykids.util.Lang
import az.elmnas.mykids.util.Texts
import az.elmnas.mykids.widget.NextVaccineWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

/**
 * Напоминания о прививках (накануне в выбранный час), визитах (за N минут)
 * и дне оплаты доп. занятий (в день оплаты в тот же час, что и о прививках).
 * Как в MedClock: AlarmManager.setAlarmClock — точно и не откладывается режимом Doze.
 * После перезагрузки телефона будильники пропадают — их заново ставит [BootReceiver].
 */
object Reminders {
    private const val CHANNEL = "reminders"
    const val ACTION_VACCINE = "az.elmnas.mykids.VACCINE"
    const val ACTION_VISIT = "az.elmnas.mykids.VISIT"
    const val ACTION_PAY = "az.elmnas.mykids.PAY"
    const val EXTRA_ID = "id"

    private fun am(ctx: Context) = ctx.getSystemService(AlarmManager::class.java)

    fun createChannel(ctx: Context) {
        val c = Lang.wrap(ctx)
        val ch = NotificationChannel(CHANNEL, c.getString(R.string.notif_channel), NotificationManager.IMPORTANCE_HIGH)
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }

    fun canExact(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am(ctx).canScheduleExactAlarms()

    private fun setAlarm(ctx: Context, at: Long, pi: PendingIntent) {
        if (canExact(ctx)) {
            val show = PendingIntent.getActivity(
                ctx, 0, Intent(ctx, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            am(ctx).setAlarmClock(AlarmManager.AlarmClockInfo(at, show), pi)
        } else {
            am(ctx).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    private fun pi(ctx: Context, action: String, id: Long, flags: Int): PendingIntent? {
        val intent = Intent(ctx, ReminderReceiver::class.java).setAction(action).putExtra(EXTRA_ID, id)
        return PendingIntent.getBroadcast(ctx, id.toInt(), intent, flags or PendingIntent.FLAG_IMMUTABLE)
    }

    fun cancelVaccine(ctx: Context, id: Long) {
        pi(ctx, ACTION_VACCINE, id, PendingIntent.FLAG_NO_CREATE)?.let { am(ctx).cancel(it); it.cancel() }
    }

    fun cancelVisit(ctx: Context, id: Long) {
        pi(ctx, ACTION_VISIT, id, PendingIntent.FLAG_NO_CREATE)?.let { am(ctx).cancel(it); it.cancel() }
    }

    fun cancelPay(ctx: Context, id: Long) {
        pi(ctx, ACTION_PAY, id, PendingIntent.FLAG_NO_CREATE)?.let { am(ctx).cancel(it); it.cancel() }
    }

    /** Время напоминания об оплате: в сам день оплаты в [hour]:00. */
    fun payAlarmTime(payDay: Long, hour: Int, zone: ZoneId = ZoneId.systemDefault()): Long =
        LocalDate.ofEpochDay(payDay).atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

    /** Время напоминания о прививке: накануне плановой даты в [hour]:00. */
    fun vaccineAlarmTime(plannedDay: Long, hour: Int, zone: ZoneId = ZoneId.systemDefault()): Long =
        LocalDate.ofEpochDay(plannedDay - 1).atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

    /** Пересоздаёт все будущие напоминания по данным базы. */
    suspend fun rescheduleAll(ctx: Context) {
        val app = ctx.applicationContext as KidsApp
        val now = System.currentTimeMillis()
        val hour = app.settings.current.remindHour
        for (v in app.db.vaccinations().all()) {
            cancelVaccine(ctx, v.id)
            val planned = v.plannedDay ?: continue
            if (v.doneDay != null) continue
            val at = vaccineAlarmTime(planned, hour)
            if (at > now) pi(ctx, ACTION_VACCINE, v.id, PendingIntent.FLAG_UPDATE_CURRENT)?.let { setAlarm(ctx, at, it) }
        }
        for (v in app.db.visits().all()) {
            cancelVisit(ctx, v.id)
            if (v.remindMinutes <= 0) continue
            val at = v.time - v.remindMinutes * 60_000L
            if (at > now) pi(ctx, ACTION_VISIT, v.id, PendingIntent.FLAG_UPDATE_CURRENT)?.let { setAlarm(ctx, at, it) }
        }
        // Оплата занятий: бесплатные без напоминания; дата пересчитывается с учётом пропусков
        val marks = app.db.attendance().all()
        val today = LocalDate.now().toEpochDay()
        for (a in app.db.activities().all()) {
            cancelPay(ctx, a.id)
            if (a.free) continue
            val day = ActivityPlan.due(a, marks, today).day ?: continue
            val at = payAlarmTime(day, hour)
            if (at > now) pi(ctx, ACTION_PAY, a.id, PendingIntent.FLAG_UPDATE_CURRENT)?.let { setAlarm(ctx, at, it) }
        }
    }

    private fun notify(ctx: Context, id: Int, title: String, text: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val open = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_kids)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(ctx).notify(id, n)
    }

    suspend fun onVaccine(ctx: Context, id: Long) {
        val app = ctx.applicationContext as KidsApp
        val v = app.db.vaccinations().get(id) ?: return
        if (v.doneDay != null || v.plannedDay == null) return
        val child = app.db.children().get(v.childId) ?: return
        val c = Lang.wrap(ctx)
        notify(
            ctx, 100_000 + id.toInt(),
            c.getString(R.string.notif_vaccine_title, child.name),
            c.getString(R.string.notif_vaccine_text, Texts.vaccineFull(c, v), Texts.date(c, v.plannedDay)),
        )
        NextVaccineWidget.refresh(ctx)
    }

    suspend fun onPay(ctx: Context, id: Long) {
        val app = ctx.applicationContext as KidsApp
        val a = app.db.activities().get(id) ?: return
        if (a.free) return
        val today = LocalDate.now().toEpochDay()
        // Оплату могли отметить или сдвинуть пропуском после того, как поставили напоминание
        if (ActivityPlan.due(a, app.db.attendance().all(), today).day != today) {
            rescheduleAll(ctx)
            return
        }
        val child = app.db.children().get(a.childId) ?: return
        val c = Lang.wrap(ctx)
        val text = a.price?.let { c.getString(R.string.notif_pay_text, a.name, Texts.number(c, it, 2)) } ?: a.name
        notify(ctx, 300_000 + id.toInt(), c.getString(R.string.notif_pay_title, child.name), text)
    }

    suspend fun onVisit(ctx: Context, id: Long) {
        val app = ctx.applicationContext as KidsApp
        val v = app.db.visits().get(id) ?: return
        val child = app.db.children().get(v.childId) ?: return
        val c = Lang.wrap(ctx)
        val who = listOf(v.specialty, v.doctor).filter { it.isNotBlank() }.joinToString(", ")
            .ifBlank { c.getString(R.string.visit_default) }
        notify(
            ctx, 200_000 + id.toInt(),
            c.getString(R.string.notif_visit_title, child.name),
            c.getString(R.string.notif_visit_text, who, Texts.dateTime(c, v.time)),
        )
    }
}

private fun BroadcastReceiver.runAsync(block: suspend () -> Unit) {
    val pending = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
        try {
            block()
        } finally {
            pending.finish()
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val ctx = context.applicationContext
        val id = intent.getLongExtra(Reminders.EXTRA_ID, -1)
        runAsync {
            when (intent.action) {
                Reminders.ACTION_VACCINE -> Reminders.onVaccine(ctx, id)
                Reminders.ACTION_VISIT -> Reminders.onVisit(ctx, id)
                Reminders.ACTION_PAY -> Reminders.onPay(ctx, id)
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val ctx = context.applicationContext
        runAsync {
            Reminders.rescheduleAll(ctx)
            NextVaccineWidget.refresh(ctx)
            az.elmnas.mykids.widget.TodayWidget.refresh(ctx)
        }
    }
}
