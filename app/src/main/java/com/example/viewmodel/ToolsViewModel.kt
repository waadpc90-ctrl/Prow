package com.example.viewmodel

import androidx.lifecycle.ViewModel
import com.example.data.ConcreteMixRatio
import com.example.data.DeductionMode
import com.example.data.MaterialCategory
import com.example.data.MaterialEstimate
import com.example.data.OpeningDeduction
import com.example.data.RoomMeasurement
import com.example.data.SketchLine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.sqrt

enum class FullHouseMode {
    ROOM_WITH_CEILING,
    ROOM_WALLS_ONLY,
    SINGLE_WALL
}

data class FullHouseUiState(
    val mode: FullHouseMode = FullHouseMode.ROOM_WITH_CEILING,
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
    val totalCost: Double get() = netArea * (unitPrice.toDoubleOrNull() ?: 0.0)
}

data class MaterialsUiState(
    val selectedCategory: MaterialCategory = MaterialCategory.BRICK,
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
            val h = hypotenuse.toDoubleOrNull() ?: return null
            val b = base.toDoubleOrNull() ?: return null
            return if (h > b && h > 0.0 && b >= 0.0) sqrt(h * h - b * b) else null
        }
}

data class QuickWallUiState(
    val fixedHeight: String = "",
    val currentLengthInput: String = "",
    val lengths: List<Double> = emptyList()
) {
    val totalArea: Double get() = lengths.sum() * (fixedHeight.toDoubleOrNull() ?: 0.0)
}

data class StakeOutUiState(
    val targetMetersInput: String = "0.60",
    val manualSliderCm: Float = 0f
) {
    val targetMeters: Double get() = (targetMetersInput.toDoubleOrNull() ?: 0.60).coerceAtLeast(0.05)
}

data class SketchUiState(
    val lines: List<SketchLine> = emptyList(),
    val snapEnabled: Boolean = true
)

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
        val mult = (parseDecimal(st.multiplier)?.toInt() ?: 1).coerceAtLeast(1)
        if (st.mode != FullHouseMode.SINGLE_WALL) {
            val h = parseDecimal(st.fixedHeight) ?: 0.0
            val l = parseDecimal(st.roomLength) ?: 0.0
            val w = parseDecimal(st.roomWidth) ?: 0.0
            if (h <= 0.0 || l <= 0.0 || w <= 0.0) return "يرجى إدخال الطول والعرض والارتفاع"
            val wallsArea = 2.0 * (l + w) * h
            val includeCeiling = st.mode == FullHouseMode.ROOM_WITH_CEILING
            val singleArea = if (includeCeiling) wallsArea + (l * w) else wallsArea
            val label = if (includeCeiling) "غرفة" else "جدران فقط"
            val item = RoomMeasurement(label, l, w, h, mult, singleArea * mult)
            _fullHouse.update {
                it.copy(
                    rooms = listOf(item) + it.rooms,
                    roomLength = "",
                    roomWidth = "",
                    multiplier = "1"
                )
            }
            return null
        } else {
            val l = parseDecimal(st.wallLength) ?: 0.0
            val w = parseDecimal(st.wallWidth) ?: 0.0
            if (l <= 0.0 || w <= 0.0) return "يرجى إدخال الطول والعرض للجدار"
            val totalArea = (l * w) * mult
            val item = RoomMeasurement("جدار", l, w, 0.0, mult, totalArea)
            _fullHouse.update {
                it.copy(
                    rooms = listOf(item) + it.rooms,
                    wallLength = "",
                    multiplier = "1"
                )
            }
            return null
        }
    }

    fun addFullHouseOpening(): String? {
        val st = _fullHouse.value
        val w = st.openingWidth.toDoubleOrNull() ?: 0.0
        val h = st.openingHeight.toDoubleOrNull() ?: 0.0
        val mult = (st.openingMultiplier.toIntOrNull() ?: 1).coerceAtLeast(1)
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
            it.copy(rooms = emptyList(), openings = emptyList(), roomLength = "", roomWidth = "", wallLength = "")
        }
    }

    // --- 2. Materials Estimator ---
    private fun parseDecimal(raw: String): Double? {
        if (raw.isBlank()) return null
        val sb = StringBuilder(raw.length)
        for (ch in raw.trim()) {
            when (ch) {
                in '٠'..'٩' -> sb.append('0' + (ch - '٠'))
                in '۰'..'۹' -> sb.append('0' + (ch - '۰'))
                '،', ',' -> sb.append('.')
                else -> sb.append(ch)
            }
        }
        return sb.toString().toDoubleOrNull()
    }

    fun selectMaterialCategory(cat: MaterialCategory) =
        _materials.update { it.copy(selectedCategory = cat, lastResult = null, disclaimerAccepted = false) }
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

    fun calculateMaterial(defaultWastePercent: Int): String? {
        val st = _materials.value
        val l = parseDecimal(st.lengthInput) ?: 0.0
        val h = parseDecimal(st.heightOrWidthInput) ?: 0.0
        if (l <= 0.0 || h <= 0.0) return "يرجى إدخال الطول والارتفاع/العرض"

        val grossArea = l * h
        val deduction = (parseDecimal(st.deductionSqmInput) ?: 0.0).coerceAtLeast(0.0)
        if (deduction >= grossArea) return "مساحة خصم الفتحات أكبر من أو تساوي المساحة الكلية"

        val area = max(0.01, grossArea - deduction)
        val wastePercent = st.wasteOverridePercent ?: defaultWastePercent
        val wm = 1.0 + (wastePercent / 100.0)
        val areaStr = String.format(Locale.US, "%.2f", area)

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
                    title = "طابوق (${st.brickWallThicknessCm} سم — تقديري)",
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
                    )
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
                    title = "بلوك بناء (تقديري)",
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
                    )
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
                    title = "كاشي / سيراميك (تقديري)",
                    summary = "~$pcs قطعة | مساحة $areaStr m² | لاصق: ~$adhesiveBags كيس",
                    primaryLabel = "عدد القطع (+تلف $wastePercent%)",
                    primaryValue = "$pcs قطعة",
                    estimatedRange = "$minRange – $maxRange قطعة",
                    assumptionNote = "الافتراض: بدون حساب قصّات الزوايا غير المنتظمة؛ لاصق بمعدل 4.5 م² لكل كيس 20 كغم (يختلف حسب استواء الأرضية).",
                    extraLines = listOf(
                        "المساحة الصافية" to "$areaStr m²",
                        "القطع الصافية (بدون تلف)" to "$netPcs قطعة",
                        "لاصق سيراميك تقديري (20 كغم)" to "$adhesiveBags كيس"
                    )
                )
            }
            MaterialCategory.PAINT -> {
                val liters = ceil(((area * st.paintLayers) / 7.0) * wm).toInt()
                val gallons = ceil(((area * st.paintLayers) / 35.0) * wm).toInt()
                val minGal = max(1, gallons - 1)
                val maxGal = gallons + 1
                MaterialEstimate(
                    categoryKey = MaterialCategory.PAINT.key,
                    title = "صبغ (${st.paintLayers} أوجه — تقديري)",
                    summary = "~$gallons غالون (5 لتر) | ~$liters لتر (${st.paintLayers} أوجه)",
                    primaryLabel = "عدد الغالونات (+تلف $wastePercent%)",
                    primaryValue = "$gallons غالون",
                    estimatedRange = "$minGal – $maxGal غالون (5 لتر)",
                    assumptionNote = "الافتراض: تغطية ~35 م² لكل غالون 5 لتر للوجه الواحد (تختلف بقوة حسب نوع الصبغ، خشونة السطح، والبرايمر).",
                    extraLines = listOf(
                        "المساحة الصافية" to "$areaStr m²",
                        "المساحة الإجمالية (${st.paintLayers} أوجه)" to "${String.format(Locale.US, "%.2f", area * st.paintLayers)} m²",
                        "الكمية التقديرية باللتر" to "$liters لتر"
                    )
                )
            }
            MaterialCategory.CONCRETE -> {
                val th = (parseDecimal(st.concreteThicknessMeters) ?: 0.1).coerceAtLeast(0.01)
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
                    title = "خرسانة صب (${mix.code} — تقديري)",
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
                    )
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
                    title = "سقوف ثانوية 60×60 (تقديري)",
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
                    )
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
        val len = _quickWall.value.currentLengthInput.toDoubleOrNull() ?: 0.0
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
        val h = st.fixedHeight.toDoubleOrNull() ?: 0.0
        val totalLen = st.lengths.sum()
        if (h <= 0.0) return "يرجى إدخال ارتفاع الجدران أولاً"
        if (totalLen <= 0.0) return "يرجى إضافة طول جدار واحد على الأقل"
        val area = totalLen * h
        val item = RoomMeasurement("جدار", totalLen, h, 0.0, 1, area)
        _fullHouse.update { it.copy(rooms = listOf(item) + it.rooms) }
        return null
    }
    fun clearQuickWalls() = _quickWall.update { it.copy(lengths = emptyList(), currentLengthInput = "") }

    // --- 5. Stake Out ---
    fun setStakeTarget(v: String) = _stakeOut.update { it.copy(targetMetersInput = v) }
    fun setStakeSliderCm(cm: Float) = _stakeOut.update { it.copy(manualSliderCm = cm) }

    // --- 6. CAD Sketch ---
    fun addSketchLine(line: SketchLine) = _sketch.update { it.copy(lines = it.lines + line) }
    fun undoSketchLine() = _sketch.update { it.copy(lines = it.lines.dropLast(1)) }
    fun clearSketch() = _sketch.update { it.copy(lines = emptyList()) }
    fun toggleSketchSnap() = _sketch.update { it.copy(snapEnabled = !it.snapEnabled) }
    fun loadSketchLines(lines: List<SketchLine>) = _sketch.update { it.copy(lines = lines) }
}
