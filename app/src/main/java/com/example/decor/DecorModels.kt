package com.example.decor

import com.example.data.DeductionMode

/**
 * The 15 specialized decorative finishes & modern paint systems supported exclusively by
 * WADE PRO DECOR ULTIMATE.
 */
enum class DecorSystemType(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val groupLabel: String,
    val defaultSwatchKey: String
) {
    CONCRETO_ART("concreto_art", "كونكريت آرت", "Concreto Art", "مؤثرات إسمنتية", "concreto"),
    MARMORINO_CLASSICO("marmorino_classico", "مارمورينو كلاسيكو", "Marmorino Classico", "مارمورينو وستوكو", "marmorino"),
    ACRIL_MARMO("acril_marmo", "أكريل مارمو", "Acril Marmo", "مارمورينو وستوكو", "marmorino"),
    INTONACO("intonaco", "إنتوناكو ديكوري", "Intonaco", "مؤثرات جدارية", "marmorino"),
    KADURO_LUXURY("kaduro_luxury", "كادورو الفاخر", "Cadoro / Kaduro Luxury", "دهانات ديكورية", "cadoro"),
    STUCCO("stucco", "ستوكو فينيسي", "Stucco Veneziano", "مارمورينو وستوكو", "marmorino"),
    MICROCEMENT("microcement", "ميكروسمنت", "Microcement", "مؤثرات إسمنتية", "concreto"),
    METALLIC_PAINT("metallic_paint", "صبغ ميتاليك", "Metallic Paint", "دهانات ديكورية", "cadoro"),
    DECORATIVE_TEXTURE("decorative_texture", "تكستشر ديكوري", "Decorative Texture", "مؤثرات جدارية", "cadoro"),
    INTERIOR_PAINT("interior_paint", "صبغ داخلي حديث", "Interior Paint", "أصباغ حديثة", "gypsum"),
    EXTERIOR_PAINT("exterior_paint", "صبغ واجهات خارجي", "Exterior Paint", "أصباغ حديثة", "concreto"),
    PRIMER_SEALER("primer_sealer", "أساس وعازل", "Primer & Sealer", "تحضير وتأسيس", "gypsum"),
    PUTTY_PREP("putty_prep", "معجون وتجهيز جدران", "Putty & Wall Prep", "تحضير وتأسيس", "gypsum"),
    WALLPAPER("wallpaper", "ورق جدران وكسوات", "Wallpaper", "ورق وكسوات", "cadoro"),
    GYPSUM_DECOR("gypsum_decor", "جبس وديكورات حديثة", "Gypsum Decorative", "جبس وديكورات", "gypsum");

    companion object {
        fun fromId(id: String): DecorSystemType =
            entries.firstOrNull { it.id == id } ?: MARMORINO_CLASSICO
    }
}

/**
 * Authentic measurement unit matching official product Technical Data Sheets (TDS).
 */
enum class ConsumptionUnit(val code: String, val labelAr: String, val shortUnit: String) {
    /** Consumption expressed in kg per m² per coat (e.g. Concreto Art, Marmorino, Microcement, Putty). */
    KG_PER_SQM_COAT("kg_m2_coat", "كغم / م² للطبقة", "كغم"),

    /** Consumption expressed in liters per m² per coat (e.g. liquid decorative finishes). */
    LITER_PER_SQM_COAT("l_m2_coat", "لتر / م² للطبقة", "لتر"),

    /** Coverage expressed in m² per liter per coat (e.g. San Marco Cadoro, Interior/Exterior paints, Primers). */
    SQM_PER_LITER_COAT("m2_l_coat", "م² / لتر للطبقة", "لتر"),

    /** Coverage expressed in usable m² per wallpaper roll (e.g. standard 0.53×10.05m ≈ 4.8–5.0 m² usable). */
    SQM_PER_ROLL("m2_roll", "م² / رول", "رول"),

    /** Coverage expressed in m² per decorative gypsum board (e.g. 1.20×2.40m = 2.88 m²/لوح). */
    SQM_PER_BOARD("m2_board", "م² / لوح", "لوح");

    companion object {
        fun fromCode(code: String): ConsumptionUnit =
            entries.firstOrNull { it.code == code } ?: KG_PER_SQM_COAT
    }
}

/**
 * Reliability & origin tracking for every consumption rate (Requirement #4 & #12).
 */
enum class DataConfidence(val code: String, val labelAr: String) {
    OFFICIAL_TDS("official_tds", "نشرة فنية رسمية (TDS)"),
    FIELD_VERIFIED("field_verified", "معدل ميداني موثّق"),
    USER_CUSTOM("user_custom", "معدل مستخدم مخصص");

    companion object {
        fun fromCode(code: String): DataConfidence =
            entries.firstOrNull { it.code == code } ?: OFFICIAL_TDS
    }
}

/**
 * Role of each execution phase in a customizable decorative finish workflow.
 */
enum class StageRole(val code: String, val labelAr: String) {
    PREP("prep", "تحضير السطح"),
    PRIMER("primer", "الأساس / البرايمر"),
    COAT_1("coat_1", "الطبقة الأولى"),
    COAT_2("coat_2", "الطبقة الثانية"),
    FINISH("finish", "التشطيب النهائي"),
    PROTECTION("protection", "الحماية / السيلر");

    companion object {
        fun fromCode(code: String): StageRole =
            entries.firstOrNull { it.code == code } ?: COAT_1
    }
}

/**
 * One customizable step inside a decorative system workflow.
 * Not all products require all stages; each product defines only the stages dictated by its TDS.
 */
data class ExecutionStage(
    val id: String,
    val role: StageRole,
    val titleAr: String,
    val materialName: String,
    /** Quantity consumed per 1 m² for this stage (in `unit`), e.g. 0.12 L/m² or 0.80 kg/m². */
    val consumptionPerSqm: Double,
    val unit: String,
    val coats: Int = 1,
    val packageSize: Double = 1.0,
    val packagePriceIqd: Double = 0.0,
    val packagePriceUsd: Double = 0.0,
    val enabled: Boolean = true,
    val isPrimaryMaterial: Boolean = false
)

/**
 * Complete independent product record in the Material Consumption Database.
 */
data class DecorProduct(
    val id: String,
    val name: String,
    val manufacturer: String,
    val systemType: DecorSystemType,
    val suitableSurface: String,
    val surfacePrepRequired: String,
    val consumptionRate: Double,
    val consumptionUnit: ConsumptionUnit,
    val coats: Int,
    val thicknessMm: Double,
    val packageUnit: String,
    val packageSize: Double,
    val defaultWastePercent: Double,
    val applicationMethod: String,
    val primerMaterial: String,
    val protectionMaterial: String,
    val packagePriceIqd: Double,
    val packagePriceUsd: Double,
    /** Reference application time in minutes per m² according to manufacturer/system workflow. */
    val executionTimeMinPerSqm: Double,
    val tdsSource: String,
    val tdsUpdatedDate: String,
    val confidence: DataConfidence,
    val tdsNotes: String,
    val swatchKey: String = systemType.defaultSwatchKey,
    val stages: List<ExecutionStage> = emptyList(),
    val isUserCustom: Boolean = false
) {
    fun packagePrice(currency: String): Double =
        if (currency == "USD") packagePriceUsd else packagePriceIqd
}

/**
 * Reusable execution system template saved by the user.
 */
data class ExecutionTemplate(
    val id: String,
    val name: String,
    val systemType: DecorSystemType,
    val productId: String,
    val customConsumptionRate: Double,
    val coats: Int,
    val thicknessMm: Double,
    val wastePercent: Double,
    val laborPerSqmIqd: Double,
    val laborPerSqmUsd: Double,
    val consumablesPerSqmIqd: Double,
    val consumablesPerSqmUsd: Double,
    val profitMarginPercent: Double,
    val stages: List<ExecutionStage>
)

/**
 * Specialized decorative surface geometries for BOQ & measurement (Requirements #2 & #7).
 */
enum class DecorSurfaceType(
    val code: String,
    val labelAr: String,
    val dim1Label: String,
    val dim2Label: String,
    val dim3Label: String?,
    val geometryHint: String
) {
    ROOM_WALLS_CEILING("room_wc", "غرفة (جدران+سقف)", "الطول (L)", "العرض (W)", "الارتفاع (H)", "2×(L+W)×H + L×W"),
    ROOM_WALLS_ONLY("room_w", "جدران غرفة فقط", "الطول (L)", "العرض (W)", "الارتفاع (H)", "2×(L+W)×H"),
    SINGLE_WALL("wall", "جدار مفرد", "الطول (L)", "الارتفاع (H)", null, "L × H"),
    CEILING("ceiling", "سقف ديكوري", "الطول (L)", "العرض (W)", null, "L × W"),
    COLUMN_ROUND("col_round", "عمود دائري", "القطر (D)", "الارتفاع (H)", null, "π × D × H"),
    COLUMN_SQUARE("col_square", "عمود مربع/مستطيل", "العرض (W)", "العمق (D)", "الارتفاع (H)", "2×(W+D)×H"),
    ARCH("arch", "قوس ديكوري", "عرض الفتحة (W)", "الارتفاع (H)", "عمق الباطن (D)", "مساحة باطن القوس + الجوانب"),
    NICHE("niche", "تجويف جداري", "العرض (W)", "الارتفاع (H)", "العمق (D)", "الخلفية + 4 جوانب داخلية"),
    FACADE("facade", "واجهة خارجية", "العرض (W)", "الارتفاع (H)", null, "W × H"),
    IRREGULAR_WALL("irregular", "جدار غير منتظم", "الضلع السفلي (L1)", "الضلع العلوي (L2)", "الارتفاع (H)", "شبه منحرف ((L1+L2)/2)×H"),
    GYPSUM_DECOR("gypsum_dec", "ديكور جبسي", "الطول (L)", "العرض/الارتفاع (W)", null, "L × W"),
    DECOR_DIVIDER("divider", "فاصل زخرفي (وجهين)", "الطول (L)", "الارتفاع (H)", null, "2 × L × H (وجهان)"),
    WALL_FRAME("frame", "إطارات وبانوهات", "محيط الإطار (P)", "عرض الشريط (W)", null, "P × W"),
    GEOMETRIC_TRIANGLE("triangle", "شكل هندسي (مثلث)", "القاعدة (B)", "الارتفاع (H)", null, "0.5 × B × H");

    companion object {
        fun fromCode(code: String): DecorSurfaceType =
            entries.firstOrNull { it.code == code } ?: SINGLE_WALL
    }
}

/**
 * Input parameters for running the decorative estimation & cost engine.
 */
data class DecorCostInputs(
    val currency: String = "IQD",
    val primaryPackagePriceOverride: Double? = null,
    val extraPrepCost: Double = 0.0,
    val extraFinishCost: Double = 0.0,
    val consumablesPerSqm: Double = 0.0,
    val laborPerSqm: Double = 0.0,
    val profitMarginPercent: Double = 20.0
)

/**
 * Calculated material requirement for a single enabled execution stage.
 */
data class StageCalculationResult(
    val stageId: String,
    val role: StageRole,
    val titleAr: String,
    val materialName: String,
    val coats: Int,
    val consumptionPerSqm: Double,
    val netQuantity: Double,
    val totalWithWaste: Double,
    val unit: String,
    val packagesRequired: Int,
    val packageSize: Double,
    val estimatedCost: Double
)

/**
 * Full transparent financial cost breakdown (Requirement #6).
 */
data class DecorCostBreakdown(
    val primaryMaterialCost: Double,
    val prepMaterialCost: Double,
    val finishProtectionCost: Double,
    val consumablesCost: Double,
    val laborCost: Double,
    val wasteCostPortion: Double,
    val subtotalBeforeProfit: Double,
    val profitMarginPercent: Double,
    val profitAmount: Double,
    val finalClientPrice: Double,
    val executionCostPerSqm: Double,
    val clientPricePerSqm: Double,
    val currency: String
)

/**
 * Mandatory complete estimation output — guarantees Requirement #12 (no result without
 * Area, Consumption Rate, Coats, Waste %, Final Quantity, and Packages Required).
 */
data class DecorEstimationResult(
    val productId: String,
    val productName: String,
    val manufacturer: String,
    val systemType: DecorSystemType,
    val zoneLabel: String,
    val netAreaSqm: Double,
    val consumptionRate: Double,
    val consumptionUnit: ConsumptionUnit,
    val consumptionDisplay: String,
    val coats: Int,
    val thicknessMm: Double,
    val wastePercent: Double,
    val netQuantity: Double,
    val totalQuantityWithWaste: Double,
    val quantityUnit: String,
    val packageSize: Double,
    val packageUnit: String,
    val packagesRequired: Int,
    val stageResults: List<StageCalculationResult>,
    val costBreakdown: DecorCostBreakdown,
    val tdsSource: String,
    val tdsUpdatedDate: String,
    val confidence: DataConfidence,
    val deductionMode: DeductionMode = DeductionMode.FULL
)

/**
 * Side-by-side comparison entry for comparing 2+ decorative products (Requirement #8).
 */
data class ProductComparisonItem(
    val product: DecorProduct,
    val areaSqm: Double,
    val totalQuantity: Double,
    val packagesRequired: Int,
    val packagePrice: Double,
    val materialTotalCost: Double,
    val materialCostPerSqm: Double,
    val totalExecutionHours: Double
)
