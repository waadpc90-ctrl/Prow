package com.example.data

import android.content.Context
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Pure device-local JSON storage for Instant Offline Field Mode.
 * Never touches FirebaseFirestore or FirebaseAuth.
 */
class LocalProjectStore(context: Context) : ProjectStore {
    private val file = File(context.applicationContext.filesDir, "wade_offline_projects_v1.json")
    private val mutex = Mutex()

    private data class StoreSnapshot(
        val projects: List<ProjectDocument> = emptyList(),
        val notesByProject: Map<String, List<SiteNoteDocument>> = emptyMap()
    )

    private val state = MutableStateFlow(loadFromDiskSync())

    override fun observeProjects(userId: String): Flow<List<ProjectDocument>> =
        state.map { snap -> snap.projects.sortedByDescending { it.createdAt?.seconds ?: 0L } }

    override fun observeNotes(userId: String, projectId: String): Flow<List<SiteNoteDocument>> =
        state.map { snap -> snap.notesByProject[projectId].orEmpty() }

    override suspend fun createProject(userId: String, rawName: String, currency: String): Result<String> {
        val name = rawName.trim().take(120)
        if (name.isEmpty()) return Result.failure(IllegalArgumentException("يرجى إدخال اسم المشروع"))
        return mutate { snap ->
            val id = "loc_" + UUID.randomUUID().toString().replace("-", "").take(12)
            val now = Timestamp.now()
            val doc = ProjectDocument(
                id = id,
                userId = userId,
                name = name,
                dateLabel = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date()),
                currency = if (currency == "USD") "USD" else "IQD",
                deductionMode = "full",
                createdAt = now,
                updatedAt = now
            )
            snap.copy(projects = listOf(doc) + snap.projects) to id
        }
    }

    override suspend fun renameProject(userId: String, projectId: String, rawName: String): Result<Unit> {
        val name = rawName.trim().take(120)
        if (name.isEmpty()) return Result.failure(IllegalArgumentException("يرجى إدخال اسم صحيح للمشروع"))
        return mutate { snap ->
            val updated = snap.projects.map {
                if (it.id == projectId) it.copy(name = name, updatedAt = Timestamp.now()) else it
            }
            snap.copy(projects = updated) to Unit
        }
    }

    override suspend fun deleteProject(userId: String, projectId: String): Result<Unit> {
        return mutate { snap ->
            val updatedProjects = snap.projects.filterNot { it.id == projectId }
            val updatedNotes = snap.notesByProject - projectId
            snap.copy(projects = updatedProjects, notesByProject = updatedNotes) to Unit
        }
    }

    override suspend fun saveFullHouseMeasurements(
        userId: String,
        projectId: String,
        netArea: Double,
        unitPrice: Double,
        totalCost: Double,
        currency: String,
        deductionMode: DeductionMode,
        rooms: List<RoomMeasurement>,
        openings: List<OpeningDeduction>
    ): Result<Unit> {
        return mutate { snap ->
            val safeCurrency = if (currency == "USD") "USD" else "IQD"
            val updated = snap.projects.map {
                if (it.id == projectId) {
                    it.copy(
                        netArea = netArea.coerceAtLeast(0.0),
                        unitPrice = unitPrice.coerceAtLeast(0.0),
                        totalCost = totalCost.coerceAtLeast(0.0),
                        currency = safeCurrency,
                        deductionMode = deductionMode.code,
                        rooms = rooms.take(200).map { r -> r.toFirestoreMap() },
                        openings = openings.take(200).map { o -> o.toFirestoreMap() },
                        updatedAt = Timestamp.now()
                    )
                } else it
            }
            snap.copy(projects = updated) to Unit
        }
    }

    override suspend fun saveMaterialEstimate(
        userId: String,
        projectId: String,
        existingMaterials: Map<String, Map<String, Any?>>,
        estimate: MaterialEstimate
    ): Result<Unit> {
        return mutate { snap ->
            val updated = snap.projects.map { proj ->
                if (proj.id == projectId) {
                    val merged = LinkedHashMap<String, Map<String, Any?>>()
                    proj.materials.forEach { (k, v) -> merged[k] = v }
                    val desiredKey = estimate.effectiveStorageKey()
                    val storageKey = if (merged.containsKey(desiredKey) || merged.size < 10) {
                        desiredKey
                    } else {
                        estimate.categoryKey
                    }
                    merged[storageKey] = estimate.toFirestoreMap()
                    proj.copy(materials = merged, updatedAt = Timestamp.now())
                } else proj
            }
            snap.copy(projects = updated) to Unit
        }
    }

    override suspend fun saveSketchLines(
        userId: String,
        projectId: String,
        lines: List<SketchLine>
    ): Result<Unit> {
        return mutate { snap ->
            val updated = snap.projects.map { proj ->
                if (proj.id == projectId) {
                    proj.copy(
                        sketchLines = lines.take(300).map { it.toFirestoreMap() },
                        updatedAt = Timestamp.now()
                    )
                } else proj
            }
            snap.copy(projects = updated) to Unit
        }
    }

    override suspend fun addTextNote(userId: String, projectId: String, text: String): Result<Unit> {
        val clean = text.trim().take(4000)
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("الملاحظة فارغة"))
        return mutate { snap ->
            val note = SiteNoteDocument(
                id = "note_" + UUID.randomUUID().toString().replace("-", "").take(10),
                userId = userId,
                projectId = projectId,
                type = "text",
                content = clean,
                createdAt = Timestamp.now()
            )
            val list = snap.notesByProject[projectId].orEmpty() + note
            snap.copy(notesByProject = snap.notesByProject + (projectId to list)) to Unit
        }
    }

    override suspend fun addImageNote(
        userId: String,
        projectId: String,
        base64Jpeg: String,
        caption: String
    ): Result<Unit> {
        if (base64Jpeg.isBlank() || base64Jpeg.length > 350000) {
            return Result.failure(IllegalArgumentException("حجم الصورة غير صالح"))
        }
        return mutate { snap ->
            val note = SiteNoteDocument(
                id = "img_" + UUID.randomUUID().toString().replace("-", "").take(10),
                userId = userId,
                projectId = projectId,
                type = "image",
                content = base64Jpeg,
                caption = caption.trim().take(500),
                createdAt = Timestamp.now()
            )
            val list = snap.notesByProject[projectId].orEmpty() + note
            snap.copy(notesByProject = snap.notesByProject + (projectId to list)) to Unit
        }
    }

    override suspend fun deleteNote(userId: String, projectId: String, noteId: String): Result<Unit> {
        return mutate { snap ->
            val list = snap.notesByProject[projectId].orEmpty().filterNot { it.id == noteId }
            snap.copy(notesByProject = snap.notesByProject + (projectId to list)) to Unit
        }
    }

    override suspend fun exportAllToJson(userId: String, projects: List<ProjectDocument>): Result<String> {
        return withContext(Dispatchers.IO) {
            try {
                val snap = state.value
                Result.success(serializeToJsonArray(snap.projects, snap.notesByProject).toString(2))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    override suspend fun importFromJson(userId: String, jsonText: String): Result<Int> {
        return mutate { snap ->
            val arr = JSONArray(jsonText)
            val importedProjects = mutableListOf<ProjectDocument>()
            val importedNotes = LinkedHashMap<String, List<SiteNoteDocument>>(snap.notesByProject)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val parsed = parseProjectJson(obj, userId) ?: continue
                importedProjects.add(parsed.first)
                if (parsed.second.isNotEmpty()) {
                    importedNotes[parsed.first.id] = parsed.second
                }
            }
            snap.copy(
                projects = importedProjects + snap.projects,
                notesByProject = importedNotes
            ) to importedProjects.size
        }
    }

    private suspend fun <T> mutate(block: (StoreSnapshot) -> Pair<StoreSnapshot, T>): Result<T> {
        return withContext(Dispatchers.IO) {
            mutex.withLock {
                try {
                    val (next, result) = block(state.value)
                    persistToDisk(next)
                    state.value = next
                    Result.success(result)
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }
        }
    }

    private fun persistToDisk(snap: StoreSnapshot) {
        val arr = serializeToJsonArray(snap.projects, snap.notesByProject)
        val tmp = File(file.parentFile, "${file.name}.tmp")
        tmp.writeText(arr.toString(), Charsets.UTF_8)
        if (!tmp.renameTo(file)) {
            file.writeText(arr.toString(), Charsets.UTF_8)
            tmp.delete()
        }
    }

    private fun loadFromDiskSync(): StoreSnapshot {
        if (!file.exists()) return StoreSnapshot()
        return try {
            val raw = file.readText(Charsets.UTF_8)
            if (raw.isBlank()) return StoreSnapshot()
            val arr = JSONArray(raw)
            val projects = mutableListOf<ProjectDocument>()
            val notesMap = LinkedHashMap<String, List<SiteNoteDocument>>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val parsed = parseProjectJson(obj, "offline_local", preserveId = true) ?: continue
                projects.add(parsed.first)
                if (parsed.second.isNotEmpty()) {
                    notesMap[parsed.first.id] = parsed.second
                }
            }
            StoreSnapshot(projects = projects, notesByProject = notesMap)
        } catch (_: Exception) {
            StoreSnapshot()
        }
    }

    private fun serializeToJsonArray(
        projects: List<ProjectDocument>,
        notesByProject: Map<String, List<SiteNoteDocument>>
    ): JSONArray {
        val arr = JSONArray()
        for (proj in projects) {
            val obj = JSONObject().apply {
                put("id", proj.id)
                put("name", proj.name)
                put("dateLabel", proj.dateLabel)
                put("createdAtSeconds", proj.createdAt?.seconds ?: (System.currentTimeMillis() / 1000L))
                put("netArea", proj.netArea)
                put("unitPrice", proj.unitPrice)
                put("totalCost", proj.totalCost)
                put("currency", proj.currency)
                put("deductionMode", proj.deductionMode)
                put("rooms", JSONArray(proj.parsedRooms().map { r ->
                    JSONObject().apply {
                        put("type", r.type)
                        put("length", r.length)
                        put("width", r.width)
                        put("height", r.height)
                        put("count", r.count)
                        put("area", r.area)
                        if (r.label.isNotBlank()) put("label", r.label)
                        if (r.trade.isNotBlank()) put("trade", r.trade)
                        if (r.floor.isNotBlank()) put("floor", r.floor)
                        if (r.surfaceTypeCode.isNotBlank()) put("surfaceTypeCode", r.surfaceTypeCode)
                        if (r.productName.isNotBlank()) put("productName", r.productName)
                    }
                }))
                put("openings", JSONArray(proj.parsedOpenings().map { o ->
                    JSONObject().apply {
                        put("width", o.width)
                        put("height", o.height)
                        put("count", o.count)
                        put("area", o.area)
                    }
                }))
                val matObj = JSONObject()
                proj.parsedMaterials().forEach { (k, v) ->
                    matObj.put(k, JSONObject().apply {
                        put("categoryKey", v.categoryKey)
                        put("title", v.title)
                        put("summary", v.summary)
                        put("primaryLabel", v.primaryLabel)
                        put("primaryValue", v.primaryValue)
                        if (v.zoneLabel.isNotBlank()) put("zoneLabel", v.zoneLabel)
                        if (v.manufacturer.isNotBlank()) put("manufacturer", v.manufacturer)
                        if (v.systemName.isNotBlank()) put("systemName", v.systemName)
                        if (v.areaSqm > 0.0) put("areaSqm", v.areaSqm)
                        if (v.consumptionDisplay.isNotBlank()) put("consumptionDisplay", v.consumptionDisplay)
                        if (v.coats > 0) put("coats", v.coats)
                        if (v.wastePercent > 0.0) put("wastePercent", v.wastePercent)
                        if (v.packagesRequired > 0) put("packagesRequired", v.packagesRequired)
                        if (v.packageUnit.isNotBlank()) put("packageUnit", v.packageUnit)
                        if (v.materialCost > 0.0) put("materialCost", v.materialCost)
                        if (v.prepCost > 0.0) put("prepCost", v.prepCost)
                        if (v.finishCost > 0.0) put("finishCost", v.finishCost)
                        if (v.consumablesCost > 0.0) put("consumablesCost", v.consumablesCost)
                        if (v.laborCost > 0.0) put("laborCost", v.laborCost)
                        if (v.profitAmount > 0.0) put("profitAmount", v.profitAmount)
                        if (v.finalClientPrice > 0.0) put("finalClientPrice", v.finalClientPrice)
                        if (v.costPerSqm > 0.0) put("costPerSqm", v.costPerSqm)
                        if (v.currency.isNotBlank()) put("currency", v.currency)
                        if (v.tdsSource.isNotBlank()) put("tdsSource", v.tdsSource)
                        if (v.confidenceLabel.isNotBlank()) put("confidenceLabel", v.confidenceLabel)
                        if (v.stagesSummary.isNotBlank()) put("stagesSummary", v.stagesSummary)
                    })
                }
                put("materials", matObj)
                put("sketchLines", JSONArray(proj.parsedSketchLines().map { s ->
                    JSONObject().apply {
                        put("x1", s.x1.toDouble())
                        put("y1", s.y1.toDouble())
                        put("x2", s.x2.toDouble())
                        put("y2", s.y2.toDouble())
                        put("lengthMeters", s.lengthMeters)
                    }
                }))
                val notesArr = JSONArray()
                notesByProject[proj.id].orEmpty().forEach { n ->
                    notesArr.put(JSONObject().apply {
                        put("id", n.id)
                        put("type", n.type)
                        put("content", n.content)
                        put("caption", n.caption)
                        put("createdAtSeconds", n.createdAt?.seconds ?: (System.currentTimeMillis() / 1000L))
                    })
                }
                put("notes", notesArr)
            }
            arr.put(obj)
        }
        return arr
    }

    private fun parseProjectJson(
        obj: JSONObject,
        userId: String,
        preserveId: Boolean = false
    ): Pair<ProjectDocument, List<SiteNoteDocument>>? {
        val name = obj.optString("name").trim().take(120)
        if (name.isEmpty()) return null
        val id = if (preserveId && obj.optString("id").isNotBlank()) {
            obj.optString("id")
        } else {
            "loc_" + UUID.randomUUID().toString().replace("-", "").take(12)
        }
        val fallbackDate = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date())
        val dateLabel = obj.optString("dateLabel").ifBlank { obj.optString("date", fallbackDate) }.take(40)
        val currency = if (obj.optString("currency") == "USD") "USD" else "IQD"
        val deductionMode = DeductionMode.fromCode(obj.optString("deductionMode", "full")).code
        val createdSec = obj.optLong("createdAtSeconds", System.currentTimeMillis() / 1000L)

        val legacyMeas = obj.optJSONObject("measurements")
        val legacyDetails = legacyMeas?.optJSONObject("details")

        val roomsList = mutableListOf<Map<String, Any?>>()
        val roomsArr = obj.optJSONArray("rooms") ?: legacyDetails?.optJSONArray("rooms")
        if (roomsArr != null) {
            for (j in 0 until minOf(roomsArr.length(), 200)) {
                val r = roomsArr.getJSONObject(j)
                roomsList.add(
                    RoomMeasurement(
                        type = r.optString("type", "غرفة"),
                        length = r.optDouble("length", r.optDouble("l", 0.0)).coerceAtLeast(0.0),
                        width = r.optDouble("width", r.optDouble("w", 0.0)).coerceAtLeast(0.0),
                        height = r.optDouble("height", r.optDouble("h", 0.0)).coerceAtLeast(0.0),
                        count = r.optInt("count", 1).coerceAtLeast(1),
                        area = r.optDouble("area", 0.0).coerceAtLeast(0.0),
                        label = r.optString("label", ""),
                        trade = r.optString("trade", ""),
                        floor = r.optString("floor", ""),
                        surfaceTypeCode = r.optString("surfaceTypeCode", ""),
                        productName = r.optString("productName", "")
                    ).toFirestoreMap()
                )
            }
        }

        val openingsList = mutableListOf<Map<String, Any?>>()
        val opArr = obj.optJSONArray("openings") ?: legacyDetails?.optJSONArray("openings")
        if (opArr != null) {
            for (j in 0 until minOf(opArr.length(), 200)) {
                val o = opArr.getJSONObject(j)
                openingsList.add(
                    OpeningDeduction(
                        width = o.optDouble("width", o.optDouble("w", 0.0)).coerceAtLeast(0.0),
                        height = o.optDouble("height", o.optDouble("h", 0.0)).coerceAtLeast(0.0),
                        count = o.optInt("count", 1).coerceAtLeast(1),
                        area = o.optDouble("area", 0.0).coerceAtLeast(0.0)
                    ).toFirestoreMap()
                )
            }
        }

        val materialsMap = LinkedHashMap<String, Map<String, Any?>>()
        val matObj = obj.optJSONObject("materials")
        if (matObj != null) {
            val keys = matObj.keys()
            while (keys.hasNext() && materialsMap.size < 10) {
                val k = keys.next()
                val m = matObj.optJSONObject(k) ?: continue
                materialsMap[k] = MaterialEstimate(
                    categoryKey = m.optString("categoryKey", k),
                    title = m.optString("title", k),
                    summary = m.optString("summary", ""),
                    primaryLabel = m.optString("primaryLabel", ""),
                    primaryValue = m.optString("primaryValue", ""),
                    zoneLabel = m.optString("zoneLabel", ""),
                    entryKey = k,
                    manufacturer = m.optString("manufacturer", ""),
                    systemName = m.optString("systemName", ""),
                    areaSqm = m.optDouble("areaSqm", 0.0).coerceAtLeast(0.0),
                    consumptionDisplay = m.optString("consumptionDisplay", ""),
                    coats = m.optInt("coats", 0).coerceAtLeast(0),
                    wastePercent = m.optDouble("wastePercent", 0.0).coerceAtLeast(0.0),
                    packagesRequired = m.optInt("packagesRequired", 0).coerceAtLeast(0),
                    packageUnit = m.optString("packageUnit", ""),
                    materialCost = m.optDouble("materialCost", 0.0).coerceAtLeast(0.0),
                    prepCost = m.optDouble("prepCost", 0.0).coerceAtLeast(0.0),
                    finishCost = m.optDouble("finishCost", 0.0).coerceAtLeast(0.0),
                    consumablesCost = m.optDouble("consumablesCost", 0.0).coerceAtLeast(0.0),
                    laborCost = m.optDouble("laborCost", 0.0).coerceAtLeast(0.0),
                    profitAmount = m.optDouble("profitAmount", 0.0).coerceAtLeast(0.0),
                    finalClientPrice = m.optDouble("finalClientPrice", 0.0).coerceAtLeast(0.0),
                    costPerSqm = m.optDouble("costPerSqm", 0.0).coerceAtLeast(0.0),
                    currency = m.optString("currency", currency),
                    tdsSource = m.optString("tdsSource", ""),
                    confidenceLabel = m.optString("confidenceLabel", ""),
                    stagesSummary = m.optString("stagesSummary", "")
                ).toFirestoreMap()
            }
        }

        val sketchList = mutableListOf<Map<String, Any?>>()
        val skArr = obj.optJSONArray("sketchLines")
        if (skArr != null) {
            for (j in 0 until minOf(skArr.length(), 300)) {
                val s = skArr.getJSONObject(j)
                sketchList.add(
                    SketchLine(
                        x1 = s.optDouble("x1", 0.0).toFloat(),
                        y1 = s.optDouble("y1", 0.0).toFloat(),
                        x2 = s.optDouble("x2", 0.0).toFloat(),
                        y2 = s.optDouble("y2", 0.0).toFloat(),
                        lengthMeters = s.optDouble("lengthMeters", s.optDouble("len", 0.0)).coerceAtLeast(0.0)
                    ).toFirestoreMap()
                )
            }
        }

        val legacyCosts = obj.optJSONObject("costs")
        val netArea = obj.optDouble("netArea", legacyMeas?.optDouble("net", 0.0) ?: 0.0).coerceAtLeast(0.0)
        val unitPrice = obj.optDouble(
            "unitPrice",
            legacyCosts?.optString("full_house_unit")?.replace(",", "")?.toDoubleOrNull() ?: 0.0
        ).coerceAtLeast(0.0)
        val totalCost = obj.optDouble(
            "totalCost",
            legacyCosts?.optString("full_house_total")?.replace(",", "")?.toDoubleOrNull() ?: (netArea * unitPrice)
        ).coerceAtLeast(0.0)

        val doc = ProjectDocument(
            id = id,
            userId = userId,
            name = name,
            dateLabel = dateLabel,
            netArea = netArea,
            unitPrice = unitPrice,
            totalCost = totalCost,
            currency = currency,
            deductionMode = deductionMode,
            rooms = roomsList,
            openings = openingsList,
            materials = materialsMap,
            sketchLines = sketchList,
            createdAt = Timestamp(createdSec, 0),
            updatedAt = Timestamp(createdSec, 0)
        )

        val notesList = mutableListOf<SiteNoteDocument>()
        val notesArr = obj.optJSONArray("notes") ?: obj.optJSONArray("chat")
        if (notesArr != null) {
            for (j in 0 until notesArr.length()) {
                val n = notesArr.getJSONObject(j)
                val type = if (n.optString("type") == "image") "image" else "text"
                val content = n.optString("content")
                    .removePrefix("data:image/jpeg;base64,")
                    .removePrefix("data:image/png;base64,")
                if (content.isBlank()) continue
                val noteId = n.optString("id").ifBlank {
                    "note_" + UUID.randomUUID().toString().replace("-", "").take(10)
                }
                notesList.add(
                    SiteNoteDocument(
                        id = noteId,
                        userId = userId,
                        projectId = id,
                        type = type,
                        content = content,
                        caption = n.optString("caption", ""),
                        createdAt = Timestamp(n.optLong("createdAtSeconds", createdSec), 0)
                    )
                )
            }
        }
        return doc to notesList
    }
}
