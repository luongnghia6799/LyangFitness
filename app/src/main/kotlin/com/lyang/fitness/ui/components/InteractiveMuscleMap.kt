package com.lyang.fitness.ui.components

import android.content.Context
import android.graphics.RectF
import android.graphics.Region
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lyang.fitness.data.repository.MuscleGroupFilter
import com.lyang.fitness.ui.theme.CoralPrimary
import com.lyang.fitness.ui.theme.SolarOrangeLight
import com.lyang.fitness.ui.theme.SolarOrangeSoft
import org.json.JSONObject

private val MapPillShape = RoundedCornerShape(50)

enum class BodySide(val labelVi: String) {
    FRONT("Mặt trước"),
    BACK("Mặt sau"),
}

enum class BodyGender(val labelVi: String) {
    MALE("Nam"),
    FEMALE("Nữ"),
}

data class ParsedAnatomyPart(
    val slug: String,
    val labelVi: String,
    val filter: MuscleGroupFilter?,
    val rawMuscleNames: Set<String>,
    val paths: List<Path>,
    val regions: List<Region>,
)

data class ParsedAnatomyView(
    val minX: Float,
    val minY: Float,
    val width: Float,
    val height: Float,
    val parts: List<ParsedAnatomyPart>,
)

/**
 * Loads and caches the MIT-licensed sculpted anatomical SVG paths from assets/data/anatomy_map.json
 * once per process, with exact [Region] hit-testing for 120fps hover/drag/tap interaction.
 */
object AnatomyMapCache {
    @Volatile
    private var views: Map<String, ParsedAnatomyView>? = null

    fun getView(context: Context, gender: BodyGender, side: BodySide): ParsedAnatomyView? {
        val map = views ?: synchronized(this) {
            views ?: loadAll(context).also { views = it }
        }
        val key = when (gender) {
            BodyGender.MALE -> if (side == BodySide.FRONT) "maleFront" else "maleBack"
            BodyGender.FEMALE -> if (side == BodySide.FRONT) "femaleFront" else "femaleBack"
        }
        return map[key]
    }

    private fun loadAll(context: Context): Map<String, ParsedAnatomyView> {
        val jsonText = runCatching {
            context.assets.open("data/anatomy_map.json").bufferedReader().use { it.readText() }
        }.getOrNull() ?: return emptyMap()

        val root = JSONObject(jsonText)
        val specs = listOf(
            Quad("maleFront", 0f, 0f, 724f, 1448f),
            Quad("maleBack", 724f, 0f, 724f, 1448f),
            Quad("femaleFront", -50f, -40f, 734f, 1538f),
            Quad("femaleBack", 756f, 0f, 774f, 1448f),
        )

        return buildMap {
            for (spec in specs) {
                val arr = root.optJSONArray(spec.key) ?: continue
                val parts = mutableListOf<ParsedAnatomyPart>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val slug = obj.getString("slug")
                    val pathArr = obj.getJSONArray("paths")
                    val filter = slugToFilter(slug)
                    val parsedPaths = mutableListOf<Path>()
                    val regions = mutableListOf<Region>()

                    for (j in 0 until pathArr.length()) {
                        val d = pathArr.getString(j)
                        val composePath = runCatching {
                            PathParser().parsePathString(d).toPath()
                        }.getOrNull() ?: continue
                        parsedPaths.add(composePath)

                        if (filter != null) {
                            val androidPath = composePath.asAndroidPath()
                            val bounds = RectF()
                            androidPath.computeBounds(bounds, true)
                            val clip = Region(
                                bounds.left.toInt() - 2,
                                bounds.top.toInt() - 2,
                                bounds.right.toInt() + 2,
                                bounds.bottom.toInt() + 2,
                            )
                            val region = Region()
                            region.setPath(androidPath, clip)
                            regions.add(region)
                        }
                    }

                    if (parsedPaths.isNotEmpty()) {
                        parts.add(
                            ParsedAnatomyPart(
                                slug = slug,
                                labelVi = slugToLabelVi(slug),
                                filter = filter,
                                rawMuscleNames = slugToRawMuscles(slug),
                                paths = parsedPaths,
                                regions = regions,
                            )
                        )
                    }
                }
                put(
                    spec.key,
                    ParsedAnatomyView(
                        minX = spec.minX,
                        minY = spec.minY,
                        width = spec.w,
                        height = spec.h,
                        parts = parts,
                    ),
                )
            }
        }
    }

    private data class Quad(val key: String, val minX: Float, val minY: Float, val w: Float, val h: Float)

    private fun slugToFilter(slug: String): MuscleGroupFilter? = when (slug) {
        "chest" -> MuscleGroupFilter.CHEST
        "upper-back", "lower-back", "trapezius" -> MuscleGroupFilter.BACK
        "quadriceps", "hamstring", "gluteal", "calves", "adductors", "tibialis" -> MuscleGroupFilter.LEGS
        "deltoids", "neck" -> MuscleGroupFilter.SHOULDERS
        "biceps", "triceps", "forearm" -> MuscleGroupFilter.ARMS
        "abs", "obliques" -> MuscleGroupFilter.CORE
        else -> null // head, hair, hands, feet, knees, ankles
    }

    private fun slugToRawMuscles(slug: String): Set<String> = when (slug) {
        "chest" -> setOf("Chest")
        "upper-back" -> setOf("Lats", "Upper Back")
        "lower-back" -> setOf("Lower Back")
        "trapezius" -> setOf("Traps")
        "deltoids" -> setOf("Front Delts", "Side Delts", "Rear Delts")
        "neck" -> setOf("Neck")
        "biceps" -> setOf("Biceps")
        "triceps" -> setOf("Triceps")
        "forearm" -> setOf("Forearms")
        "abs" -> setOf("Core")
        "obliques" -> setOf("Obliques")
        "gluteal" -> setOf("Glutes")
        "quadriceps" -> setOf("Quads", "Hip Flexors")
        "hamstring" -> setOf("Hamstrings")
        "adductors" -> setOf("Adductors", "Abductors")
        "calves" -> setOf("Calves")
        "tibialis" -> setOf("Tibialis")
        else -> emptySet()
    }

    private fun slugToLabelVi(slug: String): String = when (slug) {
        "chest" -> "Ngực"
        "upper-back" -> "Lưng trên & Xô"
        "lower-back" -> "Lưng dưới"
        "trapezius" -> "Cầu vai"
        "deltoids" -> "Vai"
        "neck" -> "Cổ"
        "biceps" -> "Tay trước"
        "triceps" -> "Tay sau"
        "forearm" -> "Cẳng tay"
        "abs" -> "Bụng"
        "obliques" -> "Liên sườn"
        "gluteal" -> "Mông"
        "quadriceps" -> "Đùi trước"
        "hamstring" -> "Đùi sau"
        "adductors" -> "Đùi trong"
        "calves" -> "Bắp chân"
        "tibialis" -> "Cẳng chân"
        else -> ""
    }
}

@Composable
fun InteractiveMuscleMapSheetContent(
    selectedFilter: MuscleGroupFilter,
    countsByGroup: Map<MuscleGroupFilter, Int>,
    onSelectGroup: (MuscleGroupFilter) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    var gender by remember { mutableStateOf(BodyGender.MALE) }
    var side by remember {
        mutableStateOf(
            if (selectedFilter == MuscleGroupFilter.BACK) BodySide.BACK else BodySide.FRONT
        )
    }
    var hoveredPart by remember { mutableStateOf<ParsedAnatomyPart?>(null) }

    val anatomyView = remember(gender, side) {
        AnatomyMapCache.getView(context, gender, side)
    }

    val activeFilter = hoveredPart?.filter ?: selectedFilter
    val activeTitle = hoveredPart?.labelVi?.takeIf { it.isNotEmpty() } ?: activeFilter.labelVi
    val activeCount = countsByGroup[activeFilter] ?: 0

    val neutralBodyColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.13f)
    val muscleIdleColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.24f)
    val muscleStrokeColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
    val muscleSelectedColor = CoralPrimary
    val muscleHoveredColor = SolarOrangeLight

    fun hitTest(pos: Offset, canvasSize: Size): ParsedAnatomyPart? {
        val view = anatomyView ?: return null
        if (canvasSize.width <= 0f || canvasSize.height <= 0f) return null
        val vx = (view.minX + (pos.x / canvasSize.width) * view.width).toInt()
        val vy = (view.minY + (pos.y / canvasSize.height) * view.height).toInt()
        return view.parts.asReversed().firstOrNull { part ->
            part.filter != null && part.regions.any { it.contains(vx, vy) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header + Gender & Front/Back toggles
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Bản đồ giải phẫu cơ",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Chạm hoặc lướt lên từng nhóm cơ",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MiniTogglePill(
                    options = BodyGender.entries.map { it.labelVi },
                    selectedIndex = gender.ordinal,
                    onSelect = {
                        gender = BodyGender.entries[it]
                        hoveredPart = null
                    },
                )
            }
        }

        // Front / Back segmented switch + Live Readout Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            MiniTogglePill(
                options = BodySide.entries.map { it.labelVi },
                selectedIndex = side.ordinal,
                onSelect = {
                    side = BodySide.entries[it]
                    hoveredPart = null
                },
            )

            Surface(
                shape = MapPillShape,
                color = if (activeFilter == MuscleGroupFilter.ALL) MaterialTheme.colorScheme.surfaceVariant else SolarOrangeSoft,
                border = BorderStroke(
                    1.dp,
                    if (activeFilter == MuscleGroupFilter.ALL) MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    else CoralPrimary.copy(alpha = 0.35f),
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = activeTitle,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (activeFilter == MuscleGroupFilter.ALL) MaterialTheme.colorScheme.onSurface else CoralPrimary,
                    )
                    Text(
                        text = "• $activeCount bài",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Sculpted SVG Anatomical Body Canvas (pixel-accurate Region hit-testing!)
        Box(
            modifier = Modifier
                .height(356.dp)
                .aspectRatio(
                    if (anatomyView != null) anatomyView.width / anatomyView.height else 0.5f
                )
                .pointerInput(gender, side) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.type == PointerEventType.Move || event.type == PointerEventType.Enter) {
                                val pos = event.changes.firstOrNull()?.position
                                if (pos != null) {
                                    hoveredPart = hitTest(pos, Size(size.width.toFloat(), size.height.toFloat()))
                                }
                            } else if (event.type == PointerEventType.Exit) {
                                hoveredPart = null
                            }
                        }
                    }
                }
                .pointerInput(gender, side) {
                    detectTapGestures { pos ->
                        val hit = hitTest(pos, Size(size.width.toFloat(), size.height.toFloat()))
                        if (hit?.filter != null) {
                            hoveredPart = hit
                            onSelectGroup(hit.filter)
                        }
                    }
                }
                .pointerInput(gender, side) {
                    detectDragGestures(
                        onDragStart = { pos ->
                            hoveredPart = hitTest(pos, Size(size.width.toFloat(), size.height.toFloat()))
                        },
                        onDrag = { change, _ ->
                            val hit = hitTest(change.position, Size(size.width.toFloat(), size.height.toFloat()))
                            if (hit != null) hoveredPart = hit
                        },
                        onDragEnd = {
                            hoveredPart?.filter?.let(onSelectGroup)
                        },
                        onDragCancel = { hoveredPart = null },
                    )
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val view = anatomyView ?: return@Canvas
                val sx = size.width / view.width
                val sy = size.height / view.height
                val strokeWidthSvg = 1.6f / sx

                withTransform({
                    scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero)
                    translate(left = -view.minX, top = -view.minY)
                }) {
                    for (part in view.parts) {
                        val isHovered = hoveredPart?.slug == part.slug ||
                            (hoveredPart != null && hoveredPart?.filter == part.filter)
                        val isSelected = part.filter != null && selectedFilter == part.filter
                        val fillColor = when {
                            part.filter == null -> neutralBodyColor
                            isHovered -> muscleHoveredColor
                            isSelected -> muscleSelectedColor
                            else -> muscleIdleColor
                        }
                        for (p in part.paths) {
                            drawPath(path = p, color = fillColor)
                            if (part.filter != null) {
                                drawPath(
                                    path = p,
                                    color = muscleStrokeColor,
                                    style = Stroke(width = strokeWidthSvg),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom CTA row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                onClick = {
                    hoveredPart = null
                    onSelectGroup(MuscleGroupFilter.ALL)
                    onClose()
                },
                shape = MapPillShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "Tất cả",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Button(
                onClick = {
                    hoveredPart?.filter?.let(onSelectGroup)
                    onClose()
                },
                shape = MapPillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CoralPrimary,
                    contentColor = Color.White,
                ),
                modifier = Modifier
                    .weight(1.4f)
                    .height(44.dp),
            ) {
                Text(
                    text = "Xem $activeCount bài tập",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun MiniTogglePill(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    Surface(
        shape = MapPillShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
    ) {
        Row(modifier = Modifier.padding(3.dp)) {
            options.forEachIndexed { idx, label ->
                val selected = idx == selectedIndex
                val bg by animateColorAsState(
                    targetValue = if (selected) CoralPrimary else Color.Transparent,
                    animationSpec = tween(160),
                    label = "toggleBg_$label",
                )
                val textCol by animateColorAsState(
                    targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(160),
                    label = "toggleTxt_$label",
                )
                Box(
                    modifier = Modifier
                        .clip(MapPillShape)
                        .background(bg)
                        .clickable { onSelect(idx) }
                        .padding(horizontal = 11.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = textCol,
                    )
                }
            }
        }
    }
}
