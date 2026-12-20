package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CopperDark
import com.example.ui.theme.CopperLight
import com.example.ui.theme.CopperMid
import com.example.ui.theme.PatooghColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-screen Iranian geometric tile / eslimi background pattern that adapts to Ghahvekhaneh & Yalda themes.
 */
@Composable
fun EslimiBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val palette = PatooghColors.current
    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        palette.backgroundDeep,
                        palette.background,
                        palette.backgroundDeep,
                    )
                )
            )
            // Soft ambient glow behind top samovar area
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.primary.copy(alpha = 0.14f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.16f),
                    radius = size.width * 0.65f,
                ),
                center = Offset(size.width * 0.5f, size.height * 0.16f),
                radius = size.width * 0.65f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.secondary.copy(alpha = 0.09f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.15f, size.height * 0.85f),
                    radius = size.width * 0.55f,
                ),
                center = Offset(size.width * 0.15f, size.height * 0.85f),
                radius = size.width * 0.55f,
            )

            // Repeating 8-pointed Persian star tile lattice
            val step = 76.dp.toPx()
            val starRadius = 22.dp.toPx()
            val lineColor = palette.patternTint.copy(alpha = 0.42f)
            val dotColor = palette.primary.copy(alpha = 0.13f)
            var y = step / 2f
            var row = 0
            while (y < size.height + step) {
                var x = if (row % 2 == 0) step / 2f else 0f
                while (x < size.width + step) {
                    drawEightPointStar(
                        center = Offset(x, y),
                        outerRadius = starRadius,
                        color = lineColor,
                    )
                    drawCircle(
                        color = dotColor,
                        radius = 2.2.dp.toPx(),
                        center = Offset(x, y),
                    )
                    x += step
                }
                y += step
                row++
            }
        }
        content()
    }
}

private fun DrawScope.drawEightPointStar(center: Offset, outerRadius: Float, color: Color) {
    val s = outerRadius * 1.15f
    val half = s / 2f
    val stroke = Stroke(width = 1.dp.toPx())
    drawRect(
        color = color,
        topLeft = Offset(center.x - half, center.y - half),
        size = Size(s, s),
        style = stroke,
    )
    rotate(degrees = 45f, pivot = center) {
        drawRect(
            color = color,
            topLeft = Offset(center.x - half, center.y - half),
            size = Size(s, s),
            style = stroke,
        )
    }
}

/**
 * Ornate animated Iranian brass samovar with curling steam and glowing hearth embers.
 */
@Composable
fun AnimatedSamovar(
    modifier: Modifier = Modifier,
) {
    val palette = PatooghColors.current
    val transition = rememberInfiniteTransition(label = "samovar_steam")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "steam_phase",
    )
    val emberPulse by transition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ember_pulse",
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f

        // Halo aura behind samovar
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.primary.copy(alpha = 0.24f * emberPulse),
                    palette.secondary.copy(alpha = 0.08f),
                    Color.Transparent,
                ),
                center = Offset(cx, h * 0.56f),
                radius = w * 0.48f,
            ),
            center = Offset(cx, h * 0.56f),
            radius = w * 0.48f,
        )

        // Subtle scalloped turquoise Persian frame circle
        val ringR = minOf(w, h) * 0.43f
        drawCircle(
            color = palette.secondary.copy(alpha = 0.35f),
            radius = ringR,
            center = Offset(cx, h * 0.57f),
            style = Stroke(width = 2.dp.toPx()),
        )
        drawCircle(
            color = palette.primary.copy(alpha = 0.45f),
            radius = ringR * 0.90f,
            center = Offset(cx, h * 0.57f),
            style = Stroke(width = 1.dp.toPx()),
        )

        // Animated curling steam rising from teapot spout & top
        val steamBaseY = h * 0.28f
        for (i in 0..2) {
            val offsetX = (i - 1) * w * 0.065f
            val localPhase = phase + i * 1.4f
            val steamPath = Path().apply {
                moveTo(cx + offsetX, steamBaseY)
                cubicTo(
                    cx + offsetX + sin(localPhase) * w * 0.06f,
                    steamBaseY - h * 0.09f,
                    cx + offsetX - sin(localPhase + 1.2f) * w * 0.07f,
                    steamBaseY - h * 0.17f,
                    cx + offsetX + sin(localPhase * 0.8f) * w * 0.04f,
                    steamBaseY - h * 0.25f,
                )
            }
            val alpha = (0.35f + 0.35f * ((sin(localPhase) + 1f) / 2f)).coerceIn(0.15f, 0.72f)
            drawPath(
                path = steamPath,
                color = palette.steamColor.copy(alpha = alpha),
                style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round),
            )
        }

        // Brass gradient
        val brassBrush = Brush.horizontalGradient(
            colors = listOf(CopperDark, CopperLight, CopperMid, CopperDark),
            startX = cx - w * 0.22f,
            endX = cx + w * 0.22f,
        )

        // Samovar pedestal base
        val basePath = Path().apply {
            moveTo(cx - w * 0.16f, h * 0.86f)
            lineTo(cx + w * 0.16f, h * 0.86f)
            lineTo(cx + w * 0.10f, h * 0.79f)
            lineTo(cx - w * 0.10f, h * 0.79f)
            close()
        }
        drawPath(basePath, brush = brassBrush)
        drawRoundRect(
            brush = brassBrush,
            topLeft = Offset(cx - w * 0.185f, h * 0.855f),
            size = Size(w * 0.37f, h * 0.045f),
            cornerRadius = CornerRadius(6.dp.toPx()),
        )

        // Glowing charcoal tray slit
        drawRoundRect(
            color = palette.danger.copy(alpha = 0.85f * emberPulse),
            topLeft = Offset(cx - w * 0.07f, h * 0.81f),
            size = Size(w * 0.14f, h * 0.024f),
            cornerRadius = CornerRadius(4.dp.toPx()),
        )

        // Curved ornate handles (ears)
        val handleStroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val leftHandle = Path().apply {
            moveTo(cx - w * 0.15f, h * 0.50f)
            cubicTo(
                cx - w * 0.30f, h * 0.44f,
                cx - w * 0.30f, h * 0.64f,
                cx - w * 0.14f, h * 0.64f,
            )
        }
        val rightHandle = Path().apply {
            moveTo(cx + w * 0.15f, h * 0.50f)
            cubicTo(
                cx + w * 0.30f, h * 0.44f,
                cx + w * 0.30f, h * 0.64f,
                cx + w * 0.14f, h * 0.64f,
            )
        }
        drawPath(leftHandle, color = CopperLight, style = handleStroke)
        drawPath(rightHandle, color = CopperLight, style = handleStroke)

        // Main samovar amphora body
        val bodyPath = Path().apply {
            moveTo(cx - w * 0.12f, h * 0.44f)
            cubicTo(
                cx - w * 0.24f, h * 0.52f,
                cx - w * 0.19f, h * 0.72f,
                cx - w * 0.09f, h * 0.79f,
            )
            lineTo(cx + w * 0.09f, h * 0.79f)
            cubicTo(
                cx + w * 0.19f, h * 0.72f,
                cx + w * 0.24f, h * 0.52f,
                cx + w * 0.12f, h * 0.44f,
            )
            close()
        }
        drawPath(bodyPath, brush = brassBrush)

        // Decorative ruby/turquoise diamond motif in center of samovar belly
        val diamond = Path().apply {
            moveTo(cx, h * 0.54f)
            lineTo(cx + w * 0.065f, h * 0.61f)
            lineTo(cx, h * 0.68f)
            lineTo(cx - w * 0.065f, h * 0.61f)
            close()
        }
        drawPath(
            diamond,
            color = if (palette.isYalda) palette.danger else palette.secondary
        )
        drawPath(
            diamond,
            color = CopperLight,
            style = Stroke(width = 1.6.dp.toPx()),
        )

        // Front faucet spout
        val spout = Path().apply {
            moveTo(cx + w * 0.02f, h * 0.72f)
            lineTo(cx + w * 0.11f, h * 0.72f)
            quadraticTo(cx + w * 0.16f, h * 0.72f, cx + w * 0.16f, h * 0.76f)
        }
        drawPath(spout, color = CopperLight, style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round))

        // Top lid / neck
        drawRoundRect(
            brush = brassBrush,
            topLeft = Offset(cx - w * 0.145f, h * 0.405f),
            size = Size(w * 0.29f, h * 0.045f),
            cornerRadius = CornerRadius(6.dp.toPx()),
        )

        // Little teapot (ghoori) perched proudly on top!
        drawOval(
            color = if (palette.isYalda) palette.danger else palette.secondary,
            topLeft = Offset(cx - w * 0.095f, h * 0.285f),
            size = Size(w * 0.19f, h * 0.13f),
        )
        drawOval(
            color = CopperLight.copy(alpha = 0.7f),
            topLeft = Offset(cx - w * 0.095f, h * 0.285f),
            size = Size(w * 0.19f, h * 0.13f),
            style = Stroke(width = 1.4.dp.toPx()),
        )
        // Teapot lid knob
        drawCircle(
            color = CopperLight,
            radius = 3.5.dp.toPx(),
            center = Offset(cx, h * 0.275f),
        )

        // Floating sparkles / Yalda pomegranate gems
        for (k in 0..4) {
            val ang = phase * 0.5f + k * (2 * PI.toFloat() / 5f)
            val rx = cx + cos(ang) * ringR * 0.96f
            val ry = h * 0.57f + sin(ang) * ringR * 0.96f
            drawCircle(
                color = if (palette.isYalda) {
                    if (k % 2 == 0) palette.dangerLight else palette.secondaryLight
                } else {
                    palette.primaryLight.copy(alpha = 0.75f)
                },
                radius = (2.2f + 1.2f * ((sin(phase + k) + 1f) / 2f)).dp.toPx(),
                center = Offset(rx, ry),
            )
        }
    }
}

/**
 * Animated semicircle Taarof-o-Meter gauge needle for crowd voting!
 */
@Composable
fun TaarofMeter(
    progress: Float, // 0f (left / player 2) .. 1f (right / player 1), 0.5f balanced
    modifier: Modifier = Modifier,
) {
    val palette = PatooghColors.current
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = 14.dp.toPx()
        val arcSize = Size(w - strokeWidth * 2, (h - strokeWidth) * 2)
        val topLeft = Offset(strokeWidth, strokeWidth * 0.6f)
        val rect = Rect(topLeft, arcSize)

        // Track arc gradient
        drawArc(
            brush = Brush.horizontalGradient(
                listOf(palette.secondary, palette.primary, palette.danger)
            ),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = rect.topLeft,
            size = rect.size,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )

        // Needle pointing from bottom-center
        val pivot = Offset(w / 2f, h - strokeWidth * 0.4f)
        val angleDeg = 180f + (progress.coerceIn(0f, 1f) * 180f)
        val rad = angleDeg * (PI / 180.0)
        val needleLen = minOf(w * 0.38f, h * 0.76f)
        val tip = Offset(
            x = pivot.x + (cos(rad) * needleLen).toFloat(),
            y = pivot.y + (sin(rad) * needleLen).toFloat(),
        )
        drawLine(
            color = palette.textPrimary,
            start = pivot,
            end = tip,
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = palette.primary,
            radius = 9.dp.toPx(),
            center = pivot,
        )
        drawCircle(
            color = palette.backgroundDeep,
            radius = 4.dp.toPx(),
            center = pivot,
        )
    }
}
