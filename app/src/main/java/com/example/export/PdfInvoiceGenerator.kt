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
import com.example.data.DeductionMode
import com.example.data.ProjectDocument
import com.example.data.SiteNoteDocument
import com.example.decor.DecorCalculationEngine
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
        val deductionMode = DeductionMode.fromCode(project.deductionMode)
        val areaBySystem = DecorCalculationEngine.calculateNetAreaBySystem(rooms, openings, deductionMode)

        return buildString {
            appendLine("🏛️ WADE PRO DECOR ULTIMATE — كشف ديكورات وتشطيبات")
            appendLine("📋 المشروع / العميل: ${project.name}")
            appendLine("📅 التاريخ: ${project.dateLabel}")
            appendLine("════════════════════════════")
            if (rooms.isNotEmpty()) {
                appendLine("📐 ذرعة الديكورات الجدارية والأسقف:")
                rooms.forEach { r ->
                    appendLine("▫️ ${r.displayName()} = ${String.format(Locale.US, "%.2f", r.area)} m²")
                }
                if (openings.isNotEmpty()) {
                    appendLine("🔻 خصومات الفتحات (${deductionMode.label}):")
                    openings.forEach { o ->
                        val cnt = if (o.count > 1) " ×${o.count}" else ""
                        appendLine("   - فتحة ${o.width}×${o.height}$cnt (-${String.format(Locale.US, "%.2f", o.area)} m²)")
                    }
                }
                if (areaBySystem.size > 1) {
                    appendLine("🎨 المساحات الصافية المستقلة لكل نوع تشطيب:")
                    areaBySystem.forEach { (sys, area) ->
                        appendLine("   • $sys: ${String.format(Locale.US, "%.2f", area)} m²")
                    }
                }
                appendLine("✅ المساحة الصافية الإجمالية: ${String.format(Locale.US, "%.2f", project.netArea)} m²")
                if (project.totalCost > 0.0) {
                    appendLine("💰 كلفة الذرعة المباشرة: ${formatCurrencyAmount(project.totalCost, currency)} $currency")
                }
                appendLine()
            }
            if (materials.isNotEmpty()) {
                appendLine("🎨 تخمين المواد والتكاليف الديكورية:")
                var grandClientPrice = 0.0
                var grandMaterial = 0.0
                var grandLabor = 0.0
                var grandProfit = 0.0
                materials.values.forEach { m ->
                    val zonePrefix = if (m.zoneLabel.isNotBlank()) "[${m.zoneLabel}] " else ""
                    val brandSuffix = if (m.manufacturer.isNotBlank()) " (${m.manufacturer})" else ""
                    appendLine("🔸 $zonePrefix${m.title}$brandSuffix")
                    if (m.areaSqm > 0.0 && m.packagesRequired > 0) {
                        appendLine("   • المساحة: ${String.format(Locale.US, "%.2f", m.areaSqm)} m² | الاستهلاك: ${m.consumptionDisplay} | الطبقات: ${m.coats} | الهالك: ${String.format(Locale.US, "%.1f", m.wastePercent)}%")
                        appendLine("   • العبوات المطلوبة: ${m.packagesRequired} ${m.packageUnit.ifBlank { "عبوة" }} (${m.primaryValue})")
                    } else {
                        appendLine("   • ${m.summary}")
                    }
                    if (m.stagesSummary.isNotBlank()) {
                        appendLine("   • المراحل: ${m.stagesSummary}")
                    }
                    if (m.finalClientPrice > 0.0) {
                        val cur = m.currency.ifBlank { currency }
                        appendLine("   • سعر المتر: ${formatCurrencyAmount(m.costPerSqm, cur)} $cur/m² | السعر النهائي للزبون: ${formatCurrencyAmount(m.finalClientPrice, cur)} $cur")
                        grandClientPrice += m.finalClientPrice
                        grandMaterial += (m.materialCost + m.prepCost + m.finishCost + m.consumablesCost)
                        grandLabor += m.laborCost
                        grandProfit += m.profitAmount
                    }
                    if (m.tdsSource.isNotBlank()) {
                        appendLine("   • المصدر الفني: ${m.tdsSource} (${m.confidenceLabel})")
                    }
                }
                if (grandClientPrice > 0.0) {
                    appendLine("────────────────────────────")
                    appendLine("💼 ملخص التكاليف النهائي للتخمينات:")
                    appendLine("   • إجمالي المواد والتحضير والحماية والأدوات: ${formatCurrencyAmount(grandMaterial, currency)} $currency")
                    if (grandLabor > 0.0) appendLine("   • إجمالي العمالة: ${formatCurrencyAmount(grandLabor, currency)} $currency")
                    if (grandProfit > 0.0) appendLine("   • هامش الربح: ${formatCurrencyAmount(grandProfit, currency)} $currency")
                    appendLine("   • السعر النهائي الإجمالي للزبون: ${formatCurrencyAmount(grandClientPrice, currency)} $currency")
                }
                appendLine("⚠️ ملاحظة فنية: التخمين يعتمد على النشرات الفنية ومعدلات الاستهلاك المعتمدة؛ يُنصح بالمراجعة الميدانية لحالة السطح قبل الطلب النهائي.")
                appendLine()
            }
            val textNotes = notes.filter { it.type == "text" && it.content.isNotBlank() }
            if (textNotes.isNotEmpty()) {
                appendLine("📝 ملاحظات التنفيذ والموقع:")
                textNotes.forEach { n ->
                    appendLine("- ${n.content}")
                }
            }
            appendLine("— WADE PRO DECOR ULTIMATE v5.0")
        }
    }

    fun shareReport(context: Context, project: ProjectDocument, notes: List<SiteNoteDocument>, currency: String) {
        val report = buildShareReportText(project, notes, currency)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "تقرير ديكورات وكميات - ${project.name}")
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
        val jobName = "WadeProDecor_${project.name.take(30)}"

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
            val file = File(dir, "wade_decor_report_${System.currentTimeMillis()}.pdf")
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
            context.startActivity(Intent.createChooser(intent, "مشاركة تقرير PDF الديكوري"))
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
        val rightX = pageWidth - 38f
        val leftX = 38f
        val contentWidth = (rightX - leftX).toInt()

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B45309")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val bodyRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 11.5f
            textAlign = Paint.Align.RIGHT
        }
        val bodyBoldRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 12.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val bodyLeft = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 11.5f
            textAlign = Paint.Align.LEFT
        }
        val rtlTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 11.5f
        }
        val rtlBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rtlSmallPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 10f
        }
        val rtlWarnPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#92400E")
            textSize = 10f
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }
        val headerBg = Paint().apply { color = Color.parseColor("#F1F5F9") }
        val accentStripe = Paint().apply { color = Color.parseColor("#0F172A") }
        val goldLine = Paint().apply { color = Color.parseColor("#D97706"); strokeWidth = 2.5f }

        var pageNumber = 1
        var currentPage = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = currentPage.canvas
        var y = 48f

        fun finishCurrentPageFooter() {
            val footerY = pageHeight - 32f
            canvas.drawLine(leftX, footerY - 14f, rightX, footerY - 14f, linePaint)
            canvas.drawText("توقيع العميل / المنفذ: ........................", rightX, footerY, bodyRight)
            canvas.drawText("WADE PRO DECOR ULTIMATE v5.0 — صفحة $pageNumber", leftX, footerY, bodyLeft)
            pdf.finishPage(currentPage)
        }

        fun ensureSpace(requiredHeight: Float) {
            if (y + requiredHeight > pageHeight - 66f) {
                finishCurrentPageFooter()
                pageNumber++
                currentPage = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = currentPage.canvas
                y = 48f
            }
        }

        fun buildRtlLayout(text: String, paint: TextPaint, widthPx: Int): StaticLayout {
            return StaticLayout.Builder
                .obtain(text, 0, text.length, paint, widthPx.coerceAtLeast(60))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setLineSpacing(2f, 1.12f)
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

        // Luxury Decorative Header Band
        canvas.drawRect(leftX, y - 16f, rightX, y - 11f, accentStripe)
        y += 8f
        canvas.drawText("كشف ذرعة وتخمين ديكورات وتشطيبات حديثة", pageWidth / 2f, y, titlePaint)
        y += 16f
        canvas.drawText("WADE PRO DECOR ULTIMATE • DECORATIVE FINISHES & MODERN PAINTS", pageWidth / 2f, y, subPaint)
        y += 12f
        canvas.drawLine(leftX, y, rightX, y, goldLine)
        y += 22f

        canvas.drawText("المشروع / العميل: ${project.name}", rightX, y, bodyBoldRight)
        canvas.drawText("التاريخ: ${project.dateLabel}", leftX, y, bodyLeft)
        y += 24f

        val rooms = project.parsedRooms()
        val openings = project.parsedOpenings()
        val materials = project.parsedMaterials()
        val sketchLines = project.parsedSketchLines()
        val currency = project.currency.ifBlank { fallbackCurrency }
        val deductionMode = DeductionMode.fromCode(project.deductionMode)
        val areaBySystem = DecorCalculationEngine.calculateNetAreaBySystem(rooms, openings, deductionMode)

        // 1. Decorative BOQ Section
        if (rooms.isNotEmpty()) {
            ensureSpace(38f)
            canvas.drawRect(leftX, y - 14f, rightX, y + 10f, headerBg)
            canvas.drawText("١. ذرعة الديكورات الجدارية والأسقف", rightX - 8f, y + 2f, bodyBoldRight)
            canvas.drawText("المساحة", leftX + 8f, y + 2f, Paint(bodyLeft).apply { typeface = Typeface.DEFAULT_BOLD })
            y += 22f

            rooms.forEach { r ->
                val desc = r.displayName()
                val descLayout = buildRtlLayout(desc, rtlTextPaint, (contentWidth - 95).coerceAtLeast(180))
                val rowH = maxOf(descLayout.height.toFloat(), 17f)
                ensureSpace(rowH + 10f)
                canvas.save()
                canvas.translate(leftX + 90f, y - 11f)
                descLayout.draw(canvas)
                canvas.restore()
                canvas.drawText("${String.format(Locale.US, "%.2f", r.area)} m²", leftX + 6f, y + 2f, bodyLeft)
                y += rowH + 4f
                canvas.drawLine(leftX, y - 3f, rightX, y - 3f, linePaint)
                y += 7f
            }

            openings.forEach { o ->
                ensureSpace(22f)
                val redPaint = Paint(bodyRight).apply { color = Color.parseColor("#DC2626") }
                val redLeft = Paint(bodyLeft).apply { color = Color.parseColor("#DC2626") }
                val cnt = if (o.count > 1) " ×${o.count}" else ""
                canvas.drawText("خصم فتحة (${o.width} × ${o.height})$cnt — ${deductionMode.label}", rightX - 6f, y, redPaint)
                canvas.drawText("-${String.format(Locale.US, "%.2f", o.area)} m²", leftX + 6f, y, redLeft)
                y += 18f
            }

            // Independent net area per finish system
            if (areaBySystem.isNotEmpty()) {
                ensureSpace(30f + areaBySystem.size * 18f)
                y += 4f
                canvas.drawRect(leftX, y - 12f, rightX, y + 8f, Paint().apply { color = Color.parseColor("#EFF6FF") })
                canvas.drawText("توزيع المساحات الصافية المستقلة لكل نظام ديكور:", rightX - 8f, y + 2f, bodyBoldRight)
                y += 18f
                areaBySystem.forEach { (sysName, netSysArea) ->
                    canvas.drawText("• $sysName", rightX - 10f, y, bodyRight)
                    canvas.drawText(
                        "${String.format(Locale.US, "%.2f", netSysArea)} m²",
                        leftX + 8f,
                        y,
                        Paint(bodyLeft).apply { color = Color.parseColor("#1D4ED8"); typeface = Typeface.DEFAULT_BOLD }
                    )
                    y += 16f
                }
            }

            ensureSpace(34f)
            y += 4f
            canvas.drawRect(leftX, y - 14f, rightX, y + 10f, Paint().apply { color = Color.parseColor("#DCFCE7") })
            canvas.drawText("إجمالي المساحة الصافية للمشروع", rightX - 8f, y + 2f, bodyBoldRight)
            canvas.drawText(
                "${String.format(Locale.US, "%.2f", project.netArea)} m²",
                leftX + 8f,
                y + 2f,
                Paint(bodyLeft).apply {
                    color = Color.parseColor("#15803D")
                    typeface = Typeface.DEFAULT_BOLD
                }
            )
            y += 24f

            if (project.totalCost > 0.0) {
                ensureSpace(32f)
                canvas.drawRect(leftX, y - 14f, rightX, y + 10f, Paint().apply { color = Color.parseColor("#FEF3C7") })
                canvas.drawText("كلفة الذرعة المباشرة (${formatCurrencyAmount(project.unitPrice, currency)} /م²)", rightX - 8f, y + 2f, bodyBoldRight)
                canvas.drawText(
                    "${formatCurrencyAmount(project.totalCost, currency)} $currency",
                    leftX + 8f,
                    y + 2f,
                    Paint(bodyLeft).apply {
                        color = Color.parseColor("#B45309")
                        typeface = Typeface.DEFAULT_BOLD
                    }
                )
                y += 28f
            }
        }

        // 2. Detailed Decorative Materials & Cost Engine Section
        if (materials.isNotEmpty()) {
            ensureSpace(44f)
            canvas.drawRect(leftX, y - 14f, rightX, y + 10f, headerBg)
            canvas.drawText("٢. تخمين المواد الديكورية والعبوات والتكاليف", rightX - 8f, y + 2f, bodyBoldRight)
            y += 22f

            var totalMatAndPrep = 0.0
            var totalLabor = 0.0
            var totalProfit = 0.0
            var totalClientPrice = 0.0

            materials.values.forEach { m ->
                val itemCur = m.currency.ifBlank { currency }
                val zonePrefix = if (m.zoneLabel.isNotBlank()) "[${m.zoneLabel}] " else ""
                val brandInfo = if (m.manufacturer.isNotBlank()) " — ${m.manufacturer}" else ""
                val headerText = "◆ $zonePrefix${m.title}$brandInfo"

                val detailLines = buildString {
                    if (m.areaSqm > 0.0 && m.packagesRequired > 0) {
                        appendLine("المساحة: ${String.format(Locale.US, "%.2f", m.areaSqm)} m² | الاستهلاك: ${m.consumptionDisplay} | الطبقات: ${m.coats} | الهالك: ${String.format(Locale.US, "%.1f", m.wastePercent)}%")
                        appendLine("الكمية والعبوات المطلوبة: ${m.packagesRequired} ${m.packageUnit.ifBlank { "عبوة" }} (${m.primaryValue})")
                    } else {
                        appendLine(m.summary)
                    }
                    if (m.stagesSummary.isNotBlank()) {
                        appendLine("مراحل التنفيذ: ${m.stagesSummary}")
                    }
                    if (m.finalClientPrice > 0.0) {
                        appendLine(
                            "التكلفة — أساسي: ${formatCurrencyAmount(m.materialCost, itemCur)} | تحضير وحماية: ${formatCurrencyAmount(m.prepCost + m.finishCost, itemCur)} | أدوات: ${formatCurrencyAmount(m.consumablesCost, itemCur)} | عمالة: ${formatCurrencyAmount(m.laborCost, itemCur)} | ربح: ${formatCurrencyAmount(m.profitAmount, itemCur)}"
                        )
                        appendLine(
                            "تكلفة المتر: ${formatCurrencyAmount(m.costPerSqm, itemCur)} $itemCur/m²  •  السعر النهائي للزبون: ${formatCurrencyAmount(m.finalClientPrice, itemCur)} $itemCur"
                        )
                    }
                    if (m.tdsSource.isNotBlank()) {
                        append("المصدر الفني (TDS): ${m.tdsSource} [${m.confidenceLabel}]")
                    }
                }.trimEnd()

                val titleLayout = buildRtlLayout(headerText, rtlBoldPaint, contentWidth - 16)
                val bodyLayout = buildRtlLayout(detailLines, rtlSmallPaint, contentWidth - 16)
                val cardH = titleLayout.height + bodyLayout.height + 18f
                ensureSpace(cardH + 10f)

                val cardRect = RectF(leftX, y - 4f, rightX, y + cardH)
                canvas.drawRoundRect(cardRect, 6f, 6f, Paint().apply { color = Color.parseColor("#F8FAFC") })
                canvas.drawRoundRect(
                    cardRect,
                    6f,
                    6f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#CBD5E1")
                        style = Paint.Style.STROKE
                        strokeWidth = 1f
                    }
                )
                canvas.save()
                canvas.translate(leftX + 8f, y + 2f)
                titleLayout.draw(canvas)
                canvas.translate(0f, titleLayout.height + 4f)
                bodyLayout.draw(canvas)
                canvas.restore()

                y += cardH + 10f

                if (m.finalClientPrice > 0.0) {
                    totalMatAndPrep += (m.materialCost + m.prepCost + m.finishCost + m.consumablesCost)
                    totalLabor += m.laborCost
                    totalProfit += m.profitAmount
                    totalClientPrice += m.finalClientPrice
                }
            }

            if (totalClientPrice > 0.0) {
                ensureSpace(88f)
                val boxRect = RectF(leftX, y, rightX, y + 74f)
                canvas.drawRoundRect(boxRect, 8f, 8f, Paint().apply { color = Color.parseColor("#FEF3C7") })
                canvas.drawRoundRect(
                    boxRect,
                    8f,
                    8f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#D97706")
                        style = Paint.Style.STROKE
                        strokeWidth = 1.4f
                    }
                )
                var sy = y + 18f
                canvas.drawText("ملخص التكاليف والربح الإجمالي لتخمينات المشروع", rightX - 10f, sy, bodyBoldRight)
                sy += 17f
                canvas.drawText(
                    "المواد + التحضير + الحماية + الأدوات: ${formatCurrencyAmount(totalMatAndPrep, currency)} $currency",
                    rightX - 10f,
                    sy,
                    bodyRight
                )
                canvas.drawText("العمالة: ${formatCurrencyAmount(totalLabor, currency)} $currency", leftX + 10f, sy, bodyLeft)
                sy += 17f
                canvas.drawText("هامش الربح: ${formatCurrencyAmount(totalProfit, currency)} $currency", rightX - 10f, sy, bodyRight)
                canvas.drawText(
                    "النهائي: ${formatCurrencyAmount(totalClientPrice, currency)} $currency",
                    leftX + 10f,
                    sy,
                    Paint(bodyLeft).apply {
                        color = Color.parseColor("#92400E")
                        typeface = Typeface.DEFAULT_BOLD
                    }
                )
                y += 84f
            }

            val warnText = "تنبيه فني: جميع الكميات محسوبة وفق النشرات الفنية المعتمدة أو المعدلات المدخلة مع نسبة الهالك؛ تختلف الكمية الفعلية بحسب امتصاص السطح ومهارة التنفيذ، ويُنصح بالتحقق الميداني قبل الشراء."
            val warnLayout = buildRtlLayout(warnText, rtlWarnPaint, contentWidth - 16)
            ensureSpace(warnLayout.height + 16f)
            canvas.drawRect(leftX, y - 4f, rightX, y + warnLayout.height + 8f, Paint().apply { color = Color.parseColor("#FFFBEB") })
            canvas.save()
            canvas.translate(leftX + 8f, y + 2f)
            warnLayout.draw(canvas)
            canvas.restore()
            y += warnLayout.height + 16f
        }

        // 3. Embedded Vector CAD Sketch Blueprint
        if (sketchLines.isNotEmpty()) {
            val sketchBoxH = 170f
            ensureSpace(sketchBoxH + 38f)
            canvas.drawRect(leftX, y - 14f, rightX, y + 10f, headerBg)
            canvas.drawText("٣. المخطط الهندسي المحفوظ (${sketchLines.size} أضلاع)", rightX - 8f, y + 2f, bodyBoldRight)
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
            y += sketchBoxH + 16f
        }

        // 4. Text Site Notes
        val textNotes = notes.filter { it.type == "text" && it.content.isNotBlank() }
        if (textNotes.isNotEmpty()) {
            ensureSpace(40f)
            canvas.drawRect(leftX, y - 14f, rightX, y + 10f, headerBg)
            canvas.drawText("٤. ملاحظات التنفيذ والموقع", rightX - 8f, y + 2f, bodyBoldRight)
            y += 20f
            textNotes.forEach { n ->
                val h = drawWrappedRtlBlock("• ${n.content}", rtlTextPaint, leftX + 6f, contentWidth - 12)
                y += h + 5f
            }
            y += 10f
        }

        // 5. Embedded Site & Finish Photos (up to 6 photos, 2 per row)
        val photoNotes = notes.filter { it.type == "image" && it.content.isNotBlank() }.take(6)
        if (photoNotes.isNotEmpty()) {
            ensureSpace(44f)
            canvas.drawRect(leftX, y - 14f, rightX, y + 10f, headerBg)
            canvas.drawText("٥. صور التشطيب وتوثيق الموقع (${photoNotes.size})", rightX - 8f, y + 2f, bodyBoldRight)
            y += 20f

            val gap = 12f
            val colW = (contentWidth - gap) / 2f
            val imgH = 150f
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
