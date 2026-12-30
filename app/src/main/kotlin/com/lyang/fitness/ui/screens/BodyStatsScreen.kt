package com.lyang.fitness.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.lyang.fitness.data.model.BodyMetric
import com.lyang.fitness.ui.components.ChartPoint
import com.lyang.fitness.ui.components.LineChartCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BodyStatsScreen(
    metrics: List<BodyMetric>,
    onAddMetric: (BodyMetric) -> Unit,
    onDeleteMetric: (Long) -> Unit,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val latest = metrics.firstOrNull()
    val dateFormatter = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }
    val shortDate = remember { SimpleDateFormat("dd/MM", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        "Chỉ số cơ thể",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "Theo dõi cân nặng, BMI và số đo vòng",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(
                    onClick = { showAddDialog = true },
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Ghi mới")
                }
            }
        }

        if (latest != null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MetricHighlightCard(
                        label = "Cân nặng",
                        value = "${String.format("%.1f", latest.weightKg)} kg",
                        sub = latest.bodyFatPct?.let { "Mỡ: ${String.format("%.1f", it)}%" } ?: "Mới nhất",
                        modifier = Modifier.weight(1f),
                    )
                    MetricHighlightCard(
                        label = "BMI",
                        value = latest.bmi?.let { String.format("%.1f", it) } ?: "--",
                        sub = latest.bmi?.let(::bmiCategoryVi) ?: "Nhập chiều cao",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (latest.chestCm != null || latest.waistCm != null || latest.armCm != null) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MetricHighlightCard(
                            label = "Ngực",
                            value = latest.chestCm?.let { "${String.format("%.1f", it)} cm" } ?: "--",
                            sub = "",
                            modifier = Modifier.weight(1f),
                        )
                        MetricHighlightCard(
                            label = "Eo",
                            value = latest.waistCm?.let { "${String.format("%.1f", it)} cm" } ?: "--",
                            sub = "",
                            modifier = Modifier.weight(1f),
                        )
                        MetricHighlightCard(
                            label = "Bắp tay",
                            value = latest.armCm?.let { "${String.format("%.1f", it)} cm" } ?: "--",
                            sub = "",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            item {
                val chronological = metrics.reversed()
                LineChartCard(
                    title = "Xu hướng cân nặng",
                    subtitle = "${chronological.size} lần ghi nhận",
                    unit = "kg",
                    points = chronological.map {
                        ChartPoint(
                            label = shortDate.format(Date(it.recordedAt)),
                            value = it.weightKg.toFloat(),
                        )
                    },
                )
            }
        } else {
            item {
                EmptyStateCard(
                    title = "Chưa có số đo cơ thể",
                    subtitle = "Bấm \"Ghi mới\" để bắt đầu theo dõi cân nặng, BMI và số đo của bạn.",
                )
            }
        }

        if (metrics.isNotEmpty()) {
            item {
                Text(
                    "Lịch sử ghi nhận",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            items(metrics, key = { it.id }) { item ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "${String.format("%.1f", item.weightKg)} kg  •  ${dateFormatter.format(Date(item.recordedAt))}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            val extras = buildList {
                                item.bmi?.let { add("BMI ${String.format("%.1f", it)}") }
                                item.bodyFatPct?.let { add("Mỡ ${String.format("%.1f", it)}%") }
                                item.chestCm?.let { add("Ngực ${String.format("%.0f", it)}") }
                                item.waistCm?.let { add("Eo ${String.format("%.0f", it)}") }
                                item.armCm?.let { add("Tay ${String.format("%.0f", it)}") }
                            }
                            if (extras.isNotEmpty()) {
                                Text(
                                    extras.joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (item.notes.isNotBlank()) {
                                Text(
                                    item.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteMetric(item.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Xoá")
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddBodyMetricDialog(
            defaultHeight = latest?.heightCm?.let { String.format("%.0f", it) } ?: "",
            onDismiss = { showAddDialog = false },
            onSave = { metric ->
                onAddMetric(metric)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun MetricHighlightCard(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier,
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (sub.isNotBlank()) {
                Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun AddBodyMetricDialog(
    defaultHeight: String,
    onDismiss: () -> Unit,
    onSave: (BodyMetric) -> Unit,
) {
    var weight by remember { mutableStateOf("") }
    var height by remember { mutableStateOf(defaultHeight) }
    var bodyFat by remember { mutableStateOf("") }
    var chest by remember { mutableStateOf("") }
    var waist by remember { mutableStateOf("") }
    var arm by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    fun parse(s: String): Double? = s.trim().replace(',', '.').toDoubleOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ghi chỉ số cơ thể") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = weight,
                        onValueChange = { weight = it },
                        label = { Text("Cân nặng (kg)*") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = height,
                        onValueChange = { height = it },
                        label = { Text("Chiều cao (cm)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bodyFat,
                        onValueChange = { bodyFat = it },
                        label = { Text("% Mỡ") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = waist,
                        onValueChange = { waist = it },
                        label = { Text("Eo (cm)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = chest,
                        onValueChange = { chest = it },
                        label = { Text("Ngực (cm)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = arm,
                        onValueChange = { arm = it },
                        label = { Text("Tay (cm)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Ghi chú (tuỳ chọn)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = parse(weight) != null,
                onClick = {
                    val w = parse(weight) ?: return@TextButton
                    onSave(
                        BodyMetric(
                            weightKg = w,
                            heightCm = parse(height),
                            bodyFatPct = parse(bodyFat),
                            chestCm = parse(chest),
                            waistCm = parse(waist),
                            armCm = parse(arm),
                            notes = notes,
                        )
                    )
                },
            ) {
                Text("Lưu")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Huỷ") }
        },
    )
}

private fun bmiCategoryVi(bmi: Double): String = when {
    bmi < 18.5 -> "Thiếu cân"
    bmi < 23.0 -> "Bình thường"
    bmi < 25.0 -> "Thừa cân nhẹ"
    else -> "Thừa cân / Béo phì"
}
