package com.example.ui

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.parseArabicDecimal
import com.example.export.ImageCompressor
import com.example.ui.theme.LocalWadeColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class PhotoDimLine(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val meters: Double,
    val label: String = ""
)

@Composable
fun PhotoDimensionEditor(
    sourceBitmap: Bitmap,
    projectName: String,
    currentLaserMeters: Double,
    onSnipeLaser: () -> Double,
    onSaveAnnotated: (base64Jpeg: String, caption: String) -> Unit,
    onTransferWallToBoq: ((length: Double, height: Double, label: String) -> Unit)? = null,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val wade = LocalWadeColors.current
    val scope = rememberCoroutineScope()

    val dimensions = remember { mutableStateListOf<PhotoDimLine>() }
    var caption by remember { mutableStateOf("") }
    var includeStamp by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }

    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var dragStartPx by remember { mutableStateOf<Offset?>(null) }
    var dragCurrentPx by remember { mutableStateOf<Offset?>(null) }

    // Pending newly drawn arrow waiting for meters value
    var pendingNormalized by remember { mutableStateOf<List<Float>?>(null) }
    var dimMetersInput by remember { mutableStateOf("") }
    var dimLabelInput by remember { mutableStateOf("") }

    val dateStr = remember {
        SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US).format(Date())
    }
    val stampText = remember(projectName, dateStr, dimensions.size) {
        val proj = projectName.ifBlank { "مشروع ميداني" }
        val dimsSuffix = if (dimensions.isNotEmpty()) " • ${dimensions.size} أبعاد" else ""
        "WADE PRO • $proj • $dateStr$dimsSuffix"
    }

    // Compute fitted image rectangle inside container box
    fun computeImageRect(container: IntSize): RectF {
        if (container.width <= 0 || container.height <= 0 || sourceBitmap.width <= 0 || sourceBitmap.height <= 0) {
            return RectF(0f, 0f, container.width.toFloat(), container.height.toFloat())
        }
        val imgRatio = sourceBitmap.width.toFloat() / sourceBitmap.height.toFloat()
        val boxRatio = container.width.toFloat() / container.height.toFloat()
        return if (imgRatio > boxRatio) {
            val drawW = container.width.toFloat()
            val drawH = drawW / imgRatio
            val offY = (container.height - drawH) / 2f
            RectF(0f, offY, drawW, offY + drawH)
        } else {
            val drawH = container.height.toFloat()
            val drawW = drawH * imgRatio
            val offX = (container.width - drawW) / 2f
            RectF(offX, 0f, offX + drawW, drawH)
        }
    }

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        BackHandler(enabled = !isSaving, onBack = onDismiss)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF070B14))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar
            Surface(
                color = Color(0xFF0F172A),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { if (!isSaving) onDismiss() },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = Color.White)
                        }
                        Column {
                            Text(
                                "ستوديو القياس فوق الصورة",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                "اسحب بإصبعك فوق الصورة لرسم سهم قياس",
                                style = MaterialTheme.typography.labelSmall,
                                color = wade.neonCyan
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(
                            onClick = { if (dimensions.isNotEmpty()) dimensions.removeAt(dimensions.lastIndex) },
                            enabled = dimensions.isNotEmpty(),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("photo_dim_undo")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "تراجع عن آخر بُعد",
                                tint = if (dimensions.isNotEmpty()) Color.White else Color.Gray
                            )
                        }
                        IconButton(
                            onClick = { dimensions.clear() },
                            enabled = dimensions.isNotEmpty(),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("photo_dim_clear")
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "مسح الأبعاد",
                                tint = if (dimensions.isNotEmpty()) wade.errorRed else Color.Gray
                            )
                        }
                    }
                }
            }

            // Interactive Photo Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .onSizeChanged { boxSize = it }
                    .pointerInput(boxSize, sourceBitmap) {
                        detectDragGestures(
                            onDragStart = { start ->
                                dragStartPx = start
                                dragCurrentPx = start
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                dragCurrentPx = change.position
                            },
                            onDragEnd = {
                                val s = dragStartPx
                                val e = dragCurrentPx
                                dragStartPx = null
                                dragCurrentPx = null
                                if (s != null && e != null && hypot(e.x - s.x, e.y - s.y) > 28f) {
                                    val rect = computeImageRect(boxSize)
                                    if (rect.width() > 1f && rect.height() > 1f) {
                                        val nx1 = ((s.x - rect.left) / rect.width()).coerceIn(0f, 1f)
                                        val ny1 = ((s.y - rect.top) / rect.height()).coerceIn(0f, 1f)
                                        val nx2 = ((e.x - rect.left) / rect.width()).coerceIn(0f, 1f)
                                        val ny2 = ((e.y - rect.top) / rect.height()).coerceIn(0f, 1f)
                                        pendingNormalized = listOf(nx1, ny1, nx2, ny2)
                                        dimMetersInput = if (currentLaserMeters > 0.0) {
                                            String.format(Locale.US, "%.2f", currentLaserMeters)
                                        } else {
                                            ""
                                        }
                                        dimLabelInput = ""
                                    }
                                }
                            },
                            onDragCancel = {
                                dragStartPx = null
                                dragCurrentPx = null
                            }
                        )
                    }
            ) {
                Image(
                    bitmap = sourceBitmap.asImageBitmap(),
                    contentDescription = "معاينة الصورة للقياس",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val rect = computeImageRect(boxSize)

                    val pillBgPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        color = AndroidColor.argb(215, 9, 14, 26)
                        style = AndroidPaint.Style.FILL
                    }
                    val pillBorderPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        color = AndroidColor.parseColor("#38BDF8")
                        style = AndroidPaint.Style.STROKE
                        strokeWidth = 2.5f
                    }
                    val labelPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        color = AndroidColor.parseColor("#FDE047")
                        textSize = 14.dp.toPx()
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        textAlign = AndroidPaint.Align.CENTER
                    }

                    dimensions.forEach { d ->
                        val p1 = Offset(rect.left + d.x1 * rect.width(), rect.top + d.y1 * rect.height())
                        val p2 = Offset(rect.left + d.x2 * rect.width(), rect.top + d.y2 * rect.height())
                        drawEngineeringDimensionLine(
                            start = p1,
                            end = p2,
                            lineColor = Color(0xFF38BDF8),
                            shadowColor = Color.Black.copy(alpha = 0.7f),
                            strokePx = 3.2.dp.toPx(),
                            arrowPx = 11.dp.toPx()
                        )
                        val mid = Offset((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f)
                        val text = buildString {
                            if (d.label.isNotBlank()) append("${d.label}: ")
                            append("${String.format(Locale.US, "%.2f", d.meters)} m")
                        }
                        val tw = labelPaint.measureText(text)
                        val padH = 10.dp.toPx()
                        val padV = 6.dp.toPx()
                        val box = RectF(
                            mid.x - tw / 2f - padH,
                            mid.y - labelPaint.textSize - padV,
                            mid.x + tw / 2f + padH,
                            mid.y + padV * 0.6f
                        )
                        drawContext.canvas.nativeCanvas.drawRoundRect(box, 16f, 16f, pillBgPaint)
                        drawContext.canvas.nativeCanvas.drawRoundRect(box, 16f, 16f, pillBorderPaint)
                        drawContext.canvas.nativeCanvas.drawText(
                            text,
                            mid.x,
                            box.centerY() + labelPaint.textSize * 0.35f,
                            labelPaint
                        )
                    }

                    // Active drag preview
                    val ds = dragStartPx
                    val de = dragCurrentPx
                    if (ds != null && de != null) {
                        drawEngineeringDimensionLine(
                            start = ds,
                            end = de,
                            lineColor = Color(0xFFFACC15),
                            shadowColor = Color.Black.copy(alpha = 0.6f),
                            strokePx = 3.dp.toPx(),
                            arrowPx = 10.dp.toPx()
                        )
                    }
                }

                // Live engineering stamp preview bar
                if (includeStamp) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, wade.cyberBlue.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = stampText,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Bottom Controls Panel
            Surface(
                color = Color(0xFF0F172A),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = includeStamp,
                            onClick = { includeStamp = !includeStamp },
                            label = { Text("ختم هندسي (مشروع + تاريخ)") },
                            modifier = Modifier.testTag("photo_stamp_toggle")
                        )
                        if (dimensions.size >= 2 && onTransferWallToBoq != null) {
                            OutlinedButton(
                                onClick = {
                                    val d1 = dimensions[0]
                                    val d2 = dimensions[1]
                                    onTransferWallToBoq(
                                        d1.meters,
                                        d2.meters,
                                        caption.ifBlank { "جدار من الصورة" }
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(40.dp)
                            ) {
                                Icon(Icons.Default.Straighten, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("ترحيل للذرعة", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = caption,
                            onValueChange = { caption = it },
                            placeholder = { Text("وصف الصورة / الموقع (اختياري)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("photo_caption_input")
                        )
                        Button(
                            onClick = {
                                if (isSaving) return@Button
                                isSaving = true
                                val dimsCopy = dimensions.toList()
                                val stamp = if (includeStamp) stampText else null
                                val summarySuffix = if (dimsCopy.isNotEmpty()) {
                                    " [" + dimsCopy.joinToString(" | ") { d ->
                                        val lbl = if (d.label.isNotBlank()) "${d.label} " else ""
                                        "$lbl${String.format(Locale.US, "%.2f", d.meters)}m"
                                    } + "]"
                                } else ""
                                val finalCaption = (caption.trim() + summarySuffix).trim()
                                scope.launch {
                                    val rendered = withContext(Dispatchers.Default) {
                                        renderAnnotatedBitmap(sourceBitmap, dimsCopy, stamp)
                                    }
                                    ImageCompressor.compressBitmapToBase64(rendered, 0)
                                        .onSuccess { b64 ->
                                            isSaving = false
                                            onSaveAnnotated(b64, finalCaption)
                                        }
                                        .onFailure {
                                            isSaving = false
                                            onShowMessage("تعذر حفظ الصورة المضغوطة")
                                        }
                                }
                            },
                            enabled = !isSaving,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = wade.successGreen, contentColor = Color.White),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("photo_save_annotated_button")
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("حفظ للمشروع")
                            }
                        }
                    }
                }
            }
        }
    }

    // Dimension Value Prompt Dialog
    if (pendingNormalized != null) {
        AlertDialog(
            onDismissRequest = { pendingNormalized = null },
            title = { Text("إدخال قياس السهم بالمتر") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = dimMetersInput,
                        onValueChange = { dimMetersInput = it },
                        label = { Text("الطول بالمتر (m)") },
                        placeholder = { Text("مثال: 3.85") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("photo_dim_meters_input")
                    )
                    OutlinedTextField(
                        value = dimLabelInput,
                        onValueChange = { dimLabelInput = it },
                        label = { Text("التسمية (اختياري: عرض، ارتفاع، شباك)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            val r = onSnipeLaser()
                            dimMetersInput = String.format(Locale.US, "%.2f", r)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.MyLocation, contentDescription = null, tint = wade.cyberBlue, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("التقاط القراءة من الليزر")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val m = parseArabicDecimal(dimMetersInput)
                        val coords = pendingNormalized
                        if (m != null && m > 0.0 && coords != null) {
                            dimensions.add(
                                PhotoDimLine(
                                    x1 = coords[0],
                                    y1 = coords[1],
                                    x2 = coords[2],
                                    y2 = coords[3],
                                    meters = m,
                                    label = dimLabelInput.trim()
                                )
                            )
                            pendingNormalized = null
                        } else {
                            onShowMessage("يرجى إدخال طول صحيح أكبر من صفر")
                        }
                    },
                    modifier = Modifier.testTag("photo_dim_confirm")
                ) { Text("تثبيت القياس") }
            },
            dismissButton = {
                TextButton(onClick = { pendingNormalized = null }) { Text("إلغاء") }
            }
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawEngineeringDimensionLine(
    start: Offset,
    end: Offset,
    lineColor: Color,
    shadowColor: Color,
    strokePx: Float,
    arrowPx: Float
) {
    // Shadow line for visibility on bright backgrounds
    drawLine(shadowColor, start, end, strokeWidth = strokePx + 3f, cap = StrokeCap.Round)
    drawLine(lineColor, start, end, strokeWidth = strokePx, cap = StrokeCap.Round)

    val angle = atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())
    val wingAngle = Math.toRadians(28.0)

    fun drawHead(tip: Offset, dirAngle: Double) {
        val pA = Offset(
            (tip.x + arrowPx * cos(dirAngle + wingAngle)).toFloat(),
            (tip.y + arrowPx * sin(dirAngle + wingAngle)).toFloat()
        )
        val pB = Offset(
            (tip.x + arrowPx * cos(dirAngle - wingAngle)).toFloat(),
            (tip.y + arrowPx * sin(dirAngle - wingAngle)).toFloat()
        )
        drawLine(shadowColor, tip, pA, strokeWidth = strokePx + 2f, cap = StrokeCap.Round)
        drawLine(shadowColor, tip, pB, strokeWidth = strokePx + 2f, cap = StrokeCap.Round)
        drawLine(lineColor, tip, pA, strokeWidth = strokePx, cap = StrokeCap.Round)
        drawLine(lineColor, tip, pB, strokeWidth = strokePx, cap = StrokeCap.Round)
    }

    drawHead(start, angle)
    drawHead(end, angle + Math.PI)
}

private fun renderAnnotatedBitmap(
    source: Bitmap,
    dims: List<PhotoDimLine>,
    stampText: String?
): Bitmap {
    val maxSide = maxOf(source.width, source.height)
    val base = if (maxSide > 1080) {
        val scale = 1080f / maxSide.toFloat()
        Bitmap.createScaledBitmap(
            source,
            (source.width * scale).toInt().coerceAtLeast(1),
            (source.height * scale).toInt().coerceAtLeast(1),
            true
        )
    } else {
        source
    }
    val out = base.copy(Bitmap.Config.ARGB_8888, true)
    val canvas = AndroidCanvas(out)
    val w = out.width.toFloat()
    val h = out.height.toFloat()
    val scaleFactor = (minOf(w, h) / 720f).coerceIn(0.65f, 1.8f)

    val shadowPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(190, 0, 0, 0)
        strokeWidth = 7f * scaleFactor
        strokeCap = AndroidPaint.Cap.ROUND
    }
    val linePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#38BDF8")
        strokeWidth = 4f * scaleFactor
        strokeCap = AndroidPaint.Cap.ROUND
    }
    val pillBgPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(220, 9, 14, 26)
        style = AndroidPaint.Style.FILL
    }
    val pillBorderPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#38BDF8")
        style = AndroidPaint.Style.STROKE
        strokeWidth = 2.5f * scaleFactor
    }
    val textPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#FDE047")
        textSize = 26f * scaleFactor
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = AndroidPaint.Align.CENTER
    }

    val arrowLen = 20f * scaleFactor
    val wingAngle = Math.toRadians(28.0)

    dims.forEach { d ->
        val x1 = d.x1 * w
        val y1 = d.y1 * h
        val x2 = d.x2 * w
        val y2 = d.y2 * h
        canvas.drawLine(x1, y1, x2, y2, shadowPaint)
        canvas.drawLine(x1, y1, x2, y2, linePaint)

        val angle = atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())
        fun drawHead(tx: Float, ty: Float, a: Double) {
            val ax = (tx + arrowLen * cos(a + wingAngle)).toFloat()
            val ay = (ty + arrowLen * sin(a + wingAngle)).toFloat()
            val bx = (tx + arrowLen * cos(a - wingAngle)).toFloat()
            val by = (ty + arrowLen * sin(a - wingAngle)).toFloat()
            canvas.drawLine(tx, ty, ax, ay, shadowPaint)
            canvas.drawLine(tx, ty, bx, by, shadowPaint)
            canvas.drawLine(tx, ty, ax, ay, linePaint)
            canvas.drawLine(tx, ty, bx, by, linePaint)
        }
        drawHead(x1, y1, angle)
        drawHead(x2, y2, angle + Math.PI)

        val midX = (x1 + x2) / 2f
        val midY = (y1 + y2) / 2f
        val label = buildString {
            if (d.label.isNotBlank()) append("${d.label}: ")
            append("${String.format(Locale.US, "%.2f", d.meters)} m")
        }
        val tw = textPaint.measureText(label)
        val padH = 14f * scaleFactor
        val padV = 9f * scaleFactor
        val rect = RectF(
            (midX - tw / 2f - padH).coerceAtLeast(8f),
            (midY - textPaint.textSize - padV).coerceAtLeast(8f),
            (midX + tw / 2f + padH).coerceAtMost(w - 8f),
            (midY + padV * 0.6f).coerceAtMost(h - 8f)
        )
        canvas.drawRoundRect(rect, 14f * scaleFactor, 14f * scaleFactor, pillBgPaint)
        canvas.drawRoundRect(rect, 14f * scaleFactor, 14f * scaleFactor, pillBorderPaint)
        canvas.drawText(label, rect.centerX(), rect.centerY() + textPaint.textSize * 0.34f, textPaint)
    }

    if (!stampText.isNullOrBlank()) {
        val barH = 44f * scaleFactor
        val barRect = RectF(0f, h - barH, w, h)
        canvas.drawRect(barRect, AndroidPaint().apply { color = AndroidColor.argb(195, 7, 11, 20) })
        val stampPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.WHITE
            textSize = 20f * scaleFactor
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = AndroidPaint.Align.CENTER
        }
        canvas.drawText(stampText, w / 2f, h - barH * 0.32f, stampPaint)
    }

    return out
}
