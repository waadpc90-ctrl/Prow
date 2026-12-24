package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ChangeHistory
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.EngineeringTool
import com.example.data.ProjectDocument
import com.example.data.UiState
import com.example.ui.theme.DigitalTechnicalStyle
import com.example.ui.theme.LocalWadeColors
import java.util.Locale

@Composable
fun HomeTabScreen(
    projectsState: UiState<List<ProjectDocument>>,
    wastePercent: Int,
    isSunMode: Boolean,
    onAddProjectClick: () -> Unit,
    onOpenProject: (ProjectDocument) -> Unit,
    onDeleteProject: (ProjectDocument) -> Unit,
    onOpenTool: (EngineeringTool) -> Unit
) {
    val wade = LocalWadeColors.current
    var searchQuery by remember { mutableStateOf("") }
    var projectToDelete by remember { mutableStateOf<ProjectDocument?>(null) }

    val gridDotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.055f)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                if (!isSunMode) {
                    val step = 26.dp.toPx()
                    val dotR = 1.dp.toPx()
                    var y = step / 2f
                    while (y < size.height) {
                        var x = step / 2f
                        while (x < size.width) {
                            drawCircle(color = gridDotColor, radius = dotR, center = Offset(x, y))
                            x += step
                        }
                        y += step
                    }
                }
            },
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. ARCHITECTURAL KPI SUMMARY STRIP
            item {
                val projectsList = (projectsState as? UiState.Success)?.data ?: emptyList()
                val totalArea = projectsList.sumOf { it.netArea }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMiniCard(
                        label = "المشاريع",
                        value = "${projectsList.size}",
                        accent = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(0.95f)
                    )
                    KpiMiniCard(
                        label = "إجمالي الذرعة",
                        value = "${String.format(Locale.US, "%.1f", totalArea)} m²",
                        accent = wade.neonCyan,
                        modifier = Modifier.weight(1.35f)
                    )
                    KpiMiniCard(
                        label = "الهالك",
                        value = "$wastePercent%",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(0.85f)
                    )
                }
            }

            // 2. PRIMARY DAILY WORKFLOWS (Hero 2-Column)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "المسارات الرئيسية",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ToolGridCardItem(
                            title = stringResource(R.string.tool_full_house),
                            subtitle = "جدران، أسقف، أعمدة، أقواس وفتحات",
                            badge = "14 سطحاً",
                            icon = Icons.Default.Straighten,
                            accent = wade.neonCyan,
                            testTag = "tool_full_house",
                            isHero = true,
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenTool(EngineeringTool.FULL_HOUSE) }
                        )
                        ToolGridCardItem(
                            title = stringResource(R.string.tool_materials),
                            subtitle = "15 نظاماً • San Marco • ربح",
                            badge = "TDS + تكلفة",
                            icon = Icons.Default.Inventory2,
                            accent = MaterialTheme.colorScheme.primary,
                            testTag = "tool_materials",
                            isHero = true,
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenTool(EngineeringTool.MATERIALS) }
                        )
                    }
                }
            }

            // 3. PROJECTS WORKSPACE CARD
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, wade.glassBorder),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                        )
                                    )
                                )
                        )
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.projects_title),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.projects_subtitle),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    onClick = onAddProjectClick,
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("add_project_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = stringResource(R.string.cd_add_project),
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "جديد",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            when (projectsState) {
                                is UiState.Loading -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(28.dp),
                                            color = MaterialTheme.colorScheme.primary,
                                            strokeWidth = 2.5.dp
                                        )
                                    }
                                }
                                is UiState.Error -> {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = projectsState.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(14.dp)
                                        )
                                    }
                                }
                                is UiState.Success -> {
                                    val projects = projectsState.data
                                    if (projects.size >= 2) {
                                        OutlinedTextField(
                                            value = searchQuery,
                                            onValueChange = { searchQuery = it },
                                            singleLine = true,
                                            placeholder = { Text("بحث عن مشروع...") },
                                            leadingIcon = {
                                                Icon(Icons.Default.Search, contentDescription = null)
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 10.dp)
                                                .testTag("project_search_input")
                                        )
                                    }
                                    val filtered = remember(projects, searchQuery) {
                                        if (searchQuery.isBlank()) projects
                                        else projects.filter { it.name.contains(searchQuery.trim(), ignoreCase = true) }
                                    }
                                    if (filtered.isEmpty()) {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            border = BorderStroke(1.dp, wade.glassBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(vertical = 24.dp, horizontal = 16.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.FolderOpen,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                                    modifier = Modifier.size(32.dp)
                                                )
                                                Text(
                                                    text = if (searchQuery.isBlank()) stringResource(R.string.no_projects) else "لا توجد مشاريع مطابقة للبحث",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                if (searchQuery.isBlank()) {
                                                    TextButton(onClick = onAddProjectClick) {
                                                        Text("ابدأ أول مشروع ديكوري", color = MaterialTheme.colorScheme.primary)
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            filtered.forEach { proj ->
                                                ProjectRowCard(
                                                    project = proj,
                                                    onClick = { onOpenProject(proj) },
                                                    onDeleteClick = { projectToDelete = proj }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. SECONDARY FIELD PRECISION TOOLS (Restrained 2x2 Grid)
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Build,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "أدوات ميدانية مساعدة",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ToolGridCardItem(
                            title = stringResource(R.string.tool_compare),
                            subtitle = "الاستهلاك وسعر م² والزمن",
                            badge = "مقارنة",
                            icon = Icons.Default.Balance,
                            accent = wade.successGreen,
                            testTag = "tool_compare",
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenTool(EngineeringTool.COMPARE) }
                        )
                        ToolGridCardItem(
                            title = stringResource(R.string.tool_level),
                            subtitle = "استواء الجبس والإطارات",
                            badge = "0° / 90°",
                            icon = Icons.Default.MyLocation,
                            accent = wade.neonCyan,
                            testTag = "tool_level",
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenTool(EngineeringTool.LEVEL) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ToolGridCardItem(
                            title = stringResource(R.string.tool_pyth),
                            subtitle = "ارتفاع الواجهات والأقواس",
                            badge = "ارتفاع",
                            icon = Icons.Default.ChangeHistory,
                            accent = MaterialTheme.colorScheme.primary,
                            testTag = "tool_pyth",
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenTool(EngineeringTool.PYTHAGORAS) }
                        )
                        ToolGridCardItem(
                            title = stringResource(R.string.tool_wall_area),
                            subtitle = "جمع أطوال جدران سريعة",
                            badge = "سريع",
                            icon = Icons.Default.CropSquare,
                            accent = MaterialTheme.colorScheme.onSurfaceVariant,
                            testTag = "tool_wall_area",
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenTool(EngineeringTool.WALL_AREA) }
                        )
                    }
                }
            }
        }
    }

    if (projectToDelete != null) {
        val target = projectToDelete!!
        AlertDialog(
            onDismissRequest = { projectToDelete = null },
            title = { Text("حذف المشروع؟") },
            text = { Text("سيتم حذف مشروع \"${target.name}\" وكافة قياساته وملاحظاته نهائياً من السحابة.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteProject(target)
                        projectToDelete = null
                    }
                ) {
                    Text(stringResource(R.string.action_delete), color = wade.errorRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { projectToDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun ProjectRowCard(
    project: ProjectDocument,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val wade = LocalWadeColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, wade.glassBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("project_item_${project.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                    Color.Transparent
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = project.name.trim().take(2),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = project.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = project.dateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                        if (project.netArea > 0.0) {
                            Text(
                                text = "${String.format(Locale.US, "%.1f", project.netArea)} m²",
                                style = DigitalTechnicalStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                                color = wade.successGreen
                            )
                        }
                        if (project.materials.isNotEmpty()) {
                            Text(
                                text = "• ${project.materials.size} مواد",
                                style = MaterialTheme.typography.labelSmall,
                                color = wade.dataYellow
                            )
                        }
                    }
                }
            }
            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("delete_project_${project.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = wade.errorRed
                )
            }
        }
    }
}

@Composable
private fun KpiMiniCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val wade = LocalWadeColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, wade.glassBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline,
                maxLines = 1
            )
            Text(
                text = value,
                style = DigitalTechnicalStyle.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ToolGridCardItem(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    isHero: Boolean = false,
    onClick: () -> Unit
) {
    val wade = LocalWadeColors.current
    Surface(
        shape = RoundedCornerShape(if (isHero) 22.dp else 18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (isHero) accent.copy(alpha = 0.35f) else wade.glassBorder),
        shadowElevation = if (isHero) 3.dp else 0.dp,
        modifier = modifier
            .heightIn(min = if (isHero) 144.dp else 112.dp)
            .clip(RoundedCornerShape(if (isHero) 22.dp else 18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (isHero) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(accent)
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (isHero) 14.dp else 12.dp),
                verticalArrangement = Arrangement.spacedBy(if (isHero) 14.dp else 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isHero) 44.dp else 36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(if (isHero) 23.dp else 19.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = accent.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = title,
                        style = if (isHero) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
