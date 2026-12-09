package com.example.viewmodel

import androidx.lifecycle.ViewModel
import com.example.data.ConcreteMixRatio
import com.example.data.DeductionMode
import com.example.data.MaterialCategory
import com.example.data.MaterialEstimate
import com.example.data.OpeningDeduction
import com.example.data.RoomMeasurement
import com.example.data.SketchLine
import com.example.data.parseArabicDecimal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

enum class FullHouseMode {
    ROOM_WITH_CEILING,
    ROOM_WALLS_ONLY,
    SINGLE_WALL
}

data class FullHouseUiState(
    val mode: FullHouseMode = FullHouseMode.ROOM_WITH_CEILING,
    val roomLabel: String = "",
    val roomTrade: String = "عام",
    val fixedHeight: String = "",
    val roomLength: String = "",
    val roomWidth: String = "",
    val wallLength: String = "",
    val wallWidth: String = "",
    val multiplier: String = "1",
    val openingWidth: String = "",
    val openingHeight: String = "",
    val openingMultiplier: String = "1",
    val deductionMode: DeductionMode = DeductionMode.FULL,
    val unitPrice: String = "",
    val rooms: List<RoomMeasurement> = emptyList(),
    val openings: List<OpeningDeduction> = emptyList()
) {
    val grossArea: Double get() = rooms.sumOf { it.area }
    val openingsTotalArea: Double get() = openings.sumOf { it.area }
    val effectiveDeduction: Double
        get() = when (deductionMode) {
            DeductionMode.FULL -> openingsTotalArea
            DeductionMode.HALF -> openingsTotalArea / 2.0
            DeductionMode.NONE -> 0.0
        }
    val netArea: Double get() = max(0.0, grossArea - effectiveDeduction)
    val totalCost: Double get() = netArea * (parseArabicDecimal(unitPrice) ?: 0.0)
}

data class MaterialsUiState(
    val selectedCategory: MaterialCategory = MaterialCategory.BRICK,
    val zoneLabel: String = "",
    val brickWallThicknessCm: Int = 24,
    val lengthInput: String = "",
    val heightOrWidthInput: String = "",
    val deductionSqmInput: String = "",
    val wasteOverridePercent: Int? = null,
    val paintLayers: Int = 2,
    val tileAreaSqm: Double = 0.36,
    val concreteThicknessMeters: String = "0.10",
    val concreteMixRatio: ConcreteMixRatio = ConcreteMixRatio.M20_1_2_4,
    val disclaimerAccepted: Boolean = false,
    val lastResult: MaterialEstimate? = null
)

data class PythagorasUiState(
    val hypotenuse: String = "",
    val base: String = ""
) {
    val calculatedHeight: Double?
        get() {
            val h = parseArabicDecimal(hypotenuse) ?: return null
            val b = parseArabicDecimal(base) ?: return null
            return if (h > b && h > 0.0 && b >= 0.0) sqrt(h * h - b * b) else null
        }
}

data class QuickWallUiState(
    val fixedHeight: String = "",
    val currentLengthInput: String = "",
    val lengths: List<Double> = emptyList()
) {
    val totalArea: Double get() = lengths.sum() * (parseArabicDecimal(fixedHeight) ?: 0.0)
}

data class StakeOutUiState(
    val targetMetersInput: String = "0.60",
    val manualSliderCm: Float = 0f
) {
    val targetMeters: Double get() = (parseArabicDecimal(targetMetersInput) ?: 0.60).coerceAtLeast(0.05)
}

data class SketchMetrics(
    val perimeterMeters: Double = 0.0,
    val floorAreaSqm: Double = 0.0,
    val isClosedPolygon: Boolean = false,
    val wallsGrossSqm: Double = 0.0,
    val wallsNetSqm: Double = 0.0,
    val roomWithCeilingSqm: Double = 0.0,
    val skirtingMeters: Double = 0.0,
    val vertexCount: Int = 0
)

data class SketchUiState(
    val lines: List<SketchLine> = emptyList(),
    val snapEnabled: Boolean = true,
    val roomName: String = "",
    val ceilingHeightInput: String = "3.00",
    val openingsDeductInput: String = "0"
) {
    fun computeMetrics(): SketchMetrics {
        if (lines.isEmpty()) return SketchMetrics()
        val perimeter = lines.sumOf { it.lengthMeters }
        val height = (parseArabicDecimal(ceilingHeightInput) ?: 3.0).coerceAtLeast(0.0)
        val openings = (parseArabicDecimal(openingsDeductInput) ?: 0.0).coerceAtLeast(0.0)
        val wallsGross = perimeter * height
        val wallsNet = max(0.0, wallsGross - openings)

        // Reconstruct real-meter polygon vertices sequentially using each line's direction & real length
        val pts = mutableListOf(0.0 to 0.0)
        var cx = 0.0
        var cy = 0.0
        for (line in lines) {
            val dx = (line.x2 - line.x1).toDouble()
            val dy = (line.y2 - line.y1).toDouble()
            val ang = atan2(dy, dx)
            cx += cos(ang) * line.lengthMeters
            cy += sin(ang) * line.lengthMeters
            pts.add(cx to cy)
        }

        // Determine closure: either drawn start/end are close or real-meter endpoints are close
        val firstLine = lines.first()
        val lastLine = lines.last()
        val normGap = hypot((lastLine.x2 - firstLine.x1).toDouble(), (lastLine.y2 - firstLine.y1).toDouble())
        val meterGap = hypot(cx, cy)
        val isClosed = lines.size >= 3 && (normGap < 0.09 || meterGap < max(0.65, perimeter * 0.08))

        // Shoelace formula for exact polygon area (works for L-shape, T-shape, irregular rooms)
        var area2 = 0.0
        if (lines.size >= 3) {
            val n = pts.size
            for (i in 0 until n) {
                val (x1, y1) = pts[i]
                val (x2, y2) = pts[(i + 1) % n]
                area2 += (x1 * y2 - x2 * y1)
            }
        }
        val floorArea = if (lines.size >= 3) abs(area2) / 2.0 else 0.0

        return SketchMetrics(
            perimeterMeters = perimeter,
            floorAreaSqm = floorArea,
            isClosedPolygon = isClosed,
            wallsGrossSqm = wallsGross,
            wallsNetSqm = wallsNet,
            roomWithCeilingSqm = wallsNet + floorArea,
            skirtingMeters = perimeter,
            vertexCount = pts.size - 1
        )
    }
}

class ToolsViewModel : ViewModel() {

    private val _fullHouse = MutableStateFlow(FullHouseUiState())
    val fullHouse: StateFlow<FullHouseUiState> = _fullHouse.asStateFlow()

    private val _materials = MutableStateFlow(MaterialsUiState())
    val materials: StateFlow<MaterialsUiState> = _materials.asStateFlow()

    private val _pythagoras = MutableStateFlow(PythagorasUiState())
    val pythagoras: StateFlow<PythagorasUiState> = _pythagoras.asStateFlow()

    private val _quickWall = MutableStateFlow(QuickWallUiState())
    val quickWall: StateFlow<QuickWallUiState> = _quickWall.asStateFlow()

    private val _stakeOut = MutableStateFlow(StakeOutUiState())
    val stakeOut: StateFlow<StakeOutUiState> = _stakeOut.asStateFlow()

    private val _sketch = MutableStateFlow(SketchUiState())
    val sketch: StateFlow<SketchUiState> = _sketch.asStateFlow()

    // --- 1. Full House ---
    fun setFhMode(mode: FullHouseMode) = _fullHouse.update { it.copy(mode = mode) }
    fun setFhRoomLabel(v: String) = _fullHouse.update { it.copy(roomLabel = v.take(60)) }
    fun setFhRoomTrade(v: String) = _fullHouse.update { it.copy(roomTrade = v) }
    fun setFhHeight(v: String) = _fullHouse.update { it.copy(fixedHeight = v) }
    fun setFhRoomLength(v: String) = _fullHouse.update { it.copy(roomLength = v) }
    fun setFhRoomWidth(v: String) = _fullHouse.update { it.copy(roomWidth = v) }
    fun setFhWallLength(v: String) = _fullHouse.update { it.copy(wallLength = v) }
    fun setFhWallWidth(v: String) = _fullHouse.update { it.copy(wallWidth = v) }
    fun setFhMultiplier(v: String) = _fullHouse.update { it.copy(multiplier = v) }
    fun setFhOpeningWidth(v: String) = _fullHouse.update { it.copy(openingWidth = v) }
    fun setFhOpeningHeight(v: String) = _fullHouse.update { it.copy(openingHeight = v) }
    fun setFhOpeningMultiplier(v: String) = _fullHouse.update { it.copy(openingMultiplier = v) }
    fun setFhDeductionMode(mode: DeductionMode) = _fullHouse.update { it.copy(deductionMode = mode) }
    fun setFhUnitPrice(v: String) = _fullHouse.update { it.copy(unitPrice = v) }

    fun addFullHouseItem(): String? {
        val st = _fullHouse.value
        val mult = (parseArabicDecimal(st.multiplier)?.toInt() ?: 1).coerceAtLeast(1)
        val cleanLabel = st.roomLabel.trim()
        val cleanTrade = st.roomTrade.trim()
        if (st.mode != FullHouseMode.SINGLE_WALL) {
            val h = parseArabicDecimal(st.fixedHeight) ?: 0.0
            val l = parseArabicDecimal(st.roomLength) ?: 0.0
            val w = parseArabicDecimal(st.roomWidth) ?: 0.0
            if (h <= 0.0 || l <= 0.0 || w <= 0.0) return "يرجى إدخال الطول والعرض والارتفاع"
            val wallsArea = 2.0 * (l + w) * h
            val includeCeiling = st.mode == FullHouseMode.ROOM_WITH_CEILING
            val singleArea = if (includeCeiling) wallsArea + (l * w) else wallsArea
            val typeLabel = if (includeCeiling) "غرفة" else "جدران فقط"
            val item = RoomMeasurement(
                type = typeLabel,
                length = l,
                width = w,
                height = h,
                count = mult,
                area = singleArea * mult,
                label = cleanLabel,
                trade = cleanTrade
            )
            _fullHouse.update {
                it.copy(
                    rooms = listOf(item) + it.rooms,
                    roomLabel = "",
                    roomLength = "",
                    roomWidth = "",
                    multiplier = "1"
                )
            }
            return null
        } else {
            val l = parseArabicDecimal(st.wallLength) ?: 0.0
            val w = parseArabicDecimal(st.wallWidth) ?: 0.0
            if (l <= 0.0 || w <= 0.0) return "يرجى إدخال الطول والعرض للجدار"
            val totalArea = (l * w) * mult
            val item = RoomMeasurement(
                type = "جدار",
                length = l,
                width = w,
                height = 0.0,
                count = mult,
                area = totalArea,
                label = cleanLabel,
                trade = cleanTrade
            )
            _fullHouse.update {
                it.copy(
                    rooms = listOf(item) + it.rooms,
                    roomLabel = "",
                    wallLength = "",
                    multiplier = "1"
                )
            }
            return null
        }
    }

    fun addFullHouseOpening(): String? {
        val st = _fullHouse.value
        val w = parseArabicDecimal(st.openingWidth) ?: 0.0
        val h = parseArabicDecimal(st.openingHeight) ?: 0.0
        val mult = (parseArabicDecimal(st.openingMultiplier)?.toInt() ?: 1).coerceAtLeast(1)
        if (w <= 0.0 || h <= 0.0) return "يرجى إدخال عرض وارتفاع الفتحة"
        val item = OpeningDeduction(w, h, mult, w * h * mult)
        _fullHouse.update {
            it.copy(
                openings = listOf(item) + it.openings,
                openingWidth = "",
                openingHeight = "",
                openingMultiplier = "1"
            )
        }
        return null
    }

    fun undoLastRoom(): Boolean {
        val list = _fullHouse.value.rooms
        if (list.isEmpty()) return false
        _fullHouse.update { it.copy(rooms = list.drop(1)) }
        return true
    }

    fun undoLastOpening(): Boolean {
        val list = _fullHouse.value.openings
        if (list.isEmpty()) return false
        _fullHouse.update { it.copy(openings = list.drop(1)) }
        return true
    }

    fun removeRoomAt(index: Int) {
        _fullHouse.update { st ->
            if (index !in st.rooms.indices) st
            else st.copy(rooms = st.rooms.toMutableList().apply { removeAt(index) })
        }
    }

    fun removeOpeningAt(index: Int) {
        _fullHouse.update { st ->
            if (index !in st.openings.indices) st
            else st.copy(openings = st.openings.toMutableList().apply { removeAt(index) })
        }
    }

    fun loadFullHouseFromProject(
        rooms: List<RoomMeasurement>,
        openings: List<OpeningDeduction>,
        deductionModeCode: String,
        unitPrice: Double
    ) {
        _fullHouse.update {
            it.copy(
                rooms = rooms,
                openings = openings,
                deductionMode = DeductionMode.fromCode(deductionModeCode),
                unitPrice = if (unitPrice > 0.0) {
                    if (unitPrice % 1.0 == 0.0) unitPrice.toLong().toString() else unitPrice.toString()
                } else it.unitPrice
            )
        }
    }

    fun resetFullHouse() {
        _fullHouse.update {
            it.copy(rooms = emptyList(), openings = emptyList(), roomLabel = "", roomLength = "", roomWidth = "", wallLength = "")
        }
    }

    // --- 2. Materials Estimator ---
    fun selectMaterialCategory(cat: MaterialCategory) =
        _materials.update { it.copy(selectedCategory = cat, lastResult = null, disclaimerAccepted = false) }
    fun setMatZoneLabel(v: String) = _materials.update { it.copy(zoneLabel = v.take(60)) }
    fun setBrickThickness(cm: Int) = _materials.update { it.copy(brickWallThicknessCm = cm) }
    fun setMatLength(v: String) = _materials.update { it.copy(lengthInput = v) }
    fun setMatHeight(v: String) = _materials.update { it.copy(heightOrWidthInput = v) }
    fun setMatDeduction(v: String) = _materials.update { it.copy(deductionSqmInput = v) }
    fun setMatWasteOverride(percent: Int) = _materials.update { it.copy(wasteOverridePercent = percent) }
    fun setPaintLayers(layers: Int) = _materials.update { it.copy(paintLayers = layers) }
    fun setTileSize(areaSqm: Double) = _materials.update { it.copy(tileAreaSqm = areaSqm) }
    fun setConcreteThickness(v: String) = _materials.update { it.copy(concreteThicknessMeters = v) }
    fun setConcreteMixRatio(ratio: ConcreteMixRatio) = _materials.update { it.copy(concreteMixRatio = ratio) }
    fun setMatDisclaimerAccepted(accepted: Boolean) = _materials.update { it.copy(disclaimerAccepted = accepted) }

    fun prefillMaterialsFromArea(areaSqm: Double, zoneLabel: String, defaultCategory: MaterialCategory = MaterialCategory.TILE) {
        if (areaSqm <= 0.0) return
        val side = sqrt(areaSqm)
        val lStr = String.format(Locale.US, "%.2f", areaSqm)
        _materials.update {
            it.copy(
                selectedCategory = defaultCategory,
                zoneLabel = zoneLabel.take(60),
                lengthInput = lStr,
                heightOrWidthInput = "1.00",
                deductionSqmInput = "",
                lastResult = null,
                disclaimerAccepted = false
            )
        }
        // Keep side reference unused warning free
        if (side < 0) return
    }

    fun calculateMaterial(defaultWastePercent: Int): String? {
        val st = _materials.value
        val l = parseArabicDecimal(st.lengthInput) ?: 0.0
        val h = parseArabicDecimal(st.heightOrWidthInput) ?: 0.0
        if (l <= 0.0 || h <= 0.0) return "يرجى إدخال الطول والارتفاع/العرض"

        val grossArea = l * h
        val deduction = (parseArabicDecimal(st.deductionSqmInput) ?: 0.0).coerceAtLeast(0.0)
        if (deduction >= grossArea) return "مساحة خصم الفتحات أكبر من أو تساوي المساحة الكلية"

        val area = max(0.01, grossArea - deduction)
        val wastePercent = st.wasteOverridePercent ?: defaultWastePercent
        val wm = 1.0 + (wastePercent / 100.0)
        val areaStr = String.format(Locale.US, "%.2f", area)
        val cleanZone = st.zoneLabel.trim()
        val zoneSuffix = if (cleanZone.isNotEmpty()) " • $cleanZone" else ""

        val estimate = when (st.selectedCategory) {
            MaterialCategory.BRICK -> {
                val perSqm = if (st.brickWallThicknessCm == 24) 110.0 else 55.0
                val netBricks = ceil(area * perSqm).toInt()
                val bricks = ceil(area * perSqm * wm).toInt()
                val minRange = max(1, ceil(bricks * 0.92).toInt())
                val maxRange = ceil(bricks * 1.08).toInt()
                val cementBags = ceil((bricks / 1000.0) * 3.0).toInt()
                val sandCubic = String.format(Locale.US, "%.2f", (bricks / 1000.0) * 0.5)
                MaterialEstimate(
                    categoryKey = MaterialCategory.BRICK.key,
                    title = "طابوق (${st.brickWallThicknessCm} سم)$zoneSuffix",
                    summary = "~$bricks طابوقة | أسمنت: ~$cementBags كيس | رمل: ~$sandCubic m³",
                    primaryLabel = "العدد المقترح (+تلف $wastePercent%)",
                    primaryValue = "$bricks طابوقة",
                    estimatedRange = "$minRange – $maxRange طابوقة",
                    assumptionNote = "الافتراض: ${perSqm.toInt()} طابوقة/م² (طابوق قياسي مع مونة 1.5 سم)، 3 كيس أسمنت و0.5 م³ رمل لكل 1000 طابوقة.",
                    extraLines = listOf(
                        "المساحة الصافية" to "$areaStr m²",
                        "العدد الصافي (بدون تلف)" to "$netBricks طابوقة",
                        "أسمنت تقديري (50 كغم)" to "$cementBags كيس",
                        "رمل بناء تقديري" to "$sandCubic m³"
                    ),
                    zoneLabel = cleanZone
                )
            }
            MaterialCategory.BLOCK -> {
                val netBlocks = ceil(area * 12.5).toInt()
                val blocks = ceil(area * 12.5 * wm).toInt()
                val minRange = max(1, ceil(blocks * 0.92).toInt())
                val maxRange = ceil(blocks * 1.08).toInt()
                val cementBags = ceil(area * 0.25 * wm).toInt()
                val sandCubic = String.format(Locale.US, "%.2f", area * 0.045 * wm)
                MaterialEstimate(
                    categoryKey = MaterialCategory.BLOCK.key,
                    title = "بلوك بناء$zoneSuffix",
                    summary = "~$blocks بلوكة | أسمنت: ~$cementBags كيس | رمل: ~$sandCubic m³",
                    primaryLabel = "العدد المقترح (+تلف $wastePercent%)",
                    primaryValue = "$blocks بلوكة",
                    estimatedRange = "$minRange – $maxRange بلوكة",
                    assumptionNote = "الافتراض: بلوك قياسي 40×20 سم بمعدل 12.5 بلوكة/م² مع مونة 1.5 سم.",
                    extraLines = listOf(
                        "المساحة الصافية" to "$areaStr m²",
                        "العدد الصافي (بدون تلف)" to "$netBlocks بلوكة",
                        "أسمنت تقديري (50 كغم)" to "$cementBags كيس",
                        "رمل مونة تقديري" to "$sandCubic m³"
                    ),
                    zoneLabel = cleanZone
                )
            }
            MaterialCategory.TILE -> {
                val netPcs = ceil(area / st.tileAreaSqm).toInt()
                val pcs = ceil((area / st.tileAreaSqm) * wm).toInt()
                val minRange = max(1, ceil(pcs * 0.93).toInt())
                val maxRange = ceil(pcs * 1.07).toInt()
                val adhesiveBags = ceil((area / 4.5) * wm).toInt()
                MaterialEstimate(
                    categoryKey = MaterialCategory.TILE.key,
                    title = "كاشي / سيراميك$zoneSuffix",
                    summary = "~$pcs قطعة | مساحة $areaStr m² | لاصق: ~$adhesiveBags كيس",
                    primaryLabel = "عدد القطع (+تلف $wastePercent%)",
                    primaryValue = "$pcs قطعة",
                    estimatedRange = "$minRange – $maxRange قطعة",
                    assumptionNote = "الافتراض: بدون حساب قصّات الزوايا غير المنتظمة؛ لاصق بمعدل 4.5 م² لكل كيس 20 كغم (يختلف حسب استواء الأرضية).",
                    extraLines = listOf(
                        "المساحة الصافية" to "$areaStr m²",
                        "القطع الصافية (بدون تلف)" to "$netPcs قطعة",
                        "لاصق سيراميك تقديري (20 كغم)" to "$adhesiveBags كيس"
                    ),
                    zoneLabel = cleanZone
                )
            }
            MaterialCategory.PAINT -> {
                val liters = ceil(((area * st.paintLayers) / 7.0) * wm).toInt()
                val gallons = ceil(((area * st.paintLayers) / 35.0) * wm).toInt()
                val minGal = max(1, gallons - 1)
                val maxGal = gallons + 1
                MaterialEstimate(
                    categoryKey = MaterialCategory.PAINT.key,
                    title = "صبغ (${st.paintLayers} أوجه)$zoneSuffix",
                    summary = "~$gallons غالون (5 لتر) | ~$liters لتر (${st.paintLayers} أوجه)",
                    primaryLabel = "عدد الغالونات (+تلف $wastePercent%)",
                    primaryValue = "$gallons غالون",
                    estimatedRange = "$minGal – $maxGal غالون (5 لتر)",
                    assumptionNote = "الافتراض: تغطية ~35 م² لكل غالون 5 لتر للوجه الواحد (تختلف بقوة حسب نوع الصبغ، خشونة السطح، والبرايمر).",
                    extraLines = listOf(
                        "المساحة الصافية" to "$areaStr m²",
                        "المساحة الإجمالية (${st.paintLayers} أوجه)" to "${String.format(Locale.US, "%.2f", area * st.paintLayers)} m²",
                        "الكمية التقديرية باللتر" to "$liters لتر"
                    ),
                    zoneLabel = cleanZone
                )
            }
            MaterialCategory.CONCRETE -> {
                val th = (parseArabicDecimal(st.concreteThicknessMeters) ?: 0.1).coerceAtLeast(0.01)
                val mix = st.concreteMixRatio
                val netVol = area * th
                val vol = netVol * wm
                val volStr = String.format(Locale.US, "%.2f", vol)
                val minVol = String.format(Locale.US, "%.2f", vol * 0.95)
                val maxVol = String.format(Locale.US, "%.2f", vol * 1.08)
                val cement = ceil(vol * mix.cementBagsPerM3).toInt()
                val sand = String.format(Locale.US, "%.2f", vol * mix.sandM3PerM3)
                val gravel = String.format(Locale.US, "%.2f", vol * mix.gravelM3PerM3)
                MaterialEstimate(
                    categoryKey = MaterialCategory.CONCRETE.key,
                    title = "خرسانة صب (${mix.code})$zoneSuffix",
                    summary = "~$volStr m³ | أسمنت: ~$cement كيس | رمل: ~$sand m³ | حصى: ~$gravel m³",
                    primaryLabel = "حجم الصب (+تلف $wastePercent%)",
                    primaryValue = "$volStr m³",
                    estimatedRange = "$minVol – $maxVol m³",
                    assumptionNote = "الافتراض: خلط ${mix.label} (${mix.cementBagsPerM3} كيس أسمنت/م³). للخرسانة الإنشائية يُرجى اعتماد تصميم الخلطة المخبري.",
                    extraLines = listOf(
                        "الحجم الصافي (بدون تلف)" to "${String.format(Locale.US, "%.2f", netVol)} m³",
                        "أسمنت تقديري (50 كغم)" to "$cement كيس",
                        "رمل مغسول تقديري" to "$sand m³",
                        "حصى (جلمود) تقديري" to "$gravel m³"
                    ),
                    zoneLabel = cleanZone
                )
            }
            MaterialCategory.GYPSUM -> {
                val netTiles = ceil(area / 0.36).toInt()
                val tiles = ceil((area / 0.36) * wm).toInt()
                val minTiles = max(1, ceil(tiles * 0.93).toInt())
                val maxTiles = ceil(tiles * 1.08).toInt()
                val mainT = ceil((ceil(h / 1.2) * l) / 3.6).toInt()
                val cross120 = ceil(area / 0.72).toInt()
                val cross60 = ceil(area / 0.36).toInt()
                val angle = ceil(((l + h) * 2.0) / 3.0).toInt()
                MaterialEstimate(
                    categoryKey = MaterialCategory.GYPSUM.key,
                    title = "سقوف ثانوية 60×60$zoneSuffix",
                    summary = "~$tiles بلاطة | Main T: ~$mainT | Cross120: ~$cross120 | زاوية: ~$angle",
                    primaryLabel = "البلاطات (+تلف $wastePercent%)",
                    primaryValue = "$tiles بلاطة",
                    estimatedRange = "$minTiles – $maxTiles بلاطة",
                    assumptionNote = "الافتراض: شبكة قياسية 60×60 سم لغرفة منتظمة الشكل؛ تختلف قطع الجسور والزوايا حسب تقسيمات السقف والإنارة.",
                    extraLines = listOf(
                        "المساحة الصافية" to "$areaStr m²",
                        "البلاطات الصافية (بدون تلف)" to "$netTiles بلاطة",
                        "Main T (3.6m)" to "$mainT قطعة",
                        "Cross T (1.2m)" to "$cross120 قطعة",
                        "Cross T (0.6m)" to "$cross60 قطعة",
                        "زاوية جدار (3m)" to "$angle قطعة"
                    ),
                    zoneLabel = cleanZone
                )
            }
        }
        _materials.update { it.copy(lastResult = estimate, disclaimerAccepted = false) }
        return null
    }

    // --- 3. Pythagoras ---
    fun setPythHyp(v: String) = _pythagoras.update { it.copy(hypotenuse = v) }
    fun setPythBase(v: String) = _pythagoras.update { it.copy(base = v) }

    // --- 4. Quick Wall Area ---
    fun setQuickWallHeight(v: String) = _quickWall.update { it.copy(fixedHeight = v) }
    fun setQuickWallLengthInput(v: String) = _quickWall.update { it.copy(currentLengthInput = v) }
    fun addQuickWallLength(): Boolean {
        val len = parseArabicDecimal(_quickWall.value.currentLengthInput) ?: 0.0
        if (len <= 0.0) return false
        _quickWall.update { it.copy(lengths = it.lengths + len, currentLengthInput = "") }
        return true
    }
    fun removeQuickWallLengthAt(index: Int) {
        _quickWall.update { st ->
            if (index !in st.lengths.indices) st
            else st.copy(lengths = st.lengths.toMutableList().apply { removeAt(index) })
        }
    }
    fun transferQuickWallToFullHouse(): String? {
        val st = _quickWall.value
        val h = parseArabicDecimal(st.fixedHeight) ?: 0.0
        val totalLen = st.lengths.sum()
        if (h <= 0.0) return "يرجى إدخال ارتفاع الجدران أولاً"
        if (totalLen <= 0.0) return "يرجى إضافة طول جدار واحد على الأقل"
        val area = totalLen * h
        val item = RoomMeasurement(
            type = "جدار",
            length = totalLen,
            width = h,
            height = 0.0,
            count = 1,
            area = area,
            label = "مجموع ${st.lengths.size} جدران"
        )
        _fullHouse.update { it.copy(rooms = listOf(item) + it.rooms) }
        // Clear lengths automatically after transfer to prevent accidental double-counting
        _quickWall.update { it.copy(lengths = emptyList(), currentLengthInput = "") }
        return null
    }
    fun clearQuickWalls() = _quickWall.update { it.copy(lengths = emptyList(), currentLengthInput = "") }

    // --- 5. Stake Out ---
    fun setStakeTarget(v: String) = _stakeOut.update { it.copy(targetMetersInput = v) }
    fun setStakeSliderCm(cm: Float) = _stakeOut.update { it.copy(manualSliderCm = cm) }

    // --- 6. Auto-Scaled CAD Sketch → BOQ Engine ---
    fun addSketchLine(line: SketchLine) = _sketch.update { it.copy(lines = it.lines + line) }
    fun undoSketchLine() = _sketch.update { it.copy(lines = it.lines.dropLast(1)) }
    fun clearSketch() = _sketch.update { it.copy(lines = emptyList()) }
    fun toggleSketchSnap() = _sketch.update { it.copy(snapEnabled = !it.snapEnabled) }
    fun loadSketchLines(lines: List<SketchLine>) = _sketch.update { it.copy(lines = lines) }
    fun setSketchRoomName(v: String) = _sketch.update { it.copy(roomName = v.take(60)) }
    fun setSketchHeight(v: String) = _sketch.update { it.copy(ceilingHeightInput = v) }
    fun setSketchOpeningsDeduct(v: String) = _sketch.update { it.copy(openingsDeductInput = v) }

    /**
     * Reconstructs exact proportional coordinates from every line's direction & real meter length,
     * centering and scaling the entire floorplan neatly inside [0.10 .. 0.90].
     */
    fun autoScaleSketch(): Boolean {
        val lines = _sketch.value.lines
        if (lines.isEmpty()) return false

        val rawSegs = mutableListOf<Pair<Pair<Double, Double>, Pair<Double, Double>>>()
        var cx = 0.0
        var cy = 0.0
        for (i in lines.indices) {
            val l = lines[i]
            val ang = atan2((l.y2 - l.y1).toDouble(), (l.x2 - l.x1).toDouble())
            val startPt = if (i == 0) {
                0.0 to 0.0
            } else {
                val prev = lines[i - 1]
                val connected = hypot((l.x1 - prev.x2).toDouble(), (l.y1 - prev.y2).toDouble()) < 0.06
                if (connected) cx to cy else (cx + (l.x1 - prev.x2) * 5.0) to (cy + (l.y1 - prev.y2) * 5.0)
            }
            val endX = startPt.first + cos(ang) * l.lengthMeters
            val endY = startPt.second + sin(ang) * l.lengthMeters
            rawSegs.add(startPt to (endX to endY))
            cx = endX
            cy = endY
        }

        var minX = Double.POSITIVE_INFINITY
        var maxX = Double.NEGATIVE_INFINITY
        var minY = Double.POSITIVE_INFINITY
        var maxY = Double.NEGATIVE_INFINITY
        for ((a, b) in rawSegs) {
            minX = min(minX, min(a.first, b.first))
            maxX = max(maxX, max(a.first, b.first))
            minY = min(minY, min(a.second, b.second))
            maxY = max(maxY, max(a.second, b.second))
        }
        val span = max(maxX - minX, maxY - minY).coerceAtLeast(0.1)
        val scale = 0.76 / span
        val padX = (1.0 - (maxX - minX) * scale) / 2.0
        val padY = (1.0 - (maxY - minY) * scale) / 2.0

        val scaled = lines.mapIndexed { idx, orig ->
            val (a, b) = rawSegs[idx]
            SketchLine(
                x1 = (padX + (a.first - minX) * scale).toFloat().coerceIn(0.05f, 0.95f),
                y1 = (padY + (a.second - minY) * scale).toFloat().coerceIn(0.05f, 0.95f),
                x2 = (padX + (b.first - minX) * scale).toFloat().coerceIn(0.05f, 0.95f),
                y2 = (padY + (b.second - minY) * scale).toFloat().coerceIn(0.05f, 0.95f),
                lengthMeters = orig.lengthMeters
            )
        }
        _sketch.update { it.copy(lines = scaled) }
        return true
    }

    fun transferSketchToFullHouse(includeCeiling: Boolean, trade: String = "عام"): String? {
        val st = _sketch.value
        if (st.lines.isEmpty()) return "ارسم ضلعاً واحداً على الأقل أولاً"
        val metrics = st.computeMetrics()
        val h = parseArabicDecimal(st.ceilingHeightInput) ?: 0.0
        if (h <= 0.0) return "أدخل ارتفاع الجدار أولاً"
        val area = if (includeCeiling && metrics.floorAreaSqm > 0.0) {
            metrics.roomWithCeilingSqm
        } else {
            metrics.wallsNetSqm
        }
        if (area <= 0.0) return "المساحة المحسوبة تساوي صفراً"
        val label = st.roomName.trim().ifBlank { "مخطط (${st.lines.size} أضلاع)" }
        val item = RoomMeasurement(
            type = if (includeCeiling) "مخطط غرفة+سقف" else "مخطط جدران",
            length = (metrics.perimeterMeters * 100.0).toInt() / 100.0,
            width = (metrics.floorAreaSqm * 100.0).toInt() / 100.0,
            height = h,
            count = 1,
            area = area,
            label = label,
            trade = trade
        )
        _fullHouse.update { it.copy(rooms = listOf(item) + it.rooms) }
        return null
    }

    fun addWallFromPhoto(length: Double, height: Double, label: String) {
        if (length <= 0.0 || height <= 0.0) return
        val item = RoomMeasurement(
            type = "جدار",
            length = length,
            width = height,
            height = height,
            count = 1,
            area = length * height,
            label = label.trim().ifBlank { "جدار من الصورة" },
            trade = _fullHouse.value.roomTrade
        )
        _fullHouse.update { it.copy(rooms = listOf(item) + it.rooms) }
    }
}
