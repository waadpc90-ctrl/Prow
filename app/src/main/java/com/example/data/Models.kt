package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppTab {
    HOME, CATALOG, SKETCH, CAMERA
}

enum class EngineeringTool {
    FULL_HOUSE, MATERIALS, COMPARE, STAKE_OUT, LEVEL, PYTHAGORAS, WALL_AREA
}

enum class DeductionMode(val code: String, val label: String) {
    FULL("full", "خصم كامل 100%"),
    HALF("half", "نص خصم 50%"),
    NONE("none", "بدون خصم 0%");

    companion object {
        fun fromCode(code: String): DeductionMode =
            entries.firstOrNull { it.code == code } ?: FULL
    }
}

data class AppSettings(
    val currency: String = "IQD",
    val wastePercent: Int = 8,
    val sunMode: Boolean = false,
    val audioEnabled: Boolean = true
)

/**
 * Parses decimal numbers supporting Arabic-Indic (٠-٩), Persian (۰-۹), and comma separators.
 */
fun parseArabicDecimal(raw: String): Double? {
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

data class RoomMeasurement(
    val type: String = "غرفة",
    val length: Double = 0.0,
    val width: Double = 0.0,
    val height: Double = 0.0,
    val count: Int = 1,
    val area: Double = 0.0,
    val label: String = "",
    val trade: String = "",
    val floor: String = "",
    val surfaceTypeCode: String = "",
    val productName: String = ""
) {
    fun displayName(): String {
        val parts = mutableListOf<String>()
        if (floor.isNotBlank()) parts.add(floor.trim())
        val base = label.ifBlank { type }
        parts.add(base)
        val main = parts.joinToString(" • ")
        val suffix = buildString {
            if (trade.isNotBlank() && trade != "عام") append(" [$trade]")
            if (productName.isNotBlank()) append(" — $productName")
        }
        return "$main$suffix"
    }

    fun toFirestoreMap(): Map<String, Any> = buildMap {
        put("type", type)
        put("length", length)
        put("width", width)
        put("height", height)
        put("count", count)
        put("area", area)
        if (label.isNotBlank()) put("label", label.take(60))
        if (trade.isNotBlank()) put("trade", trade.take(50))
        if (floor.isNotBlank()) put("floor", floor.take(40))
        if (surfaceTypeCode.isNotBlank()) put("surfaceTypeCode", surfaceTypeCode.take(30))
        if (productName.isNotBlank()) put("productName", productName.take(80))
    }

    companion object {
        fun fromMap(map: Map<String, Any?>): RoomMeasurement = RoomMeasurement(
            type = (map["type"] as? String) ?: "غرفة",
            length = (map["length"] as? Number)?.toDouble() ?: 0.0,
            width = (map["width"] as? Number)?.toDouble() ?: 0.0,
            height = (map["height"] as? Number)?.toDouble() ?: 0.0,
            count = (map["count"] as? Number)?.toInt() ?: 1,
            area = (map["area"] as? Number)?.toDouble() ?: 0.0,
            label = (map["label"] as? String) ?: "",
            trade = (map["trade"] as? String) ?: "",
            floor = (map["floor"] as? String) ?: "",
            surfaceTypeCode = (map["surfaceTypeCode"] as? String) ?: "",
            productName = (map["productName"] as? String) ?: ""
        )
    }
}

data class OpeningDeduction(
    val width: Double = 0.0,
    val height: Double = 0.0,
    val count: Int = 1,
    val area: Double = 0.0
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "width" to width,
        "height" to height,
        "count" to count,
        "area" to area
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): OpeningDeduction = OpeningDeduction(
            width = (map["width"] as? Number)?.toDouble() ?: 0.0,
            height = (map["height"] as? Number)?.toDouble() ?: 0.0,
            count = (map["count"] as? Number)?.toInt() ?: 1,
            area = (map["area"] as? Number)?.toDouble() ?: 0.0
        )
    }
}

/**
 * Stored decorative material & cost estimate inside a project.
 * 100% backward-compatible with legacy Firestore & local JSON records while storing
 * full decorative finishes cost, packages, TDS source, and stage breakdown.
 */
data class MaterialEstimate(
    val categoryKey: String = "",
    val title: String = "",
    val summary: String = "",
    val primaryLabel: String = "",
    val primaryValue: String = "",
    val extraLines: List<Pair<String, String>> = emptyList(),
    val estimatedRange: String = "",
    val assumptionNote: String = "",
    val zoneLabel: String = "",
    val entryKey: String = "",
    // Decorative Ultimate extended structured metadata
    val manufacturer: String = "",
    val systemName: String = "",
    val areaSqm: Double = 0.0,
    val consumptionDisplay: String = "",
    val coats: Int = 0,
    val wastePercent: Double = 0.0,
    val packagesRequired: Int = 0,
    val packageUnit: String = "",
    val materialCost: Double = 0.0,
    val prepCost: Double = 0.0,
    val finishCost: Double = 0.0,
    val consumablesCost: Double = 0.0,
    val laborCost: Double = 0.0,
    val profitAmount: Double = 0.0,
    val finalClientPrice: Double = 0.0,
    val costPerSqm: Double = 0.0,
    val currency: String = "IQD",
    val tdsSource: String = "",
    val confidenceLabel: String = "",
    val stagesSummary: String = ""
) {
    fun effectiveStorageKey(): String {
        if (entryKey.isNotBlank()) return entryKey
        if (zoneLabel.isBlank()) return categoryKey
        val hash = (zoneLabel.trim().hashCode() and 0xFFFF).toString(16)
        return "${categoryKey}_$hash"
    }

    fun toFirestoreMap(): Map<String, Any> = buildMap {
        put("categoryKey", categoryKey)
        put("title", title)
        put("summary", summary)
        put("primaryLabel", primaryLabel)
        put("primaryValue", primaryValue)
        if (zoneLabel.isNotBlank()) put("zoneLabel", zoneLabel.take(60))
        if (manufacturer.isNotBlank()) put("manufacturer", manufacturer.take(80))
        if (systemName.isNotBlank()) put("systemName", systemName.take(80))
        if (areaSqm > 0.0) put("areaSqm", areaSqm)
        if (consumptionDisplay.isNotBlank()) put("consumptionDisplay", consumptionDisplay.take(80))
        if (coats > 0) put("coats", coats)
        if (wastePercent > 0.0) put("wastePercent", wastePercent)
        if (packagesRequired > 0) put("packagesRequired", packagesRequired)
        if (packageUnit.isNotBlank()) put("packageUnit", packageUnit.take(24))
        if (materialCost > 0.0) put("materialCost", materialCost)
        if (prepCost > 0.0) put("prepCost", prepCost)
        if (finishCost > 0.0) put("finishCost", finishCost)
        if (consumablesCost > 0.0) put("consumablesCost", consumablesCost)
        if (laborCost > 0.0) put("laborCost", laborCost)
        if (profitAmount > 0.0) put("profitAmount", profitAmount)
        if (finalClientPrice > 0.0) put("finalClientPrice", finalClientPrice)
        if (costPerSqm > 0.0) put("costPerSqm", costPerSqm)
        if (currency.isNotBlank()) put("currency", currency.take(10))
        if (tdsSource.isNotBlank()) put("tdsSource", tdsSource.take(180))
        if (confidenceLabel.isNotBlank()) put("confidenceLabel", confidenceLabel.take(60))
        if (stagesSummary.isNotBlank()) put("stagesSummary", stagesSummary.take(400))
    }

    companion object {
        fun fromMap(key: String, map: Map<String, Any?>): MaterialEstimate = MaterialEstimate(
            categoryKey = (map["categoryKey"] as? String) ?: key,
            title = (map["title"] as? String) ?: key,
            summary = (map["summary"] as? String) ?: "",
            primaryLabel = (map["primaryLabel"] as? String) ?: "",
            primaryValue = (map["primaryValue"] as? String) ?: "",
            zoneLabel = (map["zoneLabel"] as? String) ?: "",
            entryKey = key,
            manufacturer = (map["manufacturer"] as? String) ?: "",
            systemName = (map["systemName"] as? String) ?: "",
            areaSqm = (map["areaSqm"] as? Number)?.toDouble() ?: 0.0,
            consumptionDisplay = (map["consumptionDisplay"] as? String) ?: "",
            coats = (map["coats"] as? Number)?.toInt() ?: 0,
            wastePercent = (map["wastePercent"] as? Number)?.toDouble() ?: 0.0,
            packagesRequired = (map["packagesRequired"] as? Number)?.toInt() ?: 0,
            packageUnit = (map["packageUnit"] as? String) ?: "",
            materialCost = (map["materialCost"] as? Number)?.toDouble() ?: 0.0,
            prepCost = (map["prepCost"] as? Number)?.toDouble() ?: 0.0,
            finishCost = (map["finishCost"] as? Number)?.toDouble() ?: 0.0,
            consumablesCost = (map["consumablesCost"] as? Number)?.toDouble() ?: 0.0,
            laborCost = (map["laborCost"] as? Number)?.toDouble() ?: 0.0,
            profitAmount = (map["profitAmount"] as? Number)?.toDouble() ?: 0.0,
            finalClientPrice = (map["finalClientPrice"] as? Number)?.toDouble() ?: 0.0,
            costPerSqm = (map["costPerSqm"] as? Number)?.toDouble() ?: 0.0,
            currency = (map["currency"] as? String) ?: "IQD",
            tdsSource = (map["tdsSource"] as? String) ?: "",
            confidenceLabel = (map["confidenceLabel"] as? String) ?: "",
            stagesSummary = (map["stagesSummary"] as? String) ?: ""
        )
    }
}

data class SketchLine(
    val x1: Float = 0f,
    val y1: Float = 0f,
    val x2: Float = 0f,
    val y2: Float = 0f,
    val lengthMeters: Double = 0.0
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "x1" to x1.toDouble(),
        "y1" to y1.toDouble(),
        "x2" to x2.toDouble(),
        "y2" to y2.toDouble(),
        "lengthMeters" to lengthMeters
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): SketchLine = SketchLine(
            x1 = (map["x1"] as? Number)?.toFloat() ?: 0f,
            y1 = (map["y1"] as? Number)?.toFloat() ?: 0f,
            x2 = (map["x2"] as? Number)?.toFloat() ?: 0f,
            y2 = (map["y2"] as? Number)?.toFloat() ?: 0f,
            lengthMeters = (map["lengthMeters"] as? Number)?.toDouble() ?: 0.0
        )
    }
}

@Keep
@IgnoreExtraProperties
data class ProjectDocument(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val dateLabel: String = "",
    val netArea: Double = 0.0,
    val unitPrice: Double = 0.0,
    val totalCost: Double = 0.0,
    val currency: String = "IQD",
    val deductionMode: String = "full",
    val rooms: List<Map<String, Any?>> = emptyList(),
    val openings: List<Map<String, Any?>> = emptyList(),
    val materials: Map<String, Map<String, Any?>> = emptyMap(),
    val sketchLines: List<Map<String, Any?>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedRooms(): List<RoomMeasurement> = rooms.map { RoomMeasurement.fromMap(it) }
    fun parsedOpenings(): List<OpeningDeduction> = openings.map { OpeningDeduction.fromMap(it) }
    fun parsedMaterials(): Map<String, MaterialEstimate> =
        materials.mapValues { (k, v) -> MaterialEstimate.fromMap(k, v) }
    fun parsedSketchLines(): List<SketchLine> = sketchLines.map { SketchLine.fromMap(it) }
}

@Keep
@IgnoreExtraProperties
data class SiteNoteDocument(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val type: String = "text",
    val content: String = "",
    val caption: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
