package az.elmnas.mykids.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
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
import az.elmnas.mykids.notify.Reminders
import az.elmnas.mykids.util.PhotoStore
import az.elmnas.mykids.widget.NextVaccineWidget
import az.elmnas.mykids.widget.TodayWidget
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.OutputStream
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Бэкап в один zip-файл: data.json со всеми записями и папка photos/ (как в MedClock). */
object Backup {
    private const val JSON = "data.json"
    private const val PHOTOS = "photos/"
    private const val FORMAT = 1

    data class Result(val children: Int, val records: Int)

    class BadFile : Exception()

    private fun JSONObject.str(k: String): String = optString(k, "")
    private fun JSONObject.strOrNull(k: String): String? = if (!has(k) || isNull(k)) null else getString(k)
    private fun JSONObject.longOrNull(k: String): Long? = if (!has(k) || isNull(k)) null else getLong(k)
    private fun JSONObject.doubleOrNull(k: String): Double? = if (!has(k) || isNull(k)) null else getDouble(k)
    private fun Any?.orNull(): Any = this ?: JSONObject.NULL
    private fun photoName(path: String?): Any = path?.let { File(it).name } ?: JSONObject.NULL

    suspend fun export(ctx: Context, uri: Uri): Result =
        ctx.contentResolver.openOutputStream(uri, "wt")?.use { write(ctx, it) } ?: throw BadFile()

    /** Готовый файл для «Поделиться» (WhatsApp, Telegram, почта): cache/shared/MyKids_<дата>.zip. */
    suspend fun exportForShare(ctx: Context): File {
        val dir = File(ctx.cacheDir, "shared").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, "MyKids_${LocalDate.now()}.zip")
        file.outputStream().use { write(ctx, it) }
        return file
    }

    private suspend fun write(ctx: Context, out: OutputStream): Result {
        val db = (ctx.applicationContext as KidsApp).db
        val children = db.children().all()
        val ms = db.measurements().all()
        val vs = db.vaccinations().all()
        val visits = db.visits().all()
        val ills = db.illnesses().all()
        val moments = db.moments().all()
        val acts = db.activities().all()
        val marks = db.attendance().all()
        val pays = db.payments().all()
        val lessons = db.lessons().all()
        val hws = db.homework().all()
        val grades = db.grades().all()

        val root = JSONObject()
        root.put("format", FORMAT)
        root.put("app", "MyKids")
        root.put("createdAt", System.currentTimeMillis())
        root.put("children", JSONArray(children.map {
            JSONObject().put("id", it.id).put("name", it.name).put("birthDay", it.birthDay).put("sex", it.sex)
                .put("photo", photoName(it.photo)).put("createdAt", it.createdAt)
        }))
        root.put("measurements", JSONArray(ms.map {
            JSONObject().put("id", it.id).put("childId", it.childId).put("day", it.day)
                .put("heightCm", it.heightCm.orNull()).put("weightKg", it.weightKg.orNull())
                .put("headCm", it.headCm.orNull()).put("note", it.note)
                .put("shoeSize", it.shoeSize).put("clothesSize", it.clothesSize)
        }))
        root.put("vaccinations", JSONArray(vs.map {
            JSONObject().put("id", it.id).put("childId", it.childId).put("code", it.code).put("title", it.title)
                .put("dose", it.dose).put("plannedDay", it.plannedDay.orNull()).put("doneDay", it.doneDay.orNull())
                .put("batch", it.batch).put("place", it.place).put("reaction", it.reaction).put("note", it.note)
        }))
        root.put("visits", JSONArray(visits.map {
            JSONObject().put("id", it.id).put("childId", it.childId).put("time", it.time).put("doctor", it.doctor)
                .put("specialty", it.specialty).put("reason", it.reason).put("result", it.result)
                .put("photo", photoName(it.photo)).put("remindMinutes", it.remindMinutes)
        }))
        root.put("illnesses", JSONArray(ills.map {
            JSONObject().put("id", it.id).put("childId", it.childId).put("name", it.name).put("startDay", it.startDay)
                .put("endDay", it.endDay.orNull()).put("maxTemp", it.maxTemp.orNull())
                .put("medicines", it.medicines).put("note", it.note)
        }))
        root.put("moments", JSONArray(moments.map {
            JSONObject().put("id", it.id).put("childId", it.childId).put("day", it.day).put("title", it.title)
                .put("note", it.note).put("photo", photoName(it.photo))
        }))
        root.put("activities", JSONArray(acts.map {
            JSONObject().put("id", it.id).put("childId", it.childId).put("name", it.name).put("days", it.days)
                .put("minuteOfDay", it.minuteOfDay).put("payType", it.payType).put("payDay", it.payDay)
                .put("lessons", it.lessons).put("shiftOnMiss", it.shiftOnMiss).put("paidFrom", it.paidFrom)
                .put("times", it.times).put("price", it.price.orNull()).put("free", it.free)
        }))
        root.put("attendance", JSONArray(marks.map {
            JSONObject().put("id", it.id).put("activityId", it.activityId).put("day", it.day)
                .put("attended", it.attended).put("comment", it.comment)
        }))
        root.put("payments", JSONArray(pays.map {
            JSONObject().put("id", it.id).put("childId", it.childId).put("activityId", it.activityId)
                .put("name", it.name).put("day", it.day).put("amount", it.amount.orNull())
        }))
        root.put("schoolLessons", JSONArray(lessons.map {
            JSONObject().put("id", it.id).put("childId", it.childId).put("dayOfWeek", it.dayOfWeek).put("number", it.number)
                .put("subject", it.subject).put("startMinute", it.startMinute.orNull()).put("endMinute", it.endMinute.orNull())
                .put("note", it.note)
        }))
        root.put("homework", JSONArray(hws.map {
            JSONObject().put("id", it.id).put("childId", it.childId).put("subject", it.subject).put("dueDay", it.dueDay)
                .put("text", it.text).put("done", it.done)
        }))
        root.put("grades", JSONArray(grades.map {
            JSONObject().put("id", it.id).put("childId", it.childId).put("subject", it.subject).put("day", it.day)
                .put("value", it.value).put("note", it.note)
        }))

        val photos = (children.map { it.photo } + visits.map { it.photo } + moments.map { it.photo })
            .filterNotNull().map(::File).filter { it.exists() }

        val zip = ZipOutputStream(out.buffered())
        zip.putNextEntry(ZipEntry(JSON))
        zip.write(root.toString().toByteArray(Charsets.UTF_8))
        zip.closeEntry()
        for (f in photos) {
            zip.putNextEntry(ZipEntry(PHOTOS + f.name))
            f.inputStream().use { it.copyTo(zip) }
            zip.closeEntry()
        }
        zip.finish()
        zip.flush()
        return Result(children.size, ms.size + vs.size + visits.size + ills.size + moments.size + acts.size + marks.size + pays.size + lessons.size + hws.size + grades.size)
    }

    /** Заменяет все данные содержимым бэкапа. */
    suspend fun restore(ctx: Context, uri: Uri): Result {
        val app = ctx.applicationContext as KidsApp
        val photoDir = PhotoStore.dir(ctx)
        val tmpDir = File(ctx.cacheDir, "restore").apply { deleteRecursively(); mkdirs() }
        // Сначала копия во временный файл: так файл из WhatsApp, Telegram или облака читается целиком
        val input = File(ctx.cacheDir, "restore-input.bin")
        try {
            ctx.contentResolver.openInputStream(uri)?.use { src -> input.outputStream().use { src.copyTo(it) } } ?: throw BadFile()
            val json = readArchive(input, tmpDir)
            val root = runCatching { JSONObject(json ?: throw BadFile()) }.getOrElse { throw BadFile() }
            if (!isOurs(root)) throw BadFile()
            return restoreJson(ctx, app, root, photoDir, tmpDir)
        } finally {
            input.delete()
            tmpDir.deleteRecursively()
        }
    }

    /** Бэкап MyKids: метка «MyKids» или (на случай правки файла) дети и прививки на месте. */
    private fun isOurs(root: JSONObject): Boolean =
        root.optString("app").equals("MyKids", ignoreCase = true) ||
            (root.has("children") && root.has("vaccinations"))

    /**
     * Достаёт data.json и фото. Zip читается по оглавлению (ZipFile) — так открываются и архивы,
     * пересобранные другими программами; если это не zip — пробуем как сам data.json.
     */
    private fun readArchive(file: File, tmpDir: File): String? {
        fun savePhoto(entryName: String, copy: (OutputStream) -> Unit) {
            val name = File(entryName).name
            if (name.isNotBlank() && !name.contains("..")) File(tmpDir, name).outputStream().use(copy)
        }
        fun isJson(n: String) = n == JSON || n.endsWith("/$JSON")
        fun isPhoto(n: String) = n.startsWith(PHOTOS) || n.contains("/$PHOTOS")
        val fromZipFile = runCatching {
            var json: String? = null
            ZipFile(file).use { zf ->
                for (e in zf.entries()) {
                    if (e.isDirectory) continue
                    when {
                        isJson(e.name) -> json = zf.getInputStream(e).use { it.readBytes().toString(Charsets.UTF_8) }
                        isPhoto(e.name) -> savePhoto(e.name) { out -> zf.getInputStream(e).use { it.copyTo(out) } }
                    }
                }
            }
            json
        }
        fromZipFile.getOrNull()?.let { return it }
        // Запасной путь: поток zip без оглавления
        val fromStream = runCatching {
            var json: String? = null
            ZipInputStream(file.inputStream().buffered()).use { zip ->
                while (true) {
                    val e = zip.nextEntry ?: break
                    if (e.isDirectory) continue
                    when {
                        isJson(e.name) -> json = zip.readBytes().toString(Charsets.UTF_8)
                        isPhoto(e.name) -> savePhoto(e.name) { zip.copyTo(it) }
                    }
                }
            }
            json
        }
        fromStream.getOrNull()?.let { return it }
        // Не архив: может быть сам data.json
        val text = runCatching { file.readText(Charsets.UTF_8).trimStart('\uFEFF', ' ', '\n', '\r', '\t') }.getOrNull()
        return text?.takeIf { it.startsWith("{") }
    }

    private suspend fun restoreJson(ctx: Context, app: KidsApp, root: JSONObject, photoDir: File, tmpDir: File): Result {
        fun photo(o: JSONObject): String? {
            val n = o.strOrNull("photo") ?: return null
            val f = File(photoDir, n)
            return if (File(tmpDir, n).exists() || f.exists()) f.absolutePath else null
        }

        fun arr(k: String): List<JSONObject> {
            val a = root.optJSONArray(k) ?: return emptyList()
            return (0 until a.length()).map { a.getJSONObject(it) }
        }

        val children = arr("children").map {
            Child(it.getLong("id"), it.str("name"), it.getLong("birthDay"), it.optInt("sex"), photo(it), it.optLong("createdAt"))
        }
        val ms = arr("measurements").map {
            Measurement(it.getLong("id"), it.getLong("childId"), it.getLong("day"), it.doubleOrNull("heightCm"),
                it.doubleOrNull("weightKg"), it.doubleOrNull("headCm"), it.str("note"),
                // Размеров нет в бэкапах до 1.0.9 — тогда пусто
                it.str("shoeSize"), it.str("clothesSize"))
        }
        val vs = arr("vaccinations").map {
            Vaccination(it.getLong("id"), it.getLong("childId"), it.str("code"), it.str("title"), it.optInt("dose"),
                it.longOrNull("plannedDay"), it.longOrNull("doneDay"), it.str("batch"), it.str("place"),
                it.str("reaction"), it.str("note"))
        }
        val visits = arr("visits").map {
            Visit(it.getLong("id"), it.getLong("childId"), it.getLong("time"), it.str("doctor"), it.str("specialty"),
                it.str("reason"), it.str("result"), photo(it), it.optInt("remindMinutes"))
        }
        val ills = arr("illnesses").map {
            Illness(it.getLong("id"), it.getLong("childId"), it.str("name"), it.getLong("startDay"),
                it.longOrNull("endDay"), it.doubleOrNull("maxTemp"), it.str("medicines"), it.str("note"))
        }
        val moments = arr("moments").map {
            Moment(it.getLong("id"), it.getLong("childId"), it.getLong("day"), it.str("title"), it.str("note"), photo(it))
        }
        // Занятий нет в бэкапах до 1.0.4 — тогда списки пустые
        val acts = arr("activities").map {
            Activity(
                id = it.getLong("id"), childId = it.getLong("childId"), name = it.str("name"), days = it.optInt("days"),
                minuteOfDay = it.optInt("minuteOfDay", 17 * 60), payType = it.optInt("payType"), payDay = it.optInt("payDay", 1),
                lessons = it.optInt("lessons", 8), shiftOnMiss = it.optBoolean("shiftOnMiss"), paidFrom = it.getLong("paidFrom"),
                times = it.str("times"), price = it.doubleOrNull("price"), free = it.optBoolean("free"),
            )
        }
        val marks = arr("attendance").map {
            Attendance(it.getLong("id"), it.getLong("activityId"), it.getLong("day"), it.optBoolean("attended", true), it.str("comment"))
        }
        // Оплат нет в бэкапах до 1.0.8
        val pays = arr("payments").map {
            Payment(it.getLong("id"), it.getLong("childId"), it.optLong("activityId"), it.str("name"), it.getLong("day"), it.doubleOrNull("amount"))
        }

        // Школы нет в бэкапах до 1.1.0
        val lessons = arr("schoolLessons").map {
            SchoolLesson(
                it.getLong("id"), it.getLong("childId"), it.optInt("dayOfWeek", 1), it.optInt("number", 1), it.str("subject"),
                it.longOrNull("startMinute")?.toInt(), it.longOrNull("endMinute")?.toInt(), it.str("note"),
            )
        }
        val hws = arr("homework").map {
            Homework(it.getLong("id"), it.getLong("childId"), it.str("subject"), it.getLong("dueDay"), it.str("text"), it.optBoolean("done"))
        }
        val grades = arr("grades").map {
            Grade(it.getLong("id"), it.getLong("childId"), it.str("subject"), it.getLong("day"), it.str("value"), it.str("note"))
        }

        val db = app.db
        // Старые будильники снимаем до замены данных
        db.vaccinations().all().forEach { Reminders.cancelVaccine(ctx, it.id) }
        db.visits().all().forEach { Reminders.cancelVisit(ctx, it.id) }
        db.activities().all().forEach { Reminders.cancelPay(ctx, it.id) }
        db.withTransaction {
            db.children().clear() // каскадом удаляет все записи детей
            db.children().insertAll(children)
            db.measurements().insertAll(ms)
            db.vaccinations().insertAll(vs)
            db.visits().insertAll(visits)
            db.illnesses().insertAll(ills)
            db.moments().insertAll(moments)
            db.activities().insertAll(acts)
            db.attendance().insertAll(marks)
            db.payments().insertAll(pays)
            db.lessons().insertAll(lessons)
            db.homework().insertAll(hws)
            db.grades().insertAll(grades)
        }
        // Данные уже на месте: ошибки дальше (фото, будильники, виджет) не отменяют восстановление
        runCatching {
            photoDir.listFiles()?.forEach { it.delete() }
            tmpDir.listFiles()?.forEach { f -> f.copyTo(File(photoDir, f.name), overwrite = true) }
        }

        if (children.none { it.id == app.settings.current.selectedChildId }) {
            app.settings.selectChild(children.firstOrNull()?.id ?: 0)
        }
        runCatching { Reminders.rescheduleAll(ctx) }
        runCatching { NextVaccineWidget.refresh(ctx) }
        runCatching { TodayWidget.refresh(ctx) }
        return Result(children.size, ms.size + vs.size + visits.size + ills.size + moments.size + acts.size + marks.size + pays.size + lessons.size + hws.size + grades.size)
    }
}
