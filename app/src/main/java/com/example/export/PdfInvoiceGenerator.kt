package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.data.ProjectDocument
import com.example.data.SiteNoteDocument
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.util.Locale

object PdfInvoiceGenerator {

    private fun formatCurrencyAmount(amount: Double, currency: String): String {
        return if (currency == "USD") {
            String.format(Locale.US, "%,.2f", amount)
        } else {
            NumberFormat.getNumberInstance(Locale.US).format(amount.toLong())
        }
    }

    fun buildShareReportText(
        project: ProjectDocument,
        notes: List<SiteNoteDocument>,
        fallbackCurrency: String
    ): String {
        val rooms = project.parsedRooms()
        val openings = project.parsedOpenings()
        val materials = project.parsedMaterials()
        val currency = project.currency.ifBlank { fallbackCurrency }

        return buildString {
            appendLine("📄 كشف كميات / مشروع: ${project.name}")
            appendLine("📅 التاريخ: ${project.dateLabel}")
            appendLine("══════════════════")
            if (rooms.isNotEmpty()) {
                appendLine("📐 تفاصيل الذرعة:")
                rooms.forEach { r ->
                    appendLine("▫️ ${r.displayName()} = ${String.format(Locale.US, "%.2f", r.area)} m²")
                }
                if (openings.isNotEmpty()) {
                    appendLine("🔻 خصومات الفتحات:")
                    openings.forEach { o ->
                        val cnt = if (o.count > 1) " ×${o.count}" else ""
                        appendLine("   - فتحة ${o.width}×${o.height}$cnt (-${String.format(Locale.US, "%.2f", o.area)} m²)")
                    }
                }
                appendLine("✅ الصافي النهائي: ${String.format(Locale.US, "%.2f", project.netArea)} m²")
                if (project.totalCost > 0.0) {
                    appendLine("💰 الكلفة الإجمالية: ${formatCurrencyAmount(project.totalCost, currency)} $currency")
                }
                appendLine()
            }
            if (materials.isNotEmpty()) {
                appendLine("🧱 المواد المقدرة (تقريبية):")
                materials.values.forEach { m ->
                    val zonePrefix = if (m.zoneLabel.isNotBlank()) "[${m.zoneLabel}] " else ""
                    appendLine("🔸 $zonePrefix${m.title}: ${m.summary}")
                }
                appendLine("⚠️ ملاحظة هندسية: كميات المواد تخمينية تقريبية وقد تختلف عن الواقع الميداني؛ يُنصح بالمراجعة قبل الشراء.")
                appendLine()
            }
            val textNotes = notes.filter { it.type == "text" && it.content.isNotBlank() }
            if (textNotes.isNotEmpty()) {
                appendLine("📝 ملاحظات الموقع:")
                textNotes.forEach { n ->
                    appendLine("- ${n.content}")
                }
            }
            appendLine("— WADE PRO")
        }
    }

    fun shareReport(context: Context, project: ProjectDocument, notes: List<SiteNoteDocument>, currency: String) {
        val report = buildShareReportText(project, notes, currency)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "كشف كميات - ${project.name}")
            putExtra(Intent.EXTRA_TEXT, report)
        }
        try {
            context.startActivity(Intent.createChooser(intent, "مشاركة تقرير المشروع"))
        } catch (_: Exception) {
        }
    }

    fun printOrSavePdf(
        context: Context,
        project: ProjectDocument,
        fallbackCurrency: String,
        notes: List<SiteNoteDocument> = emptyList()
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "WadePro_${project.name.take(30)}"

        printManager.print(jobName, object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val pdf = createPdfDocument(project, fallbackCurrency, notes)
                try {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        pdf.writeTo(out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.localizedMessage)
                } finally {
                    pdf.close()
                }
            }
        }, PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build())
    }

    fun sharePdfFile(
        context: Context,
        project: ProjectDocument,
        fallbackCurrency: String,
        notes: List<SiteNoteDocument> = emptyList()
    ) {
        try {
            val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
            val file = File(dir, "wade_invoice_${System.currentTimeMillis()}.pdf")
            val pdf = createPdfDocument(project, fallbackCurrency, notes)
            try {
                FileOutputStream(file).use { pdf.writeTo(it) }
            } finally {
                pdf.close()
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "مشاركة فاتورة PDF"))
        } catch (_: Exception) {
        }
    }

    private fun createPdfDocument(
        project: ProjectDocument,
        fallbackCurrency: String,
        notes: List<SiteNoteDocument>
    ): PdfDocument {
        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val rightX = pageWidth - 40f
        val leftX = 40f
        val contentWidth = (rightX - leftX).toInt()

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 21f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2563EB")
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val bodyRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 12.5f
            textAlign = Paint.Align.RIGHT
        }
        val bodyBoldRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 13.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val bodyLeft = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 12.5f
            textAlign = Paint.Align.LEFT
        }
        val rtlTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 12.5f
        }
        val rtlWarnPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#92400E")
            textSize = 10.5f
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1.2f
        }
        val headerBg = Paint().apply { color = Color.parseColor("#F1F5F9") }

        var pageNumber = 1
        var currentPage = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = currentPage.canvas
        var y = 52f

        fun finishCurrentPageFooter() {
            val footerY = pageHeight - 36f
            canvas.drawLine(leftX, footerY - 16f, rightX, footerY - 16f, linePaint)
            canvas.drawText("التوقيع والختم: ......................", rightX, footerY, bodyRight)
            canvas.drawText("Wade Pro v4.4 — صفحة $pageNumber", leftX, footerY, bodyLeft)
            pdf.finishPage(currentPage)
        }

        fun ensureSpace(requiredHeight: Float) {
            if (y + requiredHeight > pageHeight - 70f) {
                finishCurrentPageFooter()
                pageNumber++
                currentPage = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = currentPage.canvas
                y = 52f
            }
        }

        fun buildRtlLayout(text: String, paint: TextPaint, widthPx: Int): StaticLayout {
            return StaticLayout.Builder
                .obtain(text, 0, text.length, paint, widthPx.coerceAtLeast(60))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setLineSpacing(2f, 1.1f)
                .build()
        }

        fun drawWrappedRtlBlock(text: String, paint: TextPaint, xLeft: Float, widthPx: Int): Float {
            val layout = buildRtlLayout(text, paint, widthPx)
            ensureSpace(layout.height + 10f)
            canvas.save()
            canvas.translate(xLeft, y)
            layout.draw(canvas)
            canvas.restore()
            return layout.height.toFloat()
        }

        // Header
        canvas.drawText("فاتورة / كشف كميات هندسي", pageWidth / 2f, y, titlePaint)
        y += 18f
        canvas.drawText("WADE PRO ENGINEERING REPORT", pageWidth / 2f, y, subPaint)
        y += 14f
        canvas.drawLine(leftX, y, rightX, y, Paint().apply { color = Color.parseColor("#2563EB"); strokeWidth = 2.5f })
        y += 24f

        canvas.drawText("العميل / المشروع: ${project.name}", rightX, y, bodyBoldRight)
        canvas.drawText("التاريخ: ${project.dateLabel}", leftX, y, bodyLeft)
        y += 26f

        val rooms = project.parsedRooms()
        val openings = project.parsedOpenings()
        val materials = project.parsedMaterials()
        val sketchLines = project.parsedSketchLines()
        val currency = project.currency.ifBlank { fallbackCurrency }

        // 1. BOQ Measurements Section
        if (rooms.isNotEmpty()) {
            ensureSpace(38f)
            canvas.drawRect(leftX, y - 15f, rightX, y + 10f, headerBg)
            canvas.drawText("البيان والأبعاد", rightX - 8f, y + 2f, bodyBoldRight)
            canvas.drawText("المساحة", leftX + 8f, y + 2f, Paint(bodyLeft).apply { typeface = Typeface.DEFAULT_BOLD })
            y += 24f

            rooms.forEach { r ->
                val desc = r.displayName()
                val descLayout = buildRtlLayout(desc, rtlTextPaint, (contentWidth - 95).coerceAtLeast(180))
                val rowH = maxOf(descLayout.height.toFloat(), 18f)
                ensureSpace(rowH + 12f)
                canvas.save()
                canvas.translate(leftX + 90f, y - 12f)
                descLayout.draw(canvas)
                canvas.restore()
                canvas.drawText("${String.format(Locale.US, "%.2f", r.area)} m²", leftX + 6f, y + 2f, bodyLeft)
                y += rowH + 4f
                canvas.drawLine(leftX, y - 4f, rightX, y - 4f, linePaint)
                y += 8f
            }

            openings.forEach { o ->
                ensureSpace(24f)
                val redPaint = Paint(bodyRight).apply { color = Color.parseColor("#DC2626") }
                val redLeft = Paint(bodyLeft).apply { color = Color.parseColor("#DC2626") }
                val cnt = if (o.count > 1) " ×${o.count}" else ""
                canvas.drawText("خصم فتحة (${o.width} × ${o.height})$cnt", rightX - 6f, y, redPaint)
                canvas.drawText("-${String.format(Locale.US, "%.2f", o.area)} m²", leftX + 6f, y, redLeft)
                y += 20f
            }

            ensureSpace(34f)
            y += 4f
            canvas.drawRect(leftX, y - 15f, rightX, y + 11f, Paint().apply { color = Color.parseColor("#DCFCE7") })
            canvas.drawText("الصافي الإجمالي للمساحة", rightX - 8f, y + 2f, bodyBoldRight)
            canvas.drawText(
                "${String.format(Locale.US, "%.2f", project.netArea)} m²",
                leftX + 8f,
                y + 2f,
                Paint(bodyLeft).apply {
                    color = Color.parseColor("#15803D")
                    typeface = Typeface.DEFAULT_BOLD
                }
            )
            y += 26f

            if (project.totalCost > 0.0) {
                ensureSpace(34f)
                canvas.drawRect(leftX, y - 15f, rightX, y + 11f, Paint().apply { color = Color.parseColor("#FEF3C7") })
                canvas.drawText("الكلفة الإجمالية للذرعة", rightX - 8f, y + 2f, bodyBoldRight)
                canvas.drawText(
                    "${formatCurrencyAmount(project.totalCost, currency)} $currency",
                    leftX + 8f,
                    y + 2f,
                    Paint(bodyLeft).apply {
                        color = Color.parseColor("#B45309")
                        typeface = Typeface.DEFAULT_BOLD
                    }
                )
                y += 30f
            }
        }

        // 2. Materials Section (with proper RTL text wrapping!)
        if (materials.isNotEmpty()) {
            ensureSpace(44f)
            canvas.drawRect(leftX, y - 15f, rightX, y + 10f, headerBg)
            canvas.drawText("المواد والتجهيزات المقدرة (تقريبية)", rightX - 8f, y + 2f, bodyBoldRight)
            y += 22f

            materials.values.forEach { m ->
                val zonePrefix = if (m.zoneLabel.isNotBlank()) "[${m.zoneLabel}] " else ""
                val lineText = "• $zonePrefix${m.title}: ${m.summary}"
                val h = drawWrappedRtlBlock(lineText, rtlTextPaint, leftX + 6f, contentWidth - 12)
                y += h + 6f
            }

            val warnText = "تنبيه هندسي: كميات المواد تخمينية تقريبية وقد تختلف عن الكمية الفعلية في الموقع؛ يُنصح بالمراجعة الميدانية قبل الشراء."
            val warnLayout = buildRtlLayout(warnText, rtlWarnPaint, contentWidth - 16)
            ensureSpace(warnLayout.height + 16f)
            canvas.drawRect(leftX, y - 4f, rightX, y + warnLayout.height + 8f, Paint().apply { color = Color.parseColor("#FFFBEB") })
            canvas.save()
            canvas.translate(leftX + 8f, y + 2f)
            warnLayout.draw(canvas)
            canvas.restore()
            y += warnLayout.height + 18f
        }

        // 3. Embedded Vector CAD Sketch Blueprint
        if (sketchLines.isNotEmpty()) {
            val sketchBoxH = 175f
            ensureSpace(sketchBoxH + 38f)
            canvas.drawRect(leftX, y - 15f, rightX, y + 10f, headerBg)
            canvas.drawText("المخطط الهندسي المحفوظ (${sketchLines.size} أضلاع)", rightX - 8f, y + 2f, bodyBoldRight)
            y += 18f

            val boxRect = RectF(leftX, y, rightX, y + sketchBoxH)
            canvas.drawRect(boxRect, Paint().apply { color = Color.parseColor("#F8FAFC") })
            canvas.drawRect(
                boxRect,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#94A3B8")
                    style = Paint.Style.STROKE
                    strokeWidth = 1.2f
                }
            )

            // Subtle grid inside blueprint box
            val gridP = Paint().apply { color = Color.parseColor("#E2E8F0"); strokeWidth = 0.7f }
            var gx = boxRect.left + 25f
            while (gx < boxRect.right) {
                canvas.drawLine(gx, boxRect.top, gx, boxRect.bottom, gridP)
                gx += 25f
            }
            var gy = boxRect.top + 25f
            while (gy < boxRect.bottom) {
                canvas.drawLine(boxRect.left, gy, boxRect.right, gy, gridP)
                gy += 25f
            }

            // Fit normalized lines nicely inside boxRect with padding
            val pad = 16f
            val innerW = boxRect.width() - pad * 2f
            val innerH = boxRect.height() - pad * 2f
            val wallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1D4ED8")
                strokeWidth = 2.6f
                strokeCap = Paint.Cap.ROUND
            }
            val dimLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val pillPaint = Paint().apply { color = Color.parseColor("#FEF08A") }

            sketchLines.forEach { ln ->
                val sx = boxRect.left + pad + ln.x1 * innerW
                val sy = boxRect.top + pad + ln.y1 * innerH
                val ex = boxRect.left + pad + ln.x2 * innerW
                val ey = boxRect.top + pad + ln.y2 * innerH
                canvas.drawLine(sx, sy, ex, ey, wallPaint)
                if (ln.lengthMeters > 0.0) {
                    val mx = (sx + ex) / 2f
                    val my = (sy + ey) / 2f
                    val lbl = "${String.format(Locale.US, "%.2f", ln.lengthMeters)}m"
                    val tw = dimLabelPaint.measureText(lbl)
                    canvas.drawRoundRect(
                        RectF(mx - tw / 2f - 4f, my - 9f, mx + tw / 2f + 4f, my + 3f),
                        4f,
                        4f,
                        pillPaint
                    )
                    canvas.drawText(lbl, mx, my, dimLabelPaint)
                }
            }
            y += sketchBoxH + 18f
        }

        // 4. Text Site Notes
        val textNotes = notes.filter { it.type == "text" && it.content.isNotBlank() }
        if (textNotes.isNotEmpty()) {
            ensureSpace(40f)
            canvas.drawRect(leftX, y - 15f, rightX, y + 10f, headerBg)
            canvas.drawText("ملاحظات الموقع الميدانية", rightX - 8f, y + 2f, bodyBoldRight)
            y += 20f
            textNotes.forEach { n ->
                val h = drawWrappedRtlBlock("• ${n.content}", rtlTextPaint, leftX + 6f, contentWidth - 12)
                y += h + 5f
            }
            y += 10f
        }

        // 5. Embedded Site Photos (up to 4 annotated photos, 2 per row)
        val photoNotes = notes.filter { it.type == "image" && it.content.isNotBlank() }.take(4)
        if (photoNotes.isNotEmpty()) {
            ensureSpace(44f)
            canvas.drawRect(leftX, y - 15f, rightX, y + 10f, headerBg)
            canvas.drawText("صور وتوثيق الموقع (${photoNotes.size})", rightX - 8f, y + 2f, bodyBoldRight)
            y += 20f

            val gap = 12f
            val colW = (contentWidth - gap) / 2f
            val imgH = 155f
            val capPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#334155")
                textSize = 10f
            }
            val borderP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5E1")
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }

            var idx = 0
            while (idx < photoNotes.size) {
                val leftNote = photoNotes[idx]
                val rightNote = photoNotes.getOrNull(idx + 1)
                ensureSpace(imgH + 38f)

                val pair = listOfNotNull(
                    leftNote to RectF(rightX - colW, y, rightX, y + imgH),
                    rightNote?.let { it to RectF(leftX, y, leftX + colW, y + imgH) }
                )

                var maxCapH = 0f
                pair.forEach { (note, targetBox) ->
                    val bmp = ImageCompressor.decodeBase64Bitmap(note.content)
                    canvas.drawRect(targetBox, Paint().apply { color = Color.parseColor("#0F172A") })
                    if (bmp != null && bmp.width > 0 && bmp.height > 0) {
                        val bmpRatio = bmp.width.toFloat() / bmp.height.toFloat()
                        val boxRatio = targetBox.width() / targetBox.height()
                        val drawRect = if (bmpRatio > boxRatio) {
                            val dh = targetBox.width() / bmpRatio
                            val offY = (targetBox.height() - dh) / 2f
                            RectF(targetBox.left, targetBox.top + offY, targetBox.right, targetBox.top + offY + dh)
                        } else {
                            val dw = targetBox.height() * bmpRatio
                            val offX = (targetBox.width() - dw) / 2f
                            RectF(targetBox.left + offX, targetBox.top, targetBox.left + offX + dw, targetBox.bottom)
                        }
                        canvas.drawBitmap(bmp, Rect(0, 0, bmp.width, bmp.height), drawRect, null)
                    }
                    canvas.drawRect(targetBox, borderP)

                    if (note.caption.isNotBlank()) {
                        val capLayout = buildRtlLayout(note.caption, capPaint, colW.toInt())
                        canvas.save()
                        canvas.translate(targetBox.left, targetBox.bottom + 4f)
                        capLayout.draw(canvas)
                        canvas.restore()
                        maxCapH = maxOf(maxCapH, capLayout.height.toFloat())
                    }
                }

                y += imgH + maxCapH + 14f
                idx += 2
            }
        }

        finishCurrentPageFooter()
        return pdf
    }
}
