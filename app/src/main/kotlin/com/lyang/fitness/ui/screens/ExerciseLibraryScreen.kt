package com.lyang.fitness.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.talktofit.exerciseplayer.Exercise
import com.lyang.fitness.R
import com.lyang.fitness.data.repository.CatalogState
import com.lyang.fitness.data.repository.ExerciseCatalogRepository
import com.lyang.fitness.data.repository.MuscleGroupFilter
import com.lyang.fitness.ui.components.AnatomyMapCache
import com.lyang.fitness.ui.components.BackdropStyle
import com.lyang.fitness.ui.components.BodyGender
import com.lyang.fitness.ui.components.BodySide
import com.lyang.fitness.ui.components.TransparentScreenBackdrop
import com.lyang.fitness.ui.components.pressScale
import com.lyang.fitness.ui.icons.SolarIcon
import com.lyang.fitness.ui.icons.SolarIcons
import com.lyang.fitness.ui.theme.CoralDark
import com.lyang.fitness.ui.theme.CoralPrimary
import com.lyang.fitness.ui.theme.EmeraldGood
import com.lyang.fitness.ui.theme.SolarOrangeSoft
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull

private val LibPillShape = RoundedCornerShape(50)
private val LibBannerCardShape = RoundedCornerShape(22.dp)
private val LibSpotlightShape = RoundedCornerShape(22.dp)
private val LibRowCardShape = RoundedCornerShape(22.dp)
private val LibSearchOrbGradient = Brush.radialGradient(
    colors = listOf(Color(0xFFFFB26B), CoralPrimary, CoralDark),
)

@Composable
fun ExerciseLibraryScreen(
    catalogState: CatalogState,
    pickerMode: Boolean = false,
    onSelectExercise: (Exercise) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(MuscleGroupFilter.ALL) }
    var onlyWithMistakes by rememberSaveable { mutableStateOf(false) }

    val readyCatalog = catalogState as? CatalogState.Ready
    val allExercises = readyCatalog?.exercises.orEmpty()
    val countsByGroup = readyCatalog?.countsByGroup.orEmpty()
    val spotlightExercises = readyCatalog?.spotlightExercises.orEmpty()

    val filtered = remember(allExercises, query, selectedFilter, onlyWithMistakes) {
        val trimmed = query.trim().lowercase()
        allExercises.filter { ex ->
            val matchesGroup = selectedFilter == MuscleGroupFilter.ALL ||
                ex.muscles.any { it.name in selectedFilter.rawMuscles && it.share >= 0.4f }
            val matchesMistake = !onlyWithMistakes || ex.mistakes.isNotEmpty()
            val matchesQuery = trimmed.isEmpty() ||
                ex.name.lowercase().contains(trimmed) ||
                ex.muscles.any {
                    it.name.lowercase().contains(trimmed) ||
                        ExerciseCatalogRepository.muscleLabelVi(it.name).lowercase().contains(trimmed)
                }
            matchesGroup && matchesMistake && matchesQuery
        }
    }

    var visibleCount by remember(query, selectedFilter, onlyWithMistakes) {
        mutableIntStateOf(10)
    }
    val displayed = remember(filtered, visibleCount) {
        filtered.take(visibleCount)
    }
    val hasMore = visibleCount < filtered.size
    val listState = rememberLazyListState()

    LaunchedEffect(listState, filtered.size) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
            .filterNotNull()
            .distinctUntilChanged()
            .collect { lastVisible ->
                val totalCount = listState.layoutInfo.totalItemsCount
                if (totalCount > 0 && lastVisible >= totalCount - 3 && visibleCount < filtered.size) {
                    visibleCount = (visibleCount + 10).coerceAtMost(filtered.size)
                }
            }
    }

    val showSpotlight = !pickerMode &&
        query.isBlank() &&
        selectedFilter == MuscleGroupFilter.ALL &&
        !onlyWithMistakes &&
        spotlightExercises.isNotEmpty()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        if (!pickerMode) {
            TransparentScreenBackdrop(style = BackdropStyle.LIBRARY)
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Sleek Top Search Pill Bar (no redundant title in main tab; compact title only in pickerMode)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (pickerMode) {
                    Text(
                        text = buildAnnotatedString {
                            append("Chọn ")
                            withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold)) {
                                append("bài tập")
                            }
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }

                LibrarySearchPill(
                    query = query,
                    onQueryChange = { query = it },
                )
            }

            // 2. Main Scrollable Content
            when (catalogState) {
                CatalogState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = CoralPrimary)
                            Spacer(Modifier.height(12.dp))
                            Text(
                                "Đang tải thư viện bài tập 3D...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                is CatalogState.MissingAssets -> {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = LibRowCardShape,
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "Chưa đồng bộ dữ liệu 3D",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                                Text(
                                    text = catalogState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                        }
                    }
                }

                is CatalogState.Ready -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            top = 2.dp,
                            bottom = if (pickerMode) 24.dp else 116.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // A. Muscle Group Visual Banner Carousel (scrolls cleanly with page!)
                        item(key = "muscle_banners", contentType = "banners") {
                            if (!pickerMode) {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    items(
                                        items = MuscleGroupFilter.entries,
                                        key = { it.name },
                                    ) { group ->
                                        MuscleGroupBannerCard(
                                            group = group,
                                            count = countsByGroup[group] ?: 0,
                                            selected = selectedFilter == group,
                                            onClick = { selectedFilter = group },
                                        )
                                    }
                                }
                            } else {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    items(
                                        items = MuscleGroupFilter.entries,
                                        key = { it.name },
                                    ) { group ->
                                        CompactMusclePill(
                                            label = group.labelVi,
                                            selected = selectedFilter == group,
                                            onClick = { selectedFilter = group },
                                        )
                                    }
                                }
                            }
                        }

                        // B. Spotlight 3D Form Comparison Carousel (shown on default browse)
                        if (showSpotlight) {
                            item(key = "spotlight_header", contentType = "section_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 20.dp, end = 20.dp, top = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = buildAnnotatedString {
                                            append("Nổi bật • ")
                                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = CoralPrimary)) {
                                                append("Sửa lỗi 3D")
                                            }
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Text(
                                        text = "Chạm xem",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            item(key = "spotlight_carousel", contentType = "spotlight") {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    items(
                                        items = spotlightExercises,
                                        key = { "spot_${it.id}" },
                                    ) { ex ->
                                        SpotlightExerciseCard(
                                            exercise = ex,
                                            onClick = { onSelectExercise(ex) },
                                        )
                                    }
                                }
                            }
                        }

                        // C. List Section Header + Quick "Có sửa lỗi 3D" Toggle Pill
                        item(key = "list_header", contentType = "list_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = buildAnnotatedString {
                                        append(if (selectedFilter == MuscleGroupFilter.ALL) "Tất cả bài tập " else "${selectedFilter.labelVi} ")
                                        withStyle(
                                            SpanStyle(
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = FontWeight.Medium,
                                            )
                                        ) {
                                            append("(${filtered.size})")
                                        }
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )

                                val mistakeBg by animateColorAsState(
                                    targetValue = if (onlyWithMistakes) CoralPrimary else MaterialTheme.colorScheme.surfaceVariant,
                                    animationSpec = tween(180),
                                    label = "mistakeFilterBg",
                                )
                                val mistakeText by animateColorAsState(
                                    targetValue = if (onlyWithMistakes) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    animationSpec = tween(180),
                                    label = "mistakeFilterText",
                                )
                                Surface(
                                    onClick = { onlyWithMistakes = !onlyWithMistakes },
                                    shape = LibPillShape,
                                    color = mistakeBg,
                                    border = if (onlyWithMistakes) null else BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        SolarIcon(
                                            icon = SolarIcons.Stars,
                                            contentDescription = null,
                                            tint = if (onlyWithMistakes) Color.White else CoralPrimary,
                                            size = 13.dp,
                                        )
                                        Text(
                                            text = "Sửa lỗi 3D",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = mistakeText,
                                        )
                                    }
                                }
                            }
                        }

                        // D. Exercise Cards or Empty State
                        if (filtered.isEmpty()) {
                            item(key = "empty_filter", contentType = "empty") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 48.dp, horizontal = 24.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        SolarIcon(
                                            icon = SolarIcons.Search,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            size = 34.dp,
                                        )
                                        Text(
                                            text = "Không tìm thấy bài tập phù hợp",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "Thử đổi từ khoá hoặc bộ lọc nhóm cơ khác nhé",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        } else {
                            items(
                                items = displayed,
                                key = { it.id },
                                contentType = { "exercise_item" },
                            ) { exercise ->
                                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                                    ExerciseLibraryCard(
                                        exercise = exercise,
                                        pickerMode = pickerMode,
                                        onClick = { onSelectExercise(exercise) },
                                    )
                                }
                            }

                            item(key = "pagination_footer", contentType = "footer") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp, bottom = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Surface(
                                        onClick = {
                                            if (hasMore) {
                                                visibleCount = (visibleCount + 10).coerceAtMost(filtered.size)
                                            }
                                        },
                                        shape = LibPillShape,
                                        color = if (hasMore) CoralPrimary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                                    ) {
                                        Text(
                                            text = if (hasMore) {
                                                "${displayed.size} / ${filtered.size} bài • Tải thêm 10"
                                            } else {
                                                "Đã hiển thị tất cả ${filtered.size} bài"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (hasMore) CoralPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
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
}

@Composable
private fun LibrarySearchPill(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = if (focused) CoralPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
        animationSpec = tween(160),
        label = "libSearchBorder",
    )

    Surface(
        shape = LibPillShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(if (focused) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 7.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(LibSearchOrbGradient),
                contentAlignment = Alignment.Center,
            ) {
                SolarIcon(
                    icon = SolarIcons.Search,
                    contentDescription = null,
                    tint = Color.White,
                    secondaryTint = Color.White.copy(alpha = 0.5f),
                    size = 17.dp,
                )
            }

            Spacer(Modifier.width(10.dp))

            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = "Tìm bài tập, nhóm cơ (bench, squat, ngực...)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    cursorBrush = SolidColor(CoralPrimary),
                    textStyle = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused },
                )
            }

            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .clickable { onQueryChange("") },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Xoá",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MuscleGroupBannerCard(
    group: MuscleGroupFilter,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val illustrationRes = remember(group) { muscleFilterIllustration(group) }
    val borderColor by animateColorAsState(
        targetValue = if (selected) CoralPrimary else Color.Transparent,
        animationSpec = tween(180),
        label = "bannerBorder",
    )

    Surface(
        onClick = onClick,
        shape = LibBannerCardShape,
        border = if (selected) BorderStroke(2.dp, borderColor) else null,
        shadowElevation = if (selected) 5.dp else 1.dp,
        modifier = Modifier
            .width(142.dp)
            .height(92.dp)
            .pressScale(0.96f),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = illustrationRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val scrim = Brush.verticalGradient(
                            0.0f to Color(0x440B0F1A),
                            0.55f to Color(0x660B0F1A),
                            1.0f to Color(0xD90B0F1A),
                        )
                        onDrawBehind { drawRect(brush = scrim) }
                    },
            )

            // Top-left frosted count pill + top-right active dot
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = LibPillShape,
                    color = Color.Black.copy(alpha = 0.38f),
                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.2f)),
                ) {
                    Text(
                        text = "$count bài",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }

                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(CoralPrimary),
                    )
                }
            }

            // Bottom-left bold group title
            Text(
                text = group.labelVi,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun SpotlightExerciseCard(
    exercise: Exercise,
    onClick: () -> Unit,
) {
    val primary = remember(exercise.id) { exercise.muscles.maxByOrNull { it.share } }
    val illustrationRes = remember(primary?.name) { rawMuscleIllustration(primary?.name) }
    val primaryPct = primary?.let { (it.share * 100).toInt() } ?: 0

    Surface(
        onClick = onClick,
        shape = LibSpotlightShape,
        shadowElevation = 2.dp,
        modifier = Modifier
            .width(204.dp)
            .height(114.dp)
            .pressScale(0.96f),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = illustrationRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val scrim = Brush.horizontalGradient(
                            0.0f to Color(0xD90B0E17),
                            0.65f to Color(0x880B0E17),
                            1.0f to Color(0x260B0E17),
                        )
                        onDrawBehind { drawRect(brush = scrim) }
                    },
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(13.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = LibPillShape,
                        color = CoralPrimary,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            SolarIcon(
                                icon = SolarIcons.Stars,
                                contentDescription = null,
                                tint = Color.White,
                                size = 11.dp,
                            )
                            Text(
                                text = "${exercise.mistakes.size} lỗi 3D",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                        }
                    }

                    if (primary != null) {
                        Text(
                            text = "${ExerciseCatalogRepository.muscleLabelVi(primary.name)} $primaryPct%",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFFFC194),
                        )
                    }
                }

                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CompactMusclePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) CoralPrimary else MaterialTheme.colorScheme.surfaceVariant,
        animationSpec = tween(160),
        label = "compactPillBg",
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(160),
        label = "compactPillText",
    )
    Surface(
        onClick = onClick,
        shape = LibPillShape,
        color = bg,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = textColor,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun ExerciseLibraryCard(
    exercise: Exercise,
    pickerMode: Boolean,
    onClick: () -> Unit,
) {
    val sortedMuscles = remember(exercise.id) {
        exercise.muscles.sortedByDescending { it.share }
    }
    val primary = sortedMuscles.firstOrNull()
    val secondaryText = remember(exercise.id) {
        sortedMuscles
            .drop(1)
            .take(2)
            .joinToString(" • ") { ExerciseCatalogRepository.muscleLabelVi(it.name) }
    }
    val primaryShare = primary?.share?.coerceIn(0.1f, 1f) ?: 0.5f
    val primaryPct = (primaryShare * 100).toInt()
    val primaryAccent = remember(primary?.name) { muscleAccentColor(primary?.name) }

    Surface(
        onClick = onClick,
        shape = LibRowCardShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(0.98f),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(LibRowCardShape),
        ) {
            // Subtle engraved Solar Dumbbell watermark tucked into bottom-right
            SolarIcon(
                icon = SolarIcons.Dumbbell,
                contentDescription = null,
                tint = primaryAccent.copy(alpha = 0.08f),
                secondaryTint = primaryAccent.copy(alpha = 0.03f),
                size = 46.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 8.dp, y = 10.dp)
                    .graphicsLayer { rotationZ = -14f },
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Transparent anatomical muscle-preview thumbnail (auto front/back view!)
                ExerciseMuscleThumbnail(
                    exercise = exercise,
                    accentColor = primaryAccent,
                    modifier = Modifier.size(width = 46.dp, height = 58.dp),
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = exercise.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (primary != null) {
                            Surface(
                                shape = LibPillShape,
                                color = primaryAccent.copy(alpha = 0.16f),
                            ) {
                                Text(
                                    text = "${ExerciseCatalogRepository.muscleLabelVi(primary.name)} $primaryPct%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryAccent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }

                        if (exercise.mistakes.isNotEmpty()) {
                            Surface(
                                shape = LibPillShape,
                                color = CoralPrimary.copy(alpha = 0.16f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    SolarIcon(
                                        icon = SolarIcons.Stars,
                                        contentDescription = null,
                                        tint = CoralPrimary,
                                        size = 11.dp,
                                    )
                                    Text(
                                        text = "${exercise.mistakes.size} lỗi",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = CoralPrimary,
                                    )
                                }
                            }
                        }

                        if (secondaryText.isNotEmpty()) {
                            Text(
                                text = secondaryText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                        }
                    }

                    // Slim real muscle activation meter
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(3.dp)
                            .clip(LibPillShape)
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(primaryShare)
                                .fillMaxHeight()
                                .clip(LibPillShape)
                                .background(primaryAccent),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center,
                ) {
                    SolarIcon(
                        icon = if (pickerMode) SolarIcons.AddCircle else SolarIcons.ArrowRight,
                        contentDescription = null,
                        tint = if (pickerMode) CoralPrimary else MaterialTheme.colorScheme.onSurface,
                        size = 18.dp,
                    )
                }
            }
        }
    }
}

@DrawableRes
private fun muscleFilterIllustration(group: MuscleGroupFilter): Int = when (group) {
    MuscleGroupFilter.ALL -> R.drawable.illus_hero_plan
    MuscleGroupFilter.CHEST -> R.drawable.illus_upper_push
    MuscleGroupFilter.BACK -> R.drawable.illus_back_pull
    MuscleGroupFilter.LEGS -> R.drawable.illus_legs_lower
    MuscleGroupFilter.SHOULDERS -> R.drawable.illus_arms_shoulders
    MuscleGroupFilter.ARMS -> R.drawable.illus_arms_shoulders
    MuscleGroupFilter.CORE -> R.drawable.illus_core_fullbody
}

@DrawableRes
private fun rawMuscleIllustration(rawMuscle: String?): Int = when (rawMuscle) {
    "Chest" -> R.drawable.illus_upper_push
    "Lats", "Upper Back", "Lower Back", "Traps" -> R.drawable.illus_back_pull
    "Quads", "Hamstrings", "Glutes", "Calves", "Adductors", "Abductors", "Hip Flexors", "Tibialis" -> R.drawable.illus_legs_lower
    "Front Delts", "Side Delts", "Rear Delts", "Neck", "Biceps", "Triceps", "Forearms" -> R.drawable.illus_arms_shoulders
    else -> R.drawable.illus_core_fullbody
}

private fun muscleAccentColor(rawMuscle: String?): Color = when (rawMuscle) {
    "Chest" -> CoralPrimary
    "Lats", "Upper Back", "Lower Back", "Traps" -> Color(0xFF2563EB)
    "Quads", "Hamstrings", "Glutes", "Calves", "Adductors", "Abductors", "Hip Flexors", "Tibialis" -> EmeraldGood
    "Front Delts", "Side Delts", "Rear Delts", "Neck", "Biceps", "Triceps", "Forearms" -> Color(0xFF7C3AED)
    else -> CoralPrimary
}

private val BackFacingMuscles = setOf(
    "Lats", "Upper Back", "Lower Back", "Traps", "Rear Delts", "Glutes", "Hamstrings", "Triceps", "Calves",
)

@Composable
private fun ExerciseMuscleThumbnail(
    exercise: Exercise,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val side = remember(exercise.id) {
        val top = exercise.muscles.maxByOrNull { it.share }?.name
        if (top != null && top in BackFacingMuscles) BodySide.BACK else BodySide.FRONT
    }
    val view = remember(side) {
        AnatomyMapCache.getView(context, BodyGender.MALE, side)
    }
    val shareByRawMuscle = remember(exercise.id) {
        exercise.muscles.associate { it.name to it.share }
    }
    val bodyBaseColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
    val muscleIdleColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)

    Canvas(modifier = modifier) {
        val anatomy = view ?: return@Canvas
        val scaleX = size.width / anatomy.width
        val scaleY = size.height / anatomy.height
        val s = minOf(scaleX, scaleY)
        val dx = (size.width - anatomy.width * s) / 2f
        val dy = (size.height - anatomy.height * s) / 2f

        withTransform({
            translate(left = dx, top = dy)
            scale(scaleX = s, scaleY = s, pivot = Offset.Zero)
            translate(left = -anatomy.minX, top = -anatomy.minY)
        }) {
            for (part in anatomy.parts) {
                val maxShare = if (part.filter == null) {
                    0f
                } else {
                    part.rawMuscleNames.maxOfOrNull { shareByRawMuscle[it] ?: 0f } ?: 0f
                }
                val color = when {
                    part.filter == null -> bodyBaseColor
                    maxShare >= 0.45f -> accentColor
                    maxShare >= 0.15f -> accentColor.copy(alpha = 0.45f)
                    else -> muscleIdleColor
                }
                for (path in part.paths) {
                    drawPath(path = path, color = color)
                }
            }
        }
    }
}

