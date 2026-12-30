package com.lyang.fitness.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyang.fitness.data.model.ExerciseProgressPoint
import com.lyang.fitness.data.model.ExerciseRecordSummary
import com.lyang.fitness.data.model.WorkoutSession
import com.lyang.fitness.ui.components.BackdropStyle
import com.lyang.fitness.ui.components.ChartPoint
import com.lyang.fitness.ui.components.LineChartCard
import com.lyang.fitness.ui.components.TransparentScreenBackdrop
import com.lyang.fitness.ui.components.pressScale
import com.lyang.fitness.ui.icons.SolarDuotoneVector
import com.lyang.fitness.ui.icons.SolarIcon
import com.lyang.fitness.ui.icons.SolarIcons
import com.lyang.fitness.ui.theme.CoralPrimary
import com.lyang.fitness.ui.theme.EmeraldGood
import com.lyang.fitness.ui.theme.SolarOrangeSoft
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val HistoryPillShape = RoundedCornerShape(50)
private val HistoryCardShape = RoundedCornerShape(22.dp)
private val HistoryRowShape = RoundedCornerShape(20.dp)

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

    val totalVolume = remember(sessions) { sessions.sumOf { it.totalVolume } }
    val totalSets = remember(sessions) { sessions.sumOf { s -> s.sets.count { it.completed } } }
    val volumeValue = remember(totalVolume) {
        if (totalVolume >= 1000.0) String.format(Locale.US, "%.1f", totalVolume / 1000.0)
        else totalVolume.toLong().toString()
    }
    val volumeUnit = if (totalVolume >= 1000.0) "tấn" else "kg"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        TransparentScreenBackdrop(style = BackdropStyle.HISTORY)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
        // 1. 3 Engraved Bento Summary Stats right at top (clean, zero redundant page title!)
        item(key = "history_stats", contentType = "stats") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HistoryBentoCard(
                    icon = SolarIcons.Fire,
                    accent = CoralPrimary,
                    label = "Buổi tập",
                    value = sessions.size.toString(),
                    unit = "buổi",
                    modifier = Modifier.weight(1f),
                )
                HistoryBentoCard(
                    icon = SolarIcons.Chart,
                    accent = Color(0xFF2563EB),
                    label = "Volume",
                    value = volumeValue,
                    unit = volumeUnit,
                    modifier = Modifier.weight(1f),
                )
                HistoryBentoCard(
                    icon = SolarIcons.Dumbbell,
                    accent = EmeraldGood,
                    label = "Tổng set",
                    value = totalSets.toString(),
                    unit = "set",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // 3. Sleek Pill Segmented Switch
        item(key = "history_tabs", contentType = "tabs") {
            Surface(
                shape = HistoryPillShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf("Buổi đã tập", "Biểu đồ & PR").forEachIndexed { idx, label ->
                        val selected = selectedTab == idx
                        val bg by animateColorAsState(
                            targetValue = if (selected) CoralPrimary else Color.Transparent,
                            animationSpec = tween(180),
                            label = "histTabBg_$idx",
                        )
                        val textCol by animateColorAsState(
                            targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            animationSpec = tween(180),
                            label = "histTabTxt_$idx",
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(HistoryPillShape)
                                .background(bg)
                                .clickable { selectedTab = idx },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                color = textCol,
                            )
                        }
                    }
                }
            }
        }

        // 4. Tab Content
        if (selectedTab == 0) {
            if (sessions.isEmpty()) {
                item(key = "empty_sessions", contentType = "empty") {
                    EmptyStateCard(
                        title = "Chưa có buổi tập nào được lưu",
                        subtitle = "Hoàn thành một buổi tập ở tab Tập luyện để xem lại lịch sử tại đây.",
                    )
                }
            } else {
                items(
                    items = sessions,
                    key = { it.id },
                    contentType = { "session_card" },
                ) { session ->
                    SessionCard(
                        session = session,
                        dateText = remember(session.startedAt) { dateFormatter.format(Date(session.startedAt)) },
                        onDelete = { onDeleteSession(session.id) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        } else {
            if (records.isEmpty()) {
                item(key = "empty_prs", contentType = "empty") {
                    EmptyStateCard(
                        title = "Chưa có dữ liệu PR",
                        subtitle = "Ghi lại mức tạ & số rep trong các buổi tập để theo dõi biểu đồ tiến bộ.",
                    )
                }
            } else {
                val activeId = selectedExerciseId ?: records.first().exerciseId
                val activeRecord = records.firstOrNull { it.exerciseId == activeId } ?: records.first()

                item(key = "pr_chart", contentType = "chart") {
                    val points = remember(activeRecord.exerciseId, sessions) {
                        getProgressPoints(activeRecord.exerciseId)
                    }
                    LineChartCard(
                        title = activeRecord.exerciseName,
                        subtitle = "Tạ cao nhất theo buổi • 1RM ước tính: ${String.format(Locale.US, "%.1f", activeRecord.best1Rm)} kg",
                        unit = "kg",
                        points = points.map {
                            ChartPoint(
                                label = shortDate.format(Date(it.sessionDate)),
                                value = it.maxWeightKg.toFloat(),
                            )
                        },
                        lineColor = CoralPrimary,
                    )
                }

                item(key = "pr_header", contentType = "section_header") {
                    Text(
                        text = buildAnnotatedString {
                            append("Kỷ lục cá nhân ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = CoralPrimary)) {
                                append("(PR)")
                            }
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }

                items(
                    items = records,
                    key = { it.exerciseId },
                    contentType = { "pr_row" },
                ) { rec ->
                    val isSelected = rec.exerciseId == activeRecord.exerciseId
                    Surface(
                        onClick = { selectedExerciseId = rec.exerciseId },
                        shape = HistoryRowShape,
                        color = if (isSelected) SolarOrangeSoft else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) CoralPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .pressScale(0.975f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = rec.exerciseName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${rec.sessionCount} buổi đã tập",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${String.format(Locale.US, "%.1f", rec.bestWeightKg)} kg",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = CoralPrimary,
                                )
                                Text(
                                    text = "1RM ~ ${String.format(Locale.US, "%.1f", rec.best1Rm)} kg",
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
}

@Composable
private fun HistoryBentoCard(
    icon: SolarDuotoneVector,
    accent: Color,
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = HistoryCardShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = modifier.height(90.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(HistoryCardShape),
        ) {
            SolarIcon(
                icon = icon,
                contentDescription = null,
                tint = accent.copy(alpha = 0.14f),
                secondaryTint = accent.copy(alpha = 0.06f),
                size = 54.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 10.dp, y = 12.dp)
                    .graphicsLayer { rotationZ = -10f },
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 13.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = muted,
                    maxLines = 1,
                )
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = onSurface)) {
                            append(value)
                        }
                        withStyle(SpanStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = muted)) {
                            append(" $unit")
                        }
                    },
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun SessionCard(
    session: WorkoutSession,
    dateText: String,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val grouped = remember(session.sets) { session.sets.groupBy { it.exerciseName } }
    val volumeFormatted = remember(session.totalVolume) {
        NumberFormat.getIntegerInstance(Locale.US).format(session.totalVolume.toLong())
    }

    Surface(
        shape = HistoryCardShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = session.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    SolarIcon(
                        icon = SolarIcons.Trash,
                        contentDescription = "Xoá buổi tập",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        size = 18.dp,
                    )
                }
            }

            // Metadata pills row
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SessionMetaPill(icon = SolarIcons.Stopwatch, text = formatDuration(session.durationSeconds))
                SessionMetaPill(icon = SolarIcons.Dumbbell, text = "$volumeFormatted kg")
                SessionMetaPill(icon = SolarIcons.CheckRead, text = "${session.sets.size} set")
            }

            if (grouped.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        grouped.forEach { (exName, sets) ->
                            val best = sets.maxByOrNull { it.weightKg }
                            val bestText = best?.let { "${formatCleanWeight(it.weightKg)} kg × ${it.reps}" } ?: ""
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "$exName (${sets.size} set)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (bestText.isNotEmpty()) {
                                    Text(
                                        text = bestText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = CoralPrimary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (session.notes.isNotBlank()) {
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
private fun SessionMetaPill(
    icon: SolarDuotoneVector,
    text: String,
) {
    Surface(
        shape = HistoryPillShape,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SolarIcon(
                icon = icon,
                contentDescription = null,
                tint = CoralPrimary,
                size = 13.dp,
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
fun EmptyStateCard(title: String, subtitle: String) {
    Surface(
        shape = HistoryCardShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(SolarOrangeSoft),
                contentAlignment = Alignment.Center,
            ) {
                SolarIcon(
                    icon = SolarIcons.Chart,
                    contentDescription = null,
                    tint = CoralPrimary,
                    size = 24.dp,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun formatCleanWeight(value: Double): String {
    return if (value == value.toLong().toDouble()) {
        value.toLong().toString()
    } else {
        String.format(Locale.US, "%.1f", value)
    }
}
