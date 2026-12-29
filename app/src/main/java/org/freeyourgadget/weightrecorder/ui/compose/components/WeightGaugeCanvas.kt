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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import org.freeyourgadget.weightrecorder.R
import org.freeyourgadget.weightrecorder.ui.compose.theme.SmartisanTheme
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun WeightGaugeCanvas(
    weightKg: Double,
    maximum: Int,
    stable: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = SmartisanTheme.colors
    val context = LocalContext.current
    val tickTypeface = remember(context) {
        runCatching { ResourcesCompat.getFont(context, R.font.smartisan_compact_regular) }.getOrNull()
            ?: Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }

    val animatedWeight by animateFloatAsState(
        targetValue = weightKg.toFloat().coerceAtLeast(0f),
        animationSpec = spring(
            dampingRatio = 0.86f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "gaugeWeight",
    )

    val overflow = animatedWeight > maximum
    val activeArcColor = if (overflow) colors.accentHammerRed else colors.accentPrimary
    val pointerColor = colors.accentHammerRed

    val dialCenterColor = if (colors.isDark) Color(0xFF202024) else Color(0xFFFCFBF9)
    val dialEdgeColor = if (colors.isDark) Color(0xFF151518) else Color(0xFFF0EEE8)
    val hubTopColor = if (colors.isDark) Color(0xFF45454C) else Color(0xFFFFFFFF)
    val hubBottomColor = if (colors.isDark) Color(0xFF26262B) else Color(0xFFDAD7D0)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.06f),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.50f
            val outerRadius = minOf(size.width, size.height) * 0.455f
            val trackRadius = outerRadius - 10.dp.toPx()
            val trackWidth = 6.dp.toPx()
            val trackTopLeft = Offset(cx - trackRadius, cy - trackRadius)
            val trackSize = Size(trackRadius * 2f, trackRadius * 2f)
            val fraction = (animatedWeight / maximum.toFloat()).coerceIn(0f, 1f)

            // 1. Strictly concentric full-circle precision dial face
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(dialCenterColor, dialEdgeColor),
                    center = Offset(cx, cy - outerRadius * 0.14f),
                    radius = outerRadius * 1.12f,
                ),
                radius = outerRadius,
                center = Offset(cx, cy),
            )
            // Outer concentric bezel ring
            drawCircle(
                color = colors.cardBorder,
                radius = outerRadius,
                center = Offset(cx, cy),
                style = Stroke(width = 0.75.dp.toPx()),
            )
            // Subtle inner specular highlight ring
            drawCircle(
                color = colors.innerHighlight,
                radius = outerRadius - 1.dp.toPx(),
                center = Offset(cx, cy),
                style = Stroke(width = 0.75.dp.toPx()),
            )

            // 2. Strictly concentric 240-degree recessed track (150..390 deg)
            drawArc(
                color = colors.cardBorder,
                startAngle = 150f,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = trackTopLeft,
                size = trackSize,
                style = Stroke(width = trackWidth + 1.dp.toPx(), cap = StrokeCap.Round),
            )
            drawArc(
                color = colors.recessed,
                startAngle = 150f,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = trackTopLeft,
                size = trackSize,
                style = Stroke(width = trackWidth, cap = StrokeCap.Round),
            )

            // 3. Active progress arc (Smartisan Blue, Hammer Red on overflow)
            if (fraction > 0f) {
                if (stable && !overflow) {
                    drawArc(
                        color = activeArcColor.copy(alpha = 0.12f),
                        startAngle = 150f,
                        sweepAngle = fraction * 240f,
                        useCenter = false,
                        topLeft = trackTopLeft,
                        size = trackSize,
                        style = Stroke(width = trackWidth + 6.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
                drawArc(
                    color = activeArcColor,
                    startAngle = 150f,
                    sweepAngle = fraction * 240f,
                    useCenter = false,
                    topLeft = trackTopLeft,
                    size = trackSize,
                    style = Stroke(width = trackWidth, cap = StrokeCap.Round),
                )
            }

            // 4. Concentric precision tick marks and Smartisan Compact numerals
            val divisions = if (maximum == 110) 55 else 50
            val tickLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colors.textTertiary.toArgb()
                textSize = 9.5.sp.toPx()
                textAlign = Paint.Align.CENTER
                typeface = tickTypeface
                fontFeatureSettings = "tnum"
            }

            val tickOuter = trackRadius - 7.5.dp.toPx()
            for (i in 0..divisions) {
                val rad = Math.toRadians(150.0 + 240.0 * i / divisions)
                val major = i % 10 == 0 || i == divisions
                val medium = i % 5 == 0
                val inner = tickOuter - when {
                    major -> 9.dp.toPx()
                    medium -> 5.5.dp.toPx()
                    else -> 3.5.dp.toPx()
                }
                val strokeW = when {
                    major -> 1.25.dp.toPx()
                    medium -> 0.85.dp.toPx()
                    else -> 0.65.dp.toPx()
                }
                drawLine(
                    color = if (major) colors.textSecondary else colors.hairline,
                    start = Offset(cx + (cos(rad) * inner).toFloat(), cy + (sin(rad) * inner).toFloat()),
                    end = Offset(cx + (cos(rad) * tickOuter).toFloat(), cy + (sin(rad) * tickOuter).toFloat()),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round,
                )
                if (major) {
                    val labelRadius = inner - 11.5.dp.toPx()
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

            // 5. Real tapered vermilion-red mechanical pointer pivoting from dial center (cx, cy)
            val needleRad = Math.toRadians(150.0 + fraction * 240.0)
            val cosA = cos(needleRad).toFloat()
            val sinA = sin(needleRad).toFloat()
            val perpX = -sinA
            val perpY = cosA

            val tipLen = tickOuter - 1.dp.toPx()
            val tailLen = 15.dp.toPx()
            val tailHalfW = 2.4.dp.toPx()
            val tipHalfW = 0.75.dp.toPx()

            fun buildNeedlePath(dx: Float, dy: Float): Path = Path().apply {
                val tailX = cx - cosA * tailLen + dx
                val tailY = cy - sinA * tailLen + dy
                val tipX = cx + cosA * tipLen + dx
                val tipY = cy + sinA * tipLen + dy
                moveTo(tailX + perpX * tailHalfW, tailY + perpY * tailHalfW)
                lineTo(tipX + perpX * tipHalfW, tipY + perpY * tipHalfW)
                lineTo(tipX - perpX * tipHalfW, tipY - perpY * tipHalfW)
                lineTo(tailX - perpX * tailHalfW, tailY - perpY * tailHalfW)
                close()
            }

            drawPath(
                path = buildNeedlePath(1.2.dp.toPx(), 1.8.dp.toPx()),
                color = Color(0x28000000),
            )
            drawPath(
                path = buildNeedlePath(0f, 0f),
                color = pointerColor,
            )

            // 6. Brushed-metal center pivot hub
            val hubRadius = 6.5.dp.toPx()
            drawCircle(
                color = Color(0x2E000000),
                radius = hubRadius + 0.8.dp.toPx(),
                center = Offset(cx, cy + 1.2.dp.toPx()),
            )
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(hubTopColor, hubBottomColor),
                    startY = cy - hubRadius,
                    endY = cy + hubRadius,
                ),
                radius = hubRadius,
                center = Offset(cx, cy),
            )
            drawCircle(
                color = colors.cardBorder,
                radius = hubRadius,
                center = Offset(cx, cy),
                style = Stroke(width = 0.75.dp.toPx()),
            )
            drawCircle(
                color = pointerColor,
                radius = 2.4.dp.toPx(),
                center = Offset(cx, cy),
            )
        }

        // Digital precision readout nestled in the clear lower 120-degree wedge below the pivot hub
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SplitWeightReadout(
                formattedWeight = String.format(Locale.US, "%.2f", animatedWeight),
                mainSize = 44.sp,
                unitSize = 14.sp,
                textColor = if (overflow) colors.accentHammerRed else colors.textPrimary,
                mutedColor = colors.textSecondary,
            )
            Spacer(Modifier.height(1.dp))
            SmartisanText(
                text = "量程 0 – $maximum kg",
                fontSize = 11.sp,
                fontFeatureSettings = "tnum",
                color = colors.textTertiary,
            )
        }
    }
}
