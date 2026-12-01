/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder.ui.compose.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.freeyourgadget.weightrecorder.ui.compose.theme.LocalWeightAccents
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Spring-damped 240° precision weighing dial with integrated centered weight readout
 * (avoids duplicate inner+outer weight text clutter).
 */
@Composable
fun WeightGaugeCanvas(
    weightKg: Double,
    maximum: Int,
    stable: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val accents = LocalWeightAccents.current
    val animatedWeight by animateFloatAsState(
        targetValue = weightKg.toFloat().coerceAtLeast(0f),
        animationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "gaugeWeight",
    )

    val overflow = animatedWeight > maximum
    val activeAccent = when {
        overflow -> accents.danger
        stable -> accents.success
        else -> colors.primary
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.18f),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.56f
            val radius = minOf(size.width * 0.42f, size.height * 0.49f)
            val arcTopLeft = Offset(cx - radius, cy - radius)
            val arcSize = Size(radius * 2f, radius * 2f)
            val fraction = (animatedWeight / maximum.toFloat()).coerceIn(0f, 1f)

            // Subtle outer glow when stable locked
            if (stable && !overflow) {
                drawArc(
                    color = activeAccent.copy(alpha = 0.14f),
                    startAngle = 150f,
                    sweepAngle = fraction * 240f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 22.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            // Track arc
            drawArc(
                color = colors.secondaryContainer,
                startAngle = 150f,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Round),
            )

            // Active progress arc
            if (fraction > 0f) {
                drawArc(
                    color = activeAccent,
                    startAngle = 150f,
                    sweepAngle = fraction * 240f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            // Precision ticks
            val divisions = if (maximum == 110) 55 else 50
            val tickLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colors.onSurfaceVariantSummary.toArgb()
                textSize = 10.sp.toPx()
                textAlign = Paint.Align.CENTER
                typeface = Typeface.DEFAULT
            }

            for (i in 0..divisions) {
                val rad = Math.toRadians(150.0 + 240.0 * i / divisions)
                val major = i % 10 == 0 || i == divisions
                val medium = i % 5 == 0
                val outer = radius - 14.dp.toPx()
                val inner = outer - when {
                    major -> 10.dp.toPx()
                    medium -> 7.dp.toPx()
                    else -> 4.dp.toPx()
                }
                drawLine(
                    color = if (major) colors.onSurfaceVariantSummary else colors.dividerLine,
                    start = Offset(cx + (cos(rad) * inner).toFloat(), cy + (sin(rad) * inner).toFloat()),
                    end = Offset(cx + (cos(rad) * outer).toFloat(), cy + (sin(rad) * outer).toFloat()),
                    strokeWidth = (if (major) 1.6f else 1f).dp.toPx(),
                )
                if (major) {
                    val labelRadius = inner - 13.dp.toPx()
                    val label = (maximum * i.toFloat() / divisions).roundToInt().toString()
                    drawIntoCanvas { canvas ->
                        canvas.nativeCanvas.drawText(
                            label,
                            cx + (cos(rad) * labelRadius).toFloat(),
                            cy + (sin(rad) * labelRadius).toFloat() - (tickLabelPaint.ascent() + tickLabelPaint.descent()) / 2f,
                            tickLabelPaint,
                        )
                    }
                }
            }

            // Short peripheral indicator pointer near outer ring so center readout stays completely unobstructed!
            val needleRad = Math.toRadians(150.0 + fraction * 240.0)
            val pointerOuter = radius + 2.dp.toPx()
            val pointerInner = radius - 18.dp.toPx()
            drawLine(
                color = activeAccent,
                start = Offset(cx + (cos(needleRad) * pointerInner).toFloat(), cy + (sin(needleRad) * pointerInner).toFloat()),
                end = Offset(cx + (cos(needleRad) * pointerOuter).toFloat(), cy + (sin(needleRad) * pointerOuter).toFloat()),
                strokeWidth = 3.5.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = colors.surfaceContainer,
                radius = 4.dp.toPx(),
                center = Offset(cx + (cos(needleRad) * radius).toFloat(), cy + (sin(needleRad) * radius).toFloat()),
            )
        }

        Column(
            modifier = Modifier.padding(top = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SplitWeightReadout(
                formattedWeight = String.format(Locale.US, "%.2f", animatedWeight),
                mainSize = 54.sp,
                unitSize = 17.sp,
                textColor = if (overflow) accents.danger else colors.onSurface,
                mutedColor = colors.onSurfaceVariantSummary,
            )
            Text(
                text = "量程 0 – $maximum kg",
                fontSize = 12.sp,
                color = colors.onSurfaceVariantSummary,
            )
        }
    }
}
