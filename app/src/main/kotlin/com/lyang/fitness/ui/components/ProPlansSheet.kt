package com.lyang.fitness.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.talktofit.exerciseplayer.Exercise
import com.lyang.fitness.R
import com.lyang.fitness.data.model.Routine
import com.lyang.fitness.data.workout.ProPlanCategory
import com.lyang.fitness.data.workout.ProTrainingPlan
import com.lyang.fitness.data.workout.ProTrainingPlansRepository
import com.lyang.fitness.ui.icons.SolarIcon
import com.lyang.fitness.ui.icons.SolarIcons
import com.lyang.fitness.ui.theme.CoralPrimary
import com.lyang.fitness.ui.theme.EmeraldGood
import com.lyang.fitness.ui.theme.SolarAccentTint
import com.lyang.fitness.ui.theme.SolarOrangeSoft
import kotlinx.coroutines.launch

private val PlanCardShape = RoundedCornerShape(22.dp)
private val PlanPillShape = RoundedCornerShape(50)

@DrawableRes
fun proPlanBackgroundRes(planIdOrTitle: String): Int = when {
    planIdOrTitle == "ppl_pro_8w" || planIdOrTitle.contains("Push / Pull", ignoreCase = true) -> R.drawable.plan_bg_ppl
    planIdOrTitle == "upper_lower_8w" || planIdOrTitle.contains("Upper / Lower", ignoreCase = true) -> R.drawable.plan_bg_upper_lower
    planIdOrTitle == "strength_5x5_12w" || planIdOrTitle.contains("5×5", ignoreCase = true) -> R.drawable.plan_bg_strength_5x5
    planIdOrTitle == "dumbbell_home_4w" || planIdOrTitle.contains("Tạ Đơn", ignoreCase = true) -> R.drawable.plan_bg_dumbbell_home
    else -> R.drawable.plan_bg_bodyweight_shred
}

@Composable
fun ProPlansEntryCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(82.dp)
            .pressScale(0.98f)
            .clip(PlanCardShape)
            .clickable(onClick = onClick),
    ) {
        Image(
            painter = painterResource(id = R.drawable.plan_bg_ppl),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val scrim = Brush.horizontalGradient(
                        0.0f to Color(0xEB0C111C),
                        0.62f to Color(0xBF0E1422),
                        1.0f to Color(0x590E1422),
                    )
                    onDrawBehind { drawRect(brush = scrim) }
                },
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(CoralPrimary.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                SolarIcon(
                    icon = SolarIcons.Stars,
                    contentDescription = null,
                    tint = SolarAccentTint,
                    size = 22.dp,
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Giáo án Chuyên Gia",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                )
                Text(
                    text = "PPL • Upper/Lower • 5×5 • Tại nhà (4–12 tuần)",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Surface(
                shape = PlanPillShape,
                color = CoralPrimary.copy(alpha = 0.92f),
            ) {
                Text(
                    text = "Khám phá",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProTrainingPlansSheet(
    allExercises: List<Exercise>,
    onStartDay: (Routine) -> Unit,
    onSavePlanRoutines: (List<Routine>) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var selectedCategory by remember { mutableStateOf(ProPlanCategory.ALL) }
    var expandedPlanId by remember { mutableStateOf<String?>(ProTrainingPlansRepository.plans.firstOrNull()?.id) }

    val visiblePlans = remember(selectedCategory) {
        if (selectedCategory == ProPlanCategory.ALL) ProTrainingPlansRepository.plans
        else ProTrainingPlansRepository.plans.filter { it.category == selectedCategory }
    }

    fun smoothDismiss() {
        scope.launch {
            runCatching { sheetState.hide() }
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            // Fixed Non-Scrollable Header (smooth downward drag-to-dismiss!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Giáo án Chuyên Gia",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "Lộ trình tuần & tháng chuẩn khoa học — kèm mô hình 3D",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    onClick = ::smoothDismiss,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(34.dp)
                        .pressScale(0.92f),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, contentDescription = "Đóng", modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Category Filter Pills
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
            ) {
                items(ProPlanCategory.entries, key = { it.name }) { cat ->
                    val selected = selectedCategory == cat
                    Surface(
                        onClick = { selectedCategory = cat },
                        shape = PlanPillShape,
                        color = if (selected) CoralPrimary.copy(alpha = 0.92f) else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.pressScale(0.94f),
                    ) {
                        Text(
                            text = cat.labelVi,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                        )
                    }
                }
            }

            // Scrollable Pro Plan Cards
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(visiblePlans, key = { it.id }) { plan ->
                    val expanded = expandedPlanId == plan.id
                    ProPlanCard(
                        plan = plan,
                        expanded = expanded,
                        onToggleExpand = {
                            expandedPlanId = if (expanded) null else plan.id
                        },
                        onSaveWholePlan = {
                            val routines = plan.days.map { day ->
                                ProTrainingPlansRepository.resolveDayToRoutine(plan, day, allExercises)
                            }
                            scope.launch {
                                runCatching { sheetState.hide() }
                                onSavePlanRoutines(routines)
                            }
                        },
                        onStartDay = { day ->
                            val routine = ProTrainingPlansRepository.resolveDayToRoutine(plan, day, allExercises)
                            scope.launch {
                                runCatching { sheetState.hide() }
                                onStartDay(routine)
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ProPlanCard(
    plan: ProTrainingPlan,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onSaveWholePlan: () -> Unit,
    onStartDay: (com.lyang.fitness.data.workout.ProPlanDay) -> Unit,
) {
    val bgRes = remember(plan.id) { proPlanBackgroundRes(plan.id) }

    Surface(
        shape = PlanCardShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (expanded) 1.25.dp else 1.dp,
            color = if (expanded) CoralPrimary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Editorial Artwork Banner Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .clickable(onClick = onToggleExpand),
            ) {
                Image(
                    painter = painterResource(id = bgRes),
                    contentDescription = plan.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val scrim = Brush.horizontalGradient(
                                0.0f to Color(0xEE0B101B),
                                0.58f to Color(0xB80E1422),
                                1.0f to Color(0x450E1422),
                            )
                            val bottomFade = Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.7f to Color.Transparent,
                                1.0f to Color(0xB30B101B),
                            )
                            onDrawBehind {
                                drawRect(brush = scrim)
                                drawRect(brush = bottomFade)
                            }
                        },
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = plan.authorTag.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.5.sp,
                            letterSpacing = 0.8.sp,
                            fontWeight = FontWeight.Bold,
                            color = SolarAccentTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.35f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(
                            text = plan.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PlanMetaChip(plan.durationLabel, SolarAccentTint, Color.White.copy(alpha = 0.14f))
                            PlanMetaChip("${plan.daysPerWeek} buổi/tuần", Color(0xFF6EE7B7), Color.White.copy(alpha = 0.14f))
                            PlanMetaChip(plan.levelVi, Color.White.copy(alpha = 0.9f), Color.White.copy(alpha = 0.14f))
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = plan.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                AnimatedVisibility(
                    visible = expanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Dụng cụ: ${plan.equipmentNote}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        plan.days.forEach { day ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${day.dayLabel} • ${day.title}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${day.exercises.size} bài • ${day.focusVi}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        onClick = { onStartDay(day) },
                                        shape = PlanPillShape,
                                        color = SolarOrangeSoft,
                                        modifier = Modifier.pressScale(0.93f),
                                    ) {
                                        Text(
                                            text = "Tập ngay",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = CoralPrimary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // CTA: Import entire plan to My Routines
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .pressScale(0.96f)
                                .clip(PlanPillShape)
                                .background(CoralPrimary.copy(alpha = 0.92f))
                                .clickable(onClick = onSaveWholePlan),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Lưu thành 1 giáo án (${plan.days.size} buổi)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanMetaChip(
    text: String,
    color: Color,
    bgColor: Color = color.copy(alpha = 0.12f),
) {
    Surface(
        shape = PlanPillShape,
        color = bgColor,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}
