package com.example.ui.decor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.parseArabicDecimal
import com.example.decor.DecorCalculationEngine
import com.example.decor.DecorProduct
import com.example.ui.components.ToolHeaderBar
import com.example.ui.theme.DigitalTechnicalStyle
import com.example.ui.theme.LocalWadeColors
import java.util.Locale

@Composable
fun DecorComparisonSheet(
    allProducts: List<DecorProduct>,
    selectedProductIds: List<String>,
    areaInput: String,
    currency: String,
    onAreaChange: (String) -> Unit,
    onToggleProduct: (String) -> Unit,
    onEstimateProduct: (DecorProduct, Double) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val wade = LocalWadeColors.current
    val area = (parseArabicDecimal(areaInput) ?: 50.0).coerceAtLeast(1.0)
    val selectedProducts = remember(allProducts, selectedProductIds) {
        selectedProductIds.mapNotNull { id -> allProducts.firstOrNull { it.id == id } }
    }
    val comparisons = remember(selectedProducts, area, currency) {
        DecorCalculationEngine.compareProducts(selectedProducts, area, currency)
    }
    val lowestPerSqm = remember(comparisons) {
        comparisons.minOfOrNull { it.materialCostPerSqm } ?: 0.0
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        ToolHeaderBar(
            title = "مقارنة المواد والأنظمة الديكورية",
            accentColor = wade.dataYellow,
            onClose = onClose
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Area & Product Picker
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, wade.glassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = areaInput,
                            onValueChange = onAreaChange,
                            label = { Text("مساحة المقارنة المرجعية (m²)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("compare_area_input")
                        )
                        Text(
                            text = "اختر منتجين إلى 4 منتجات للمقارنة (${selectedProducts.size}/4):",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            allProducts.forEach { prod ->
                                val active = prod.id in selectedProductIds
                                FilterChip(
                                    selected = active,
                                    onClick = { onToggleProduct(prod.id) },
                                    label = { Text(prod.name, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = wade.dataYellow,
                                        selectedLabelColor = Color(0xFF0B111E)
                                    )
                                )
                            }
                        }
                    }
                }
            }

            if (comparisons.size < 2) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, wade.dataYellow.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "اختر منتجين على الأقل من الأعلى لعرض المقارنة التفصيلية في الاستهلاك وتكلفة المتر وزمن التنفيذ وتجهيز السطح.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = wade.dataYellow,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                // Horizontal Side-by-Side Comparison Cards
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        comparisons.forEach { item ->
                            val isCheapest = comparisons.size >= 2 &&
                                kotlin.math.abs(item.materialCostPerSqm - lowestPerSqm) < 0.01
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    width = if (isCheapest) 2.dp else 1.dp,
                                    color = if (isCheapest) wade.successGreen else wade.glassBorder
                                ),
                                modifier = Modifier.width(265.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = decorSwatchDrawable(item.product.swatchKey)),
                                        contentDescription = item.product.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(92.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    if (isCheapest) {
                                        Surface(
                                            shape = RoundedCornerShape(20.dp),
                                            color = wade.successGreen.copy(alpha = 0.18f)
                                        ) {
                                            Text(
                                                text = "الأقل تكلفة للمتر المربع",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = wade.successGreen,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Text(item.product.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(item.product.manufacturer, style = MaterialTheme.typography.labelSmall, color = wade.dataYellow)

                                    HorizontalDivider(color = wade.glassBorder)
                                    CompareRow("معدل الاستهلاك", "${item.product.consumptionRate} ${item.product.consumptionUnit.labelAr}")
                                    CompareRow("سعر العبوة", formatMoney(item.packagePrice, currency))
                                    CompareRow("العبوات لـ ${area.toInt()} م²", "${item.packagesRequired} عبوة (${item.product.packageSize} ${item.product.packageUnit})")
                                    CompareRow("تكلفة المتر (مواد)", formatMoney(item.materialCostPerSqm, currency), highlight = wade.successGreen)
                                    CompareRow("إجمالي المواد والنظام", formatMoney(item.materialTotalCost, currency), highlight = wade.dataYellow)
                                    CompareRow("عدد الطبقات", "${item.product.coats} طبقة (${item.product.thicknessMm} mm)")
                                    CompareRow("زمن التنفيذ المرجعي", "${String.format(Locale.US, "%.1f", item.totalExecutionHours)} ساعة (${item.product.executionTimeMinPerSqm.toInt()} د/م²)")

                                    HorizontalDivider(color = wade.glassBorder)
                                    Text("طريقة التطبيق:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                    Text(item.product.applicationMethod, style = MaterialTheme.typography.bodySmall)

                                    Text("تجهيز السطح المطلوب:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                    Text(item.product.surfacePrepRequired, style = MaterialTheme.typography.bodySmall)

                                    Spacer(Modifier.height(4.dp))
                                    Button(
                                        onClick = { onEstimateProduct(item.product, area) },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = wade.cyberBlue),
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) {
                                        Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("اعتماد وحساب التكلفة")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompareRow(label: String, value: String, highlight: Color? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline, modifier = Modifier.weight(0.95f))
        Spacer(Modifier.width(6.dp))
        Text(
            text = value,
            style = if (highlight != null) DigitalTechnicalStyle else MaterialTheme.typography.bodySmall,
            color = highlight ?: MaterialTheme.colorScheme.onSurface
        )
    }
}
