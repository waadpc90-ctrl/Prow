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
    HOME, SKETCH, CAMERA
}

enum class EngineeringTool {
    FULL_HOUSE, MATERIALS, STAKE_OUT, LEVEL, PYTHAGORAS, WALL_AREA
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

enum class MaterialCategory(val key: String, val label: String) {
    BRICK("brick", "طابوق"),
    BLOCK("block", "بلوك"),
    TILE("tile", "كاشي"),
    PAINT("paint", "صبغ"),
    CONCRETE("conc", "خرسانة"),
    GYPSUM("gypsum", "سقوف")
}

enum class ConcreteMixRatio(
    val code: String,
    val label: String,
    val cementBagsPerM3: Double,
    val sandM3PerM3: Double,
    val gravelM3PerM3: Double
) {
    M10_1_3_6("1:3:6", "1:3:6 نظافة", 4.5, 0.48, 0.96),
    M20_1_2_4("1:2:4", "1:2:4 قياسي", 6.5, 0.45, 0.90),
    M25_1_15_3("1:1.5:3", "1:1.5:3 مسلح", 8.0, 0.42, 0.84)
}

data class AppSettings(
    val currency: String = "IQD",
    val wastePercent: Int = 5,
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
    val trade: String = ""
) {
    fun displayName(): String {
        val base = label.ifBlank { type }
        return if (trade.isNotBlank() && trade != "عام") "$base [$trade]" else base
    }

    fun toFirestoreMap(): Map<String, Any> = buildMap {
        put("type", type)
        put("length", length)
        put("width", width)
        put("height", height)
        put("count", count)
        put("area", area)
        if (label.isNotBlank()) put("label", label.take(60))
        if (trade.isNotBlank()) put("trade", trade.take(30))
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
            trade = (map["trade"] as? String) ?: ""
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
    val entryKey: String = ""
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
    }

    companion object {
        fun fromMap(key: String, map: Map<String, Any?>): MaterialEstimate = MaterialEstimate(
            categoryKey = (map["categoryKey"] as? String) ?: key,
            title = (map["title"] as? String) ?: key,
            summary = (map["summary"] as? String) ?: "",
            primaryLabel = (map["primaryLabel"] as? String) ?: "",
            primaryValue = (map["primaryValue"] as? String) ?: "",
            zoneLabel = (map["zoneLabel"] as? String) ?: "",
            entryKey = key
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
