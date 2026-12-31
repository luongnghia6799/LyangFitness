package com.lyang.fitness.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.lyang.fitness.ui.theme.CoralPrimary

enum class BackdropStyle {
    DASHBOARD,
    ANATOMY,
    LIBRARY,
    NUTRITION,
    HISTORY,
    BODY,
    ACTIVE_WORKOUT,
    AI_COACH,
    SETTINGS,
}

/**
 * Transparent minimal line-art & ambient glow backdrop unique to each screen.
 * Cached with [drawWithCache] so zero objects are allocated during 120fps scrolling.
 */
@Composable
fun TransparentScreenBackdrop(
    style: BackdropStyle,
    modifier: Modifier = Modifier,
) {
    val ink = MaterialTheme.colorScheme.onBackground
    val accent = CoralPrimary

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val w = size.width
                val h = size.height
                val accentLine = accent.copy(alpha = 0.085f)
                val accentSoft = accent.copy(alpha = 0.045f)
                val inkLine = ink.copy(alpha = 0.04f)
                val strokeThin = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val strokeBold = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

                val topGlow = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.065f), Color.Transparent),
                    center = Offset(w * 0.88f, h * 0.08f),
                    radius = w * 0.65f,
                )

                val customPath = Path().apply {
                    when (style) {
                        BackdropStyle.DASHBOARD -> {
                            // Flowing minimal athletic speed ribbons top-right
                            moveTo(w * 0.35f, h * 0.06f)
                            cubicTo(w * 0.62f, h * 0.02f, w * 0.78f, h * 0.14f, w * 1.06f, h * 0.09f)
                            moveTo(w * 0.48f, h * 0.11f)
                            cubicTo(w * 0.70f, h * 0.07f, w * 0.84f, h * 0.18f, w * 1.06f, h * 0.14f)
                        }

                        BackdropStyle.ANATOMY -> {
                            // Vitruvian minimal anatomical crosshair
                            moveTo(w * 0.5f, h * 0.12f)
                            lineTo(w * 0.5f, h * 0.56f)
                            moveTo(w * 0.12f, h * 0.34f)
                            lineTo(w * 0.88f, h * 0.34f)
                        }

                        BackdropStyle.LIBRARY -> {
                            // Minimal kinetic arc sweeping behind top-right
                            moveTo(w * 0.54f, h * 0.02f)
                            cubicTo(w * 0.68f, h * 0.12f, w * 0.86f, h * 0.16f, w * 1.05f, h * 0.12f)
                        }

                        BackdropStyle.HISTORY -> {
                            // Ascending minimal progress wave line
                            moveTo(w * 0.05f, h * 0.17f)
                            cubicTo(w * 0.25f, h * 0.16f, w * 0.38f, h * 0.11f, w * 0.55f, h * 0.12f)
                            cubicTo(w * 0.74f, h * 0.13f, w * 0.85f, h * 0.05f, w * 1.04f, h * 0.03f)
                        }

                        BackdropStyle.BODY -> {
                            // Flowing contour wave
                            moveTo(-w * 0.05f, h * 0.52f)
                            cubicTo(w * 0.28f, h * 0.47f, w * 0.68f, h * 0.58f, w * 1.05f, h * 0.51f)
                        }

                        BackdropStyle.ACTIVE_WORKOUT -> {
                            // Dynamic lightning / pulse energy line
                            moveTo(w * 0.66f, h * 0.03f)
                            lineTo(w * 0.75f, h * 0.03f)
                            lineTo(w * 0.70f, h * 0.10f)
                            lineTo(w * 0.82f, h * 0.10f)
                            lineTo(w * 0.67f, h * 0.20f)
                        }

                        BackdropStyle.NUTRITION -> {
                            // Smooth organic nutrition arc
                            moveTo(w * 0.58f, h * 0.02f)
                            cubicTo(w * 0.74f, h * 0.10f, w * 0.86f, h * 0.05f, w * 1.05f, h * 0.15f)
                        }

                        BackdropStyle.AI_COACH -> {
                            // Subtle neural constellation curve
                            moveTo(w * 0.42f, h * 0.04f)
                            cubicTo(w * 0.64f, h * 0.14f, w * 0.78f, h * 0.06f, w * 1.04f, h * 0.16f)
                        }

                        BackdropStyle.SETTINGS -> {
                            // Minimal architectural horizon arc
                            moveTo(-w * 0.04f, h * 0.16f)
                            cubicTo(w * 0.32f, h * 0.08f, w * 0.68f, h * 0.18f, w * 1.04f, h * 0.10f)
                        }
                    }
                }

                onDrawBehind {
                    drawRect(brush = topGlow)

                    when (style) {
                        BackdropStyle.DASHBOARD -> {
                            drawCircle(color = accentSoft, radius = w * 0.36f, center = Offset(w * 0.94f, h * 0.07f))
                            drawCircle(color = accentLine, radius = w * 0.24f, center = Offset(w * 0.94f, h * 0.07f), style = strokeThin)
                            drawPath(path = customPath, color = accentLine, style = strokeBold)
                        }

                        BackdropStyle.ANATOMY -> {
                            val center = Offset(w * 0.5f, h * 0.34f)
                            drawCircle(color = inkLine, radius = w * 0.39f, center = center, style = strokeThin)
                            drawCircle(color = accentLine, radius = w * 0.27f, center = center, style = strokeThin)
                            drawPath(path = customPath, color = inkLine, style = strokeThin)
                        }

                        BackdropStyle.LIBRARY -> {
                            // Minimal geometric dumbbell line-art watermark at top-right
                            val cx = w * 0.88f
                            val cy = h * 0.08f
                            drawRoundRect(
                                color = accentLine,
                                topLeft = Offset(cx - 46.dp.toPx(), cy - 18.dp.toPx()),
                                size = Size(16.dp.toPx(), 36.dp.toPx()),
                                cornerRadius = CornerRadius(6.dp.toPx()),
                                style = strokeThin,
                            )
                            drawRoundRect(
                                color = accentLine,
                                topLeft = Offset(cx + 30.dp.toPx(), cy - 18.dp.toPx()),
                                size = Size(16.dp.toPx(), 36.dp.toPx()),
                                cornerRadius = CornerRadius(6.dp.toPx()),
                                style = strokeThin,
                            )
                            drawLine(
                                color = accentLine,
                                start = Offset(cx - 30.dp.toPx(), cy),
                                end = Offset(cx + 30.dp.toPx(), cy),
                                strokeWidth = 3.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                            drawPath(path = customPath, color = inkLine, style = strokeThin)
                        }

                        BackdropStyle.HISTORY -> {
                            drawPath(path = customPath, color = accentLine, style = strokeBold)
                            drawCircle(color = accentLine, radius = 5.dp.toPx(), center = Offset(w * 0.55f, h * 0.12f))
                            drawCircle(color = accentSoft, radius = w * 0.3f, center = Offset(w * 0.96f, h * 0.06f))
                        }

                        BackdropStyle.BODY -> {
                            drawPath(path = customPath, color = accentLine, style = strokeThin)
                            drawCircle(color = inkLine, radius = w * 0.34f, center = Offset(w * 0.96f, h * 0.72f), style = strokeThin)
                        }

                        BackdropStyle.ACTIVE_WORKOUT -> {
                            drawCircle(color = accentSoft, radius = w * 0.32f, center = Offset(w * 0.92f, h * 0.08f))
                            drawPath(path = customPath, color = accentLine, style = strokeBold)
                        }

                        BackdropStyle.NUTRITION -> {
                            drawCircle(color = accentSoft, radius = w * 0.34f, center = Offset(w * 0.90f, h * 0.06f))
                            drawCircle(color = inkLine, radius = w * 0.22f, center = Offset(w * 0.90f, h * 0.06f), style = strokeThin)
                            drawPath(path = customPath, color = accentLine, style = strokeThin)
                        }

                        BackdropStyle.AI_COACH -> {
                            drawCircle(color = accentSoft, radius = w * 0.36f, center = Offset(w * 0.88f, h * 0.09f))
                            drawCircle(color = accentLine, radius = 6.dp.toPx(), center = Offset(w * 0.72f, h * 0.08f))
                            drawCircle(color = accentLine, radius = 4.dp.toPx(), center = Offset(w * 0.84f, h * 0.14f))
                            drawPath(path = customPath, color = inkLine, style = strokeThin)
                        }

                        BackdropStyle.SETTINGS -> {
                            drawCircle(color = accentSoft, radius = w * 0.30f, center = Offset(w * 0.94f, h * 0.08f))
                            drawPath(path = customPath, color = accentLine, style = strokeThin)
                        }
                    }
                }
            },
    )
}
