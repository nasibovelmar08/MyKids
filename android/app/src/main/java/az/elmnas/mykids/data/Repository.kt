package az.elmnas.mykids.data

import android.content.Context
import androidx.room.withTransaction
import az.elmnas.mykids.notify.Reminders
import az.elmnas.mykids.util.PhotoStore
import az.elmnas.mykids.widget.NextVaccineWidget
import az.elmnas.mykids.widget.TodayWidget

/** Все изменения данных: после изменений прививок и визитов перестраиваются напоминания и виджет. */
class Repository(private val ctx: Context, val db: KidsDatabase) {

    private suspend fun changed() {
        Reminders.rescheduleAll(ctx)
        NextVaccineWidget.refresh(ctx)
        TodayWidget.refresh(ctx)
    }

    suspend fun addChild(child: Child, withSchedule: Boolean): Long {
        val id = db.withTransaction {
            val id = db.children().insert(child)
            if (withSchedule) db.vaccinations().insertAll(VaccineSchedule.planFor(id, child.birthDay))
            id
        }
        changed()
        return id
    }

    suspend fun updateChild(child: Child) {
        val old = db.children().get(child.id)
        db.withTransaction {
            db.children().update(child)
            if (old != null && old.birthDay != child.birthDay) {
                val list = db.vaccinations().all().filter { it.childId == child.id }
                db.vaccinations().insertAll(VaccineSchedule.shiftPlanned(list, old.birthDay, child.birthDay))
            }
        }
        if (old?.photo != null && old.photo != child.photo) PhotoStore.delete(old.photo)
        changed()
    }

    suspend fun deleteChild(child: Child) {
        val photos = buildList {
            add(child.photo)
            db.visits().all().filter { it.childId == child.id }.forEach { add(it.photo) }
            db.moments().all().filter { it.childId == child.id }.forEach { add(it.photo) }
        }
        val vaccines = db.vaccinations().all().filter { it.childId == child.id }
        val visits = db.visits().all().filter { it.childId == child.id }
        db.children().delete(child)
        vaccines.forEach { Reminders.cancelVaccine(ctx, it.id) }
        visits.forEach { Reminders.cancelVisit(ctx, it.id) }
        photos.forEach { PhotoStore.delete(it) }
        changed()
    }

    suspend fun saveMeasurement(m: Measurement) { db.measurements().upsert(m) }
    suspend fun deleteMeasurement(m: Measurement) { db.measurements().delete(m) }

    suspend fun saveVaccination(v: Vaccination) { db.vaccinations().upsert(v); changed() }
    suspend fun deleteVaccination(v: Vaccination) {
        db.vaccinations().delete(v)
        Reminders.cancelVaccine(ctx, v.id)
        changed()
    }

    suspend fun saveVisit(v: Visit, oldPhoto: String?) {
        db.visits().upsert(v)
        if (oldPhoto != null && oldPhoto != v.photo) PhotoStore.delete(oldPhoto)
        changed()
    }

    suspend fun deleteVisit(v: Visit) {
        db.visits().delete(v)
        Reminders.cancelVisit(ctx, v.id)
        PhotoStore.delete(v.photo)
        changed()
    }

    suspend fun saveIllness(i: Illness) { db.illnesses().upsert(i) }
    suspend fun deleteIllness(i: Illness) { db.illnesses().delete(i) }

    suspend fun saveMoment(m: Moment, oldPhoto: String?) {
        db.moments().upsert(m)
        if (oldPhoto != null && oldPhoto != m.photo) PhotoStore.delete(oldPhoto)
    }

    suspend fun deleteMoment(m: Moment) {
        db.moments().delete(m)
        PhotoStore.delete(m.photo)
    }

    /** После изменений занятий и отметок переставляется напоминание о дне оплаты. */
    private suspend fun payChanged() {
        Reminders.rescheduleAll(ctx)
        TodayWidget.refresh(ctx)
    }

    suspend fun saveActivity(a: Activity) { db.activities().upsert(a); payChanged() }
    suspend fun deleteActivity(a: Activity) {
        db.activities().delete(a) // отметки удаляются каскадом, оплаты остаются в отчёте
        Reminders.cancelPay(ctx, a.id)
        payChanged()
    }

    /** Одна отметка на день: повторная отметка того же дня заменяет прежнюю. */
    suspend fun saveAttendance(a: Attendance) {
        db.withTransaction {
            val same = db.attendance().find(a.activityId, a.day)
            if (same != null && same.id != a.id) db.attendance().delete(same)
            db.attendance().upsert(a)
        }
        payChanged()
    }

    suspend fun deleteAttendance(a: Attendance) { db.attendance().delete(a); payChanged() }

    /**
     * «Оплачено»: новый оплаченный период начинается с даты оплаты,
     * оплата записывается в отчёт по расходам с суммой занятия.
     */
    suspend fun markPaid(a: Activity, day: Long) {
        db.withTransaction {
            db.activities().upsert(a.copy(paidFrom = day))
            if (!a.free) db.payments().insert(Payment(childId = a.childId, activityId = a.id, name = a.name, day = day, amount = a.price))
        }
        payChanged()
    }

    suspend fun deletePayment(p: Payment) { db.payments().delete(p) }

    /** Оплата, добавленная или исправленная вручную в отчёте (например, старые оплаты до 1.0.8). */
    suspend fun savePayment(p: Payment) { db.payments().insert(p) }

    // Школа (1.1.0): расписание уроков, домашка, оценки
    suspend fun saveLesson(l: SchoolLesson) { db.lessons().upsert(l) }
    suspend fun deleteLesson(l: SchoolLesson) { db.lessons().delete(l) }
    suspend fun saveHomework(h: Homework) { db.homework().upsert(h) }
    suspend fun deleteHomework(h: Homework) { db.homework().delete(h) }
    suspend fun saveGrade(g: Grade) { db.grades().upsert(g) }
    suspend fun deleteGrade(g: Grade) { db.grades().delete(g) }
}
