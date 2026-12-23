package az.elmnas.mykids.report

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import az.elmnas.mykids.KidsApp
import az.elmnas.mykids.R
import az.elmnas.mykids.data.Child
import az.elmnas.mykids.data.Growth
import az.elmnas.mykids.data.VaccineState
import az.elmnas.mykids.data.VaccineStatus
import az.elmnas.mykids.util.Texts
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** PDF A4 для врача: данные ребёнка, рост и вес, прививки, визиты, болезни (по образцу MedClock). */
object ReportPdf {
    private const val W = 595
    private const val H = 842
    private const val M = 40f

    private class Writer(val doc: PdfDocument, val ctx: Context) {
        private var pageNo = 0
        private var page: PdfDocument.Page? = null
        var y = 0f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        fun newPage() {
            page?.let { doc.finishPage(it) }
            pageNo++
            page = doc.startPage(PdfDocument.PageInfo.Builder(W, H, pageNo).create())
            y = M
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 8f; color = Color.GRAY }
            page!!.canvas.drawText(ctx.getString(R.string.pdf_page, pageNo), M, H - 20f, p)
        }

        fun finish() {
            page?.let { doc.finishPage(it) }
            page = null
        }

        private fun wrap(text: String, maxWidth: Float): List<String> {
            val lines = mutableListOf<String>()
            for (para in text.split("\n")) {
                var current = ""
                for (word in para.split(" ")) {
                    val candidate = if (current.isEmpty()) word else "$current $word"
                    if (paint.measureText(candidate) <= maxWidth || current.isEmpty()) current = candidate
                    else {
                        lines += current
                        current = word
                    }
                }
                lines += current
            }
            return lines
        }

        fun text(s: String, size: Float = 10f, bold: Boolean = false, color: Int = Color.BLACK, indent: Float = 0f, gapAfter: Float = 3f) {
            paint.textSize = size
            paint.color = color
            paint.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            for (line in wrap(s, W - 2 * M - indent)) {
                if (page == null || y + size > H - 40f) newPage()
                y += size
                page!!.canvas.drawText(line, M + indent, y, paint)
                y += gapAfter
            }
        }

        /** Строка таблицы: колонки с заданными отступами. */
        fun row(cols: List<Pair<Float, String>>, size: Float = 9.5f, bold: Boolean = false, color: Int = Color.BLACK) {
            if (page == null || y + size > H - 40f) newPage()
            y += size
            paint.textSize = size
            paint.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            for ((i, c) in cols.withIndex()) {
                val next = cols.getOrNull(i + 1)?.first ?: (W - 2 * M)
                var s = c.second
                while (s.length > 2 && paint.measureText(s) > next - c.first - 6f) s = s.dropLast(2) + "…"
                paint.color = color
                page!!.canvas.drawText(s, M + c.first, y, paint)
            }
            y += 4f
        }

        fun space(h: Float) { y += h }

        fun section(title: String) {
            space(10f)
            text(title, 13f, bold = true, color = Color.rgb(61, 85, 208))
            space(2f)
        }
    }

    /** Создаёт PDF и возвращает Intent «Поделиться». */
    suspend fun build(ctx: Context, child: Child): Intent {
        val db = (ctx.applicationContext as KidsApp).db
        val ms = db.measurements().all().filter { it.childId == child.id }.sortedBy { it.day }
        val vs = db.vaccinations().all().filter { it.childId == child.id }
        val visits = db.visits().all().filter { it.childId == child.id }
        val ills = db.illnesses().all().filter { it.childId == child.id }
        val today = LocalDate.now().toEpochDay()

        val doc = PdfDocument()
        val w = Writer(doc, ctx)
        w.text(ctx.getString(R.string.pdf_title), 18f, bold = true, gapAfter = 6f)
        w.text(child.name, 15f, bold = true)
        w.text(
            ctx.getString(R.string.pdf_birth, Texts.dateShort(child.birthDay), Texts.age(ctx, child.birthDay)) + " · " +
                ctx.getString(if (child.isGirl) R.string.sex_girl else R.string.sex_boy),
        )
        w.text(
            ctx.getString(R.string.pdf_created, LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"))),
            8.5f, color = Color.GRAY,
        )

        w.section(ctx.getString(R.string.pdf_growth))
        if (ms.isEmpty()) w.text(ctx.getString(R.string.pdf_none), color = Color.GRAY)
        else {
            w.row(
                listOf(0f to ctx.getString(R.string.f_date), 80f to ctx.getString(R.string.pdf_age),
                    200f to ctx.getString(R.string.f_height), 290f to ctx.getString(R.string.f_weight),
                    380f to ctx.getString(R.string.f_head)),
                bold = true,
            )
            for (m in ms) {
                val months = Growth.ageMonths(child.birthDay, m.day)
                fun withP(v: Double?, kind: Growth.Kind): String {
                    if (v == null) return "—"
                    val p = Growth.percentile(kind, child.isGirl, months, v)
                    val n = Texts.number(ctx, v)
                    return if (p == null) n else "$n (P$p)"
                }
                w.row(
                    listOf(0f to Texts.dateShort(m.day), 80f to Texts.age(ctx, child.birthDay, m.day),
                        200f to withP(m.heightCm, Growth.Kind.HEIGHT), 290f to withP(m.weightKg, Growth.Kind.WEIGHT),
                        380f to (m.headCm?.let { Texts.number(ctx, it) } ?: "—")),
                )
            }
            val sum = az.elmnas.mykids.data.GrowthLog.summary(ms)
            val sizes = listOfNotNull(
                sum.shoe?.let { ctx.getString(R.string.f_shoe) + ": " + it.value + " (" + Texts.dateShort(it.day) + ")" },
                sum.clothes?.let { ctx.getString(R.string.f_clothes) + ": " + it.value + " (" + Texts.dateShort(it.day) + ")" },
            )
            if (sizes.isNotEmpty()) w.text(sizes.joinToString(" · "))
            w.text(ctx.getString(R.string.pdf_who_note), 8f, color = Color.GRAY)
        }

        w.section(ctx.getString(R.string.pdf_vaccines))
        if (vs.isEmpty()) w.text(ctx.getString(R.string.pdf_none), color = Color.GRAY)
        for (v in vs) {
            val st = VaccineStatus.of(v, today)
            val (status, color) = when (st) {
                VaccineState.DONE -> ctx.getString(R.string.vs_done) + " " + Texts.dateShort(v.doneDay!!) to Color.rgb(46, 125, 50)
                VaccineState.OVERDUE -> ctx.getString(R.string.vs_overdue) to Color.rgb(198, 40, 40)
                else -> ctx.getString(R.string.vs_planned) + " " + (v.plannedDay?.let { Texts.dateShort(it) } ?: "") to Color.DKGRAY
            }
            w.row(listOf(0f to Texts.vaccineFull(ctx, v), 300f to status), color = color)
            val extra = listOf(v.batch.takeIf { it.isNotBlank() }?.let { ctx.getString(R.string.f_batch) + ": " + it },
                v.reaction.takeIf { it.isNotBlank() }?.let { ctx.getString(R.string.f_reaction) + ": " + it })
                .filterNotNull().joinToString(" · ")
            if (extra.isNotEmpty()) w.text(extra, 8.5f, color = Color.GRAY, indent = 10f)
        }

        w.section(ctx.getString(R.string.pdf_visits))
        if (visits.isEmpty()) w.text(ctx.getString(R.string.pdf_none), color = Color.GRAY)
        for (v in visits) {
            val who = listOf(v.specialty, v.doctor).filter { it.isNotBlank() }.joinToString(", ")
            w.text(Texts.dateTime(ctx, v.time) + (if (who.isNotEmpty()) " — $who" else ""), bold = true)
            if (v.reason.isNotBlank()) w.text(ctx.getString(R.string.f_reason) + ": " + v.reason, 9.5f, indent = 10f)
            if (v.result.isNotBlank()) w.text(ctx.getString(R.string.f_result) + ": " + v.result, 9.5f, indent = 10f)
            w.space(3f)
        }

        w.section(ctx.getString(R.string.pdf_illnesses))
        if (ills.isEmpty()) w.text(ctx.getString(R.string.pdf_none), color = Color.GRAY)
        for (i in ills) {
            val period = Texts.dateShort(i.startDay) + (i.endDay?.let { " – " + Texts.dateShort(it) } ?: "")
            val temp = i.maxTemp?.let { " · " + Texts.number(ctx, it) + "°" } ?: ""
            w.text("$period — ${i.name}$temp", bold = true)
            if (i.medicines.isNotBlank()) w.text(ctx.getString(R.string.f_medicines) + ": " + i.medicines, 9.5f, indent = 10f)
            if (i.note.isNotBlank()) w.text(i.note, 9.5f, indent = 10f)
            w.space(3f)
        }
        w.finish()

        val dir = File(ctx.cacheDir, "reports").apply { mkdirs() }
        val safe = child.name.replace(Regex("[^\\p{L}\\p{N}_-]+"), "_").take(30)
        val file = File(dir, "MyKids_${safe}_${LocalDate.now()}.pdf")
        file.outputStream().use { doc.writeTo(it) }
        doc.close()
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", file)
        val send = Intent(Intent.ACTION_SEND).setType("application/pdf")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return Intent.createChooser(send, ctx.getString(R.string.pdf_share))
    }
}
