package com.lyang.fitness.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lyang.fitness.data.model.ExerciseProgressPoint
import com.lyang.fitness.data.model.ExerciseRecordSummary
import com.lyang.fitness.data.model.WorkoutSession
import com.lyang.fitness.ui.components.ChartPoint
import com.lyang.fitness.ui.components.LineChartCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    sessions: List<WorkoutSession>,
    records: List<ExerciseRecordSummary>,
    getProgressPoints: (String) -> List<ExerciseProgressPoint>,
    onDeleteSession: (Long) -> Unit,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedExerciseId by remember(records) { mutableStateOf(records.firstOrNull()?.exerciseId) }

    val dateFormatter = remember { SimpleDateFormat("dd/MM/yyyy • HH:mm", Locale.getDefault()) }
    val shortDate = remember { SimpleDateFormat("dd/MM", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "Lịch sử & Tiến độ",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SummaryStatCard(
                    label = "Buổi tập",
                    value = sessions.size.toString(),
                    modifier = Modifier.weight(1f),
                )
                SummaryStatCard(
                    label = "Tổng Volume",
                    value = "${(sessions.sumOf { it.totalVolume } / 1000.0).let { String.format("%.1f", it) }} tấn",
                    modifier = Modifier.weight(1f),
                )
                SummaryStatCard(
                    label = "Tổng Set",
                    value = sessions.sumOf { s -> s.sets.count { it.completed } }.toString(),
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(12.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("Buổi đã tập", "Biểu đồ & PR").forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(idx, 2),
                        label = { Text(label) },
                    )
                }
            }
        }

        if (selectedTab == 0) {
            if (sessions.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "Chưa có buổi tập nào được lưu",
                        subtitle = "Hoàn thành một buổi tập ở tab Tập luyện để xem lại lịch sử tại đây.",
                    )
                }
            } else {
                items(sessions, key = { it.id }) { session ->
                    SessionCard(
                        session = session,
                        dateText = dateFormatter.format(Date(session.startedAt)),
                        onDelete = { onDeleteSession(session.id) },
                    )
                }
            }
        } else {
            if (records.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "Chưa có dữ liệu PR",
                        subtitle = "Ghi lại mức tạ & số rep trong các buổi tập để theo dõi biểu đồ tiến bộ.",
                    )
                }
            } else {
                val activeId = selectedExerciseId ?: records.first().exerciseId
                val activeRecord = records.firstOrNull { it.exerciseId == activeId } ?: records.first()
                val points = getProgressPoints(activeRecord.exerciseId)

                item {
                    LineChartCard(
                        title = activeRecord.exerciseName,
                        subtitle = "Mức tạ cao nhất theo từng buổi • PR 1RM ước tính: ${String.format("%.1f", activeRecord.best1Rm)} kg",
                        unit = "kg",
                        points = points.map {
                            ChartPoint(
                                label = shortDate.format(Date(it.sessionDate)),
                                value = it.maxWeightKg.toFloat(),
                            )
                        },
                    )
                }

                item {
                    Text(
                        "Kỷ lục cá nhân (PR) — chạm để xem biểu đồ",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                items(records, key = { it.exerciseId }) { rec ->
                    val isSelected = rec.exerciseId == activeRecord.exerciseId
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedExerciseId = rec.exerciseId },
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    rec.exerciseName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    "${rec.sessionCount} buổi đã tập",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "PR: ${String.format("%.1f", rec.bestWeightKg)} kg",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    "1RM ~ ${String.format("%.1f", rec.best1Rm)} kg",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier,
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun SessionCard(
    session: WorkoutSession,
    dateText: String,
    onDelete: () -> Unit,
) {
    val grouped = remember(session.sets) { session.sets.groupBy { it.exerciseName } }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        session.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "$dateText • ${formatDuration(session.durationSeconds)} • ${session.totalVolume.toInt()} kg",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Xoá buổi tập")
                }
            }

            if (grouped.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                grouped.forEach { (exName, sets) ->
                    val best = sets.maxByOrNull { it.weightKg }
                    val bestText = best?.let { "${it.weightKg} kg × ${it.reps}" } ?: ""
                    Text(
                        text = "• $exName: ${sets.size} set (tốt nhất $bestText)",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            if (session.notes.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Ghi chú: ${session.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun EmptyStateCard(title: String, subtitle: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
