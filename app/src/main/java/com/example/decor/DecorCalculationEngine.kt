package com.example.decor

import com.example.data.DeductionMode
import com.example.data.OpeningDeduction
import com.example.data.RoomMeasurement
import java.util.Locale
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.max

/**
 * Pure, deterministic calculation engine for WADE PRO DECOR ULTIMATE.
 * Every decorative system calculator, surface geometry calculator, cost breakdown,
 * and material comparison runs through this engine and is independently unit-tested.
 */
object DecorCalculationEngine {

    /**
     * Calculates gross surface area (m²) for all 14 decorative & architectural surface types.
     * Returns 0.0 if required positive dimensions are missing or non-positive.
     */
    fun calculateSurfaceArea(
        surfaceType: DecorSurfaceType,
        dim1: Double,
        dim2: Double,
        dim3: Double = 0.0,
        count: Int = 1
    ): Double {
        if (count <= 0) return 0.0
        val singleArea = when (surfaceType) {
            DecorSurfaceType.ROOM_WALLS_CEILING -> {
                if (dim1 <= 0.0 || dim2 <= 0.0 || dim3 <= 0.0) return 0.0
                (2.0 * (dim1 + dim2) * dim3) + (dim1 * dim2)
            }
            DecorSurfaceType.ROOM_WALLS_ONLY -> {
                if (dim1 <= 0.0 || dim2 <= 0.0 || dim3 <= 0.0) return 0.0
                2.0 * (dim1 + dim2) * dim3
            }
            DecorSurfaceType.SINGLE_WALL,
            DecorSurfaceType.CEILING,
            DecorSurfaceType.FACADE,
            DecorSurfaceType.GYPSUM_DECOR,
            DecorSurfaceType.WALL_FRAME -> {
                if (dim1 <= 0.0 || dim2 <= 0.0) return 0.0
                dim1 * dim2
            }
            DecorSurfaceType.COLUMN_ROUND -> {
                // dim1 = Diameter (m), dim2 = Height (m) -> lateral area = π * D * H
                if (dim1 <= 0.0 || dim2 <= 0.0) return 0.0
                PI * dim1 * dim2
            }
            DecorSurfaceType.COLUMN_SQUARE -> {
                // dim1 = Width, dim2 = Depth, dim3 = Height -> 2 * (W + D) * H
                if (dim1 <= 0.0 || dim2 <= 0.0 || dim3 <= 0.0) return 0.0
                2.0 * (dim1 + dim2) * dim3
            }
            DecorSurfaceType.ARCH -> {
                // dim1 = Opening Width (span), dim2 = Straight Jamb Height, dim3 = Arch Depth (soffit)
                // Semi-circular arch intrados = (π * W / 2) * D + 2 * H * D + front/back spandrel band (0.215 * W^2)
                if (dim1 <= 0.0 || dim2 <= 0.0 || dim3 <= 0.0) return 0.0
                val curvedArcLength = (PI * dim1) / 2.0
                val soffitAndJambs = (curvedArcLength + 2.0 * dim2) * dim3
                val radius = dim1 / 2.0
                // Front & back arch spandrel corners = 2 * (W * R - π*R^2 / 2)
                val spandrelBothSides = 2.0 * ((dim1 * radius) - (PI * radius * radius / 2.0))
                soffitAndJambs + spandrelBothSides
            }
            DecorSurfaceType.NICHE -> {
                // dim1 = Width, dim2 = Height, dim3 = Depth -> Back face + 2 sides + top + bottom
                if (dim1 <= 0.0 || dim2 <= 0.0 || dim3 <= 0.0) return 0.0
                (dim1 * dim2) + (2.0 * (dim1 + dim2) * dim3)
            }
            DecorSurfaceType.IRREGULAR_WALL -> {
                // Trapezoidal / sloped wall: dim1 = Bottom length, dim2 = Top length, dim3 = Height
                if (dim1 <= 0.0 || dim2 <= 0.0 || dim3 <= 0.0) return 0.0
                ((dim1 + dim2) / 2.0) * dim3
            }
            DecorSurfaceType.DECOR_DIVIDER -> {
                // Decorative partition finished on both faces: 2 * L * H
                if (dim1 <= 0.0 || dim2 <= 0.0) return 0.0
                2.0 * dim1 * dim2
            }
            DecorSurfaceType.GEOMETRIC_TRIANGLE -> {
                // Triangle / gable / geometric accent: 0.5 * Base * Height
                if (dim1 <= 0.0 || dim2 <= 0.0) return 0.0
                0.5 * dim1 * dim2
            }
        }
        return singleArea * count
    }

    /**
     * Computes net decorative areas independently for EVERY finish system / trade in a project
     * so a room with multiple finishes (e.g. Marmorino feature wall + Interior Paint other walls)
     * never mixes surface totals.
     */
    fun calculateNetAreaBySystem(
        surfaces: List<RoomMeasurement>,
        openings: List<OpeningDeduction>,
        deductionMode: DeductionMode
    ): Map<String, Double> {
        if (surfaces.isEmpty()) return emptyMap()
        val grossBySystem = linkedMapOf<String, Double>()
        for (s in surfaces) {
            val key = s.trade.trim().ifBlank { "تشطيب عام" }
            grossBySystem[key] = (grossBySystem[key] ?: 0.0) + max(0.0, s.area)
        }

        val totalGross = grossBySystem.values.sum()
        if (totalGross <= 0.0) return grossBySystem

        val rawOpenings = openings.sumOf { max(0.0, it.area) }
        val effectiveDeduct = when (deductionMode) {
            DeductionMode.FULL -> rawOpenings
            DeductionMode.HALF -> rawOpenings * 0.5
            DeductionMode.NONE -> 0.0
        }

        if (effectiveDeduct <= 0.0) return grossBySystem

        // If openings exist without explicit per-system tag, deduct proportionally across systems
        // while never going below 0.0.
        return grossBySystem.mapValues { (_, gross) ->
            val share = (gross / totalGross) * effectiveDeduct
            max(0.0, gross - share)
        }
    }

    /**
     * Core material & cost estimation engine for ANY of the 15 decorative systems.
     *
     * Formulas:
     * - KG_PER_SQM_COAT / LITER_PER_SQM_COAT: netQty = area * consumptionRate * coats
     * - SQM_PER_LITER_COAT: netQty = (area * coats) / consumptionRate
     * - SQM_PER_ROLL / SQM_PER_BOARD: netQty = area / consumptionRate (coats factor = 1 unless user specifies >1 layers)
     * - totalWithWaste = netQty * (1 + wastePercent / 100)
     * - packagesRequired = ceil(totalWithWaste / packageSize)
     */
    fun estimateProduct(
        product: DecorProduct,
        netAreaSqm: Double,
        zoneLabel: String = "",
        consumptionRateOverride: Double? = null,
        coatsOverride: Int? = null,
        thicknessMmOverride: Double? = null,
        wastePercentOverride: Double? = null,
        customStages: List<ExecutionStage>? = null,
        costInputs: DecorCostInputs = DecorCostInputs()
    ): DecorEstimationResult {
        require(netAreaSqm > 0.0) { "المساحة الصافية يجب أن تكون أكبر من صفر" }

        val rate = (consumptionRateOverride ?: product.consumptionRate).coerceAtLeast(0.001)
        val coats = (coatsOverride ?: product.coats).coerceAtLeast(1)
        val thicknessMm = (thicknessMmOverride ?: product.thicknessMm).coerceAtLeast(0.0)
        val wastePct = (wastePercentOverride ?: product.defaultWastePercent).coerceIn(0.0, 50.0)
        val wasteMult = 1.0 + (wastePct / 100.0)
        val pkgSize = product.packageSize.coerceAtLeast(0.01)

        val isRateOverridden = consumptionRateOverride != null &&
            kotlin.math.abs(consumptionRateOverride - product.consumptionRate) > 0.0001
        val effectiveConfidence = if (isRateOverridden) DataConfidence.USER_CUSTOM else product.confidence
        val effectiveSource = if (isRateOverridden) {
            "تعديل المستخدم الميداني (المرجع: ${product.tdsSource})"
        } else {
            product.tdsSource
        }

        // Primary material net & gross quantity
        val netQty = when (product.consumptionUnit) {
            ConsumptionUnit.KG_PER_SQM_COAT,
            ConsumptionUnit.LITER_PER_SQM_COAT -> netAreaSqm * rate * coats
            ConsumptionUnit.SQM_PER_LITER_COAT -> (netAreaSqm * coats) / rate
            ConsumptionUnit.SQM_PER_ROLL,
            ConsumptionUnit.SQM_PER_BOARD -> (netAreaSqm * coats) / rate
        }

        val totalWithWaste = netQty * wasteMult
        val packagesRequired = max(1, ceil(totalWithWaste / pkgSize).toInt())

        val primaryPkgPrice = (costInputs.primaryPackagePriceOverride
            ?: product.packagePrice(costInputs.currency)).coerceAtLeast(0.0)
        val primaryMaterialCost = packagesRequired * primaryPkgPrice
        val primaryNetPackages = max(1, ceil(netQty / pkgSize).toInt())
        val primaryWasteCost = max(0.0, (packagesRequired - primaryNetPackages) * primaryPkgPrice)

        // Stage-by-stage calculation respecting customizable enabled/disabled stages per TDS
        val activeStages = (customStages ?: product.stages).filter { it.enabled }
        var prepStageCost = 0.0
        var finishStageCost = 0.0
        var auxWasteCost = 0.0

        val stageResults = activeStages.map { st ->
            if (st.isPrimaryMaterial) {
                // Primary stage mirrors the exact primary product calculation
                StageCalculationResult(
                    stageId = st.id,
                    role = st.role,
                    titleAr = st.titleAr,
                    materialName = product.name,
                    coats = coats,
                    consumptionPerSqm = netQty / netAreaSqm,
                    netQuantity = netQty,
                    totalWithWaste = totalWithWaste,
                    unit = product.consumptionUnit.shortUnit,
                    packagesRequired = packagesRequired,
                    packageSize = pkgSize,
                    estimatedCost = primaryMaterialCost
                )
            } else {
                val stCoats = st.coats.coerceAtLeast(1)
                val stNet = netAreaSqm * st.consumptionPerSqm.coerceAtLeast(0.0) * stCoats
                val stTotal = stNet * wasteMult
                val stPkgSize = st.packageSize.coerceAtLeast(0.01)
                val stPkgs = if (stTotal > 0.0) max(1, ceil(stTotal / stPkgSize).toInt()) else 0
                val stNetPkgs = if (stNet > 0.0) max(1, ceil(stNet / stPkgSize).toInt()) else 0
                val stPkgPrice = if (costInputs.currency == "USD") st.packagePriceUsd else st.packagePriceIqd
                val stCost = stPkgs * stPkgPrice.coerceAtLeast(0.0)
                auxWasteCost += max(0.0, (stPkgs - stNetPkgs) * stPkgPrice.coerceAtLeast(0.0))

                when (st.role) {
                    StageRole.PREP, StageRole.PRIMER -> prepStageCost += stCost
                    StageRole.FINISH, StageRole.PROTECTION -> finishStageCost += stCost
                    StageRole.COAT_1, StageRole.COAT_2 -> prepStageCost += stCost
                }

                StageCalculationResult(
                    stageId = st.id,
                    role = st.role,
                    titleAr = st.titleAr,
                    materialName = st.materialName,
                    coats = stCoats,
                    consumptionPerSqm = st.consumptionPerSqm,
                    netQuantity = stNet,
                    totalWithWaste = stTotal,
                    unit = st.unit,
                    packagesRequired = stPkgs,
                    packageSize = stPkgSize,
                    estimatedCost = stCost
                )
            }
        }

        val totalPrepCost = prepStageCost + costInputs.extraPrepCost.coerceAtLeast(0.0)
        val totalFinishCost = finishStageCost + costInputs.extraFinishCost.coerceAtLeast(0.0)
        val consumablesCost = netAreaSqm * costInputs.consumablesPerSqm.coerceAtLeast(0.0)
        val laborCost = netAreaSqm * costInputs.laborPerSqm.coerceAtLeast(0.0)

        val subtotalBeforeProfit = primaryMaterialCost + totalPrepCost + totalFinishCost + consumablesCost + laborCost
        val profitPct = costInputs.profitMarginPercent.coerceIn(0.0, 200.0)
        val profitAmount = subtotalBeforeProfit * (profitPct / 100.0)
        val finalClientPrice = subtotalBeforeProfit + profitAmount

        val costBreakdown = DecorCostBreakdown(
            primaryMaterialCost = primaryMaterialCost,
            prepMaterialCost = totalPrepCost,
            finishProtectionCost = totalFinishCost,
            consumablesCost = consumablesCost,
            laborCost = laborCost,
            wasteCostPortion = primaryWasteCost + auxWasteCost,
            subtotalBeforeProfit = subtotalBeforeProfit,
            profitMarginPercent = profitPct,
            profitAmount = profitAmount,
            finalClientPrice = finalClientPrice,
            executionCostPerSqm = subtotalBeforeProfit / netAreaSqm,
            clientPricePerSqm = finalClientPrice / netAreaSqm,
            currency = costInputs.currency
        )

        val consumptionDisplay = "${String.format(Locale.US, "%.2f", rate)} ${product.consumptionUnit.labelAr}"

        return DecorEstimationResult(
            productId = product.id,
            productName = product.name,
            manufacturer = product.manufacturer,
            systemType = product.systemType,
            zoneLabel = zoneLabel.trim(),
            netAreaSqm = netAreaSqm,
            consumptionRate = rate,
            consumptionUnit = product.consumptionUnit,
            consumptionDisplay = consumptionDisplay,
            coats = coats,
            thicknessMm = thicknessMm,
            wastePercent = wastePct,
            netQuantity = netQty,
            totalQuantityWithWaste = totalWithWaste,
            quantityUnit = product.consumptionUnit.shortUnit,
            packageSize = pkgSize,
            packageUnit = product.packageUnit,
            packagesRequired = packagesRequired,
            stageResults = stageResults,
            costBreakdown = costBreakdown,
            tdsSource = effectiveSource,
            tdsUpdatedDate = product.tdsUpdatedDate,
            confidence = effectiveConfidence
        )
    }

    /**
     * Side-by-side comparison of 2 or more decorative products over a target reference area (Requirement #8).
     */
    fun compareProducts(
        products: List<DecorProduct>,
        areaSqm: Double,
        currency: String = "IQD"
    ): List<ProductComparisonItem> {
        val safeArea = areaSqm.coerceAtLeast(1.0)
        return products.map { p ->
            val res = estimateProduct(
                product = p,
                netAreaSqm = safeArea,
                costInputs = DecorCostInputs(currency = currency, profitMarginPercent = 0.0)
            )
            val matTotal = res.costBreakdown.primaryMaterialCost +
                res.costBreakdown.prepMaterialCost +
                res.costBreakdown.finishProtectionCost
            ProductComparisonItem(
                product = p,
                areaSqm = safeArea,
                totalQuantity = res.totalQuantityWithWaste,
                packagesRequired = res.packagesRequired,
                packagePrice = p.packagePrice(currency),
                materialTotalCost = matTotal,
                materialCostPerSqm = matTotal / safeArea,
                totalExecutionHours = (p.executionTimeMinPerSqm * safeArea) / 60.0
            )
        }
    }
}
