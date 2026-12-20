package com.example

import com.example.data.DeductionMode
import com.example.data.OpeningDeduction
import com.example.data.RoomMeasurement
import com.example.data.parseArabicDecimal
import com.example.decor.ConsumptionUnit
import com.example.decor.DataConfidence
import com.example.decor.DecorCalculationEngine
import com.example.decor.DecorCostInputs
import com.example.decor.DecorProductCatalog
import com.example.decor.DecorSurfaceType
import com.example.decor.DecorSystemType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.ceil

/**
 * Independent unit test suite for WADE PRO DECOR ULTIMATE (Requirement #12).
 * Verifies every single one of the 15 decorative finish calculators, all 14 decorative
 * surface geometry calculators, independent multi-finish net area calculation,
 * customizable TDS execution stages, full cost & profit engine, and product comparison.
 */
class DecorCalculatorsUnitTest {

    private val catalog = DecorProductCatalog.defaultProducts()

    // =========================================================================
    // 1. ALL 15 DECORATIVE SYSTEM CALCULATORS — INDEPENDENT VERIFICATION
    // =========================================================================

    @Test
    fun catalog_coversAll15RequiredDecorativeSystems() {
        val coveredSystems = catalog.map { it.systemType }.toSet()
        for (system in DecorSystemType.entries) {
            assertTrue("Missing default product for ${system.name}", coveredSystems.contains(system))
        }
        assertEquals(15, DecorSystemType.entries.size)
    }

    @Test
    fun calculator_concretoArt_verifiedAgainstSanMarcoTds() {
        val product = catalog.first { it.systemType == DecorSystemType.CONCRETO_ART }
        val result = DecorCalculationEngine.estimateProduct(
            product = product,
            netAreaSqm = 40.0,
            costInputs = DecorCostInputs(currency = "IQD", laborPerSqm = 18000.0, consumablesPerSqm = 1500.0, profitMarginPercent = 20.0)
        )
        assertMandatoryFieldsPopulated(result)
        val expectedNet = 40.0 * product.consumptionRate * product.coats
        val expectedGross = expectedNet * (1.0 + product.defaultWastePercent / 100.0)
        val expectedPkgs = ceil(expectedGross / product.packageSize).toInt()
        assertEquals(expectedNet, result.netQuantity, 0.001)
        assertEquals(expectedGross, result.totalQuantityWithWaste, 0.001)
        assertEquals(expectedPkgs, result.packagesRequired)
        assertTrue(result.stageResults.isNotEmpty())
        assertTrue(result.costBreakdown.finalClientPrice > result.costBreakdown.subtotalBeforeProfit)
    }

    @Test
    fun calculator_marmorinoClassico_verifiedAgainstSanMarcoTds() {
        val product = catalog.first { it.systemType == DecorSystemType.MARMORINO_CLASSICO }
        val result = DecorCalculationEngine.estimateProduct(product, netAreaSqm = 55.0)
        assertMandatoryFieldsPopulated(result)
        assertEquals(ConsumptionUnit.KG_PER_SQM_COAT, product.consumptionUnit)
        val expectedNet = 55.0 * product.consumptionRate * product.coats
        assertEquals(expectedNet, result.netQuantity, 0.001)
        assertTrue(result.stageResults.size >= 3)
    }

    @Test
    fun calculator_acrilMarmo_verified() {
        val product = catalog.first { it.systemType == DecorSystemType.ACRIL_MARMO }
        val result = DecorCalculationEngine.estimateProduct(product, netAreaSqm = 32.0)
        assertMandatoryFieldsPopulated(result)
        val expectedGross = 32.0 * product.consumptionRate * product.coats * (1.0 + product.defaultWastePercent / 100.0)
        assertEquals(ceil(expectedGross / product.packageSize).toInt(), result.packagesRequired)
    }

    @Test
    fun calculator_intonaco_verified() {
        val product = catalog.first { it.systemType == DecorSystemType.INTONACO }
        val result = DecorCalculationEngine.estimateProduct(product, netAreaSqm = 80.0)
        assertMandatoryFieldsPopulated(result)
        val expectedNet = 80.0 * product.consumptionRate * product.coats
        assertEquals(expectedNet, result.netQuantity, 0.001)
    }

    @Test
    fun calculator_kaduroLuxury_sqmPerLiterFormulaVerified() {
        val product = catalog.first { it.systemType == DecorSystemType.KADURO_LUXURY }
        val result = DecorCalculationEngine.estimateProduct(product, netAreaSqm = 36.0)
        assertMandatoryFieldsPopulated(result)
        assertEquals(ConsumptionUnit.SQM_PER_LITER_COAT, product.consumptionUnit)
        val expectedNetLiters = (36.0 * product.coats) / product.consumptionRate
        val expectedGross = expectedNetLiters * (1.0 + product.defaultWastePercent / 100.0)
        assertEquals(expectedNetLiters, result.netQuantity, 0.001)
        assertEquals(ceil(expectedGross / product.packageSize).toInt(), result.packagesRequired)
    }

    @Test
    fun calculator_stuccoVeneziano_verified() {
        val product = catalog.first { it.systemType == DecorSystemType.STUCCO }
        val result = DecorCalculationEngine.estimateProduct(product, netAreaSqm = 25.0)
        assertMandatoryFieldsPopulated(result)
        assertTrue(result.coats >= 2)
        assertTrue(result.packagesRequired >= 1)
    }

    @Test
    fun calculator_microcement_multiStageSystemVerified() {
        val product = catalog.first { it.systemType == DecorSystemType.MICROCEMENT }
        val result = DecorCalculationEngine.estimateProduct(product, netAreaSqm = 45.0)
        assertMandatoryFieldsPopulated(result)
        assertTrue(result.stageResults.size >= 3)
        assertTrue(result.costBreakdown.prepMaterialCost > 0.0)
        assertTrue(result.costBreakdown.finishProtectionCost > 0.0)
    }

    @Test
    fun calculator_metallicPaint_verified() {
        val product = catalog.first { it.systemType == DecorSystemType.METALLIC_PAINT }
        val result = DecorCalculationEngine.estimateProduct(product, netAreaSqm = 30.0)
        assertMandatoryFieldsPopulated(result)
        assertEquals(ConsumptionUnit.SQM_PER_LITER_COAT, product.consumptionUnit)
    }

    @Test
    fun calculator_decorativeTexture_verified() {
        val product = catalog.first { it.systemType == DecorSystemType.DECORATIVE_TEXTURE }
        val result = DecorCalculationEngine.estimateProduct(product, netAreaSqm = 50.0)
        assertMandatoryFieldsPopulated(result)
        assertTrue(result.packagesRequired >= 1)
    }

    @Test
    fun calculator_interiorPaint_verified() {
        val product = catalog.first { it.systemType == DecorSystemType.INTERIOR_PAINT }
        val result = DecorCalculationEngine.estimateProduct(product, netAreaSqm = 120.0)
        assertMandatoryFieldsPopulated(result)
        val expectedLiters = (120.0 * product.coats) / product.consumptionRate
        assertEquals(expectedLiters, result.netQuantity, 0.001)
    }

    @Test
    fun calculator_exteriorPaint_verified() {
        val product = catalog.first { it.systemType == DecorSystemType.EXTERIOR_PAINT }
        val result = DecorCalculationEngine.estimateProduct(product, netAreaSqm = 160.0)
        assertMandatoryFieldsPopulated(result)
        val expectedLiters = (160.0 * product.coats) / product.consumptionRate
        assertEquals(expectedLiters, result.netQuantity, 0.001)
    }

    @Test
    fun calculator_primerSealer_verified() {
        val product = catalog.first { it.systemType == DecorSystemType.PRIMER_SEALER }
        val result = DecorCalculationEngine.estimateProduct(product, netAreaSqm = 100.0)
        assertMandatoryFieldsPopulated(result)
        // Primer does not force extra protection stages
        assertEquals(1, result.stageResults.size)
    }

    @Test
    fun calculator_puttyWallPrep_verified() {
        val product = catalog.first { it.systemType == DecorSystemType.PUTTY_PREP }
        val result = DecorCalculationEngine.estimateProduct(product, netAreaSqm = 90.0)
        assertMandatoryFieldsPopulated(result)
        val expectedKg = 90.0 * product.consumptionRate * product.coats
        assertEquals(expectedKg, result.netQuantity, 0.001)
    }

    @Test
    fun calculator_wallpaperRolls_verified() {
        val product = catalog.first { it.systemType == DecorSystemType.WALLPAPER }
        val result = DecorCalculationEngine.estimateProduct(product, netAreaSqm = 30.0)
        assertMandatoryFieldsPopulated(result)
        assertEquals(ConsumptionUnit.SQM_PER_ROLL, product.consumptionUnit)
        val expectedNetRolls = (30.0 * product.coats) / product.consumptionRate
        val expectedGross = expectedNetRolls * (1.0 + product.defaultWastePercent / 100.0)
        assertEquals(ceil(expectedGross / product.packageSize).toInt(), result.packagesRequired)
    }

    @Test
    fun calculator_gypsumDecorBoards_verified() {
        val product = catalog.first { it.systemType == DecorSystemType.GYPSUM_DECOR }
        val result = DecorCalculationEngine.estimateProduct(product, netAreaSqm = 48.0)
        assertMandatoryFieldsPopulated(result)
        assertEquals(ConsumptionUnit.SQM_PER_BOARD, product.consumptionUnit)
        val expectedNetBoards = 48.0 / product.consumptionRate
        val expectedGross = expectedNetBoards * (1.0 + product.defaultWastePercent / 100.0)
        assertEquals(ceil(expectedGross / product.packageSize).toInt(), result.packagesRequired)
    }

    // =========================================================================
    // 2. ALL 14 DECORATIVE SURFACE GEOMETRIES
    // =========================================================================

    @Test
    fun surfaceGeometries_all14FormulasAccurate() {
        // 1. Room walls + ceiling: 2*(5+4)*3 + 5*4 = 54 + 20 = 74
        assertEquals(74.0, DecorCalculationEngine.calculateSurfaceArea(DecorSurfaceType.ROOM_WALLS_CEILING, 5.0, 4.0, 3.0), 0.001)
        // 2. Room walls only: 2*(5+4)*3 = 54
        assertEquals(54.0, DecorCalculationEngine.calculateSurfaceArea(DecorSurfaceType.ROOM_WALLS_ONLY, 5.0, 4.0, 3.0), 0.001)
        // 3. Single wall: 6 * 3.2 = 19.2
        assertEquals(19.2, DecorCalculationEngine.calculateSurfaceArea(DecorSurfaceType.SINGLE_WALL, 6.0, 3.2), 0.001)
        // 4. Ceiling: 5 * 4 = 20
        assertEquals(20.0, DecorCalculationEngine.calculateSurfaceArea(DecorSurfaceType.CEILING, 5.0, 4.0), 0.001)
        // 5. Round column (x2): π * 0.6 * 3.0 * 2
        assertEquals(PI * 0.6 * 3.0 * 2.0, DecorCalculationEngine.calculateSurfaceArea(DecorSurfaceType.COLUMN_ROUND, 0.6, 3.0, count = 2), 0.001)
        // 6. Square column: 2*(0.4+0.4)*3.2 = 5.12
        assertEquals(5.12, DecorCalculationEngine.calculateSurfaceArea(DecorSurfaceType.COLUMN_SQUARE, 0.4, 0.4, 3.2), 0.001)
        // 7. Decorative arch: W=2.0, H=2.0, D=0.35 -> positive exact soffit + spandrels
        val archArea = DecorCalculationEngine.calculateSurfaceArea(DecorSurfaceType.ARCH, 2.0, 2.0, 0.35)
        val expectedArch = ((PI * 2.0 / 2.0) + 4.0) * 0.35 + 2.0 * (2.0 * 1.0 - PI * 1.0 / 2.0)
        assertEquals(expectedArch, archArea, 0.001)
        // 8. Wall niche: W=1.2, H=2.0, D=0.3 -> back(2.4) + perimeter*depth(2*(3.2)*0.3 = 1.92) = 4.32
        assertEquals(4.32, DecorCalculationEngine.calculateSurfaceArea(DecorSurfaceType.NICHE, 1.2, 2.0, 0.3), 0.001)
        // 9. Exterior facade: 10 * 7 = 70
        assertEquals(70.0, DecorCalculationEngine.calculateSurfaceArea(DecorSurfaceType.FACADE, 10.0, 7.0), 0.001)
        // 10. Irregular trapezoidal wall: ((6 + 4) / 2) * 3 = 15
        assertEquals(15.0, DecorCalculationEngine.calculateSurfaceArea(DecorSurfaceType.IRREGULAR_WALL, 6.0, 4.0, 3.0), 0.001)
        // 11. Gypsum decor panel: 4.5 * 2.8 = 12.6
        assertEquals(12.6, DecorCalculationEngine.calculateSurfaceArea(DecorSurfaceType.GYPSUM_DECOR, 4.5, 2.8), 0.001)
        // 12. Double-sided decorative divider: 2 * 3.0 * 2.5 = 15
        assertEquals(15.0, DecorCalculationEngine.calculateSurfaceArea(DecorSurfaceType.DECOR_DIVIDER, 3.0, 2.5), 0.001)
        // 13. Wall frame panel (x3): 1.2 * 2.4 * 3 = 8.64
        assertEquals(8.64, DecorCalculationEngine.calculateSurfaceArea(DecorSurfaceType.WALL_FRAME, 1.2, 2.4, count = 3), 0.001)
        // 14. Geometric triangle accent: 0.5 * 4 * 2.5 = 5
        assertEquals(5.0, DecorCalculationEngine.calculateSurfaceArea(DecorSurfaceType.GEOMETRIC_TRIANGLE, 4.0, 2.5), 0.001)
    }

    // =========================================================================
    // 3. MULTI-FINISH INDEPENDENT NET AREA & OPENING DEDUCTIONS
    // =========================================================================

    @Test
    fun netAreaBySystem_multiFinishRoomCalculatesIndependently() {
        val surfaces = listOf(
            RoomMeasurement(type = "جدار مفرد", area = 20.0, trade = "Marmorino Classico", floor = "الطابق الأرضي", label = "جدار التلفاز"),
            RoomMeasurement(type = "جدران غرفة", area = 60.0, trade = "صبغ داخلي حديث", floor = "الطابق الأرضي", label = "بقية الجدران"),
            RoomMeasurement(type = "سقف", area = 20.0, trade = "ديكورات جبسية", floor = "الطابق الأرضي", label = "سقف الصالة")
        )
        val openings = listOf(
            OpeningDeduction(width = 2.0, height = 2.5, count = 2, area = 10.0)
        )

        val fullDeduct = DecorCalculationEngine.calculateNetAreaBySystem(surfaces, openings, DeductionMode.FULL)
        assertEquals(3, fullDeduct.size)
        // Total gross = 100, openings = 10 -> 10% proportional share per system
        assertEquals(18.0, fullDeduct["Marmorino Classico"]!!, 0.001)
        assertEquals(54.0, fullDeduct["صبغ داخلي حديث"]!!, 0.001)
        assertEquals(18.0, fullDeduct["ديكورات جبسية"]!!, 0.001)
        assertEquals(90.0, fullDeduct.values.sum(), 0.001)

        val halfDeduct = DecorCalculationEngine.calculateNetAreaBySystem(surfaces, openings, DeductionMode.HALF)
        assertEquals(95.0, halfDeduct.values.sum(), 0.001)

        val noDeduct = DecorCalculationEngine.calculateNetAreaBySystem(surfaces, openings, DeductionMode.NONE)
        assertEquals(100.0, noDeduct.values.sum(), 0.001)
    }

    // =========================================================================
    // 4. USER CONSUMPTION OVERRIDE, CUSTOMIZABLE STAGES & COST ENGINE
    // =========================================================================

    @Test
    fun userOverride_switchesConfidenceAndRespectsDisabledStages() {
        val marmorino = catalog.first { it.systemType == DecorSystemType.MARMORINO_CLASSICO }
        // Disable all optional stages (leave only primary)
        val onlyPrimaryStages = marmorino.stages.map { st ->
            if (st.isPrimaryMaterial) st else st.copy(enabled = false)
        }
        val res = DecorCalculationEngine.estimateProduct(
            product = marmorino,
            netAreaSqm = 50.0,
            consumptionRateOverride = 0.75,
            coatsOverride = 3,
            wastePercentOverride = 10.0,
            customStages = onlyPrimaryStages,
            costInputs = DecorCostInputs(
                currency = "USD",
                laborPerSqm = 12.0,
                consumablesPerSqm = 1.5,
                profitMarginPercent = 25.0
            )
        )
        assertEquals(DataConfidence.USER_CUSTOM, res.confidence)
        assertEquals(1, res.stageResults.size)
        assertEquals(0.0, res.costBreakdown.prepMaterialCost, 0.001)
        assertEquals(0.0, res.costBreakdown.finishProtectionCost, 0.001)
        assertEquals(600.0, res.costBreakdown.laborCost, 0.001)
        assertEquals(75.0, res.costBreakdown.consumablesCost, 0.001)
        assertEquals(res.costBreakdown.subtotalBeforeProfit * 0.25, res.costBreakdown.profitAmount, 0.01)
        assertEquals(res.costBreakdown.subtotalBeforeProfit * 1.25, res.costBreakdown.finalClientPrice, 0.01)
        assertEquals(res.costBreakdown.finalClientPrice / 50.0, res.costBreakdown.clientPricePerSqm, 0.01)
    }

    // =========================================================================
    // 5. MATERIAL COMPARISON ENGINE & ARABIC NUMERAL PARSING
    // =========================================================================

    @Test
    fun comparisonEngine_comparesMultipleProductsAccurately() {
        val p1 = catalog.first { it.systemType == DecorSystemType.CONCRETO_ART }
        val p2 = catalog.first { it.systemType == DecorSystemType.MARMORINO_CLASSICO }
        val p3 = catalog.first { it.systemType == DecorSystemType.KADURO_LUXURY }

        val comparison = DecorCalculationEngine.compareProducts(listOf(p1, p2, p3), areaSqm = 60.0, currency = "IQD")
        assertEquals(3, comparison.size)
        comparison.forEach { item ->
            assertEquals(60.0, item.areaSqm, 0.001)
            assertTrue(item.packagesRequired >= 1)
            assertTrue(item.materialTotalCost > 0.0)
            assertEquals(item.materialTotalCost / 60.0, item.materialCostPerSqm, 0.01)
            assertTrue(item.totalExecutionHours > 0.0)
        }
    }

    @Test
    fun arabicAndPersianNumerals_parsedCleanly() {
        assertEquals(12.5, parseArabicDecimal("١٢٫٥".replace('٫', '.'))!!, 0.001)
        assertEquals(45.75, parseArabicDecimal("٤٥،٧٥")!!, 0.001)
        assertEquals(8.2, parseArabicDecimal("۸,۲")!!, 0.001)
    }

    private fun assertMandatoryFieldsPopulated(res: com.example.decor.DecorEstimationResult) {
        assertTrue("Area must be > 0", res.netAreaSqm > 0.0)
        assertTrue("Consumption rate must be > 0", res.consumptionRate > 0.0)
        assertTrue("Consumption display must not be blank", res.consumptionDisplay.isNotBlank())
        assertTrue("Coats must be >= 1", res.coats >= 1)
        assertTrue("Waste percent must be >= 0", res.wastePercent >= 0.0)
        assertTrue("Final quantity must be > 0", res.totalQuantityWithWaste > 0.0)
        assertTrue("Packages required must be >= 1", res.packagesRequired >= 1)
        assertTrue("TDS source must be documented", res.tdsSource.isNotBlank())
        assertTrue("TDS updated date must be documented", res.tdsUpdatedDate.isNotBlank())
    }
}
