package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import com.example.decor.DecorProduct
import com.example.decor.DecorProductDatabase
import com.example.decor.DecorSystemType
import com.example.decor.ExecutionTemplate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * ViewModel managing the specialized Material Consumption Database, Execution Templates,
 * Visual Product Catalog filtering, and Multi-Product Comparison selection.
 */
class DecorCatalogViewModel(context: Context) : ViewModel() {

    private val database = DecorProductDatabase(context.applicationContext)

    val products: StateFlow<List<DecorProduct>> = database.products
    val templates: StateFlow<List<ExecutionTemplate>> = database.templates

    private val _selectedSystemFilter = MutableStateFlow<DecorSystemType?>(null)
    val selectedSystemFilter: StateFlow<DecorSystemType?> = _selectedSystemFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _compareProductIds = MutableStateFlow<List<String>>(
        listOf("sm_marmorino_classico", "sm_concreto_art")
    )
    val compareProductIds: StateFlow<List<String>> = _compareProductIds.asStateFlow()

    private val _compareAreaInput = MutableStateFlow("50")
    val compareAreaInput: StateFlow<String> = _compareAreaInput.asStateFlow()

    fun setSystemFilter(system: DecorSystemType?) {
        _selectedSystemFilter.value = system
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun upsertProduct(product: DecorProduct) = database.upsertProduct(product)

    fun deleteProduct(productId: String): Boolean {
        _compareProductIds.update { it.filterNot { id -> id == productId } }
        return database.deleteProduct(productId)
    }

    fun resetDefaultProducts() = database.resetDefaults()

    fun saveTemplate(template: ExecutionTemplate) = database.saveTemplate(template)

    fun deleteTemplate(templateId: String) = database.deleteTemplate(templateId)

    fun exportCatalogJson(): String = database.exportCatalogJson()

    fun importCatalogJson(jsonText: String): Result<Int> = database.importCatalogJson(jsonText)

    fun toggleCompareProduct(productId: String): String? {
        val current = _compareProductIds.value
        return if (productId in current) {
            _compareProductIds.value = current.filterNot { it == productId }
            null
        } else {
            if (current.size >= 4) {
                "يمكن مقارنة 4 منتجات كحد أقصى في وقت واحد"
            } else {
                _compareProductIds.value = current + productId
                null
            }
        }
    }

    fun setCompareAreaInput(v: String) {
        _compareAreaInput.value = v
    }

    fun findDefaultProductFor(systemType: DecorSystemType): DecorProduct? =
        products.value.firstOrNull { it.systemType == systemType } ?: products.value.firstOrNull()
}
