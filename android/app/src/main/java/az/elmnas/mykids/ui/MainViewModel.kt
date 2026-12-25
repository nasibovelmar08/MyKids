package az.elmnas.mykids.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import az.elmnas.mykids.KidsApp
import az.elmnas.mykids.data.Activity
import az.elmnas.mykids.data.Attendance
import az.elmnas.mykids.data.Child
import az.elmnas.mykids.data.Grade
import az.elmnas.mykids.data.Homework
import az.elmnas.mykids.data.Illness
import az.elmnas.mykids.data.Measurement
import az.elmnas.mykids.data.Moment
import az.elmnas.mykids.data.Payment
import az.elmnas.mykids.data.SchoolLesson
import az.elmnas.mykids.data.Vaccination
import az.elmnas.mykids.data.Visit
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as KidsApp
    private val repo = app.repository
    private val db = app.db
    val settings = app.settings

    /** null — список ещё загружается. */
    val children: StateFlow<List<Child>?> = db.children().observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Выбранный ребёнок: сохранённый в настройках или первый в списке. */
    val child: StateFlow<Child?> = combine(children, settings.flow) { list, s ->
        list?.firstOrNull { it.id == s.selectedChildId } ?: list?.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private fun <T> perChild(source: (Long) -> Flow<List<T>>): StateFlow<List<T>> =
        child.map { it?.id }.flatMapLatest { id -> if (id == null) flowOf(emptyList()) else source(id) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val measurements = perChild { db.measurements().observe(it) }
    val vaccinations = perChild { db.vaccinations().observe(it) }
    val visits = perChild { db.visits().observe(it) }
    val illnesses = perChild { db.illnesses().observe(it) }
    val moments = perChild { db.moments().observe(it) }
    val activities = perChild { db.activities().observe(it) }
    val attendance = perChild { db.attendance().observeForChild(it) }
    val lessons = perChild { db.lessons().observe(it) }
    val homework = perChild { db.homework().observe(it) }
    val grades = perChild { db.grades().observe(it) }

    /** Все оплаты всех детей — для отчёта по расходам. */
    val payments: StateFlow<List<Payment>> = db.payments().observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun select(c: Child) = settings.selectChild(c.id)

    fun addChild(c: Child, withSchedule: Boolean) = viewModelScope.launch {
        val id = repo.addChild(c, withSchedule)
        settings.selectChild(id)
    }

    fun updateChild(c: Child) = viewModelScope.launch { repo.updateChild(c) }
    fun deleteChild(c: Child) = viewModelScope.launch { repo.deleteChild(c) }

    fun save(m: Measurement) = viewModelScope.launch { repo.saveMeasurement(m) }
    fun delete(m: Measurement) = viewModelScope.launch { repo.deleteMeasurement(m) }

    fun save(v: Vaccination) = viewModelScope.launch { repo.saveVaccination(v) }
    fun delete(v: Vaccination) = viewModelScope.launch { repo.deleteVaccination(v) }

    fun save(v: Visit, oldPhoto: String?) = viewModelScope.launch { repo.saveVisit(v, oldPhoto) }
    fun delete(v: Visit) = viewModelScope.launch { repo.deleteVisit(v) }

    fun save(i: Illness) = viewModelScope.launch { repo.saveIllness(i) }
    fun delete(i: Illness) = viewModelScope.launch { repo.deleteIllness(i) }

    fun save(m: Moment, oldPhoto: String?) = viewModelScope.launch { repo.saveMoment(m, oldPhoto) }
    fun delete(m: Moment) = viewModelScope.launch { repo.deleteMoment(m) }

    fun save(a: Activity) = viewModelScope.launch { repo.saveActivity(a) }
    fun delete(a: Activity) = viewModelScope.launch { repo.deleteActivity(a) }
    fun markPaid(a: Activity, day: Long) = viewModelScope.launch { repo.markPaid(a, day) }
    fun delete(p: Payment) = viewModelScope.launch { repo.deletePayment(p) }
    fun save(p: Payment) = viewModelScope.launch { repo.savePayment(p) }

    fun save(l: SchoolLesson) = viewModelScope.launch { repo.saveLesson(l) }
    fun delete(l: SchoolLesson) = viewModelScope.launch { repo.deleteLesson(l) }
    fun save(h: Homework) = viewModelScope.launch { repo.saveHomework(h) }
    fun delete(h: Homework) = viewModelScope.launch { repo.deleteHomework(h) }
    fun save(g: Grade) = viewModelScope.launch { repo.saveGrade(g) }
    fun delete(g: Grade) = viewModelScope.launch { repo.deleteGrade(g) }

    fun save(a: Attendance) = viewModelScope.launch { repo.saveAttendance(a) }
    fun delete(a: Attendance) = viewModelScope.launch { repo.deleteAttendance(a) }

    /** Удаление из меню долгого нажатия. */
    fun delete(e: Editor) {
        when (e) {
            is Editor.ChildE -> e.child?.let { deleteChild(it) }
            is Editor.MeasurementE -> e.m?.let { delete(it) }
            is Editor.VaccineE -> e.v?.let { delete(it) }
            is Editor.VisitE -> e.v?.let { delete(it) }
            is Editor.IllnessE -> e.i?.let { delete(it) }
            is Editor.MomentE -> e.m?.let { delete(it) }
            is Editor.ActivityE -> e.a?.let { delete(it) }
            is Editor.AttendanceE -> e.m?.let { delete(it) }
            is Editor.LessonE -> e.l?.let { delete(it) }
            is Editor.HomeworkE -> e.h?.let { delete(it) }
            is Editor.GradeE -> e.g?.let { delete(it) }
            is Editor.PaymentE -> e.p?.let { delete(it) }
        }
    }
}
