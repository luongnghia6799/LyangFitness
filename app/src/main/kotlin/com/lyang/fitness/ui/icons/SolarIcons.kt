package com.lyang.fitness.ui.icons

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Genuine two-layer Solar Bold Duotone vector icon.
 * Both layers are lazily constructed once and cached as immutable [ImageVector]s
 * for zero-allocation, 60/120fps Compose rendering.
 */
@Immutable
data class SolarDuotoneVector(
    val secondary: ImageVector,
    val primary: ImageVector,
)

@Composable
fun SolarIcon(
    icon: SolarDuotoneVector,
    contentDescription: String?,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    secondaryTint: Color = tint.copy(alpha = 0.36f),
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon.secondary,
            contentDescription = null,
            tint = secondaryTint,
            modifier = Modifier.size(size),
        )
        Icon(
            imageVector = icon.primary,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(size),
        )
    }
}

private inline fun solarLayer(
    name: String,
    block: ImageVector.Builder.() -> Unit,
): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).apply(block).build()

private val FillWhite = SolidColor(Color.White)

object SolarIcons {

    /** Solar Home Smile — Bold Duotone */
    val Home: SolarDuotoneVector by lazy {
        SolarDuotoneVector(
            secondary = solarLayer("solar_home_sec") {
                path(fill = FillWhite) {
                    moveTo(2f, 12.2f)
                    curveTo(2f, 9.8f, 2f, 8.6f, 2.52f, 7.62f)
                    curveTo(3.04f, 6.64f, 4.02f, 5.95f, 5.98f, 4.58f)
                    lineTo(7.98f, 3.18f)
                    curveTo(9.91f, 1.83f, 10.87f, 1.15f, 12f, 1.15f)
                    curveTo(13.13f, 1.15f, 14.09f, 1.83f, 16.02f, 3.18f)
                    lineTo(18.02f, 4.58f)
                    curveTo(19.98f, 5.95f, 20.96f, 6.64f, 21.48f, 7.62f)
                    curveTo(22f, 8.6f, 22f, 9.8f, 22f, 12.2f)
                    verticalLineTo(15.2f)
                    curveTo(22f, 18.4f, 22f, 20f, 21.02f, 20.99f)
                    curveTo(20.03f, 21.98f, 18.44f, 21.98f, 15.26f, 21.98f)
                    horizontalLineTo(8.74f)
                    curveTo(5.56f, 21.98f, 3.97f, 21.98f, 2.98f, 20.99f)
                    curveTo(2f, 20f, 2f, 18.4f, 2f, 15.2f)
                    close()
                }
            },
            primary = solarLayer("solar_home_pri") {
                path(
                    stroke = FillWhite,
                    strokeLineWidth = 2.2f,
                    strokeLineCap = StrokeCap.Round,
                ) {
                    moveTo(8.8f, 15.6f)
                    curveTo(9.65f, 16.75f, 10.76f, 17.35f, 12f, 17.35f)
                    curveTo(13.24f, 17.35f, 14.35f, 16.75f, 15.2f, 15.6f)
                }
            },
        )
    }

    /** Solar Dumbbell Large — Bold Duotone */
    val Dumbbell: SolarDuotoneVector by lazy {
        SolarDuotoneVector(
            secondary = solarLayer("solar_dumbbell_sec") {
                // Center bar
                path(fill = FillWhite) {
                    moveTo(8.5f, 10.5f)
                    horizontalLineTo(15.5f)
                    verticalLineTo(13.5f)
                    horizontalLineTo(8.5f)
                    close()
                }
                // Far left outer cap
                path(fill = FillWhite) {
                    moveTo(2f, 10.2f)
                    curveTo(2f, 9.1f, 2.9f, 8.2f, 4f, 8.2f)
                    horizontalLineTo(4.5f)
                    verticalLineTo(15.8f)
                    horizontalLineTo(4f)
                    curveTo(2.9f, 15.8f, 2f, 14.9f, 2f, 13.8f)
                    close()
                }
                // Far right outer cap
                path(fill = FillWhite) {
                    moveTo(19.5f, 8.2f)
                    horizontalLineTo(20f)
                    curveTo(21.1f, 8.2f, 22f, 9.1f, 22f, 10.2f)
                    verticalLineTo(13.8f)
                    curveTo(22f, 14.9f, 21.1f, 15.8f, 20f, 15.8f)
                    horizontalLineTo(19.5f)
                    close()
                }
            },
            primary = solarLayer("solar_dumbbell_pri") {
                // Left main weight plate
                path(fill = FillWhite) {
                    moveTo(4.5f, 7.2f)
                    curveTo(4.5f, 5.98f, 5.48f, 5f, 6.7f, 5f)
                    curveTo(7.92f, 5f, 8.9f, 5.98f, 8.9f, 7.2f)
                    verticalLineTo(16.8f)
                    curveTo(8.9f, 18.02f, 7.92f, 19f, 6.7f, 19f)
                    curveTo(5.48f, 19f, 4.5f, 18.02f, 4.5f, 16.8f)
                    close()
                }
                // Right main weight plate
                path(fill = FillWhite) {
                    moveTo(15.1f, 7.2f)
                    curveTo(15.1f, 5.98f, 16.08f, 5f, 17.3f, 5f)
                    curveTo(18.52f, 5f, 19.5f, 5.98f, 19.5f, 7.2f)
                    verticalLineTo(16.8f)
                    curveTo(19.5f, 18.02f, 18.52f, 19f, 17.3f, 19f)
                    curveTo(16.08f, 19f, 15.1f, 18.02f, 15.1f, 16.8f)
                    close()
                }
            },
        )
    }

    /** Solar Clock Circle — Bold Duotone */
    val Clock: SolarDuotoneVector by lazy {
        SolarDuotoneVector(
            secondary = solarLayer("solar_clock_sec") {
                path(fill = FillWhite) {
                    moveTo(12f, 2f)
                    curveTo(17.52f, 2f, 22f, 6.48f, 22f, 12f)
                    curveTo(22f, 17.52f, 17.52f, 22f, 12f, 22f)
                    curveTo(6.48f, 22f, 2f, 17.52f, 2f, 12f)
                    curveTo(2f, 6.48f, 6.48f, 2f, 12f, 2f)
                    close()
                }
            },
            primary = solarLayer("solar_clock_pri") {
                path(
                    stroke = FillWhite,
                    strokeLineWidth = 2.1f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                ) {
                    moveTo(12f, 7.5f)
                    verticalLineTo(12f)
                    lineTo(15.2f, 14.2f)
                }
            },
        )
    }

    /** Solar User Rounded — Bold Duotone */
    val User: SolarDuotoneVector by lazy {
        SolarDuotoneVector(
            secondary = solarLayer("solar_user_sec") {
                path(fill = FillWhite) {
                    moveTo(12f, 13.5f)
                    curveTo(16.42f, 13.5f, 20f, 15.51f, 20f, 18f)
                    curveTo(20f, 20.49f, 16.42f, 22f, 12f, 22f)
                    curveTo(7.58f, 22f, 4f, 20.49f, 4f, 18f)
                    curveTo(4f, 15.51f, 7.58f, 13.5f, 12f, 13.5f)
                    close()
                }
            },
            primary = solarLayer("solar_user_pri") {
                path(fill = FillWhite) {
                    moveTo(12f, 2.5f)
                    curveTo(14.49f, 2.5f, 16.5f, 4.51f, 16.5f, 7f)
                    curveTo(16.5f, 9.49f, 14.49f, 11.5f, 12f, 11.5f)
                    curveTo(9.51f, 11.5f, 7.5f, 9.49f, 7.5f, 7f)
                    curveTo(7.5f, 4.51f, 9.51f, 2.5f, 12f, 2.5f)
                    close()
                }
            },
        )
    }

    /** Solar Bell Bing — Bold Duotone */
    val Bell: SolarDuotoneVector by lazy {
        SolarDuotoneVector(
            secondary = solarLayer("solar_bell_sec") {
                path(fill = FillWhite) {
                    moveTo(12f, 2.5f)
                    curveTo(8.13f, 2.5f, 5.2f, 5.55f, 5.2f, 9.4f)
                    verticalLineTo(11.6f)
                    curveTo(5.2f, 12.65f, 4.78f, 13.66f, 4.08f, 14.44f)
                    lineTo(3.45f, 15.14f)
                    curveTo(2.74f, 15.93f, 3.16f, 17.2f, 4.21f, 17.42f)
                    curveTo(9.35f, 18.48f, 14.65f, 18.48f, 19.79f, 17.42f)
                    curveTo(20.84f, 17.2f, 21.26f, 15.93f, 20.55f, 15.14f)
                    lineTo(19.92f, 14.44f)
                    curveTo(19.22f, 13.66f, 18.8f, 12.65f, 18.8f, 11.6f)
                    verticalLineTo(9.4f)
                    curveTo(18.8f, 5.55f, 15.87f, 2.5f, 12f, 2.5f)
                    close()
                }
            },
            primary = solarLayer("solar_bell_pri") {
                path(fill = FillWhite) {
                    moveTo(9.1f, 19.2f)
                    curveTo(9.66f, 20.75f, 10.76f, 21.75f, 12f, 21.75f)
                    curveTo(13.24f, 21.75f, 14.34f, 20.75f, 14.9f, 19.2f)
                    curveTo(12.98f, 19.45f, 11.02f, 19.45f, 9.1f, 19.2f)
                    close()
                }
                path(
                    stroke = FillWhite,
                    strokeLineWidth = 2f,
                    strokeLineCap = StrokeCap.Round,
                ) {
                    moveTo(12f, 6.5f)
                    verticalLineTo(10.2f)
                }
            },
        )
    }

    /** Solar Fire — Bold Duotone */
    val Fire: SolarDuotoneVector by lazy {
        SolarDuotoneVector(
            secondary = solarLayer("solar_fire_sec") {
                path(fill = FillWhite) {
                    moveTo(12.6f, 2.2f)
                    curveTo(12.6f, 2.2f, 18.8f, 5.9f, 18.8f, 13.2f)
                    curveTo(18.8f, 17.95f, 15.65f, 21.6f, 11.9f, 21.6f)
                    curveTo(7.85f, 21.6f, 5.1f, 18.3f, 5.1f, 14.1f)
                    curveTo(5.1f, 11.2f, 6.6f, 8.7f, 8.3f, 7.1f)
                    curveTo(8.3f, 8.8f, 9.3f, 9.8f, 9.9f, 9.8f)
                    curveTo(9.3f, 6.7f, 10.9f, 3.8f, 12.6f, 2.2f)
                    close()
                }
            },
            primary = solarLayer("solar_fire_pri") {
                path(fill = FillWhite) {
                    moveTo(12.2f, 11.6f)
                    curveTo(13.8f, 13.1f, 15f, 14.7f, 15f, 16.9f)
                    curveTo(15f, 18.95f, 13.6f, 20.5f, 11.95f, 20.5f)
                    curveTo(10.15f, 20.5f, 8.9f, 19.05f, 8.9f, 17.2f)
                    curveTo(8.9f, 15.1f, 10.5f, 13.2f, 12.2f, 11.6f)
                    close()
                }
            },
        )
    }

    /** Solar Check Read (Double Check) — Bold Duotone */
    val CheckRead: SolarDuotoneVector by lazy {
        SolarDuotoneVector(
            secondary = solarLayer("solar_check_sec") {
                path(
                    stroke = FillWhite,
                    strokeLineWidth = 2.3f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                ) {
                    moveTo(11.2f, 15.4f)
                    lineTo(12.8f, 17f)
                    lineTo(20.6f, 7.6f)
                }
            },
            primary = solarLayer("solar_check_pri") {
                path(
                    stroke = FillWhite,
                    strokeLineWidth = 2.3f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                ) {
                    moveTo(3.6f, 12.8f)
                    lineTo(7.4f, 16.8f)
                    lineTo(15.2f, 7.6f)
                }
            },
        )
    }

    /** Solar Magnifer (Search) — Bold Duotone */
    val Search: SolarDuotoneVector by lazy {
        SolarDuotoneVector(
            secondary = solarLayer("solar_search_sec") {
                path(fill = FillWhite) {
                    moveTo(11f, 2.5f)
                    curveTo(15.69f, 2.5f, 19.5f, 6.31f, 19.5f, 11f)
                    curveTo(19.5f, 15.69f, 15.69f, 19.5f, 11f, 19.5f)
                    curveTo(6.31f, 19.5f, 2.5f, 15.69f, 2.5f, 11f)
                    curveTo(2.5f, 6.31f, 6.31f, 2.5f, 11f, 2.5f)
                    close()
                }
            },
            primary = solarLayer("solar_search_pri") {
                path(
                    stroke = FillWhite,
                    strokeLineWidth = 2.4f,
                    strokeLineCap = StrokeCap.Round,
                ) {
                    moveTo(17.8f, 17.8f)
                    lineTo(21.2f, 21.2f)
                }
            },
        )
    }

    /** Solar Stars Minimalistic — Bold Duotone */
    val Stars: SolarDuotoneVector by lazy {
        SolarDuotoneVector(
            secondary = solarLayer("solar_stars_sec") {
                path(fill = FillWhite) {
                    moveTo(18.5f, 13.8f)
                    lineTo(19.35f, 16.15f)
                    lineTo(21.7f, 17f)
                    lineTo(19.35f, 17.85f)
                    lineTo(18.5f, 20.2f)
                    lineTo(17.65f, 17.85f)
                    lineTo(15.3f, 17f)
                    lineTo(17.65f, 16.15f)
                    close()
                }
            },
            primary = solarLayer("solar_stars_pri") {
                path(fill = FillWhite) {
                    moveTo(10.5f, 2.5f)
                    lineTo(12.3f, 7.7f)
                    lineTo(17.5f, 9.5f)
                    lineTo(12.3f, 11.3f)
                    lineTo(10.5f, 16.5f)
                    lineTo(8.7f, 11.3f)
                    lineTo(3.5f, 9.5f)
                    lineTo(8.7f, 7.7f)
                    close()
                }
            },
        )
    }

    /** Solar Play Circle — Bold Duotone */
    val PlayCircle: SolarDuotoneVector by lazy {
        SolarDuotoneVector(
            secondary = solarLayer("solar_play_sec") {
                path(fill = FillWhite) {
                    moveTo(12f, 2f)
                    curveTo(17.52f, 2f, 22f, 6.48f, 22f, 12f)
                    curveTo(22f, 17.52f, 17.52f, 22f, 12f, 22f)
                    curveTo(6.48f, 22f, 2f, 17.52f, 2f, 12f)
                    curveTo(2f, 6.48f, 6.48f, 2f, 12f, 2f)
                    close()
                }
            },
            primary = solarLayer("solar_play_pri") {
                path(fill = FillWhite) {
                    moveTo(10f, 8.9f)
                    curveTo(10f, 8.05f, 10.92f, 7.52f, 11.65f, 7.95f)
                    lineTo(16.45f, 10.85f)
                    curveTo(17.16f, 11.28f, 17.16f, 12.32f, 16.45f, 12.75f)
                    lineTo(11.65f, 15.65f)
                    curveTo(10.92f, 16.08f, 10f, 15.55f, 10f, 14.7f)
                    close()
                }
            },
        )
    }

    /** Solar Add Circle — Bold Duotone */
    val AddCircle: SolarDuotoneVector by lazy {
        SolarDuotoneVector(
            secondary = solarLayer("solar_add_sec") {
                path(fill = FillWhite) {
                    moveTo(12f, 2f)
                    curveTo(17.52f, 2f, 22f, 6.48f, 22f, 12f)
                    curveTo(22f, 17.52f, 17.52f, 22f, 12f, 22f)
                    curveTo(6.48f, 22f, 2f, 17.52f, 2f, 12f)
                    curveTo(2f, 6.48f, 6.48f, 2f, 12f, 2f)
                    close()
                }
            },
            primary = solarLayer("solar_add_pri") {
                path(
                    stroke = FillWhite,
                    strokeLineWidth = 2.2f,
                    strokeLineCap = StrokeCap.Round,
                ) {
                    moveTo(12f, 8f)
                    verticalLineTo(16f)
                    moveTo(8f, 12f)
                    horizontalLineTo(16f)
                }
            },
        )
    }

    /** Solar Pen New Square — Bold Duotone */
    val Edit: SolarDuotoneVector by lazy {
        SolarDuotoneVector(
            secondary = solarLayer("solar_edit_sec") {
                path(fill = FillWhite) {
                    moveTo(6.5f, 3f)
                    horizontalLineTo(14.5f)
                    curveTo(18.5f, 3f, 21f, 5.5f, 21f, 9.5f)
                    verticalLineTo(14.5f)
                    curveTo(21f, 18.5f, 18.5f, 21f, 14.5f, 21f)
                    horizontalLineTo(9.5f)
                    curveTo(5.5f, 21f, 3f, 18.5f, 3f, 14.5f)
                    verticalLineTo(9.5f)
                    curveTo(3f, 5.5f, 5.5f, 3f, 6.5f, 3f)
                    close()
                }
            },
            primary = solarLayer("solar_edit_pri") {
                path(
                    stroke = FillWhite,
                    strokeLineWidth = 2.1f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                ) {
                    moveTo(15.2f, 8.8f)
                    lineTo(9.4f, 14.6f)
                    lineTo(8.5f, 16.5f)
                    lineTo(10.4f, 15.6f)
                    lineTo(16.2f, 9.8f)
                    close()
                }
            },
        )
    }

    /** Solar Trash Bin Minimalistic — Bold Duotone */
    val Trash: SolarDuotoneVector by lazy {
        SolarDuotoneVector(
            secondary = solarLayer("solar_trash_sec") {
                path(fill = FillWhite) {
                    moveTo(5.2f, 8.2f)
                    horizontalLineTo(18.8f)
                    lineTo(17.9f, 18.3f)
                    curveTo(17.75f, 20.1f, 16.25f, 21.5f, 14.45f, 21.5f)
                    horizontalLineTo(9.55f)
                    curveTo(7.75f, 21.5f, 6.25f, 20.1f, 6.1f, 18.3f)
                    close()
                }
            },
            primary = solarLayer("solar_trash_pri") {
                path(
                    stroke = FillWhite,
                    strokeLineWidth = 2.1f,
                    strokeLineCap = StrokeCap.Round,
                ) {
                    moveTo(4f, 6.5f)
                    horizontalLineTo(20f)
                    moveTo(9.2f, 3.8f)
                    horizontalLineTo(14.8f)
                    moveTo(10f, 11.8f)
                    verticalLineTo(17.2f)
                    moveTo(14f, 11.8f)
                    verticalLineTo(17.2f)
                }
            },
        )
    }

    /** Solar Arrow Right — Bold Duotone */
    val ArrowRight: SolarDuotoneVector by lazy {
        SolarDuotoneVector(
            secondary = solarLayer("solar_arrow_sec") {
                path(
                    stroke = FillWhite,
                    strokeLineWidth = 2.2f,
                    strokeLineCap = StrokeCap.Round,
                ) {
                    moveTo(4.5f, 12f)
                    horizontalLineTo(18.5f)
                }
            },
            primary = solarLayer("solar_arrow_pri") {
                path(
                    stroke = FillWhite,
                    strokeLineWidth = 2.3f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                ) {
                    moveTo(13.5f, 6.5f)
                    lineTo(19f, 12f)
                    lineTo(13.5f, 17.5f)
                }
            },
        )
    }

    /** Solar Stopwatch — Bold Duotone */
    val Stopwatch: SolarDuotoneVector by lazy {
        SolarDuotoneVector(
            secondary = solarLayer("solar_stopwatch_sec") {
                path(fill = FillWhite) {
                    moveTo(12f, 5.2f)
                    curveTo(16.64f, 5.2f, 20.4f, 8.96f, 20.4f, 13.6f)
                    curveTo(20.4f, 18.24f, 16.64f, 22f, 12f, 22f)
                    curveTo(7.36f, 22f, 3.6f, 18.24f, 3.6f, 13.6f)
                    curveTo(3.6f, 8.96f, 7.36f, 5.2f, 12f, 5.2f)
                    close()
                }
            },
            primary = solarLayer("solar_stopwatch_pri") {
                path(
                    stroke = FillWhite,
                    strokeLineWidth = 2.2f,
                    strokeLineCap = StrokeCap.Round,
                ) {
                    moveTo(9.5f, 2.5f)
                    horizontalLineTo(14.5f)
                    moveTo(12f, 9.2f)
                    verticalLineTo(13.6f)
                    lineTo(14.8f, 15.2f)
                }
            },
        )
    }

    /** Solar Chart Square — Bold Duotone */
    val Chart: SolarDuotoneVector by lazy {
        SolarDuotoneVector(
            secondary = solarLayer("solar_chart_sec") {
                path(fill = FillWhite) {
                    moveTo(7f, 2.5f)
                    horizontalLineTo(17f)
                    curveTo(19.76f, 2.5f, 21.5f, 4.24f, 21.5f, 7f)
                    verticalLineTo(17f)
                    curveTo(21.5f, 19.76f, 19.76f, 21.5f, 17f, 21.5f)
                    horizontalLineTo(7f)
                    curveTo(4.24f, 21.5f, 2.5f, 19.76f, 2.5f, 17f)
                    verticalLineTo(7f)
                    curveTo(2.5f, 4.24f, 4.24f, 2.5f, 7f, 2.5f)
                    close()
                }
            },
            primary = solarLayer("solar_chart_pri") {
                path(
                    stroke = FillWhite,
                    strokeLineWidth = 2.3f,
                    strokeLineCap = StrokeCap.Round,
                ) {
                    moveTo(8f, 16.5f)
                    verticalLineTo(12.5f)
                    moveTo(12f, 16.5f)
                    verticalLineTo(7.5f)
                    moveTo(16f, 16.5f)
                    verticalLineTo(10.5f)
                }
            },
        )
    }

    /** Solar Scale / Body Metrics — Bold Duotone */
    val Scale: SolarDuotoneVector by lazy {
        SolarDuotoneVector(
            secondary = solarLayer("solar_scale_sec") {
                path(fill = FillWhite) {
                    moveTo(6.5f, 3f)
                    horizontalLineTo(17.5f)
                    curveTo(19.99f, 3f, 21.5f, 4.51f, 21.5f, 7f)
                    verticalLineTo(17f)
                    curveTo(21.5f, 19.49f, 19.99f, 21f, 17.5f, 21f)
                    horizontalLineTo(6.5f)
                    curveTo(4.01f, 21f, 2.5f, 19.49f, 2.5f, 17f)
                    verticalLineTo(7f)
                    curveTo(2.5f, 4.51f, 4.01f, 3f, 6.5f, 3f)
                    close()
                }
            },
            primary = solarLayer("solar_scale_pri") {
                path(
                    stroke = FillWhite,
                    strokeLineWidth = 2.1f,
                    strokeLineCap = StrokeCap.Round,
                ) {
                    moveTo(7.5f, 9.5f)
                    curveTo(8.8f, 7.6f, 10.3f, 6.8f, 12f, 6.8f)
                    curveTo(13.7f, 6.8f, 15.2f, 7.6f, 16.5f, 9.5f)
                    moveTo(12f, 11.2f)
                    lineTo(13.8f, 8.3f)
                }
            },
        )
    }

    /** Solar Bolt — Bold Duotone */
    val Bolt: SolarDuotoneVector by lazy {
        SolarDuotoneVector(
            secondary = solarLayer("solar_bolt_sec") {
                path(fill = FillWhite, pathFillType = PathFillType.NonZero) {
                    moveTo(12f, 2f)
                    curveTo(17.52f, 2f, 22f, 6.48f, 22f, 12f)
                    curveTo(22f, 17.52f, 17.52f, 22f, 12f, 22f)
                    curveTo(6.48f, 22f, 2f, 17.52f, 2f, 12f)
                    curveTo(2f, 6.48f, 6.48f, 2f, 12f, 2f)
                    close()
                }
            },
            primary = solarLayer("solar_bolt_pri") {
                path(fill = FillWhite) {
                    moveTo(13.1f, 6.2f)
                    lineTo(8.2f, 12.6f)
                    horizontalLineTo(11.6f)
                    lineTo(10.9f, 17.8f)
                    lineTo(15.8f, 11.4f)
                    horizontalLineTo(12.4f)
                    close()
                }
            },
        )
    }

    /** Solar Body Anatomy / Scan — Bold Duotone */
    val Anatomy: SolarDuotoneVector by lazy {
        SolarDuotoneVector(
            secondary = solarLayer("solar_anatomy_sec") {
                // Torso & legs silhouette
                path(fill = FillWhite) {
                    moveTo(9.2f, 8.2f)
                    horizontalLineTo(14.8f)
                    curveTo(15.7f, 8.2f, 16.4f, 8.9f, 16.4f, 9.8f)
                    lineTo(15.5f, 15.2f)
                    lineTo(16.2f, 20.6f)
                    curveTo(16.3f, 21.4f, 15.6f, 22f, 14.8f, 22f)
                    curveTo(14.1f, 22f, 13.5f, 21.5f, 13.4f, 20.8f)
                    lineTo(12.6f, 16.2f)
                    horizontalLineTo(11.4f)
                    lineTo(10.6f, 20.8f)
                    curveTo(10.5f, 21.5f, 9.9f, 22f, 9.2f, 22f)
                    curveTo(8.4f, 22f, 7.7f, 21.4f, 7.8f, 20.6f)
                    lineTo(8.5f, 15.2f)
                    lineTo(7.6f, 9.8f)
                    curveTo(7.6f, 8.9f, 8.3f, 8.2f, 9.2f, 8.2f)
                    close()
                }
            },
            primary = solarLayer("solar_anatomy_pri") {
                // Head
                path(fill = FillWhite) {
                    moveTo(12f, 2.2f)
                    curveTo(13.45f, 2.2f, 14.6f, 3.35f, 14.6f, 4.8f)
                    curveTo(14.6f, 6.25f, 13.45f, 7.4f, 12f, 7.4f)
                    curveTo(10.55f, 7.4f, 9.4f, 6.25f, 9.4f, 4.8f)
                    curveTo(9.4f, 3.35f, 10.55f, 2.2f, 12f, 2.2f)
                    close()
                }
                // Outstretched athletic arms
                path(
                    stroke = FillWhite,
                    strokeLineWidth = 2.3f,
                    strokeLineCap = StrokeCap.Round,
                ) {
                    moveTo(4.2f, 9.8f)
                    curveTo(6.8f, 8.6f, 9.4f, 8.3f, 12f, 8.3f)
                    curveTo(14.6f, 8.3f, 17.2f, 8.6f, 19.8f, 9.8f)
                }
            },
        )
    }
}
