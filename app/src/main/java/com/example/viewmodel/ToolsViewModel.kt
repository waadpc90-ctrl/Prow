package com.example.viewmodel

import androidx.lifecycle.ViewModel
import com.example.data.DeductionMode
import com.example.data.MaterialEstimate
import com.example.data.OpeningDeduction
import com.example.data.RoomMeasurement
import com.example.data.SketchLine
import com.example.data.parseArabicDecimal
import com.example.decor.DecorCalculationEngine
import com.example.decor.DecorCostInputs
import com.example.decor.DecorEstimationResult
import com.example.decor.DecorProduct
import com.example.decor.DecorProductCatalog
import com.example.decor.DecorSurfaceType
import com.example.decor.DecorSystemType
import com.example.decor.ExecutionStage
import com.example.decor.ExecutionTemplate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class FullHouseUiState(
    val surfaceType: DecorSurfaceType = DecorSurfaceType.ROOM_WALLS_CEILING,
    val floorLabel: String = "الطابق الأرضي",
    val roomLabel: String = "",
    val decorSystem: DecorSystemType = DecorSystemType.MARMORINO_CLASSICO,
    val selectedProductName: String = "",
    val dim1Input: String = "",
    val dim2Input: String = "",
    val dim3Input: String = "3.00",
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

    fun netAreaBySystem(): Map<String, Double> =
        DecorCalculationEngine.calculateNetAreaBySystem(rooms, openings, deductionMode)
}

data class DecorEstimatorUiState(
    val selectedSystem: DecorSystemType = DecorSystemType.MARMORINO_CLASSICO,
    val selectedProductId: String = "sm_marmorino_classico",
    val zoneLabel: String = "",
    val areaModeDirect: Boolean = true,
    val directAreaInput: String = "",
    val lengthInput: String = "",
    val heightInput: String = "",
    val openingsDeductInput: String = "",
    val consumptionRateInput: String = "1.25",
    val coatsInput: String = "2",
    val thicknessMmInput: String = "1.8",
    val wastePercentInput: String = "8",
    val customStages: List<ExecutionStage> = DecorProductCatalog.defaultProducts()
        .first { it.id == "sm_marmorino_classico" }.stages,
    // Cost engine inputs
    val packagePriceOverrideInput: String = "",
    val extraPrepCostInput: String = "",
    val extraFinishCostInput: String = "",
    val consumablesPerSqmInput: String = "",
    val laborPerSqmInput: String = "",
    val profitMarginPercentInput: String = "20",
    val disclaimerAccepted: Boolean = false,
    val lastResult: DecorEstimationResult? = null
)

data class PythagorasUiState(
    val hypotenuse: String = "",
    val base: String = ""
) {
    val calculatedHeight: Double?
        get() {
            val h = parseArabicDecimal(hypotenuse) ?: return null
            val b = parseArabicDecimal(base) ?: return null
            return if (h > b && h > 0.0 && b >= 0.0) kotlin.math.sqrt(h * h - b * b) else null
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

        val firstLine = lines.first()
        val lastLine = lines.last()
        val normGap = hypot((lastLine.x2 - firstLine.x1).toDouble(), (lastLine.y2 - firstLine.y1).toDouble())
        val meterGap = hypot(cx, cy)
        val isClosed = lines.size >= 3 && (normGap < 0.09 || meterGap < max(0.65, perimeter * 0.08))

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

    private val _decorEstimator = MutableStateFlow(DecorEstimatorUiState())
    val decorEstimator: StateFlow<DecorEstimatorUiState> = _decorEstimator.asStateFlow()

    private val _pythagoras = MutableStateFlow(PythagorasUiState())
    val pythagoras: StateFlow<PythagorasUiState> = _pythagoras.asStateFlow()

    private val _quickWall = MutableStateFlow(QuickWallUiState())
    val quickWall: StateFlow<QuickWallUiState> = _quickWall.asStateFlow()

    private val _stakeOut = MutableStateFlow(StakeOutUiState())
    val stakeOut: StateFlow<StakeOutUiState> = _stakeOut.asStateFlow()

    private val _sketch = MutableStateFlow(SketchUiState())
    val sketch: StateFlow<SketchUiState> = _sketch.asStateFlow()

    // --- 1. Decor BOQ (14 Surface Geometries + Multi-Finish Rooms) ---
    fun setFhSurfaceType(type: DecorSurfaceType) = _fullHouse.update { it.copy(surfaceType = type) }
    fun setFhFloorLabel(v: String) = _fullHouse.update { it.copy(floorLabel = v.take(40)) }
    fun setFhRoomLabel(v: String) = _fullHouse.update { it.copy(roomLabel = v.take(60)) }
    fun setFhDecorSystem(system: DecorSystemType, defaultProductName: String = "") =
        _fullHouse.update { it.copy(decorSystem = system, selectedProductName = defaultProductName.take(80)) }
    fun setFhProductName(v: String) = _fullHouse.update { it.copy(selectedProductName = v.take(80)) }
    fun setFhDim1(v: String) = _fullHouse.update { it.copy(dim1Input = v) }
    fun setFhDim2(v: String) = _fullHouse.update { it.copy(dim2Input = v) }
    fun setFhDim3(v: String) = _fullHouse.update { it.copy(dim3Input = v) }
    fun setFhMultiplier(v: String) = _fullHouse.update { it.copy(multiplier = v) }
    fun setFhOpeningWidth(v: String) = _fullHouse.update { it.copy(openingWidth = v) }
    fun setFhOpeningHeight(v: String) = _fullHouse.update { it.copy(openingHeight = v) }
    fun setFhOpeningMultiplier(v: String) = _fullHouse.update { it.copy(openingMultiplier = v) }
    fun setFhDeductionMode(mode: DeductionMode) = _fullHouse.update { it.copy(deductionMode = mode) }
    fun setFhUnitPrice(v: String) = _fullHouse.update { it.copy(unitPrice = v) }

    fun addFullHouseItem(): String? {
        val st = _fullHouse.value
        val mult = (parseArabicDecimal(st.multiplier)?.toInt() ?: 1).coerceAtLeast(1)
        val d1 = parseArabicDecimal(st.dim1Input) ?: 0.0
        val d2 = parseArabicDecimal(st.dim2Input) ?: 0.0
        val d3 = parseArabicDecimal(st.dim3Input) ?: 0.0

        val area = DecorCalculationEngine.calculateSurfaceArea(
            surfaceType = st.surfaceType,
            dim1 = d1,
            dim2 = d2,
            dim3 = d3,
            count = mult
        )
        if (area <= 0.0) {
            return if (st.surfaceType.dim3Label != null) {
                "يرجى إدخال ${st.surfaceType.dim1Label} و${st.surfaceType.dim2Label} و${st.surfaceType.dim3Label}"
            } else {
                "يرجى إدخال ${st.surfaceType.dim1Label} و${st.surfaceType.dim2Label}"
            }
        }

        val item = RoomMeasurement(
            type = st.surfaceType.labelAr,
            length = d1,
            width = d2,
            height = d3,
            count = mult,
            area = area,
            label = st.roomLabel.trim(),
            trade = st.decorSystem.titleAr,
            floor = st.floorLabel.trim(),
            surfaceTypeCode = st.surfaceType.code,
            productName = st.selectedProductName.trim()
        )
        _fullHouse.update {
            it.copy(
                rooms = listOf(item) + it.rooms,
                dim1Input = "",
                dim2Input = "",
                multiplier = "1"
            )
        }
        return null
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
            it.copy(rooms = emptyList(), openings = emptyList(), roomLabel = "", dim1Input = "", dim2Input = "")
        }
    }

    // --- 2. Specialized Decor Material & Cost Estimator ---
    fun selectDecorProduct(product: DecorProduct, currency: String) {
        val price = product.packagePrice(currency)
        val priceStr = if (price > 0.0) {
            if (currency == "USD") String.format(Locale.US, "%.2f", price)
            else price.toLong().toString()
        } else ""
        _decorEstimator.update {
            it.copy(
                selectedSystem = product.systemType,
                selectedProductId = product.id,
                consumptionRateInput = String.format(Locale.US, "%.2f", product.consumptionRate),
                coatsInput = product.coats.toString(),
                thicknessMmInput = String.format(Locale.US, "%.2f", product.thicknessMm),
                wastePercentInput = product.defaultWastePercent.toInt().toString(),
                customStages = product.stages,
                packagePriceOverrideInput = priceStr,
                lastResult = null,
                disclaimerAccepted = false
            )
        }
    }

    fun applyExecutionTemplate(template: ExecutionTemplate, product: DecorProduct?, currency: String) {
        val labor = if (currency == "USD") template.laborPerSqmUsd else template.laborPerSqmIqd
        val cons = if (currency == "USD") template.consumablesPerSqmUsd else template.consumablesPerSqmIqd
        val pkgPrice = product?.packagePrice(currency) ?: 0.0
        _decorEstimator.update {
            it.copy(
                selectedSystem = template.systemType,
                selectedProductId = template.productId.ifBlank { product?.id ?: it.selectedProductId },
                consumptionRateInput = String.format(Locale.US, "%.2f", template.customConsumptionRate),
                coatsInput = template.coats.toString(),
                thicknessMmInput = String.format(Locale.US, "%.2f", template.thicknessMm),
                wastePercentInput = template.wastePercent.toInt().toString(),
                customStages = template.stages,
                packagePriceOverrideInput = if (pkgPrice > 0.0) pkgPrice.toLong().toString() else it.packagePriceOverrideInput,
                laborPerSqmInput = if (labor > 0.0) labor.toLong().toString() else "",
                consumablesPerSqmInput = if (cons > 0.0) cons.toLong().toString() else "",
                profitMarginPercentInput = template.profitMarginPercent.toInt().toString(),
                lastResult = null,
                disclaimerAccepted = false
            )
        }
    }

    fun prefillDecorFromArea(
        areaSqm: Double,
        zoneLabel: String,
        product: DecorProduct?,
        currency: String
    ) {
        if (product != null) {
            selectDecorProduct(product, currency)
        }
        if (areaSqm > 0.0) {
            _decorEstimator.update {
                it.copy(
                    zoneLabel = zoneLabel.take(60),
                    areaModeDirect = true,
                    directAreaInput = String.format(Locale.US, "%.2f", areaSqm),
                    openingsDeductInput = "",
                    lastResult = null,
                    disclaimerAccepted = false
                )
            }
        }
    }

    fun setDecorZoneLabel(v: String) = _decorEstimator.update { it.copy(zoneLabel = v.take(60)) }
    fun setDecorAreaModeDirect(direct: Boolean) = _decorEstimator.update { it.copy(areaModeDirect = direct) }
    fun setDecorDirectArea(v: String) = _decorEstimator.update { it.copy(directAreaInput = v) }
    fun setDecorLength(v: String) = _decorEstimator.update { it.copy(lengthInput = v) }
    fun setDecorHeight(v: String) = _decorEstimator.update { it.copy(heightInput = v) }
    fun setDecorOpeningsDeduct(v: String) = _decorEstimator.update { it.copy(openingsDeductInput = v) }
    fun setDecorConsumptionRate(v: String) = _decorEstimator.update { it.copy(consumptionRateInput = v) }
    fun setDecorCoats(v: String) = _decorEstimator.update { it.copy(coatsInput = v) }
    fun setDecorThickness(v: String) = _decorEstimator.update { it.copy(thicknessMmInput = v) }
    fun setDecorWaste(v: String) = _decorEstimator.update { it.copy(wastePercentInput = v) }
    fun setDecorPackagePrice(v: String) = _decorEstimator.update { it.copy(packagePriceOverrideInput = v) }
    fun setDecorExtraPrepCost(v: String) = _decorEstimator.update { it.copy(extraPrepCostInput = v) }
    fun setDecorExtraFinishCost(v: String) = _decorEstimator.update { it.copy(extraFinishCostInput = v) }
    fun setDecorConsumablesPerSqm(v: String) = _decorEstimator.update { it.copy(consumablesPerSqmInput = v) }
    fun setDecorLaborPerSqm(v: String) = _decorEstimator.update { it.copy(laborPerSqmInput = v) }
    fun setDecorProfitMargin(v: String) = _decorEstimator.update { it.copy(profitMarginPercentInput = v) }
    fun setDecorDisclaimerAccepted(accepted: Boolean) = _decorEstimator.update { it.copy(disclaimerAccepted = accepted) }

    fun toggleDecorStage(stageId: String) {
        _decorEstimator.update { st ->
            st.copy(
                customStages = st.customStages.map { s ->
                    if (s.id == stageId && !s.isPrimaryMaterial) s.copy(enabled = !s.enabled) else s
                },
                lastResult = null
            )
        }
    }

    fun calculateDecorEstimate(product: DecorProduct, currency: String): String? {
        val st = _decorEstimator.value
        val grossArea = if (st.areaModeDirect) {
            parseArabicDecimal(st.directAreaInput) ?: 0.0
        } else {
            val l = parseArabicDecimal(st.lengthInput) ?: 0.0
            val h = parseArabicDecimal(st.heightInput) ?: 0.0
            l * h
        }
        if (grossArea <= 0.0) return "يرجى إدخال المساحة أو الأبعاد (الطول × الارتفاع)"

        val deduct = (parseArabicDecimal(st.openingsDeductInput) ?: 0.0).coerceAtLeast(0.0)
        if (deduct >= grossArea) return "مساحة خصم الفتحات أكبر من أو تساوي المساحة الكلية"

        val netArea = max(0.01, grossArea - deduct)
        val rateOverride = parseArabicDecimal(st.consumptionRateInput)
            ?: return "يرجى إدخال معدل استهلاك صالح"
        if (rateOverride <= 0.0) return "معدل الاستهلاك يجب أن يكون أكبر من صفر"

        val coats = (parseArabicDecimal(st.coatsInput)?.toInt() ?: product.coats).coerceIn(1, 10)
        val thickness = (parseArabicDecimal(st.thicknessMmInput) ?: product.thicknessMm).coerceAtLeast(0.0)
        val waste = (parseArabicDecimal(st.wastePercentInput) ?: product.defaultWastePercent).coerceIn(0.0, 50.0)

        val pkgPriceOverride = parseArabicDecimal(st.packagePriceOverrideInput)
        val costInputs = DecorCostInputs(
            currency = currency,
            primaryPackagePriceOverride = pkgPriceOverride,
            extraPrepCost = (parseArabicDecimal(st.extraPrepCostInput) ?: 0.0).coerceAtLeast(0.0),
            extraFinishCost = (parseArabicDecimal(st.extraFinishCostInput) ?: 0.0).coerceAtLeast(0.0),
            consumablesPerSqm = (parseArabicDecimal(st.consumablesPerSqmInput) ?: 0.0).coerceAtLeast(0.0),
            laborPerSqm = (parseArabicDecimal(st.laborPerSqmInput) ?: 0.0).coerceAtLeast(0.0),
            profitMarginPercent = (parseArabicDecimal(st.profitMarginPercentInput) ?: 20.0).coerceIn(0.0, 200.0)
        )

        val result = DecorCalculationEngine.estimateProduct(
            product = product,
            netAreaSqm = netArea,
            zoneLabel = st.zoneLabel,
            consumptionRateOverride = rateOverride,
            coatsOverride = coats,
            thicknessMmOverride = thickness,
            wastePercentOverride = waste,
            customStages = st.customStages.ifEmpty { product.stages },
            costInputs = costInputs
        )
        _decorEstimator.update { it.copy(lastResult = result, disclaimerAccepted = false) }
        return null
    }

    fun toProjectMaterialEstimate(res: DecorEstimationResult): MaterialEstimate {
        val cb = res.costBreakdown
        val moneyFmt = { v: Double ->
            if (cb.currency == "USD") String.format(Locale.US, "%,.2f", v)
            else NumberFormat.getNumberInstance(Locale.US).format(v.toLong())
        }
        val zoneSuffix = if (res.zoneLabel.isNotBlank()) " • ${res.zoneLabel}" else ""
        val stagesText = res.stageResults.joinToString(" ← ") {
            "${it.titleAr} (${it.packagesRequired} عبوة)"
        }
        return MaterialEstimate(
            categoryKey = res.systemType.id,
            title = "${res.productName}$zoneSuffix",
            summary = "مساحة ${String.format(Locale.US, "%.2f", res.netAreaSqm)} م² | ${res.coats} طبقة | هالك ${res.wastePercent.toInt()}% | ${String.format(Locale.US, "%.2f", res.totalQuantityWithWaste)} ${res.quantityUnit} (${res.packagesRequired} عبوة × ${res.packageSize} ${res.packageUnit}) | السعر النهائي: ${moneyFmt(cb.finalClientPrice)} ${cb.currency}",
            primaryLabel = "عدد العبوات المطلوبة (+هالك ${res.wastePercent.toInt()}%)",
            primaryValue = "${res.packagesRequired} عبوة",
            zoneLabel = res.zoneLabel,
            manufacturer = res.manufacturer,
            systemName = res.systemType.titleAr,
            areaSqm = res.netAreaSqm,
            consumptionDisplay = res.consumptionDisplay,
            coats = res.coats,
            wastePercent = res.wastePercent,
            packagesRequired = res.packagesRequired,
            packageUnit = "${res.packageSize} ${res.packageUnit}",
            materialCost = cb.primaryMaterialCost,
            prepCost = cb.prepMaterialCost,
            finishCost = cb.finishProtectionCost,
            consumablesCost = cb.consumablesCost,
            laborCost = cb.laborCost,
            profitAmount = cb.profitAmount,
            finalClientPrice = cb.finalClientPrice,
            costPerSqm = cb.clientPricePerSqm,
            currency = cb.currency,
            tdsSource = "${res.tdsSource} (${res.tdsUpdatedDate})",
            confidenceLabel = res.confidence.labelAr,
            stagesSummary = stagesText
        )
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
            type = "جدار مفرد",
            length = totalLen,
            width = h,
            height = h,
            count = 1,
            area = area,
            label = "مجموع ${st.lengths.size} جدران",
            trade = _fullHouse.value.decorSystem.titleAr,
            floor = _fullHouse.value.floorLabel,
            surfaceTypeCode = DecorSurfaceType.SINGLE_WALL.code
        )
        _fullHouse.update { it.copy(rooms = listOf(item) + it.rooms) }
        _quickWall.update { it.copy(lengths = emptyList(), currentLengthInput = "") }
        return null
    }
    fun clearQuickWalls() = _quickWall.update { it.copy(lengths = emptyList(), currentLengthInput = "") }

    // --- 5. Stake Out ---
    fun setStakeTarget(v: String) = _stakeOut.update { it.copy(targetMetersInput = v) }
    fun setStakeSliderCm(cm: Float) = _stakeOut.update { it.copy(manualSliderCm = cm) }

    // --- 6. Auto-Scaled CAD Sketch → Decor BOQ Engine ---
    fun addSketchLine(line: SketchLine) = _sketch.update { it.copy(lines = it.lines + line) }
    fun undoSketchLine() = _sketch.update { it.copy(lines = it.lines.dropLast(1)) }
    fun clearSketch() = _sketch.update { it.copy(lines = emptyList()) }
    fun toggleSketchSnap() = _sketch.update { it.copy(snapEnabled = !it.snapEnabled) }
    fun loadSketchLines(lines: List<SketchLine>) = _sketch.update { it.copy(lines = lines) }
    fun setSketchRoomName(v: String) = _sketch.update { it.copy(roomName = v.take(60)) }
    fun setSketchHeight(v: String) = _sketch.update { it.copy(ceilingHeightInput = v) }
    fun setSketchOpeningsDeduct(v: String) = _sketch.update { it.copy(openingsDeductInput = v) }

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

    fun transferSketchToFullHouse(includeCeiling: Boolean, decorSystem: DecorSystemType = DecorSystemType.INTERIOR_PAINT): String? {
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
            trade = decorSystem.titleAr,
            floor = _fullHouse.value.floorLabel
        )
        _fullHouse.update { it.copy(rooms = listOf(item) + it.rooms) }
        return null
    }

    fun addWallFromPhoto(length: Double, height: Double, label: String) {
        if (length <= 0.0 || height <= 0.0) return
        val item = RoomMeasurement(
            type = "جدار مفرد",
            length = length,
            width = height,
            height = height,
            count = 1,
            area = length * height,
            label = label.trim().ifBlank { "جدار من الصورة" },
            trade = _fullHouse.value.decorSystem.titleAr,
            floor = _fullHouse.value.floorLabel,
            surfaceTypeCode = DecorSurfaceType.SINGLE_WALL.code
        )
        _fullHouse.update { it.copy(rooms = listOf(item) + it.rooms) }
    }
}
