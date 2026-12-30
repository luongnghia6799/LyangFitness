package com.lyang.fitness.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyang.fitness.R
import com.lyang.fitness.ui.theme.CoralPrimary
import com.lyang.fitness.ui.theme.SolarOrangeLight

private val PreloadBgBrush = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF0B0E15),
        Color(0xFF11141E),
        Color(0xFF0D0F16),
    )
)

@Composable
fun LyangPreloadOverlay(
    visible: Boolean,
    statusText: String = "Đang chuẩn bị thư viện 3D...",
) {
    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(tween(380, easing = FastOutSlowInEasing)) +
            scaleOut(tween(380, easing = FastOutSlowInEasing), targetScale = 1.05f),
    ) {
        val infinite = rememberInfiniteTransition(label = "preloadAnim")
        val outerAngle by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(6500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "outerRing",
        )
        val innerAngle by infinite.animateFloat(
            initialValue = 360f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(4200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "innerRing",
        )
        val logoPulse by infinite.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.03f,
            animationSpec = infiniteRepeatable(
                animation = tween(1100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "logoPulse",
        )
        val barSweep by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "barSweep",
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PreloadBgBrush)
                .navigationBarsPadding(),
        ) {
            // Centerpiece animated kinetic rings + logo + brand wordmark
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier.size(184.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        // Soft solar aura glow
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    CoralPrimary.copy(alpha = 0.30f),
                                    CoralPrimary.copy(alpha = 0.06f),
                                    Color.Transparent,
                                ),
                                center = c,
                                radius = size.minDimension * 0.56f,
                            ),
                            radius = size.minDimension * 0.56f,
                            center = c,
                        )

                        // Outer rotating kinetic arc
                        rotate(outerAngle, pivot = c) {
                            val r = size.minDimension * 0.45f
                            drawArc(
                                color = CoralPrimary.copy(alpha = 0.65f),
                                startAngle = -35f,
                                sweepAngle = 95f,
                                useCenter = false,
                                topLeft = Offset(c.x - r, c.y - r),
                                size = Size(r * 2f, r * 2f),
                                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                            )
                            drawArc(
                                color = Color.White.copy(alpha = 0.16f),
                                startAngle = 145f,
                                sweepAngle = 80f,
                                useCenter = false,
                                topLeft = Offset(c.x - r, c.y - r),
                                size = Size(r * 2f, r * 2f),
                                style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round),
                            )
                        }

                        // Inner counter-rotating orbit arc
                        rotate(innerAngle, pivot = c) {
                            val r = size.minDimension * 0.36f
                            drawArc(
                                color = SolarOrangeLight.copy(alpha = 0.45f),
                                startAngle = 60f,
                                sweepAngle = 110f,
                                useCenter = false,
                                topLeft = Offset(c.x - r, c.y - r),
                                size = Size(r * 2f, r * 2f),
                                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round),
                            )
                        }
                    }

                    // Breathing Logo mark
                    Image(
                        painter = painterResource(id = R.drawable.app_logo),
                        contentDescription = "LyangFitness",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(92.dp)
                            .graphicsLayer {
                                scaleX = logoPulse
                                scaleY = logoPulse
                            }
                            .clip(RoundedCornerShape(26.dp))
                            .border(
                                width = 1.5.dp,
                                color = CoralPrimary.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(26.dp),
                            ),
                    )
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "LYANG",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 3.sp,
                        color = Color.White,
                    )
                    Text(
                        text = "FITNESS",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = 3.sp,
                        color = CoralPrimary,
                    )
                }

                Spacer(Modifier.height(6.dp))

                Text(
                    text = "3D SMART WORKOUT STUDIO",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 2.2.sp,
                    color = Color.White.copy(alpha = 0.48f),
                )
            }

            // Minimal bottom glowing progress bar + status
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 44.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Canvas(
                    modifier = Modifier
                        .width(136.dp)
                        .height(4.dp),
                ) {
                    val corner = CornerRadius(size.height / 2f, size.height / 2f)
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.12f),
                        cornerRadius = corner,
                    )
                    val segW = size.width * 0.42f
                    val startX = (size.width - segW) * barSweep
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(SolarOrangeLight, CoralPrimary),
                            startX = startX,
                            endX = startX + segW,
                        ),
                        topLeft = Offset(startX, 0f),
                        size = Size(segW, size.height),
                        cornerRadius = corner,
                    )
                }

                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.55f),
                )
            }
        }
    }
}
