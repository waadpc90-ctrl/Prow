package com.example.ui.decor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.parseArabicDecimal
import com.example.decor.ConsumptionUnit
import com.example.decor.DataConfidence
import com.example.decor.DecorProduct
import com.example.decor.DecorSystemType
import com.example.decor.ExecutionStage
import com.example.decor.StageRole
import com.example.ui.theme.DigitalTechnicalStyle
import com.example.ui.theme.LocalWadeColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DecorCatalogTabScreen(
    products: List<DecorProduct>,
    selectedFilter: DecorSystemType?,
    searchQuery: String,
    compareIds: List<String>,
    currency: String,
    onSelectFilter: (DecorSystemType?) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleCompare: (String) -> Unit,
    onOpenCompareSheet: () -> Unit,
    onEstimateWithProduct: (DecorProduct) -> Unit,
    onUpsertProduct: (DecorProduct) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onExportCatalogJson: () -> Unit,
    onImportCatalogJson: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val wade = LocalWadeColors.current
    var viewedProduct by remember { mutableStateOf<DecorProduct?>(null) }
    var editingProduct by remember { mutableStateOf<DecorProduct?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val filteredProducts = remember(products, selectedFilter, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        products.filter { p ->
            val matchesSys = selectedFilter == null || p.systemType == selectedFilter
            val matchesQ = q.isEmpty() ||
                p.name.lowercase(Locale.ROOT).contains(q) ||
                p.manufacturer.lowercase(Locale.ROOT).contains(q) ||
                p.systemType.titleAr.lowercase(Locale.ROOT).contains(q) ||
                p.systemType.titleEn.lowercase(Locale.ROOT).contains(q)
            matchesSys && matchesQ
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header & Database Actions
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, wade.dataYellow.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "كتالوج وقاعدة بيانات الديكورات",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = wade.dataYellow
                                )
                                Text(
                                    text = "${products.size} منتج • San Marco وأنظمة الدهانات الحديثة",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(
                                    onClick = onImportCatalogJson,
                                    modifier = Modifier.testTag("catalog_import_btn")
                                ) {
                                    Icon(Icons.Default.FileDownload, contentDescription = "استيراد قاعدة بيانات", tint = wade.neonCyan)
                                }
                                IconButton(
                                    onClick = onExportCatalogJson,
                                    modifier = Modifier.testTag("catalog_export_btn")
                                ) {
                                    Icon(Icons.Default.FileUpload, contentDescription = "تصدير قاعدة بيانات", tint = wade.cyberBlue)
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { showCreateDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("catalog_add_product_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("إضافة منتج جديد", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenCompareSheet,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, wade.dataYellow.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("catalog_open_compare_btn")
                            ) {
                                Icon(Icons.Default.Balance, contentDescription = null, tint = wade.dataYellow, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("مقارنة (${compareIds.size})", color = wade.dataYellow, maxLines = 1)
                            }
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            placeholder = { Text("ابحث بالمنتج، الشركة (San Marco)، أو النظام...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("catalog_search_input")
                        )
                    }
                }
            }

            // 15 Systems Filter Strip
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedFilter == null,
                        onClick = { onSelectFilter(null) },
                        label = { Text("الكل (${products.size})", style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                    DecorSystemType.entries.forEach { sys ->
                        FilterChip(
                            selected = selectedFilter == sys,
                            onClick = { onSelectFilter(if (selectedFilter == sys) null else sys) },
                            label = { Text(sys.titleAr, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }

            // Empty State
            if (filteredProducts.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, wade.glassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 28.dp, horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "لا توجد منتجات مطابقة للبحث أو التصنيف",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = {
                                    onSearchChange("")
                                    onSelectFilter(null)
                                }
                            ) {
                                Text("عرض جميع المنتجات", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            // Product Visual Gallery Cards
            items(filteredProducts, key = { it.id }) { prod ->
                val isCompared = prod.id in compareIds
                CatalogProductCard(
                    product = prod,
                    currency = currency,
                    isCompared = isCompared,
                    onClick = { viewedProduct = prod },
                    onToggleCompare = { onToggleCompare(prod.id) },
                    onEstimateClick = { onEstimateWithProduct(prod) }
                )
            }
        }
    }

    // Detailed TDS Viewer Dialog
    viewedProduct?.let { prod ->
        AlertDialog(
            onDismissRequest = { viewedProduct = null },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(prod.name, style = MaterialTheme.typography.titleMedium)
                    Text("${prod.manufacturer} • ${prod.systemType.titleAr}", style = MaterialTheme.typography.labelSmall, color = wade.dataYellow)
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(id = decorSwatchDrawable(prod.swatchKey)),
                        contentDescription = prod.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    TdsDetailLine("الاستهلاك", "${prod.consumptionRate} ${prod.consumptionUnit.labelAr}")
                    TdsDetailLine("الطبقات والسماكة", "${prod.coats} طبقات • ${prod.thicknessMm} mm")
                    TdsDetailLine("حجم العبوة والهالك", "${prod.packageSize} ${prod.packageUnit} • هالك ${prod.defaultWastePercent.toInt()}%")
                    TdsDetailLine("سعر العبوة", formatMoney(prod.packagePrice(currency), currency))
                    TdsDetailLine("زمن التنفيذ المرجعي", "${prod.executionTimeMinPerSqm.toInt()} دقيقة / م²")
                    HorizontalDivider(color = wade.glassBorder)
                    TdsDetailLine("السطح المناسب", prod.suitableSurface)
                    TdsDetailLine("تجهيز السطح", prod.surfacePrepRequired)
                    TdsDetailLine("طريقة التطبيق", prod.applicationMethod)
                    TdsDetailLine("الأساس المساعد", prod.primerMaterial)
                    TdsDetailLine("الحماية النهائية", prod.protectionMaterial)
                    if (prod.stages.isNotEmpty()) {
                        HorizontalDivider(color = wade.glassBorder)
                        Text("مراحل التنفيذ المتسلسلة:", style = MaterialTheme.typography.labelMedium, color = wade.cyberBlue)
                        prod.stages.forEachIndexed { idx, s ->
                            val status = if (s.enabled) "✓" else "(اختياري)"
                            Text(
                                "${idx + 1}. ${s.titleAr} — ${s.materialName} $status",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    HorizontalDivider(color = wade.glassBorder)
                    Text(
                        text = "النشرة الفنية (TDS): ${prod.tdsSource}\nالموثوقية: ${prod.confidence.labelAr} • التحديث: ${prod.tdsUpdatedDate}\n${prod.tdsNotes}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                editingProduct = prod
                                viewedProduct = null
                            },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تعديل")
                        }
                        if (prod.isUserCustom) {
                            OutlinedButton(
                                onClick = {
                                    onDeleteProduct(prod.id)
                                    viewedProduct = null
                                    onShowMessage("تم حذف المنتج")
                                },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = wade.errorRed, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("حذف", color = wade.errorRed)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewedProduct = null
                        onEstimateWithProduct(prod)
                    }
                ) {
                    Text("احسب بهذا المنتج")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewedProduct = null }) { Text("إغلاق") }
            }
        )
    }

    // Add / Edit Product Dialog
    if (showCreateDialog || editingProduct != null) {
        ProductEditorDialog(
            initial = editingProduct,
            onSave = { saved ->
                onUpsertProduct(saved)
                showCreateDialog = false
                editingProduct = null
                onShowMessage("تم حفظ المنتج في قاعدة البيانات")
            },
            onDismiss = {
                showCreateDialog = false
                editingProduct = null
            }
        )
    }
}

@Composable
private fun CatalogProductCard(
    product: DecorProduct,
    currency: String,
    isCompared: Boolean,
    onClick: () -> Unit,
    onToggleCompare: () -> Unit,
    onEstimateClick: () -> Unit
) {
    val wade = LocalWadeColors.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (isCompared) wade.dataYellow else wade.glassBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("catalog_card_${product.id}")
    ) {
        Column {
            // Luxury Visual Swatch Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
            ) {
                Image(
                    painter = painterResource(id = decorSwatchDrawable(product.swatchKey)),
                    contentDescription = product.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.15f), Color.Black.copy(alpha = 0.78f))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.Black.copy(alpha = 0.65f)
                    ) {
                        Text(
                            text = product.manufacturer,
                            style = MaterialTheme.typography.labelSmall,
                            color = wade.dataYellow,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = wade.cyberBlue.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = product.systemType.titleAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${product.consumptionRate} ${product.consumptionUnit.labelAr} • ${product.coats} طبقة • عبوة ${product.packageSize} ${product.packageUnit}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }

            // Details & Action Footer
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = product.confidence.labelAr,
                        style = MaterialTheme.typography.labelSmall,
                        color = wade.successGreen
                    )
                    Text(
                        text = formatMoney(product.packagePrice(currency), currency),
                        style = DigitalTechnicalStyle,
                        color = wade.dataYellow
                    )
                }
                Text(
                    text = product.applicationMethod,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onToggleCompare,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (isCompared) wade.dataYellow else wade.glassBorder),
                        modifier = Modifier
                            .weight(0.85f)
                            .height(48.dp)
                    ) {
                        if (isCompared) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = wade.dataYellow, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(if (isCompared) "بالمقارنة" else "قارن", color = if (isCompared) wade.dataYellow else MaterialTheme.colorScheme.onSurface)
                    }
                    Button(
                        onClick = onEstimateClick,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = wade.cyberBlue),
                        modifier = Modifier
                            .weight(1.15f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("احسب بهذا المنتج", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun TdsDetailLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
        Text(value, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun ProductEditorDialog(
    initial: DecorProduct?,
    onSave: (DecorProduct) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var manufacturer by remember { mutableStateOf(initial?.manufacturer ?: "San Marco (إيطاليا)") }
    var systemType by remember { mutableStateOf(initial?.systemType ?: DecorSystemType.MARMORINO_CLASSICO) }
    var unit by remember { mutableStateOf(initial?.consumptionUnit ?: ConsumptionUnit.KG_PER_SQM_COAT) }
    var consumption by remember { mutableStateOf(initial?.consumptionRate?.toString() ?: "1.0") }
    var coats by remember { mutableStateOf(initial?.coats?.toString() ?: "2") }
    var thickness by remember { mutableStateOf(initial?.thicknessMm?.toString() ?: "1.2") }
    var pkgSize by remember { mutableStateOf(initial?.packageSize?.toString() ?: "20") }
    var pkgUnit by remember { mutableStateOf(initial?.packageUnit ?: "كغم") }
    var waste by remember { mutableStateOf(initial?.defaultWastePercent?.toInt()?.toString() ?: "8") }
    var priceIqd by remember { mutableStateOf(initial?.packagePriceIqd?.toLong()?.toString() ?: "150000") }
    var priceUsd by remember { mutableStateOf(initial?.packagePriceUsd?.toString() ?: "100") }
    var execMin by remember { mutableStateOf(initial?.executionTimeMinPerSqm?.toInt()?.toString() ?: "20") }
    var appMethod by remember { mutableStateOf(initial?.applicationMethod ?: "مالج فولاذي إيطالي") }
    var prepReq by remember { mutableStateOf(initial?.surfacePrepRequired ?: "معجون ناعم + أساس Decorfond") }
    var tdsSource by remember { mutableStateOf(initial?.tdsSource ?: "نشرة فنية معتمدة / تسجيل المستخدم") }
    var confidence by remember { mutableStateOf(initial?.confidence ?: DataConfidence.USER_CUSTOM) }

    var sysExpanded by remember { mutableStateOf(false) }
    var unitExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "إضافة منتج ديكوري جديد" else "تعديل بيانات المنتج") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم المنتج") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = manufacturer, onValueChange = { manufacturer = it }, label = { Text("الشركة المصنعة") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                // System dropdown
                Box {
                    OutlinedButton(onClick = { sysExpanded = true }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("النظام: ${systemType.titleAr}")
                    }
                    DropdownMenu(expanded = sysExpanded, onDismissRequest = { sysExpanded = false }) {
                        DecorSystemType.entries.forEach { s ->
                            DropdownMenuItem(text = { Text("${s.titleAr} (${s.titleEn})") }, onClick = { systemType = s; sysExpanded = false })
                        }
                    }
                }

                // Unit dropdown
                Box {
                    OutlinedButton(onClick = { unitExpanded = true }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("وحدة الاستهلاك: ${unit.labelAr}")
                    }
                    DropdownMenu(expanded = unitExpanded, onDismissRequest = { unitExpanded = false }) {
                        ConsumptionUnit.entries.forEach { u ->
                            DropdownMenuItem(text = { Text(u.labelAr) }, onClick = { unit = u; pkgUnit = u.shortUnit; unitExpanded = false })
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = consumption, onValueChange = { consumption = it }, label = { Text("معدل الاستهلاك") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = coats, onValueChange = { coats = it }, label = { Text("الطبقات") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(0.7f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = pkgSize, onValueChange = { pkgSize = it }, label = { Text("حجم العبوة") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = pkgUnit, onValueChange = { pkgUnit = it }, label = { Text("الوحدة") }, singleLine = true, modifier = Modifier.weight(0.7f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = waste, onValueChange = { waste = it }, label = { Text("الهالك %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = thickness, onValueChange = { thickness = it }, label = { Text("السماكة mm") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = priceIqd, onValueChange = { priceIqd = it }, label = { Text("السعر (IQD)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = priceUsd, onValueChange = { priceUsd = it }, label = { Text("السعر (USD)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = execMin, onValueChange = { execMin = it }, label = { Text("زمن التنفيذ (دقيقة / م²)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = appMethod, onValueChange = { appMethod = it }, label = { Text("طريقة التطبيق") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = prepReq, onValueChange = { prepReq = it }, label = { Text("تجهيز السطح المطلوب") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = tdsSource, onValueChange = { tdsSource = it }, label = { Text("مصدر معدل الاستهلاك (TDS)") }, modifier = Modifier.fillMaxWidth())

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DataConfidence.entries.forEach { c ->
                        FilterChip(
                            selected = confidence == c,
                            onClick = { confidence = c },
                            label = { Text(c.labelAr, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim()
                    val rateVal = parseArabicDecimal(consumption) ?: 1.0
                    val sizeVal = parseArabicDecimal(pkgSize) ?: 10.0
                    if (cleanName.isNotEmpty() && rateVal > 0.0 && sizeVal > 0.0) {
                        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                        val defaultStages = initial?.stages?.takeIf { it.isNotEmpty() } ?: listOf(
                            ExecutionStage(
                                id = "st_primary",
                                role = StageRole.COAT_1,
                                titleAr = "التطبيق الرئيسي ($cleanName)",
                                materialName = cleanName,
                                consumptionPerSqm = rateVal,
                                unit = unit.shortUnit,
                                coats = (parseArabicDecimal(coats)?.toInt() ?: 2).coerceAtLeast(1),
                                packageSize = sizeVal,
                                packagePriceIqd = parseArabicDecimal(priceIqd) ?: 0.0,
                                packagePriceUsd = parseArabicDecimal(priceUsd) ?: 0.0,
                                enabled = true,
                                isPrimaryMaterial = true
                            )
                        )
                        onSave(
                            DecorProduct(
                                id = initial?.id ?: "",
                                name = cleanName,
                                manufacturer = manufacturer.trim().ifBlank { "غير محدد" },
                                systemType = systemType,
                                suitableSurface = initial?.suitableSurface ?: "الجدران والأسقف الداخلية المجهزة",
                                surfacePrepRequired = prepReq.trim(),
                                consumptionRate = rateVal,
                                consumptionUnit = unit,
                                coats = (parseArabicDecimal(coats)?.toInt() ?: 2).coerceIn(1, 10),
                                thicknessMm = (parseArabicDecimal(thickness) ?: 0.5).coerceAtLeast(0.0),
                                packageUnit = pkgUnit.trim().ifBlank { unit.shortUnit },
                                packageSize = sizeVal,
                                defaultWastePercent = (parseArabicDecimal(waste) ?: 8.0).coerceIn(0.0, 50.0),
                                applicationMethod = appMethod.trim(),
                                primerMaterial = initial?.primerMaterial ?: "حسب النشرة الفنية",
                                protectionMaterial = initial?.protectionMaterial ?: "اختياري حسب الاستخدام",
                                packagePriceIqd = (parseArabicDecimal(priceIqd) ?: 0.0).coerceAtLeast(0.0),
                                packagePriceUsd = (parseArabicDecimal(priceUsd) ?: 0.0).coerceAtLeast(0.0),
                                executionTimeMinPerSqm = (parseArabicDecimal(execMin) ?: 15.0).coerceAtLeast(1.0),
                                tdsSource = tdsSource.trim().ifBlank { "تعديل المستخدم" },
                                tdsUpdatedDate = today,
                                confidence = confidence,
                                tdsNotes = initial?.tdsNotes ?: "منتج مسجل ومعدل من قبل المستخدم في قاعدة البيانات.",
                                swatchKey = systemType.defaultSwatchKey,
                                stages = defaultStages,
                                isUserCustom = initial?.isUserCustom ?: true
                            )
                        )
                    }
                }
            ) { Text("حفظ المنتج") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
