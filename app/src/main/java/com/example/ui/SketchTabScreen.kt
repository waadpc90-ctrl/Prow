package com.example.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.decor.DecorSystemType
import com.example.data.ProjectDocument
import com.example.data.SketchLine
import com.example.data.parseArabicDecimal
import com.example.ui.components.LaserInputField
import com.example.ui.components.ProjectSelectorDropdown
import com.example.ui.theme.DigitalTechnicalStyle
import com.example.ui.theme.LocalWadeColors
import com.example.viewmodel.SketchUiState
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.round
import kotlin.math.sin

@Composable
fun SketchTabScreen(
    sketchState: SketchUiState,
    projects: List<ProjectDocument>,
    currentLaserMeters: Double,
    onSnipeLaser: () -> Double?,
    onAddLine: (SketchLine) -> Unit,
    onUndo: () -> Unit,
    onClear: () -> Unit,
    onToggleSnap: () -> Unit,
    onAutoScale: () -> Boolean,
    onSetRoomName: (String) -> Unit,
    onSetHeight: (String) -> Unit,
    onSetOpeningsDeduct: (String) -> Unit,
    onTransferToFullHouse: (includeCeiling: Boolean) -> String?,
    onSendAreaToMaterials: (areaSqm: Double, zoneLabel: String, systemType: DecorSystemType) -> Unit,
    onLoadProjectSketch: (List<SketchLine>) -> Unit,
    onSaveSketchToProject: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val wade = LocalWadeColors.current
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var startNormalized by remember { mutableStateOf<Offset?>(null) }
    var dragCurrentNormalized by remember { mutableStateOf<Offset?>(null) }
    var pendingSegment by remember { mutableStateOf<Pair<Offset, Offset>?>(null) }
    var lengthInput by remember { mutableStateOf("") }
    var selectedProjectId by remember { mutableStateOf<String?>(projects.firstOrNull()?.id) }
    var showBoqGeneratorDialog by remember { mutableStateOf(false) }

    val metrics = remember(sketchState) { sketchState.computeMetrics() }

    fun snapToVertexOrAngle(
        rawNorm: Offset,
        anchorNorm: Offset?,
        w: Float,
        h: Float
    ): Offset {
        val snapRadiusPx = 28f
        for (line in sketchState.lines) {
            val v1 = Offset(line.x1, line.y1)
            val v2 = Offset(line.x2, line.y2)
            if (hypot((rawNorm.x - v1.x) * w, (rawNorm.y - v1.y) * h) <= snapRadiusPx) return v1
            if (hypot((rawNorm.x - v2.x) * w, (rawNorm.y - v2.y) * h) <= snapRadiusPx) return v2
        }
        if (sketchState.snapEnabled && anchorNorm != null) {
            val dx = (rawNorm.x - anchorNorm.x) * w
            val dy = (rawNorm.y - anchorNorm.y) * h
            val dist = hypot(dx, dy)
            val angle = atan2(dy.toDouble(), dx.toDouble())
            val snappedAngle = round(angle / (Math.PI / 4.0)) * (Math.PI / 4.0)
            return Offset(
                (anchorNorm.x + (cos(snappedAngle).toFloat() * dist) / w).coerceIn(0.02f, 0.98f),
                (anchorNorm.y + (sin(snappedAngle).toFloat() * dist) / h).coerceIn(0.02f, 0.98f)
            )
        }
        return rawNorm
    }

    fun finishSegment(p1: Offset, p2: Offset, w: Float, h: Float) {
        if (hypot((p2.x - p1.x) * w, (p2.y - p1.y) * h) < 14f) return
        pendingSegment = p1 to p2
        lengthInput = if (currentLaserMeters > 0.0) {
            String.format(Locale.US, "%.2f", currentLaserMeters)
        } else {
            ""
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Toolbar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, wade.glassBorder)
                ) {
                    IconButton(
                        onClick = {
                            if (startNormalized != null) {
                                startNormalized = null
                                dragCurrentNormalized = null
                            } else {
                                onUndo()
                            }
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("sketch_undo_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = stringResource(R.string.cd_undo)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = wade.errorRed.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, wade.errorRed.copy(alpha = 0.3f))
                ) {
                    IconButton(
                        onClick = {
                            startNormalized = null
                            dragCurrentNormalized = null
                            onClear()
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("sketch_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = stringResource(R.string.cd_clear),
                            tint = wade.errorRed
                        )
                    }
                }
                Surface(
                    onClick = {
                        if (onAutoScale()) {
                            onShowMessage("تم ضبط المخطط بمقياس رسم حقيقي")
                        } else {
                            onShowMessage("ارسم ضلعاً واحداً على الأقل أولاً")
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = wade.neonCyan.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, wade.neonCyan.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("sketch_autoscale_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Architecture, contentDescription = null, tint = wade.neonCyan, modifier = Modifier.size(16.dp))
                        Text("مقياس حقيقي", style = MaterialTheme.typography.labelSmall, color = wade.neonCyan)
                    }
                }
            }

            FilterChip(
                selected = sketchState.snapEnabled,
                onClick = onToggleSnap,
                label = { Text("45°/90°", style = MaterialTheme.typography.labelSmall) },
                leadingIcon = {
                    Icon(Icons.Default.GridOn, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                modifier = Modifier.testTag("sketch_snap_toggle")
            )
        }

        // Drawing Canvas
        val labelColor = MaterialTheme.colorScheme.onSurface.toArgb()
        val labelBgColor = MaterialTheme.colorScheme.surfaceContainerHigh.toArgb()

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, wade.glassBorder),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(sketchState.snapEnabled, sketchState.lines, canvasSize, currentLaserMeters) {
                            detectTapGestures { tapOffset ->
                                if (canvasSize.width == 0 || canvasSize.height == 0) return@detectTapGestures
                                val w = canvasSize.width.toFloat()
                                val h = canvasSize.height.toFloat()
                                val rawNorm = Offset(
                                    (tapOffset.x / w).coerceIn(0.02f, 0.98f),
                                    (tapOffset.y / h).coerceIn(0.02f, 0.98f)
                                )
                                val currentStart = startNormalized
                                if (currentStart == null) {
                                    startNormalized = snapToVertexOrAngle(rawNorm, null, w, h)
                                } else {
                                    val snappedEnd = snapToVertexOrAngle(rawNorm, currentStart, w, h)
                                    startNormalized = null
                                    dragCurrentNormalized = null
                                    finishSegment(currentStart, snappedEnd, w, h)
                                }
                            }
                        }
                        .pointerInput(sketchState.snapEnabled, sketchState.lines, canvasSize, currentLaserMeters) {
                            detectDragGestures(
                                onDragStart = { startOffset ->
                                    if (canvasSize.width == 0 || canvasSize.height == 0) return@detectDragGestures
                                    val w = canvasSize.width.toFloat()
                                    val h = canvasSize.height.toFloat()
                                    val rawNorm = Offset(
                                        (startOffset.x / w).coerceIn(0.02f, 0.98f),
                                        (startOffset.y / h).coerceIn(0.02f, 0.98f)
                                    )
                                    val snappedStart = snapToVertexOrAngle(rawNorm, null, w, h)
                                    startNormalized = snappedStart
                                    dragCurrentNormalized = snappedStart
                                },
                                onDrag = { change, _ ->
                                    if (canvasSize.width == 0 || canvasSize.height == 0) return@detectDragGestures
                                    change.consume()
                                    val w = canvasSize.width.toFloat()
                                    val h = canvasSize.height.toFloat()
                                    val rawNorm = Offset(
                                        (change.position.x / w).coerceIn(0.02f, 0.98f),
                                        (change.position.y / h).coerceIn(0.02f, 0.98f)
                                    )
                                    dragCurrentNormalized = snapToVertexOrAngle(rawNorm, startNormalized, w, h)
                                },
                                onDragEnd = {
                                    val w = canvasSize.width.toFloat()
                                    val h = canvasSize.height.toFloat()
                                    val s = startNormalized
                                    val e = dragCurrentNormalized
                                    startNormalized = null
                                    dragCurrentNormalized = null
                                    if (s != null && e != null && w > 0f && h > 0f) {
                                        finishSegment(s, e, w, h)
                                    }
                                },
                                onDragCancel = {
                                    startNormalized = null
                                    dragCurrentNormalized = null
                                }
                            )
                        }
                        .testTag("sketch_canvas")
                ) {
                    // Blueprint grid
                    val step = 24.dp.toPx()
                    val gridColor = wade.cyberBlue.copy(alpha = 0.12f)
                    var gx = 0f
                    while (gx < size.width) {
                        drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                        gx += step
                    }
                    var gy = 0f
                    while (gy < size.height) {
                        drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                        gy += step
                    }

                    // Translucent polygon fill when 3+ edges are drawn
                    if (sketchState.lines.size >= 3) {
                        val polyPath = Path().apply {
                            val first = sketchState.lines.first()
                            moveTo(first.x1 * size.width, first.y1 * size.height)
                            sketchState.lines.forEach { l ->
                                lineTo(l.x2 * size.width, l.y2 * size.height)
                            }
                            close()
                        }
                        drawPath(
                            path = polyPath,
                            color = (if (metrics.isClosedPolygon) wade.successGreen else wade.cyberBlue).copy(alpha = 0.10f)
                        )
                    }

                    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = labelColor
                        textSize = 13.dp.toPx()
                        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                        textAlign = Paint.Align.CENTER
                    }
                    val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = labelBgColor
                    }

                    sketchState.lines.forEach { line ->
                        val p1 = Offset(line.x1 * size.width, line.y1 * size.height)
                        val p2 = Offset(line.x2 * size.width, line.y2 * size.height)
                        drawLine(
                            color = wade.cyberBlue,
                            start = p1,
                            end = p2,
                            strokeWidth = 4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawCircle(wade.neonCyan, radius = 5.dp.toPx(), center = p1)
                        drawCircle(wade.neonCyan, radius = 5.dp.toPx(), center = p2)

                        val mx = (p1.x + p2.x) / 2f
                        val my = (p1.y + p2.y) / 2f - 12.dp.toPx()
                        val label = "${String.format(Locale.US, "%.2f", line.lengthMeters)}m"
                        val textW = textPaint.measureText(label)
                        drawContext.canvas.nativeCanvas.drawRoundRect(
                            mx - textW / 2f - 10f,
                            my - 28f,
                            mx + textW / 2f + 10f,
                            my + 8f,
                            10f,
                            10f,
                            pillPaint
                        )
                        drawContext.canvas.nativeCanvas.drawText(label, mx, my - 4f, textPaint)
                    }

                    val st = startNormalized
                    val cur = dragCurrentNormalized
                    if (st != null && cur != null && st != cur) {
                        val sp = Offset(st.x * size.width, st.y * size.height)
                        val ep = Offset(cur.x * size.width, cur.y * size.height)
                        drawLine(
                            color = wade.neonCyan,
                            start = sp,
                            end = ep,
                            strokeWidth = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                        )
                        drawCircle(wade.neonCyan, radius = 6.dp.toPx(), center = ep)
                    }

                    startNormalized?.let { anchor ->
                        val sp = Offset(anchor.x * size.width, anchor.y * size.height)
                        drawCircle(wade.errorRed, radius = 8.dp.toPx(), center = sp)
                        drawCircle(Color.White, radius = 3.dp.toPx(), center = sp)
                    }
                }

                // Live Metrics Overlay Pill (Perimeter + Shoelace Floor Area)
                if (sketchState.lines.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, wade.cyberBlue.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "المحيط: ${String.format(Locale.US, "%.2f", metrics.perimeterMeters)} m",
                                style = MaterialTheme.typography.labelSmall,
                                color = wade.neonCyan,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        if (metrics.floorAreaSqm > 0.01) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = wade.successGreen.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, wade.successGreen.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "الأرضية: ${String.format(Locale.US, "%.2f", metrics.floorAreaSqm)} m²",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = wade.successGreen,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Smart CAD -> BOQ & Project Save Bar
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, wade.glassBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (sketchState.lines.isNotEmpty()) {
                    Button(
                        onClick = { showBoqGeneratorDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = wade.successGreen,
                            contentColor = Color(0xFF0B111E)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("sketch_generate_boq_button")
                    ) {
                        Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "توليد كميات الغرفة (جدران + أرضية + إزارة)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Text(
                        text = "اسحب بإصبعك لرسم أضلاع الغرفة (حتى أشكال L أو غير منتظمة) ثم اضغط «مقياس حقيقي» لتوليد الكميات تلقائياً.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProjectSelectorDropdown(
                        projects = projects,
                        selectedProjectId = selectedProjectId,
                        onSelectProject = { projId ->
                            selectedProjectId = projId
                            val existing = projects.firstOrNull { it.id == projId }?.parsedSketchLines().orEmpty()
                            if (existing.isNotEmpty() && sketchState.lines.isEmpty()) {
                                onLoadProjectSketch(existing)
                                onShowMessage("تم تحميل المخطط المحفوظ للمشروع")
                            }
                        },
                        placeholder = "ربط المخطط بمشروع...",
                        modifier = Modifier.weight(1f),
                        testTag = "sketch_project_selector"
                    )
                    Button(
                        onClick = {
                            val pid = selectedProjectId
                            if (pid.isNullOrBlank()) {
                                onShowMessage("يرجى اختيار مشروع أولاً")
                            } else if (sketchState.lines.isEmpty()) {
                                onShowMessage("ارسم خطاً واحداً على الأقل قبل الحفظ")
                            } else {
                                onSaveSketchToProject(pid)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = wade.cyberBlue),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("sketch_save_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("حفظ")
                    }
                }
            }
        }
    }

    // Segment Length Input Dialog (with Arabic digits support)
    if (pendingSegment != null) {
        val (p1, p2) = pendingSegment!!
        AlertDialog(
            onDismissRequest = { pendingSegment = null },
            title = { Text("أدخل طول الضلع (بالمتر)") },
            text = {
                LaserInputField(
                    value = lengthInput,
                    onValueChange = { lengthInput = it },
                    placeholder = "الطول المقاس (m)",
                    onSnipeClick = {
                        val v = onSnipeLaser()
                        if (v != null) {
                            lengthInput = String.format(Locale.US, "%.2f", v)
                        } else {
                            onShowMessage("فعّل الليزر أو وضع المحاكاة من زر البلوتوث")
                        }
                    },
                    testTagPrefix = "sketch_length"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val len = parseArabicDecimal(lengthInput)
                        if (len != null && len > 0.0) {
                            onAddLine(SketchLine(p1.x, p1.y, p2.x, p2.y, len))
                            pendingSegment = null
                        } else {
                            onShowMessage("يرجى إدخال طول صحيح")
                        }
                    }
                ) { Text("إضافة") }
            },
            dismissButton = {
                TextButton(onClick = { pendingSegment = null }) { Text("إلغاء") }
            }
        )
    }

    // Smart CAD -> BOQ & Materials Package Generator Dialog
    if (showBoqGeneratorDialog) {
        val m = sketchState.computeMetrics()
        AlertDialog(
            onDismissRequest = { showBoqGeneratorDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Architecture, contentDescription = null, tint = wade.neonCyan)
                    Text("التوأم الذكي للغرفة (CAD → BOQ)")
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = sketchState.roomName,
                        onValueChange = onSetRoomName,
                        placeholder = { Text("اسم الغرفة (مثال: الصالة، مطبخ L)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LaserInputField(
                            value = sketchState.ceilingHeightInput,
                            onValueChange = onSetHeight,
                            placeholder = "الارتفاع H (m)",
                            onSnipeClick = {
                                val v = onSnipeLaser()
                                if (v != null) onSetHeight(String.format(Locale.US, "%.2f", v))
                            },
                            modifier = Modifier.weight(1f),
                            testTagPrefix = "cad_height"
                        )
                        LaserInputField(
                            value = sketchState.openingsDeductInput,
                            onValueChange = onSetOpeningsDeduct,
                            placeholder = "فتحات (m²)",
                            onSnipeClick = {},
                            accentColor = wade.errorRed,
                            modifier = Modifier.weight(1f),
                            testTagPrefix = "cad_openings"
                        )
                    }

                    // Derived Room Quantities Package
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, wade.cyberBlue.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            CadMetricRow("مساحة الأرضية / السقف", "${String.format(Locale.US, "%.2f", m.floorAreaSqm)} m²", wade.successGreen)
                            CadMetricRow("مساحة الجدران الصافية", "${String.format(Locale.US, "%.2f", m.wallsNetSqm)} m²", wade.neonCyan)
                            CadMetricRow("إجمالي الغرفة (جدران + سقف)", "${String.format(Locale.US, "%.2f", m.roomWithCeilingSqm)} m²", wade.cyberBlue)
                            HorizontalDivider(color = wade.glassBorder)
                            CadMetricRow("طول الإزارة / الكورنيش", "${String.format(Locale.US, "%.2f", m.skirtingMeters)} m", wade.dataYellow)
                        }
                    }

                    Button(
                        onClick = {
                            val err = onTransferToFullHouse(true)
                            if (err != null) onShowMessage(err)
                            else {
                                showBoqGeneratorDialog = false
                                onShowMessage("تم ترحيل الغرفة (جدران + سقف) إلى الذرعة الشاملة")
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = wade.cyberBlue),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Straighten, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ترحيل للذرعة (جدران + سقف)")
                    }

                    OutlinedButton(
                        onClick = {
                            val err = onTransferToFullHouse(false)
                            if (err != null) onShowMessage(err)
                            else {
                                showBoqGeneratorDialog = false
                                onShowMessage("تم ترحيل الجدران فقط إلى الذرعة الشاملة")
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("ترحيل للذرعة (جدران فقط)")
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                if (m.floorAreaSqm <= 0.01) {
                                    onShowMessage("ارسم 3 أضلاع على الأقل لحساب مساحة السقف")
                                } else {
                                    showBoqGeneratorDialog = false
                                    onSendAreaToMaterials(
                                        m.floorAreaSqm,
                                        sketchState.roomName.ifBlank { "سقف المخطط" },
                                        DecorSystemType.GYPSUM_DECOR
                                    )
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Inventory2, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("جبس السقف", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = {
                                if (m.wallsNetSqm <= 0.01) {
                                    onShowMessage("أدخل الارتفاع لحساب الجدران")
                                } else {
                                    showBoqGeneratorDialog = false
                                    onSendAreaToMaterials(
                                        m.wallsNetSqm,
                                        sketchState.roomName.ifBlank { "جدران المخطط" },
                                        DecorSystemType.MARMORINO_CLASSICO
                                    )
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Inventory2, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ديكور/صبغ الجدران", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBoqGeneratorDialog = false }) { Text("إغلاق") }
            }
        )
    }
}

@Composable
private fun CadMetricRow(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
        Text(value, style = DigitalTechnicalStyle, color = color)
    }
}
