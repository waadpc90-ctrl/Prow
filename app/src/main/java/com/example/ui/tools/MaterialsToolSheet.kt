package com.example.ui.tools

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.MaterialEstimate
import com.example.data.ProjectDocument
import com.example.data.parseArabicDecimal
import com.example.decor.DecorProduct
import com.example.decor.DecorSystemType
import com.example.decor.ExecutionTemplate
import com.example.ui.components.LaserInputField
import com.example.ui.components.ProjectSelectorDropdown
import com.example.ui.components.SegmentedToggleRow
import com.example.ui.components.ToolHeaderBar
import com.example.ui.decor.decorSwatchDrawable
import com.example.ui.decor.formatMoney
import com.example.ui.theme.DigitalDisplayStyle
import com.example.ui.theme.DigitalTechnicalStyle
import com.example.ui.theme.LocalWadeColors
import com.example.viewmodel.DecorEstimatorUiState
import com.example.viewmodel.ToolsViewModel
import java.util.Locale

@Composable
fun MaterialsToolSheet(
    state: DecorEstimatorUiState,
    toolsVm: ToolsViewModel,
    currency: String,
    projects: List<ProjectDocument>,
    catalogProducts: List<DecorProduct>,
    templates: List<ExecutionTemplate>,
    onSnipeLaser: () -> Double?,
    onSaveTemplate: (ExecutionTemplate) -> Unit,
    onSaveMaterialToProject: (ProjectDocument, MaterialEstimate) -> Unit,
    onShowMessage: (String) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    val wade = LocalWadeColors.current

    val systemProducts = remember(catalogProducts, state.selectedSystem) {
        catalogProducts.filter { it.systemType == state.selectedSystem }
            .ifEmpty { catalogProducts }
    }
    val activeProduct = remember(catalogProducts, state.selectedProductId, state.selectedSystem) {
        catalogProducts.firstOrNull { it.id == state.selectedProductId }
            ?: systemProducts.firstOrNull()
            ?: catalogProducts.first()
    }

    var selectedProjectId by remember { mutableStateOf(projects.firstOrNull()?.id) }
    LaunchedEffect(projects) {
        if (selectedProjectId == null || projects.none { it.id == selectedProjectId }) {
            selectedProjectId = projects.firstOrNull()?.id
        }
    }
    var productDropdownExpanded by remember { mutableStateOf(false) }
    var templatesDropdownExpanded by remember { mutableStateOf(false) }
    var showSaveTemplateDialog by remember { mutableStateOf(false) }
    var templateNameDraft by remember { mutableStateOf("") }

    fun snipeInto(setter: (String) -> Unit) {
        val v = onSnipeLaser()
        if (v != null) setter(String.format(Locale.US, "%.2f", v))
        else onShowMessage("فعّل الليزر أو وضع المحاكاة من زر البلوتوث")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        ToolHeaderBar(
            title = "مخمن الديكورات والتكلفة",
            subtitle = "15 نظاماً معتمداً • San Marco • تكلفة وربح",
            accentColor = MaterialTheme.colorScheme.primary,
            onClose = onClose,
            trailingContent = {
                if (templates.isNotEmpty()) {
                    Box {
                        Surface(
                            onClick = { templatesDropdownExpanded = true },
                            shape = RoundedCornerShape(10.dp),
                            color = wade.cyberBlue.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, wade.cyberBlue.copy(alpha = 0.4f)),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                Text("قوالب (${templates.size})", style = MaterialTheme.typography.labelSmall, color = wade.cyberBlue)
                            }
                        }
                        DropdownMenu(
                            expanded = templatesDropdownExpanded,
                            onDismissRequest = { templatesDropdownExpanded = false }
                        ) {
                            templates.forEach { tpl ->
                                DropdownMenuItem(
                                    text = { Text("${tpl.name} (${tpl.systemType.titleAr})") },
                                    onClick = {
                                        val p = catalogProducts.firstOrNull { it.id == tpl.productId }
                                        toolsVm.applyExecutionTemplate(tpl, p, currency)
                                        templatesDropdownExpanded = false
                                        onShowMessage("تم تحميل القالب: ${tpl.name}")
                                    }
                                )
                            }
                        }
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. 15 SPECIALIZED DECORATIVE SYSTEMS SELECTOR
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "اختر نظام الديكور أو الصبغ (15 نظاماً متخصصاً):",
                        style = MaterialTheme.typography.labelMedium,
                        color = wade.dataYellow
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DecorSystemType.entries.forEach { sys ->
                            val selected = state.selectedSystem == sys
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    val match = catalogProducts.firstOrNull { it.systemType == sys }
                                    if (match != null) toolsVm.selectDecorProduct(match, currency)
                                },
                                label = { Text(sys.titleAr, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("decor_sys_${sys.id}")
                            )
                        }
                    }
                }
            }

            // 2. ACTIVE PRODUCT & OFFICIAL TDS CARD
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, wade.dataYellow.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(id = decorSwatchDrawable(activeProduct.swatchKey)),
                                contentDescription = activeProduct.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = activeProduct.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${activeProduct.manufacturer} • ${activeProduct.systemType.titleEn}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = wade.dataYellow
                                )
                                Text(
                                    text = "${activeProduct.confidence.labelAr} • ${activeProduct.tdsUpdatedDate}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = wade.successGreen
                                )
                            }
                        }

                        // Switch product within the system (if user added multiple brands/products)
                        Box {
                            Surface(
                                onClick = { productDropdownExpanded = true },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, wade.glassBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("decor_product_picker")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "المنتج المعتمد: ${activeProduct.name}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text("تبديل (${systemProducts.size})", style = MaterialTheme.typography.labelSmall, color = wade.cyberBlue)
                                }
                            }
                            DropdownMenu(
                                expanded = productDropdownExpanded,
                                onDismissRequest = { productDropdownExpanded = false }
                            ) {
                                systemProducts.forEach { prod ->
                                    DropdownMenuItem(
                                        text = { Text("${prod.name} — ${prod.manufacturer}") },
                                        onClick = {
                                            toolsVm.selectDecorProduct(prod, currency)
                                            productDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Text(
                            text = "السطح المناسب: ${activeProduct.suitableSurface}\nالتجهيز: ${activeProduct.surfacePrepRequired}\nالتطبيق: ${activeProduct.applicationMethod}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }

            // 3. AREA & TECHNICAL TDS PARAMETERS (USER-EDITABLE!)
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, wade.glassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("1. المساحة والخصومات والمنطقة", style = MaterialTheme.typography.titleSmall, color = wade.neonCyan)

                        OutlinedTextField(
                            value = state.zoneLabel,
                            onValueChange = toolsVm::setDecorZoneLabel,
                            placeholder = { Text("اسم الغرفة / المنطقة (مثال: الصالة — جدار التلفاز)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mat_zone_label_input")
                        )

                        SegmentedToggleRow(
                            options = listOf("إدخال المساحة مباشرة (m²)", "الطول × الارتفاع"),
                            selectedIndex = if (state.areaModeDirect) 0 else 1,
                            onSelect = { toolsVm.setDecorAreaModeDirect(it == 0) },
                            activeColor = wade.neonCyan
                        )

                        if (state.areaModeDirect) {
                            LaserInputField(
                                value = state.directAreaInput,
                                onValueChange = toolsVm::setDecorDirectArea,
                                placeholder = "المساحة الكلية (m²)",
                                onSnipeClick = { snipeInto(toolsVm::setDecorDirectArea) },
                                testTagPrefix = "decor_direct_area"
                            )
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                LaserInputField(
                                    value = state.lengthInput,
                                    onValueChange = toolsVm::setDecorLength,
                                    placeholder = "الطول (m)",
                                    onSnipeClick = { snipeInto(toolsVm::setDecorLength) },
                                    modifier = Modifier.weight(1f),
                                    testTagPrefix = "mat_len"
                                )
                                LaserInputField(
                                    value = state.heightInput,
                                    onValueChange = toolsVm::setDecorHeight,
                                    placeholder = "الارتفاع (m)",
                                    onSnipeClick = { snipeInto(toolsVm::setDecorHeight) },
                                    modifier = Modifier.weight(1f),
                                    testTagPrefix = "mat_height"
                                )
                            }
                        }

                        LaserInputField(
                            value = state.openingsDeductInput,
                            onValueChange = toolsVm::setDecorOpeningsDeduct,
                            placeholder = "خصم فتحات الأبواب والشبابيك m² (اختياري)",
                            onSnipeClick = { snipeInto(toolsVm::setDecorOpeningsDeduct) },
                            accentColor = wade.errorRed,
                            testTagPrefix = "mat_deduct"
                        )

                        HorizontalDivider(color = wade.glassBorder)
                        Text("2. معاملات النشرة الفنية (قابلة للتعديل الميداني)", style = MaterialTheme.typography.titleSmall, color = wade.dataYellow)

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = state.consumptionRateInput,
                                onValueChange = toolsVm::setDecorConsumptionRate,
                                label = { Text("الاستهلاك (${activeProduct.consumptionUnit.labelAr})", maxLines = 1) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .testTag("decor_rate_input")
                            )
                            OutlinedTextField(
                                value = state.coatsInput,
                                onValueChange = toolsVm::setDecorCoats,
                                label = { Text("الطبقات") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(0.7f)
                                    .testTag("decor_coats_input")
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = state.thicknessMmInput,
                                onValueChange = toolsVm::setDecorThickness,
                                label = { Text("السماكة (mm)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = state.wastePercentInput,
                                onValueChange = toolsVm::setDecorWaste,
                                label = { Text("الهالك (%)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("decor_waste_input")
                            )
                        }
                    }
                }
            }

            // 4. CUSTOMIZABLE EXECUTION WORKFLOW STAGES PER TDS (Requirement #3)
            if (state.customStages.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, wade.cyberBlue.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "3. مراحل التنفيذ حسب النشرة الفنية (قابلة للتخصيص)",
                                style = MaterialTheme.typography.titleSmall,
                                color = wade.cyberBlue
                            )
                            state.customStages.forEach { st ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, wade.glassBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${st.role.labelAr}: ${st.titleAr}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${st.materialName} • ${st.consumptionPerSqm} ${st.unit}/م² × ${st.coats} طبقة",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.outline
                                            )
                                        }
                                        Switch(
                                            checked = st.enabled,
                                            enabled = !st.isPrimaryMaterial,
                                            onCheckedChange = { toolsVm.toggleDecorStage(st.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. FULL COST & PROFIT ENGINE INPUTS (Requirement #6)
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, wade.successGreen.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "4. محرك حساب التكلفة والربح ($currency)",
                            style = MaterialTheme.typography.titleSmall,
                            color = wade.successGreen
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = state.packagePriceOverrideInput,
                                onValueChange = toolsVm::setDecorPackagePrice,
                                label = { Text("سعر العبوة (${activeProduct.packageSize} ${activeProduct.packageUnit})") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = state.laborPerSqmInput,
                                onValueChange = toolsVm::setDecorLaborPerSqm,
                                label = { Text("العمالة / م²") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = state.consumablesPerSqmInput,
                                onValueChange = toolsVm::setDecorConsumablesPerSqm,
                                label = { Text("مستهلكات / م² (رول، لصق)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = state.profitMarginPercentInput,
                                onValueChange = toolsVm::setDecorProfitMargin,
                                label = { Text("هامش الربح (%)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = state.extraPrepCostInput,
                                onValueChange = toolsVm::setDecorExtraPrepCost,
                                label = { Text("تحضير إضافي (مبلغ)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = state.extraFinishCostInput,
                                onValueChange = toolsVm::setDecorExtraFinishCost,
                                label = { Text("حماية/تشطيب إضافي") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // CALCULATE & SAVE TEMPLATE CTA
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val err = toolsVm.calculateDecorEstimate(activeProduct, currency)
                            if (err != null) onShowMessage(err)
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(54.dp)
                            .testTag("mat_calc_button")
                    ) {
                        Icon(Icons.Default.Calculate, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("احسب المواد والتكلفة", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedButton(
                        onClick = {
                            templateNameDraft = "${activeProduct.systemType.titleAr} (قالب)"
                            showSaveTemplateDialog = true
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(0.75f)
                            .height(54.dp)
                    ) {
                        Text("حفظ كقالب", maxLines = 1)
                    }
                }
            }

            // 6. MANDATORY TRANSPARENT ESTIMATION RESULT CARD (Requirement #12)
            state.lastResult?.let { res ->
                val cb = res.costBreakdown
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.5.dp, wade.dataYellow.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mat_result_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(res.productName, style = MaterialTheme.typography.titleMedium, color = wade.cyberBlue)
                                    Text("${res.manufacturer} • ${res.systemType.titleAr}", style = MaterialTheme.typography.labelSmall, color = wade.dataYellow)
                                }
                                Surface(
                                    onClick = {
                                        val txt = buildString {
                                            appendLine("تخمين WADE PRO DECOR ULTIMATE — ${res.productName}")
                                            appendLine("الشركة: ${res.manufacturer} | النظام: ${res.systemType.titleAr}")
                                            appendLine("المساحة الصافية: ${String.format(Locale.US, "%.2f", res.netAreaSqm)} m²")
                                            appendLine("معدل الاستهلاك: ${res.consumptionDisplay} | الطبقات: ${res.coats} | الهالك: ${res.wastePercent.toInt()}%")
                                            appendLine("الكمية الإجمالية: ${String.format(Locale.US, "%.2f", res.totalQuantityWithWaste)} ${res.quantityUnit}")
                                            appendLine("عدد العبوات: ${res.packagesRequired} عبوة (${res.packageSize} ${res.packageUnit})")
                                            appendLine("السعر النهائي للزبون: ${formatMoney(cb.finalClientPrice, cb.currency)} (${formatMoney(cb.clientPricePerSqm, cb.currency)}/م²)")
                                            appendLine("المصدر: ${res.tdsSource} (${res.tdsUpdatedDate})")
                                        }
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Wade Decor Estimate", txt))
                                        onShowMessage("تم نسخ التقرير التفصيلي بنجاح")
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, wade.glassBorder),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "نسخ", modifier = Modifier.size(16.dp))
                                        Text("نسخ", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }

                            // Hero Packages & Total Quantity Strip
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, wade.dataYellow.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("عدد العبوات المطلوبة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                        Text("${res.packagesRequired} عبوة (${res.packageSize} ${res.packageUnit})", style = DigitalDisplayStyle, color = wade.dataYellow)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("الكمية النهائية (+هالك)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                        Text("${String.format(Locale.US, "%.2f", res.totalQuantityWithWaste)} ${res.quantityUnit}", style = DigitalTechnicalStyle, color = wade.neonCyan)
                                    }
                                }
                            }

                            // Mandatory Verification Metrics (Requirement #12)
                            MetricRow("المساحة الصافية", "${String.format(Locale.US, "%.2f", res.netAreaSqm)} m²")
                            MetricRow("معدل الاستهلاك", res.consumptionDisplay)
                            MetricRow("عدد الطبقات / السماكة", "${res.coats} طبقات • ${res.thicknessMm} mm")
                            MetricRow("نسبة الهالك", "${res.wastePercent.toInt()}%")
                            MetricRow("الكمية الصافية (بدون هالك)", "${String.format(Locale.US, "%.2f", res.netQuantity)} ${res.quantityUnit}")

                            // Stages Breakdown
                            if (res.stageResults.isNotEmpty()) {
                                HorizontalDivider(color = wade.glassBorder)
                                Text("تفاصيل مراحل التنفيذ المتسلسلة:", style = MaterialTheme.typography.labelMedium, color = wade.cyberBlue)
                                res.stageResults.forEach { st ->
                                    MetricRow(
                                        "${st.titleAr} (${st.materialName})",
                                        "${String.format(Locale.US, "%.2f", st.totalWithWaste)} ${st.unit} • ${st.packagesRequired} عبوة"
                                    )
                                }
                            }

                            // Full Cost & Profit Breakdown (Requirement #6)
                            HorizontalDivider(color = wade.glassBorder)
                            Text("تحليل التكلفة والربح:", style = MaterialTheme.typography.labelMedium, color = wade.successGreen)
                            MetricRow("تكلفة المادة الأساسية", formatMoney(cb.primaryMaterialCost, cb.currency))
                            MetricRow("تكلفة مواد التحضير والأساس", formatMoney(cb.prepMaterialCost, cb.currency))
                            MetricRow("تكلفة الحماية والتشطيب النهائي", formatMoney(cb.finishProtectionCost, cb.currency))
                            MetricRow("الأدوات الاستهلاكية", formatMoney(cb.consumablesCost, cb.currency))
                            MetricRow("تكلفة العمالة", formatMoney(cb.laborCost, cb.currency))
                            MetricRow("تكلفة التنفيذ للمتر المربع", "${formatMoney(cb.executionCostPerSqm, cb.currency)} / م²")
                            MetricRow("هامش الربح (${cb.profitMarginPercent.toInt()}%)", formatMoney(cb.profitAmount, cb.currency))

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = wade.successGreen.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, wade.successGreen.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("السعر النهائي للزبون", style = MaterialTheme.typography.labelMedium, color = wade.successGreen)
                                        Text("${formatMoney(cb.clientPricePerSqm, cb.currency)} / م²", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                    }
                                    Text(
                                        text = formatMoney(cb.finalClientPrice, cb.currency),
                                        style = DigitalDisplayStyle,
                                        color = wade.successGreen
                                    )
                                }
                            }

                            // TDS Source & Confidence Footer
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, wade.glassBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(Icons.Default.Info, contentDescription = null, tint = wade.cyberBlue, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "المصدر: ${res.tdsSource}\nالموثوقية: ${res.confidence.labelAr} • التحديث: ${res.tdsUpdatedDate}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                        }
                    }
                }

                // Mandatory Field Disclaimer Confirmation
                item {
                    val checked = state.disclaimerAccepted
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (checked) wade.successGreen.copy(alpha = 0.1f) else wade.dataYellow.copy(alpha = 0.08f),
                        border = BorderStroke(1.5.dp, if (checked) wade.successGreen.copy(alpha = 0.55f) else wade.dataYellow.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { toolsVm.setDecorDisclaimerAccepted(!checked) }
                            .testTag("mat_confirm_disclaimer_box")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = toolsVm::setDecorDisclaimerAccepted,
                                colors = CheckboxDefaults.colors(checkedColor = wade.successGreen, uncheckedColor = wade.dataYellow),
                                modifier = Modifier.testTag("mat_confirm_checkbox")
                            )
                            Text(
                                text = "تأكيد قبل الحفظ: راجعت معدل الاستهلاك الفعلي ونسبة الهالك وامتصاص السطح وفق النشرة الفنية للمنتج.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            // Save to Project Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProjectSelectorDropdown(
                        projects = projects,
                        selectedProjectId = selectedProjectId,
                        onSelectProject = { selectedProjectId = it },
                        modifier = Modifier.weight(1f),
                        testTag = "mat_project_select"
                    )
                    Button(
                        onClick = {
                            val res = state.lastResult
                            val proj = projects.firstOrNull { it.id == selectedProjectId }
                            when {
                                res == null -> onShowMessage("احسب المواد والتكلفة أولاً")
                                !state.disclaimerAccepted -> onShowMessage("يرجى تأكيد مراجعة معاملات الاستهلاك قبل الحفظ")
                                proj == null -> onShowMessage("الرجاء اختيار مشروع للحفظ")
                                else -> onSaveMaterialToProject(proj, toolsVm.toProjectMaterialEstimate(res))
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = wade.cyberBlue),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("mat_save_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("حفظ للمشروع")
                    }
                }
            }
        }
    }

    if (showSaveTemplateDialog) {
        AlertDialog(
            onDismissRequest = { showSaveTemplateDialog = false },
            title = { Text("حفظ قالب نظام تنفيذ") },
            text = {
                OutlinedTextField(
                    value = templateNameDraft,
                    onValueChange = { templateNameDraft = it },
                    placeholder = { Text("اسم القالب (مثال: مارمورينو صالات VIP)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleanName = templateNameDraft.trim()
                        if (cleanName.isNotEmpty()) {
                            val laborVal = parseArabicDecimal(state.laborPerSqmInput) ?: 0.0
                            val consVal = parseArabicDecimal(state.consumablesPerSqmInput) ?: 0.0
                            onSaveTemplate(
                                ExecutionTemplate(
                                    id = "",
                                    name = cleanName,
                                    systemType = activeProduct.systemType,
                                    productId = activeProduct.id,
                                    customConsumptionRate = parseArabicDecimal(state.consumptionRateInput) ?: activeProduct.consumptionRate,
                                    coats = parseArabicDecimal(state.coatsInput)?.toInt() ?: activeProduct.coats,
                                    thicknessMm = parseArabicDecimal(state.thicknessMmInput) ?: activeProduct.thicknessMm,
                                    wastePercent = parseArabicDecimal(state.wastePercentInput) ?: activeProduct.defaultWastePercent,
                                    laborPerSqmIqd = if (currency == "IQD") laborVal else 0.0,
                                    laborPerSqmUsd = if (currency == "USD") laborVal else 0.0,
                                    consumablesPerSqmIqd = if (currency == "IQD") consVal else 0.0,
                                    consumablesPerSqmUsd = if (currency == "USD") consVal else 0.0,
                                    profitMarginPercent = parseArabicDecimal(state.profitMarginPercentInput) ?: 20.0,
                                    stages = state.customStages
                                )
                            )
                            onShowMessage("تم حفظ قالب التنفيذ بنجاح")
                            showSaveTemplateDialog = false
                        }
                    }
                ) { Text("حفظ القالب") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveTemplateDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun MetricRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
    }
}
