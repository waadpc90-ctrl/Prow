package com.example.ui.tools

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DeductionMode
import com.example.data.ProjectDocument
import com.example.decor.DecorProduct
import com.example.decor.DecorSurfaceType
import com.example.decor.DecorSystemType
import com.example.ui.components.LaserInputField
import com.example.ui.components.ProjectSelectorDropdown
import com.example.ui.components.ToolHeaderBar
import com.example.ui.components.normalizeNumericInput
import com.example.ui.theme.DigitalDisplayStyle
import com.example.ui.theme.DigitalTechnicalStyle
import com.example.ui.theme.LocalWadeColors
import com.example.viewmodel.FullHouseUiState
import com.example.viewmodel.ToolsViewModel
import java.text.NumberFormat
import java.util.Locale

@Composable
fun FullHouseToolSheet(
    state: FullHouseUiState,
    toolsVm: ToolsViewModel,
    currency: String,
    projects: List<ProjectDocument>,
    catalogProducts: List<DecorProduct>,
    onSnipeLaser: () -> Double?,
    onSaveToProject: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val wade = LocalWadeColors.current
    var selectedProjectId by remember { mutableStateOf(projects.firstOrNull()?.id) }
    LaunchedEffect(projects) {
        if (selectedProjectId == null || projects.none { it.id == selectedProjectId }) {
            selectedProjectId = projects.firstOrNull()?.id
        }
    }
    var showUndoDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showOverwriteDialog by remember { mutableStateOf(false) }
    var showDeductionMenu by remember { mutableStateOf(false) }
    var showProductMenu by remember { mutableStateOf(false) }
    var surfaceCategory by remember { mutableStateOf(0) } // 0=All, 1=Basic, 2=Architectural, 3=Decorative
    val numberFmt = remember { NumberFormat.getNumberInstance(Locale.US) }
    val quickFloors = remember { listOf("الطابق الأرضي", "الطابق الأول", "الطابق الثاني", "الواجهة", "السطح") }
    val visibleSurfaces = remember(surfaceCategory) {
        when (surfaceCategory) {
            1 -> listOf(
                DecorSurfaceType.ROOM_WALLS_CEILING,
                DecorSurfaceType.ROOM_WALLS_ONLY,
                DecorSurfaceType.SINGLE_WALL,
                DecorSurfaceType.CEILING,
                DecorSurfaceType.FACADE
            )
            2 -> listOf(
                DecorSurfaceType.COLUMN_ROUND,
                DecorSurfaceType.COLUMN_SQUARE,
                DecorSurfaceType.ARCH,
                DecorSurfaceType.NICHE,
                DecorSurfaceType.IRREGULAR_WALL
            )
            3 -> listOf(
                DecorSurfaceType.GYPSUM_DECOR,
                DecorSurfaceType.DECOR_DIVIDER,
                DecorSurfaceType.WALL_FRAME,
                DecorSurfaceType.GEOMETRIC_TRIANGLE
            )
            else -> DecorSurfaceType.entries
        }
    }

    val productsForSelectedSystem = remember(catalogProducts, state.decorSystem) {
        catalogProducts.filter { it.systemType == state.decorSystem }
    }
    val netBySystem = remember(state.rooms, state.openings, state.deductionMode) {
        state.netAreaBySystem()
    }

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
            title = "ذرعة الديكورات والمساحات",
            subtitle = "14 نموذجاً هندسياً • خصم فتحات • صافي لكل تشطيب",
            accentColor = wade.neonCyan,
            onClose = onClose,
            trailingContent = {
                IconButton(
                    onClick = {
                        if (state.rooms.isEmpty() && state.openings.isEmpty()) {
                            onShowMessage("القائمة فارغة")
                        } else {
                            showUndoDialog = true
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(wade.errorRed.copy(alpha = 0.14f))
                        .testTag("fh_undo_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Undo,
                        contentDescription = stringResource(R.string.cd_undo),
                        tint = wade.errorRed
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
            // 1. GROUPED SURFACE GEOMETRY SELECTOR (14 Decorative Geometries)
            item {
                val categoryLabels = listOf("الكل (14)", "أساسية", "معمارية", "ديكورية")
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "نوع السطح / العنصر الديكوري:",
                        style = MaterialTheme.typography.labelMedium,
                        color = wade.neonCyan
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categoryLabels.forEachIndexed { idx, label ->
                            val isCatSelected = surfaceCategory == idx
                            FilterChip(
                                selected = isCatSelected,
                                onClick = { surfaceCategory = idx },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        visibleSurfaces.forEach { surface ->
                            val selected = state.surfaceType == surface
                            FilterChip(
                                selected = selected,
                                onClick = { toolsVm.setFhSurfaceType(surface) },
                                label = { Text(surface.labelAr, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = wade.neonCyan,
                                    selectedLabelColor = Color(0xFF07191D)
                                ),
                                modifier = Modifier.testTag("fh_surface_${surface.code}")
                            )
                        }
                    }
                }
            }

            // 2. ADD DECORATIVE SURFACE CARD
            item {
                val st = state.surfaceType
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, wade.neonCyan.copy(alpha = 0.28f)),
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
                            Text(
                                text = st.labelAr,
                                style = MaterialTheme.typography.titleSmall,
                                color = wade.neonCyan
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = wade.neonCyan.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = st.geometryHint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = wade.neonCyan,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // Floor quick chips + Room input (supports multi-floor & multi-finish per room)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            quickFloors.forEach { fl ->
                                FilterChip(
                                    selected = state.floorLabel == fl,
                                    onClick = { toolsVm.setFhFloorLabel(fl) },
                                    label = { Text(fl, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = state.floorLabel,
                                onValueChange = toolsVm::setFhFloorLabel,
                                placeholder = { Text("الطابق") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(0.9f)
                            )
                            OutlinedTextField(
                                value = state.roomLabel,
                                onValueChange = toolsVm::setFhRoomLabel,
                                placeholder = { Text("الغرفة / الجدار (مثال: جدار TV)") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .testTag("fh_room_label_input")
                            )
                        }

                        // Decorative Finish System Chips (15 Specialized Systems — supports multiple finishes in 1 room)
                        Text(
                            text = "نظام التشطيب الديكوري لهذا السطح (يمكن إضافة أكثر من تشطيب للغرفة):",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DecorSystemType.entries.forEach { sys ->
                                val active = state.decorSystem == sys
                                FilterChip(
                                    selected = active,
                                    onClick = {
                                        val firstProd = catalogProducts.firstOrNull { it.systemType == sys }
                                        toolsVm.setFhDecorSystem(sys, firstProd?.name ?: "")
                                    },
                                    label = { Text(sys.titleAr, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = wade.dataYellow,
                                        selectedLabelColor = Color(0xFF0B111E)
                                    ),
                                    modifier = Modifier.testTag("fh_sys_${sys.id}")
                                )
                            }
                        }

                        // Optional Product Selector for the chosen finish system
                        if (productsForSelectedSystem.isNotEmpty()) {
                            Box {
                                Surface(
                                    onClick = { showProductMenu = true },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, wade.glassBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = state.selectedProductName.ifBlank {
                                                productsForSelectedSystem.first().name
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = wade.dataYellow
                                        )
                                        Text(
                                            text = "تغيير المنتج",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.outline
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showProductMenu,
                                    onDismissRequest = { showProductMenu = false }
                                ) {
                                    productsForSelectedSystem.forEach { prod ->
                                        DropdownMenuItem(
                                            text = { Text("${prod.name} — ${prod.manufacturer}") },
                                            onClick = {
                                                toolsVm.setFhProductName(prod.name)
                                                showProductMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Dynamic Geometry Inputs
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LaserInputField(
                                value = state.dim1Input,
                                onValueChange = toolsVm::setFhDim1,
                                placeholder = st.dim1Label,
                                onSnipeClick = { snipeInto(toolsVm::setFhDim1) },
                                modifier = Modifier.weight(1f),
                                testTagPrefix = "fh_dim1"
                            )
                            LaserInputField(
                                value = state.dim2Input,
                                onValueChange = toolsVm::setFhDim2,
                                placeholder = st.dim2Label,
                                onSnipeClick = { snipeInto(toolsVm::setFhDim2) },
                                modifier = Modifier.weight(1f),
                                testTagPrefix = "fh_dim2"
                            )
                        }

                        if (st.dim3Label != null) {
                            LaserInputField(
                                value = state.dim3Input,
                                onValueChange = toolsVm::setFhDim3,
                                placeholder = st.dim3Label,
                                onSnipeClick = { snipeInto(toolsVm::setFhDim3) },
                                accentColor = wade.cyberBlue,
                                testTagPrefix = "fh_dim3"
                            )
                        }

                        MultiplierRow(
                            label = "العدد (تكرار نفس العنصر الديكوري):",
                            value = state.multiplier,
                            onValueChange = toolsVm::setFhMultiplier,
                            accentColor = wade.cyberBlue
                        )

                        Button(
                            onClick = {
                                val err = toolsVm.addFullHouseItem()
                                if (err != null) onShowMessage(err)
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = wade.cyberBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("fh_add_item_button")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("إضافة السطح للذرعة", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // 3. INDEPENDENT NET AREA PER FINISH SYSTEM (Requirement #2 & #5)
            if (netBySystem.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, wade.dataYellow.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "المساحات الصافية المستقلة لكل نوع تشطيب:",
                                style = MaterialTheme.typography.titleSmall,
                                color = wade.dataYellow
                            )
                            netBySystem.forEach { (sysTitle, sysNetArea) ->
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
                                                text = sysTitle,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "صافي: ${String.format(Locale.US, "%.2f", sysNetArea)} m²",
                                                style = DigitalTechnicalStyle,
                                                color = wade.successGreen
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. OPENINGS DEDUCTION CARD
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, wade.errorRed.copy(alpha = 0.25f)),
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
                            Text(
                                text = "خصم الأبواب والشبابيك والفتحات",
                                style = MaterialTheme.typography.titleSmall,
                                color = wade.errorRed
                            )
                            Box {
                                Surface(
                                    onClick = { showDeductionMenu = true },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, wade.glassBorder),
                                    modifier = Modifier.testTag("fh_deduction_mode")
                                ) {
                                    Text(
                                        text = state.deductionMode.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = showDeductionMenu,
                                    onDismissRequest = { showDeductionMenu = false }
                                ) {
                                    DeductionMode.entries.forEach { mode ->
                                        DropdownMenuItem(
                                            text = { Text(mode.label) },
                                            onClick = {
                                                toolsVm.setFhDeductionMode(mode)
                                                showDeductionMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LaserInputField(
                                value = state.openingWidth,
                                onValueChange = toolsVm::setFhOpeningWidth,
                                placeholder = "عرض الفتحة",
                                onSnipeClick = { snipeInto(toolsVm::setFhOpeningWidth) },
                                accentColor = wade.errorRed,
                                modifier = Modifier.weight(1f),
                                testTagPrefix = "fh_op_w"
                            )
                            LaserInputField(
                                value = state.openingHeight,
                                onValueChange = toolsVm::setFhOpeningHeight,
                                placeholder = "ارتفاع الفتحة",
                                onSnipeClick = { snipeInto(toolsVm::setFhOpeningHeight) },
                                accentColor = wade.errorRed,
                                modifier = Modifier.weight(1f),
                                testTagPrefix = "fh_op_h"
                            )
                        }

                        MultiplierRow(
                            label = "عدد الفتحات المشابهة:",
                            value = state.openingMultiplier,
                            onValueChange = toolsVm::setFhOpeningMultiplier,
                            accentColor = wade.errorRed
                        )

                        OutlinedButton(
                            onClick = {
                                val err = toolsVm.addFullHouseOpening()
                                if (err != null) onShowMessage(err)
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, wade.errorRed.copy(alpha = 0.4f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = wade.errorRed),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("fh_add_opening_button")
                        ) {
                            Text("خصم المساحة -", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // 5. SESSION LOG
            if (state.rooms.isNotEmpty() || state.openings.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "سجل العناصر الديكورية الحالية (${state.rooms.size + state.openings.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.outline
                        )
                        state.rooms.forEachIndexed { idx, r ->
                            val multTxt = if (r.count > 1) " (×${r.count})" else ""
                            LogItemRow(
                                label = "${r.displayName()} — ${r.type}$multTxt",
                                value = "+${String.format(Locale.US, "%.2f", r.area)} m²",
                                color = wade.neonCyan,
                                onDelete = { toolsVm.removeRoomAt(idx) }
                            )
                        }
                        state.openings.forEachIndexed { idx, o ->
                            val multTxt = if (o.count > 1) " (×${o.count})" else ""
                            LogItemRow(
                                label = "فتحة ${o.width}×${o.height}$multTxt",
                                value = "-${String.format(Locale.US, "%.2f", o.area)} m²",
                                color = wade.errorRed,
                                onDelete = { toolsVm.removeOpeningAt(idx) }
                            )
                        }
                    }
                }
            }
        }

        // STICKY SUMMARY & SAVE FOOTER
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
            border = BorderStroke(1.dp, wade.glassBorder),
            shadowElevation = 10.dp,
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
                    Text(
                        text = "الصافي النهائي للديكورات:",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = String.format(Locale.US, "%.2f", state.netArea),
                            style = DigitalDisplayStyle,
                            color = wade.successGreen,
                            modifier = Modifier.testTag("fh_net_total")
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("m²", style = MaterialTheme.typography.labelMedium, color = wade.successGreen)
                    }
                }

                // Unit Price + Total Cost Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(wade.inputSurface)
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = currency,
                            style = MaterialTheme.typography.labelSmall,
                            color = wade.dataYellow
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            if (state.unitPrice.isEmpty()) {
                                Text(
                                    "سعر المتر المربع",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                            BasicTextField(
                                value = state.unitPrice,
                                onValueChange = { v -> toolsVm.setFhUnitPrice(normalizeNumericInput(v, allowDecimal = true)) },
                                singleLine = true,
                                textStyle = DigitalTechnicalStyle.copy(
                                    color = wade.dataYellow,
                                    textAlign = TextAlign.Center
                                ),
                                cursorBrush = SolidColor(wade.dataYellow),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("fh_price_input")
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, wade.dataYellow.copy(alpha = 0.35f)),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            val costText = if (currency == "USD") {
                                String.format(Locale.US, "%,.2f", state.totalCost)
                            } else {
                                numberFmt.format(state.totalCost.toLong())
                            }
                            Text(
                                text = costText,
                                style = DigitalTechnicalStyle,
                                color = wade.dataYellow
                            )
                        }
                    }
                }

                // Project Select + Load + Save + Clear
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProjectSelectorDropdown(
                        projects = projects,
                        selectedProjectId = selectedProjectId,
                        onSelectProject = { projId ->
                            selectedProjectId = projId
                            val existingProj = projects.firstOrNull { it.id == projId }
                            if (existingProj != null && state.rooms.isEmpty() && state.openings.isEmpty()) {
                                val savedRooms = existingProj.parsedRooms()
                                val savedOpenings = existingProj.parsedOpenings()
                                if (savedRooms.isNotEmpty() || savedOpenings.isNotEmpty()) {
                                    toolsVm.loadFullHouseFromProject(
                                        rooms = savedRooms,
                                        openings = savedOpenings,
                                        deductionModeCode = existingProj.deductionMode,
                                        unitPrice = existingProj.unitPrice
                                    )
                                    onShowMessage("تم استدعاء ذرعة المشروع المحفوظة للتعديل")
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "fh_project_select"
                    )
                    val selectedProj = projects.firstOrNull { it.id == selectedProjectId }
                    if (selectedProj != null && (selectedProj.rooms.isNotEmpty() || selectedProj.openings.isNotEmpty())) {
                        Surface(
                            onClick = {
                                toolsVm.loadFullHouseFromProject(
                                    rooms = selectedProj.parsedRooms(),
                                    openings = selectedProj.parsedOpenings(),
                                    deductionModeCode = selectedProj.deductionMode,
                                    unitPrice = selectedProj.unitPrice
                                )
                                onShowMessage("تم تحميل ذرعة المشروع (${selectedProj.name})")
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, wade.neonCyan.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("fh_load_project_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.FileDownload, contentDescription = "تحميل ذرعة المشروع", tint = wade.neonCyan)
                            }
                        }
                    }
                    Surface(
                        onClick = {
                            val pid = selectedProjectId
                            val proj = projects.firstOrNull { it.id == pid }
                            if (pid.isNullOrBlank() || proj == null) {
                                onShowMessage("الرجاء اختيار مشروع أولاً")
                            } else if (proj.rooms.isNotEmpty() && state.rooms.isNotEmpty()) {
                                showOverwriteDialog = true
                            } else {
                                onSaveToProject(pid)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = wade.cyberBlue,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("fh_save_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Save, contentDescription = stringResource(R.string.action_save), tint = Color.White)
                        }
                    }
                    Surface(
                        onClick = { showResetDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        color = wade.errorRed.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, wade.errorRed.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("fh_reset_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.cd_clear), tint = wade.errorRed)
                        }
                    }
                }
            }
        }
    }

    if (showUndoDialog) {
        AlertDialog(
            onDismissRequest = { showUndoDialog = false },
            title = { Text("تراجع عن آخر إدخال") },
            text = { Text("اختر نوع العنصر الذي تريد حذفه من السجل:") },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (toolsVm.undoLastRoom()) onShowMessage("تم حذف آخر عنصر ديكوري")
                        else onShowMessage("لا توجد عناصر للحذف")
                        showUndoDialog = false
                    }
                ) { Text("حذف آخر عنصر") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        if (toolsVm.undoLastOpening()) onShowMessage("تم حذف آخر فتحة")
                        else onShowMessage("لا توجد فتحات للحذف")
                        showUndoDialog = false
                    }
                ) { Text("حذف آخر فتحة", color = wade.errorRed) }
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("مسح كافة القياسات؟") },
            text = { Text("سيتم تصفير العناصر والفتحات الحالية في شاشة الذرعة.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        toolsVm.resetFullHouse()
                        showResetDialog = false
                    }
                ) { Text("مسح الكل", color = wade.errorRed) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (showOverwriteDialog) {
        val targetProj = projects.firstOrNull { it.id == selectedProjectId }
        AlertDialog(
            onDismissRequest = { showOverwriteDialog = false },
            title = { Text("تحديث ذرعة المشروع؟") },
            text = {
                Text("يحتوي مشروع \"${targetProj?.name ?: ""}\" على ذرعة محفوظة مسبقاً (${targetProj?.rooms?.size ?: 0} بنود). هل تريد حفظ البنود الحالية واستبدال القديمة؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedProjectId?.let { onSaveToProject(it) }
                        showOverwriteDialog = false
                    }
                ) { Text("تأكيد الحفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showOverwriteDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun MultiplierRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    accentColor: Color
) {
    val wade = LocalWadeColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
        BasicTextField(
            value = value,
            onValueChange = { v -> onValueChange(normalizeNumericInput(v, allowDecimal = false).take(3)) },
            singleLine = true,
            textStyle = DigitalTechnicalStyle.copy(
                color = accentColor,
                textAlign = TextAlign.Center
            ),
            cursorBrush = SolidColor(accentColor),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .width(56.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(wade.inputSurface)
                .padding(vertical = 4.dp)
        )
    }
}

@Composable
private fun LogItemRow(
    label: String,
    value: String,
    color: Color,
    onDelete: () -> Unit
) {
    val wade = LocalWadeColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, wade.glassBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.bodySmall, color = color, modifier = Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = value, style = DigitalTechnicalStyle, color = color)
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.action_delete),
                        tint = wade.errorRed.copy(alpha = 0.8f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
