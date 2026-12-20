package com.example.decor

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Persistent Material Consumption Database & Execution System Templates repository.
 * Supports full user CRUD (Add, Edit, Delete, Reset), custom execution templates,
 * and JSON export/import while preserving TDS source, update date, and confidence level.
 */
class DecorProductDatabase(context: Context) {

    private val productsFile = File(context.applicationContext.filesDir, "wade_decor_products_v1.json")
    private val templatesFile = File(context.applicationContext.filesDir, "wade_decor_templates_v1.json")
    private val lock = Any()

    private val _products = MutableStateFlow<List<DecorProduct>>(emptyList())
    val products: StateFlow<List<DecorProduct>> = _products.asStateFlow()

    private val _templates = MutableStateFlow<List<ExecutionTemplate>>(emptyList())
    val templates: StateFlow<List<ExecutionTemplate>> = _templates.asStateFlow()

    init {
        loadFromDisk()
    }

    private fun loadFromDisk() {
        synchronized(lock) {
            val loadedProducts = readProductsFile()
            if (loadedProducts.isEmpty()) {
                val defaults = DecorProductCatalog.defaultProducts()
                _products.value = defaults
                writeProductsFile(defaults)
            } else {
                // Merge any newly introduced default systems that aren't present yet
                val existingIds = loadedProducts.map { it.id }.toSet()
                val missingDefaults = DecorProductCatalog.defaultProducts().filter { it.id !in existingIds }
                val merged = if (missingDefaults.isEmpty()) loadedProducts else loadedProducts + missingDefaults
                _products.value = merged
                if (missingDefaults.isNotEmpty()) writeProductsFile(merged)
            }
            _templates.value = readTemplatesFile()
        }
    }

    fun upsertProduct(product: DecorProduct) {
        synchronized(lock) {
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val stamped = product.copy(
                id = product.id.ifBlank { "usr_${UUID.randomUUID().toString().take(8)}" },
                tdsUpdatedDate = product.tdsUpdatedDate.ifBlank { today }
            )
            val list = _products.value.toMutableList()
            val idx = list.indexOfFirst { it.id == stamped.id }
            if (idx >= 0) list[idx] = stamped else list.add(0, stamped)
            _products.value = list
            writeProductsFile(list)
        }
    }

    fun deleteProduct(productId: String): Boolean {
        synchronized(lock) {
            val list = _products.value.toMutableList()
            val removed = list.removeAll { it.id == productId }
            if (removed) {
                _products.value = list
                writeProductsFile(list)
            }
            return removed
        }
    }

    fun resetDefaults() {
        synchronized(lock) {
            val customOnly = _products.value.filter { it.isUserCustom }
            val combined = DecorProductCatalog.defaultProducts() + customOnly
            _products.value = combined
            writeProductsFile(combined)
        }
    }

    fun saveTemplate(template: ExecutionTemplate) {
        synchronized(lock) {
            val stamped = template.copy(
                id = template.id.ifBlank { "tpl_${UUID.randomUUID().toString().take(8)}" }
            )
            val list = _templates.value.toMutableList()
            val idx = list.indexOfFirst { it.id == stamped.id }
            if (idx >= 0) list[idx] = stamped else list.add(0, stamped)
            _templates.value = list
            writeTemplatesFile(list)
        }
    }

    fun deleteTemplate(templateId: String) {
        synchronized(lock) {
            val list = _templates.value.filterNot { it.id == templateId }
            _templates.value = list
            writeTemplatesFile(list)
        }
    }

    fun exportCatalogJson(): String {
        val root = JSONObject()
        root.put("format", "wade_decor_catalog_v1")
        root.put("exportedAt", SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date()))
        root.put("products", serializeProducts(_products.value))
        root.put("templates", serializeTemplates(_templates.value))
        return root.toString(2)
    }

    fun importCatalogJson(jsonText: String): Result<Int> = runCatching {
        val root = JSONObject(jsonText)
        val arr = root.optJSONArray("products") ?: throw IllegalArgumentException("ملف قاعدة البيانات لا يحتوي على قائمة منتجات صالحة")
        val imported = parseProductsArray(arr)
        if (imported.isEmpty()) throw IllegalArgumentException("لم يتم العثور على منتجات صالحة للاستيراد")
        synchronized(lock) {
            val map = linkedMapOf<String, DecorProduct>()
            _products.value.forEach { map[it.id] = it }
            imported.forEach { map[it.id] = it }
            val merged = map.values.toList()
            _products.value = merged
            writeProductsFile(merged)

            val tplArr = root.optJSONArray("templates")
            if (tplArr != null) {
                val importedTpls = parseTemplatesArray(tplArr)
                if (importedTpls.isNotEmpty()) {
                    val tMap = linkedMapOf<String, ExecutionTemplate>()
                    _templates.value.forEach { tMap[it.id] = it }
                    importedTpls.forEach { tMap[it.id] = it }
                    val mergedTpls = tMap.values.toList()
                    _templates.value = mergedTpls
                    writeTemplatesFile(mergedTpls)
                }
            }
        }
        imported.size
    }

    private fun readProductsFile(): List<DecorProduct> {
        if (!productsFile.exists()) return emptyList()
        return try {
            val arr = JSONArray(productsFile.readText(Charsets.UTF_8))
            parseProductsArray(arr)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeProductsFile(list: List<DecorProduct>) {
        try {
            productsFile.writeText(serializeProducts(list).toString(), Charsets.UTF_8)
        } catch (_: Exception) {
        }
    }

    private fun readTemplatesFile(): List<ExecutionTemplate> {
        if (!templatesFile.exists()) return emptyList()
        return try {
            val arr = JSONArray(templatesFile.readText(Charsets.UTF_8))
            parseTemplatesArray(arr)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeTemplatesFile(list: List<ExecutionTemplate>) {
        try {
            templatesFile.writeText(serializeTemplates(list).toString(), Charsets.UTF_8)
        } catch (_: Exception) {
        }
    }

    private fun serializeStages(stages: List<ExecutionStage>): JSONArray = JSONArray().apply {
        stages.forEach { st ->
            put(JSONObject().apply {
                put("id", st.id)
                put("role", st.role.code)
                put("titleAr", st.titleAr)
                put("materialName", st.materialName)
                put("consumptionPerSqm", st.consumptionPerSqm)
                put("unit", st.unit)
                put("coats", st.coats)
                put("packageSize", st.packageSize)
                put("packagePriceIqd", st.packagePriceIqd)
                put("packagePriceUsd", st.packagePriceUsd)
                put("enabled", st.enabled)
                put("isPrimaryMaterial", st.isPrimaryMaterial)
            })
        }
    }

    private fun parseStages(arr: JSONArray?): List<ExecutionStage> {
        if (arr == null) return emptyList()
        val out = mutableListOf<ExecutionStage>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                ExecutionStage(
                    id = o.optString("id", "st_$i"),
                    role = StageRole.fromCode(o.optString("role", "coat_1")),
                    titleAr = o.optString("titleAr", ""),
                    materialName = o.optString("materialName", ""),
                    consumptionPerSqm = o.optDouble("consumptionPerSqm", 0.0),
                    unit = o.optString("unit", "كغم"),
                    coats = o.optInt("coats", 1),
                    packageSize = o.optDouble("packageSize", 1.0),
                    packagePriceIqd = o.optDouble("packagePriceIqd", 0.0),
                    packagePriceUsd = o.optDouble("packagePriceUsd", 0.0),
                    enabled = o.optBoolean("enabled", true),
                    isPrimaryMaterial = o.optBoolean("isPrimaryMaterial", false)
                )
            )
        }
        return out
    }

    private fun serializeProducts(list: List<DecorProduct>): JSONArray = JSONArray().apply {
        list.forEach { p ->
            put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("manufacturer", p.manufacturer)
                put("systemType", p.systemType.id)
                put("suitableSurface", p.suitableSurface)
                put("surfacePrepRequired", p.surfacePrepRequired)
                put("consumptionRate", p.consumptionRate)
                put("consumptionUnit", p.consumptionUnit.code)
                put("coats", p.coats)
                put("thicknessMm", p.thicknessMm)
                put("packageUnit", p.packageUnit)
                put("packageSize", p.packageSize)
                put("defaultWastePercent", p.defaultWastePercent)
                put("applicationMethod", p.applicationMethod)
                put("primerMaterial", p.primerMaterial)
                put("protectionMaterial", p.protectionMaterial)
                put("packagePriceIqd", p.packagePriceIqd)
                put("packagePriceUsd", p.packagePriceUsd)
                put("executionTimeMinPerSqm", p.executionTimeMinPerSqm)
                put("tdsSource", p.tdsSource)
                put("tdsUpdatedDate", p.tdsUpdatedDate)
                put("confidence", p.confidence.code)
                put("tdsNotes", p.tdsNotes)
                put("swatchKey", p.swatchKey)
                put("isUserCustom", p.isUserCustom)
                put("stages", serializeStages(p.stages))
            })
        }
    }

    private fun parseProductsArray(arr: JSONArray): List<DecorProduct> {
        val out = mutableListOf<DecorProduct>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val name = o.optString("name").trim()
            if (name.isEmpty()) continue
            val sys = DecorSystemType.fromId(o.optString("systemType"))
            out.add(
                DecorProduct(
                    id = o.optString("id", "prod_$i"),
                    name = name,
                    manufacturer = o.optString("manufacturer", "غير محدد"),
                    systemType = sys,
                    suitableSurface = o.optString("suitableSurface", ""),
                    surfacePrepRequired = o.optString("surfacePrepRequired", ""),
                    consumptionRate = o.optDouble("consumptionRate", 1.0).coerceAtLeast(0.01),
                    consumptionUnit = ConsumptionUnit.fromCode(o.optString("consumptionUnit")),
                    coats = o.optInt("coats", 2).coerceAtLeast(1),
                    thicknessMm = o.optDouble("thicknessMm", 0.5).coerceAtLeast(0.0),
                    packageUnit = o.optString("packageUnit", "كغم"),
                    packageSize = o.optDouble("packageSize", 10.0).coerceAtLeast(0.1),
                    defaultWastePercent = o.optDouble("defaultWastePercent", 8.0).coerceIn(0.0, 50.0),
                    applicationMethod = o.optString("applicationMethod", ""),
                    primerMaterial = o.optString("primerMaterial", ""),
                    protectionMaterial = o.optString("protectionMaterial", ""),
                    packagePriceIqd = o.optDouble("packagePriceIqd", 0.0).coerceAtLeast(0.0),
                    packagePriceUsd = o.optDouble("packagePriceUsd", 0.0).coerceAtLeast(0.0),
                    executionTimeMinPerSqm = o.optDouble("executionTimeMinPerSqm", 15.0).coerceAtLeast(1.0),
                    tdsSource = o.optString("tdsSource", "معدل مستخدم"),
                    tdsUpdatedDate = o.optString("tdsUpdatedDate", "2025-01"),
                    confidence = DataConfidence.fromCode(o.optString("confidence")),
                    tdsNotes = o.optString("tdsNotes", ""),
                    swatchKey = o.optString("swatchKey", sys.defaultSwatchKey),
                    stages = parseStages(o.optJSONArray("stages")),
                    isUserCustom = o.optBoolean("isUserCustom", false)
                )
            )
        }
        return out
    }

    private fun serializeTemplates(list: List<ExecutionTemplate>): JSONArray = JSONArray().apply {
        list.forEach { t ->
            put(JSONObject().apply {
                put("id", t.id)
                put("name", t.name)
                put("systemType", t.systemType.id)
                put("productId", t.productId)
                put("customConsumptionRate", t.customConsumptionRate)
                put("coats", t.coats)
                put("thicknessMm", t.thicknessMm)
                put("wastePercent", t.wastePercent)
                put("laborPerSqmIqd", t.laborPerSqmIqd)
                put("laborPerSqmUsd", t.laborPerSqmUsd)
                put("consumablesPerSqmIqd", t.consumablesPerSqmIqd)
                put("consumablesPerSqmUsd", t.consumablesPerSqmUsd)
                put("profitMarginPercent", t.profitMarginPercent)
                put("stages", serializeStages(t.stages))
            })
        }
    }

    private fun parseTemplatesArray(arr: JSONArray): List<ExecutionTemplate> {
        val out = mutableListOf<ExecutionTemplate>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val name = o.optString("name").trim()
            if (name.isEmpty()) continue
            out.add(
                ExecutionTemplate(
                    id = o.optString("id", "tpl_$i"),
                    name = name,
                    systemType = DecorSystemType.fromId(o.optString("systemType")),
                    productId = o.optString("productId", ""),
                    customConsumptionRate = o.optDouble("customConsumptionRate", 1.0),
                    coats = o.optInt("coats", 2),
                    thicknessMm = o.optDouble("thicknessMm", 0.5),
                    wastePercent = o.optDouble("wastePercent", 8.0),
                    laborPerSqmIqd = o.optDouble("laborPerSqmIqd", 0.0),
                    laborPerSqmUsd = o.optDouble("laborPerSqmUsd", 0.0),
                    consumablesPerSqmIqd = o.optDouble("consumablesPerSqmIqd", 0.0),
                    consumablesPerSqmUsd = o.optDouble("consumablesPerSqmUsd", 0.0),
                    profitMarginPercent = o.optDouble("profitMarginPercent", 20.0),
                    stages = parseStages(o.optJSONArray("stages"))
                )
            )
        }
        return out
    }
}
