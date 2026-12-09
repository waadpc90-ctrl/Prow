package com.example.ui.tools

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ConcreteMixRatio
import com.example.data.MaterialCategory
import com.example.data.MaterialEstimate
import com.example.data.ProjectDocument
import com.example.ui.components.LaserInputField
import com.example.ui.components.ProjectSelectorDropdown
import com.example.ui.components.SegmentedToggleRow
import com.example.ui.components.ToolHeaderBar
import com.example.ui.theme.DigitalDisplayStyle
import com.example.ui.theme.LocalWadeColors
import com.example.viewmodel.MaterialsUiState
import com.example.viewmodel.ToolsViewModel
import java.util.Locale

private val tileSizes = listOf(
    0.04 to "20×20 سم",
    0.09 to "30×30 سم",
    0.16 to "40×40 سم",
    0.25 to "50×50 سم",
    0.36 to "60×60 سم",
    0.64 to "80×80 سم",
    0.72 to "120×60 سم"
)

private val wasteOptions = listOf(0, 5, 10, 15)

@Composable
fun MaterialsToolSheet(
    state: MaterialsUiState,
    toolsVm: ToolsViewModel,
    wastePercent: Int,
    projects: List<ProjectDocument>,
    onSnipeLaser: () -> Double?,
    onSaveMaterialToProject: (ProjectDocument, MaterialEstimate) -> Unit,
    onShowMessage: (String) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    val wade = LocalWadeColors.current
    val effectiveWaste = state.wasteOverridePercent ?: wastePercent

    var selectedProjectId by remember { mutableStateOf(projects.firstOrNull()?.id) }
    LaunchedEffect(projects) {
        if (selectedProjectId == null || projects.none { it.id == selectedProjectId }) {
            selectedProjectId = projects.firstOrNull()?.id
        }
    }
    var tileDropdownExpanded by remember { mutableStateOf(false) }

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
            title = stringResource(R.string.tool_materials),
            accentColor = wade.dataYellow,
            onClose = onClose,
            trailingContent = {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = wade.dataYellow.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, wade.dataYellow.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "تلف $effectiveWaste%",
                        style = MaterialTheme.typography.labelSmall,
                        color = wade.dataYellow,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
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
            // Engineering Disclaimer Banner
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = wade.dataYellow.copy(alpha = 0.11f),
                    border = BorderStroke(1.dp, wade.dataYellow.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mat_disclaimer_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(wade.dataYellow.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = wade.dataYellow,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "تنبيه هندسي: الحساب تخميني تقريبي وقد لا يكون دقيقاً 100%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = wade.dataYellow
                            )
                            Text(
                                text = "الكميات استرشادية فقط وتختلف ميدانياً حسب مقاسات المواد، سماكة المونة، امتصاص السطح، ونسبة القصّات والهدر. يُرجى المراجعة مع المهندس أو المقاول قبل الشراء.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            // 6 Category Tabs
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MaterialCategory.entries.forEach { cat ->
                        val selected = state.selectedCategory == cat
                        FilterChip(
                            selected = selected,
                            onClick = { toolsVm.selectMaterialCategory(cat) },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = wade.cyberBlue,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("mat_tab_${cat.key}")
                        )
                    }
                }
            }

            // Inputs Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, wade.dataYellow.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = state.zoneLabel,
                            onValueChange = toolsVm::setMatZoneLabel,
                            placeholder = { Text("اسم المنطقة / الطابق (اختياري — لحفظ أكثر من تقدير)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mat_zone_label_input")
                        )

                        if (state.selectedCategory == MaterialCategory.BRICK) {
                            SegmentedToggleRow(
                                options = listOf("جدار 12 سم", "جدار 24 سم"),
                                selectedIndex = if (state.brickWallThicknessCm == 24) 1 else 0,
                                onSelect = { toolsVm.setBrickThickness(if (it == 1) 24 else 12) },
                                activeColor = wade.dataYellow
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LaserInputField(
                                value = state.lengthInput,
                                onValueChange = toolsVm::setMatLength,
                                placeholder = "الطول (m)",
                                onSnipeClick = { snipeInto(toolsVm::setMatLength) },
                                modifier = Modifier.weight(1f),
                                testTagPrefix = "mat_len"
                            )
                            LaserInputField(
                                value = state.heightOrWidthInput,
                                onValueChange = toolsVm::setMatHeight,
                                placeholder = "الارتفاع / العرض (m)",
                                onSnipeClick = { snipeInto(toolsVm::setMatHeight) },
                                modifier = Modifier.weight(1f),
                                testTagPrefix = "mat_height"
                            )
                        }

                        LaserInputField(
                            value = state.deductionSqmInput,
                            onValueChange = toolsVm::setMatDeduction,
                            placeholder = "خصم فتحات m² (أبواب/شبابيك — اختياري)",
                            onSnipeClick = { snipeInto(toolsVm::setMatDeduction) },
                            testTagPrefix = "mat_deduct"
                        )

                        when (state.selectedCategory) {
                            MaterialCategory.PAINT -> {
                                SegmentedToggleRow(
                                    options = listOf("صبغ وجهين (2)", "صبغ 3 أوجه (3)"),
                                    selectedIndex = if (state.paintLayers == 3) 1 else 0,
                                    onSelect = { toolsVm.setPaintLayers(if (it == 1) 3 else 2) },
                                    activeColor = wade.cyberBlue
                                )
                            }
                            MaterialCategory.TILE -> {
                                val currentLabel = tileSizes.firstOrNull { it.first == state.tileAreaSqm }?.second ?: "60×60 سم"
                                Box {
                                    Surface(
                                        onClick = { tileDropdownExpanded = true },
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(1.dp, wade.glassBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("tile_size_selector")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 14.dp)
                                        ) {
                                            Text("قياس الكاشي: $currentLabel", style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = tileDropdownExpanded,
                                        onDismissRequest = { tileDropdownExpanded = false }
                                    ) {
                                        tileSizes.forEach { (area, label) ->
                                            DropdownMenuItem(
                                                text = { Text(label) },
                                                onClick = {
                                                    toolsVm.setTileSize(area)
                                                    tileDropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            MaterialCategory.CONCRETE -> {
                                LaserInputField(
                                    value = state.concreteThicknessMeters,
                                    onValueChange = toolsVm::setConcreteThickness,
                                    placeholder = "سمك الصب بالمتر (مثال 0.15)",
                                    onSnipeClick = { snipeInto(toolsVm::setConcreteThickness) },
                                    testTagPrefix = "mat_conc_thick"
                                )
                                SegmentedToggleRow(
                                    options = ConcreteMixRatio.entries.map { it.label },
                                    selectedIndex = ConcreteMixRatio.entries.indexOf(state.concreteMixRatio),
                                    onSelect = { toolsVm.setConcreteMixRatio(ConcreteMixRatio.entries[it]) },
                                    activeColor = wade.dataYellow
                                )
                            }
                            else -> Unit
                        }

                        // Quick inline waste selector
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "نسبة التلف والهدر:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                                Text(
                                    text = "موصى بها 5% – 10%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = wade.dataYellow
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                wasteOptions.forEach { pct ->
                                    val active = effectiveWaste == pct
                                    Surface(
                                        onClick = { toolsVm.setMatWasteOverride(pct) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (active) wade.dataYellow else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(
                                            1.dp,
                                            if (active) wade.dataYellow else wade.glassBorder
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                            .testTag("mat_waste_$pct")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "$pct%",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (active) Color(0xFF10131A) else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Calculate CTA
            item {
                Button(
                    onClick = {
                        val err = toolsVm.calculateMaterial(wastePercent)
                        if (err != null) onShowMessage(err)
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = wade.cyberBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("mat_calc_button")
                ) {
                    Icon(Icons.Default.Calculate, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("احسب الكمية التقديرية", style = MaterialTheme.typography.titleMedium)
                }
            }

            // Result Card + Explicit Confirmation Gate
            state.lastResult?.let { result ->
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.5.dp, wade.dataYellow.copy(alpha = 0.55f)),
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = result.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = wade.cyberBlue
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = wade.dataYellow.copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, wade.dataYellow.copy(alpha = 0.4f))
                                    ) {
                                        Text(
                                            text = "تقديري ±",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = wade.dataYellow,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Surface(
                                    onClick = {
                                        val copyText = buildString {
                                            append("تخمين مواد (تقديري) — ${result.title}\n")
                                            append("${result.primaryLabel}: ${result.primaryValue}\n")
                                            if (result.estimatedRange.isNotBlank()) {
                                                append("النطاق المتوقع: ${result.estimatedRange}\n")
                                            }
                                            result.extraLines.forEach { (k, v) ->
                                                append("• $k: $v\n")
                                            }
                                            append("تنبيه هندسي: كميات المواد تخمينية تقريبية وقد تختلف عن الكمية الفعلية في الموقع؛ يُنصح بالمراجعة الميدانية قبل الشراء.")
                                        }
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Wade Pro Estimate", copyText))
                                        onShowMessage("تم نسخ التقدير مع التنبيه الهندسي")
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, wade.glassBorder),
                                    modifier = Modifier.testTag("mat_copy_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "نسخ التقدير",
                                            tint = MaterialTheme.colorScheme.outline,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "نسخ",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, wade.dataYellow.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(result.primaryLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                                        if (result.estimatedRange.isNotBlank()) {
                                            Text(
                                                text = "النطاق المتوقع: ${result.estimatedRange}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = wade.dataYellow
                                            )
                                        }
                                    }
                                    Text(
                                        text = result.primaryValue,
                                        style = DigitalDisplayStyle,
                                        color = wade.dataYellow
                                    )
                                }
                            }

                            if (result.extraLines.isNotEmpty()) {
                                HorizontalDivider(color = wade.glassBorder)
                                result.extraLines.forEach { (k, v) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(k, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                                        Text(v, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }

                            if (result.assumptionNote.isNotBlank()) {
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
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = null,
                                            tint = wade.cyberBlue,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = result.assumptionNote,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.outline
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Mandatory Acknowledgment Confirmation before Saving
                item {
                    AnimatedVisibility(visible = true) {
                        val checked = state.disclaimerAccepted
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (checked) wade.successGreen.copy(alpha = 0.1f) else wade.dataYellow.copy(alpha = 0.08f),
                            border = BorderStroke(
                                1.5.dp,
                                if (checked) wade.successGreen.copy(alpha = 0.55f) else wade.dataYellow.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { toolsVm.setMatDisclaimerAccepted(!checked) }
                                .testTag("mat_confirm_disclaimer_box")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = toolsVm::setMatDisclaimerAccepted,
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = wade.successGreen,
                                        uncheckedColor = wade.dataYellow
                                    ),
                                    modifier = Modifier.testTag("mat_confirm_checkbox")
                                )
                                Text(
                                    text = "تأكيد قبل الحفظ: أتفهم أن هذه الكميات تخمينية تقريبية وقد تختلف عن الاحتياج الفعلي في الموقع، وسأراجعها ميدانياً قبل الشراء.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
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
                                res == null -> onShowMessage("احسب الكمية أولاً")
                                !state.disclaimerAccepted -> onShowMessage("يرجى التأكيد على أن الحساب تخميني تقريبي قبل الحفظ")
                                proj == null -> onShowMessage("الرجاء اختيار مشروع للحفظ")
                                else -> onSaveMaterialToProject(proj, res)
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
                        Text("حفظ")
                    }
                }
            }
        }
    }
}
