package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.ExpenseCategory
import com.example.data.ExportSnapshot
import com.example.data.Formatters
import com.example.data.FuelType
import com.example.data.NoteCategory
import com.example.data.StatsPeriod
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportExporter {

    private fun timestampSlug(): String =
        SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())

    fun defaultPdfFileName(): String = "AvtoZhurnal_Zvit_${timestampSlug()}.pdf"
    fun defaultCsvFileName(): String = "AvtoZhurnal_Vytraty_${timestampSlug()}.csv"

    fun writePdfToStream(snapshot: ExportSnapshot, currency: String, out: OutputStream) {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f
        val contentWidth = pageWidth - margin * 2

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = margin

        val headerBgPaint = Paint().apply { color = Color.rgb(13, 27, 42) }
        val accentPaint = Paint().apply { color = Color.rgb(14, 165, 233) }
        val cardBgPaint = Paint().apply { color = Color.rgb(241, 245, 249) }
        val linePaint = Paint().apply {
            color = Color.rgb(203, 213, 225)
            strokeWidth = 1f
        }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.rgb(186, 230, 253)
            textSize = 10.5f
            isAntiAlias = true
        }
        val sectionPaint = Paint().apply {
            color = Color.rgb(15, 76, 129)
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val boldPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 9.5f
            isAntiAlias = true
        }
        val mutedPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 8.5f
            isAntiAlias = true
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > pageHeight - margin) {
                canvas.drawText("Сторінка $pageNumber • АвтоЖурнал", margin, pageHeight - 16f, mutedPaint)
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = margin
            }
        }

        fun truncate(text: String, maxChars: Int): String =
            if (text.length <= maxChars) text else text.take(maxChars - 1) + "…"

        // Header banner
        canvas.drawRoundRect(margin, y, pageWidth - margin, y + 74f, 10f, 10f, headerBgPaint)
        canvas.drawRect(margin, y + 70f, pageWidth - margin, y + 74f, accentPaint)
        canvas.drawText("АВТОЖУРНАЛ — ЗВІТ ВИТРАТ ТА ОБСЛУГОВУВАННЯ", margin + 14f, y + 26f, titlePaint)
        val v = snapshot.vehicle
        val carLine = "${v.name} (${v.year}) ${if (v.plateNumber.isNotBlank()) "• ${v.plateNumber}" else ""}"
        canvas.drawText(carLine, margin + 14f, y + 46f, subtitlePaint)
        canvas.drawText(
            "Пробіг: ${Formatters.formatKm(v.currentOdometerKm)}  •  Бак: ${Formatters.formatDecimal(v.tankCapacityLiters, 0)} л  •  Сформовано: ${Formatters.formatDateTime(System.currentTimeMillis())}",
            margin + 14f,
            y + 62f,
            subtitlePaint
        )
        y += 92f

        // Summary block by periods
        val now = System.currentTimeMillis()
        fun periodTotals(period: StatsPeriod): Triple<Double, Double, Double> {
            val start = period.startMillis(now)
            val svc = snapshot.serviceRecords.filter { it.dateMillis >= start }.sumOf { it.totalCost }
            val fuel = snapshot.fuelRecords.filter { it.dateMillis >= start }.sumOf { it.totalCost }
            val oil = snapshot.serviceRecords.filter {
                it.dateMillis >= start && (it.category == ExpenseCategory.ENGINE_OIL.name || it.category == ExpenseCategory.CVT_OIL.name)
            }.sumOf { it.totalCost }
            return Triple(svc + fuel, fuel, oil)
        }

        canvas.drawText("1. ЗВЕДЕНА СТАТИСТИКА ВИТРАТ", margin, y, sectionPaint)
        y += 12f
        canvas.drawRoundRect(margin, y, pageWidth - margin, y + 88f, 8f, 8f, cardBgPaint)
        val col1 = margin + 12f
        val col2 = margin + 150f
        val col3 = margin + 280f
        val col4 = margin + 410f
        var sy = y + 18f
        canvas.drawText("Період", col1, sy, boldPaint)
        canvas.drawText("Усього витрат", col2, sy, boldPaint)
        canvas.drawText("Паливо / Бензин", col3, sy, boldPaint)
        canvas.drawText("Олива (ДВЗ + CVT)", col4, sy, boldPaint)
        sy += 6f
        canvas.drawLine(col1, sy, pageWidth - margin - 12f, sy, linePaint)
        sy += 14f

        listOf(StatsPeriod.WEEK, StatsPeriod.MONTH, StatsPeriod.YEAR, StatsPeriod.ALL).forEach { p ->
            val (total, fuel, oil) = periodTotals(p)
            canvas.drawText(p.titleUk, col1, sy, bodyPaint)
            canvas.drawText(Formatters.formatMoney(total, currency), col2, sy, boldPaint)
            canvas.drawText(Formatters.formatMoney(fuel, currency), col3, sy, bodyPaint)
            canvas.drawText(Formatters.formatMoney(oil, currency), col4, sy, bodyPaint)
            sy += 15f
        }
        y += 106f

        // Service & Maintenance records
        ensureSpace(50f)
        canvas.drawText("2. ЖУРНАЛ ТО, ОЛИВИ, CVT ТА ОБСЛУГОВУВАННЯ (${snapshot.serviceRecords.size})", margin, y, sectionPaint)
        y += 16f

        if (snapshot.serviceRecords.isEmpty()) {
            canvas.drawText("Записів про обслуговування ще немає.", margin, y, mutedPaint)
            y += 22f
        } else {
            canvas.drawText("Дата", margin, y, boldPaint)
            canvas.drawText("Категорія / Робота", margin + 62f, y, boldPaint)
            canvas.drawText("Пробіг", margin + 250f, y, boldPaint)
            canvas.drawText("Запч.", margin + 322f, y, boldPaint)
            canvas.drawText("Робота", margin + 390f, y, boldPaint)
            canvas.drawText("Разом", margin + 460f, y, boldPaint)
            y += 5f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 14f

            snapshot.serviceRecords.forEach { rec ->
                ensureSpace(22f)
                val cat = ExpenseCategory.fromName(rec.category)
                val label = "${cat.shortUk}: ${rec.title}"
                canvas.drawText(Formatters.formatDate(rec.dateMillis), margin, y, bodyPaint)
                canvas.drawText(truncate(label, 33), margin + 62f, y, bodyPaint)
                canvas.drawText(Formatters.formatKm(rec.odometerKm), margin + 250f, y, bodyPaint)
                canvas.drawText(Formatters.formatMoney(rec.partsCost, currency), margin + 322f, y, bodyPaint)
                canvas.drawText(Formatters.formatMoney(rec.laborCost, currency), margin + 390f, y, bodyPaint)
                canvas.drawText(Formatters.formatMoney(rec.totalCost, currency), margin + 460f, y, boldPaint)
                y += 16f
            }
            y += 10f
        }

        // Fuel records
        ensureSpace(50f)
        canvas.drawText("3. ІСТОРІЯ ЗАПРАВОК ПАЛИВОМ (${snapshot.fuelRecords.size})", margin, y, sectionPaint)
        y += 16f
        if (snapshot.fuelRecords.isEmpty()) {
            canvas.drawText("Записів про заправки ще немає.", margin, y, mutedPaint)
            y += 22f
        } else {
            canvas.drawText("Дата", margin, y, boldPaint)
            canvas.drawText("Тип / АЗС", margin + 65f, y, boldPaint)
            canvas.drawText("Пробіг", margin + 215f, y, boldPaint)
            canvas.drawText("Літри", margin + 290f, y, boldPaint)
            canvas.drawText("Витрата", margin + 360f, y, boldPaint)
            canvas.drawText("Сума", margin + 450f, y, boldPaint)
            y += 5f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 14f

            snapshot.fuelRecords.forEach { f ->
                ensureSpace(22f)
                val fuelName = FuelType.fromName(f.fuelType).titleUk +
                    if (f.stationName.isNotBlank()) " (${f.stationName})" else ""
                val consStr = f.calculatedConsumption?.let { "${Formatters.formatDecimal(it, 1)} л/100" } ?: "—"
                canvas.drawText(Formatters.formatDate(f.dateMillis), margin, y, bodyPaint)
                canvas.drawText(truncate(fuelName, 26), margin + 65f, y, bodyPaint)
                canvas.drawText(Formatters.formatKm(f.odometerKm), margin + 215f, y, bodyPaint)
                canvas.drawText("${Formatters.formatDecimal(f.liters, 1)} л", margin + 290f, y, bodyPaint)
                canvas.drawText(consStr, margin + 360f, y, bodyPaint)
                canvas.drawText(Formatters.formatMoney(f.totalCost, currency), margin + 450f, y, boldPaint)
                y += 16f
            }
            y += 10f
        }

        // Notes summary
        if (snapshot.notes.isNotEmpty()) {
            ensureSpace(50f)
            canvas.drawText("4. НОТАТКИ ВЛАСНИКА (${snapshot.notes.size})", margin, y, sectionPaint)
            y += 16f
            snapshot.notes.forEach { n ->
                ensureSpace(30f)
                val cat = NoteCategory.fromName(n.category).titleUk
                val odo = n.odometerKm?.let { " • ${Formatters.formatKm(it)}" } ?: ""
                canvas.drawText("[${cat}] ${truncate(n.title, 48)}$odo", margin, y, boldPaint)
                y += 12f
                if (n.content.isNotBlank()) {
                    canvas.drawText(truncate(n.content.replace("\n", " "), 82), margin + 8f, y, mutedPaint)
                    y += 14f
                }
            }
        }

        canvas.drawText("Сторінка $pageNumber • АвтоЖурнал • Офлайн база даних", margin, pageHeight - 16f, mutedPaint)
        doc.finishPage(page)
        doc.writeTo(out)
        doc.close()
    }

    fun writeCsvToStream(snapshot: ExportSnapshot, currency: String, out: OutputStream) {
        val sb = StringBuilder()
        // UTF-8 BOM so Microsoft Excel opens Ukrainian Cyrillic cleanly without garbled text
        sb.append('\uFEFF')

        fun esc(value: String): String {
            val cleaned = value.replace("\"", "\"\"").replace("\r", " ").replace("\n", " ")
            return "\"$cleaned\""
        }

        val v = snapshot.vehicle
        sb.appendLine("АВТОМОБІЛЬ;${esc(v.name)};Держномер;${esc(v.plateNumber)};VIN;${esc(v.vin)};Пробіг (км);${v.currentOdometerKm};Бак (л);${v.tankCapacityLiters}")
        sb.appendLine()
        sb.appendLine("РОЗДІЛ 1: ЖУРНАЛ ТО ТА ВИТРАТ")
        sb.appendLine("Дата;Категорія;Назва;Пробіг (км);Запчастини ($currency);Робота ($currency);Разом ($currency);Специфікація/Олива;СТО;Примітки")
        snapshot.serviceRecords.forEach { r ->
            val cat = ExpenseCategory.fromName(r.category).titleUk
            sb.appendLine(
                listOf(
                    Formatters.formatDate(r.dateMillis),
                    esc(cat),
                    esc(r.title),
                    r.odometerKm.toString(),
                    Formatters.formatDecimal(r.partsCost, 2),
                    Formatters.formatDecimal(r.laborCost, 2),
                    Formatters.formatDecimal(r.totalCost, 2),
                    esc(r.oilBrandOrSpec),
                    esc(r.serviceStation),
                    esc(r.notes)
                ).joinToString(";")
            )
        }

        sb.appendLine()
        sb.appendLine("РОЗДІЛ 2: ЗАПРАВКИ ПАЛИВОМ")
        sb.appendLine("Дата;Тип пального;АЗС;Пробіг (км);Літри;Ціна за л ($currency);Сума ($currency);Витрата (л/100км);Повний бак;Примітки")
        snapshot.fuelRecords.forEach { f ->
            sb.appendLine(
                listOf(
                    Formatters.formatDate(f.dateMillis),
                    esc(FuelType.fromName(f.fuelType).titleUk),
                    esc(f.stationName),
                    f.odometerKm.toString(),
                    Formatters.formatDecimal(f.liters, 2),
                    Formatters.formatDecimal(f.pricePerLiter, 2),
                    Formatters.formatDecimal(f.totalCost, 2),
                    f.calculatedConsumption?.let { Formatters.formatDecimal(it, 2) } ?: "",
                    if (f.isFullTank) "Так" else "Ні",
                    esc(f.notes)
                ).joinToString(";")
            )
        }

        sb.appendLine()
        sb.appendLine("РОЗДІЛ 3: НОТАТКИ")
        sb.appendLine("Дата;Категорія;Заголовок;Пробіг (км);Текст")
        snapshot.notes.forEach { n ->
            sb.appendLine(
                listOf(
                    Formatters.formatDate(n.updatedAt),
                    esc(NoteCategory.fromName(n.category).titleUk),
                    esc(n.title),
                    n.odometerKm?.toString() ?: "",
                    esc(n.content)
                ).joinToString(";")
            )
        }

        out.write(sb.toString().toByteArray(Charsets.UTF_8))
        out.flush()
    }

    fun exportAndSharePdf(context: Context, snapshot: ExportSnapshot, currency: String): Intent {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, defaultPdfFileName())
        FileOutputStream(file).use { writePdfToStream(snapshot, currency, it) }
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "АвтоЖурнал — PDF звіт (${snapshot.vehicle.name})")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun exportAndShareCsv(context: Context, snapshot: ExportSnapshot, currency: String): Intent {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, defaultCsvFileName())
        FileOutputStream(file).use { writeCsvToStream(snapshot, currency, it) }
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "АвтоЖурнал — Excel/CSV таблиця (${snapshot.vehicle.name})")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
