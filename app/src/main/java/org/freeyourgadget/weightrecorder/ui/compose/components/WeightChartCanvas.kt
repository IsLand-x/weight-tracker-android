/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder.ui.compose.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import org.freeyourgadget.weightrecorder.R
import org.freeyourgadget.weightrecorder.domain.ChartWindow
import org.freeyourgadget.weightrecorder.domain.WeighingPeriods
import org.freeyourgadget.weightrecorder.domain.WeightRecord
import org.freeyourgadget.weightrecorder.ui.compose.ChartSeriesFilter
import org.freeyourgadget.weightrecorder.ui.compose.theme.SmartisanTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WeightChartCanvas(
    records: List<WeightRecord>,
    periods: WeighingPeriods,
    periodDays: Int,
    windowEnd: Long,
    isAtToday: Boolean,
    seriesFilter: ChartSeriesFilter,
    selectedRecord: WeightRecord?,
    onSelectRecord: (WeightRecord?) -> Unit,
    onWindowEndChanged: (Long) -> Unit,
    onResetToToday: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SmartisanTheme.colors
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val axisTypeface = remember(context) {
        runCatching { ResourcesCompat.getFont(context, R.font.smartisan_compact_regular) }.getOrNull()
            ?: Typeface.DEFAULT
    }

    val windowStart = ChartWindow.start(windowEnd, periodDays)

    val visibleRecords = remember(records, windowStart, windowEnd, seriesFilter) {
        records.filter { r ->
            r.timeMillis in windowStart..windowEnd && when (seriesFilter) {
                ChartSeriesFilter.ALL -> true
                ChartSeriesFilter.MORNING -> periods.isMorning(r.timeMillis)
                ChartSeriesFilter.AFTERNOON -> !periods.isMorning(r.timeMillis)
            }
        }
    }

    val allWindowRecords = remember(records, windowStart, windowEnd) {
        records.filter { it.timeMillis in windowStart..windowEnd }
    }

    val rangeFmt = remember { SimpleDateFormat("yyyy.MM.dd", Locale.US) }
    val dayFmt = remember { SimpleDateFormat("MM.dd", Locale.US) }
    val monthFmt = remember { SimpleDateFormat("yy.MM", Locale.US) }

    val yBounds = remember(allWindowRecords) {
        if (allWindowRecords.isEmpty()) {
            0.0 to 100.0
        } else {
            var min = Double.MAX_VALUE
            var max = -Double.MAX_VALUE
            for (r in allWindowRecords) {
                if (r.weight < min) min = r.weight
                if (r.weight > max) max = r.weight
            }
            val pad = maxOf(0.45, (max - min) * 0.24)
            (min - pad) to (max + pad)
        }
    }

    val leftPx = with(density) { 40.dp.toPx() }
    val rightPadPx = with(density) { 10.dp.toPx() }
    val topPx = with(density) { 12.dp.toPx() }
    val bottomPadPx = with(density) { 24.dp.toPx() }
    val tapMaxDistSq = with(density) { val r = 44.dp.toPx(); r * r }

    fun findClosestRecord(touch: Offset, width: Int, height: Int): WeightRecord? {
        if (visibleRecords.isEmpty()) return null
        val chartW = (width - leftPx - rightPadPx).coerceAtLeast(1f)
        val chartH = (height - topPx - bottomPadPx).coerceAtLeast(1f)
        val span = (windowEnd - windowStart).coerceAtLeast(1L).toDouble()
        val ySpan = (yBounds.second - yBounds.first).coerceAtLeast(0.01)

        var best: WeightRecord? = null
        var bestDist = Float.MAX_VALUE
        for (r in visibleRecords) {
            val px = leftPx + ((r.timeMillis - windowStart) / span).toFloat() * chartW
            val py = (height - bottomPadPx) - ((r.weight - yBounds.first) / ySpan).toFloat() * chartH
            val dx = px - touch.x
            val dy = (py - touch.y) * 0.45f
            val dist = dx * dx + dy * dy
            if (dist < bestDist) {
                bestDist = dist
                best = r
            }
        }
        return best?.takeIf { bestDist <= tapMaxDistSq }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SmartisanText(
                text = "${rangeFmt.format(Date(windowStart))} — ${rangeFmt.format(Date(windowEnd))}",
                color = colors.textSecondary,
                fontSize = 11.5.sp,
                fontFeatureSettings = "tnum",
            )
            if (!isAtToday) {
                SmartisanTag(
                    text = "回到今天 ↺",
                    containerColor = Color.Transparent,
                    contentColor = colors.accentPrimary,
                    borderColor = colors.accentPrimary.copy(alpha = 0.40f),
                    onClick = onResetToToday,
                )
            } else if (records.size > 1) {
                SmartisanText(
                    text = "点选 · 滑看历史",
                    color = colors.textTertiary,
                    fontSize = 11.sp,
                )
            }
        }
        Spacer(Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(186.dp)
        ) {
            if (allWindowRecords.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    SmartisanText(
                        text = if (records.isEmpty()) "首次称重后，昼夜双曲线将在此生成" else "该历史区间暂无称重记录",
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                    )
                }
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(visibleRecords, windowStart, windowEnd, selectedRecord?.id) {
                            detectTapGestures(
                                onTap = { offset ->
                                    val picked = findClosestRecord(offset, size.width, size.height)
                                    val next = if (picked != null && picked.id == selectedRecord?.id) null else picked
                                    if (next != null) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onSelectRecord(next)
                                },
                                onLongPress = { offset ->
                                    val picked = findClosestRecord(offset, size.width, size.height)
                                    if (picked != null) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onSelectRecord(picked)
                                    }
                                },
                            )
                        }
                        .pointerInput(records, periodDays, windowEnd) {
                            var dragStartWindowEnd = windowEnd
                            var totalDx = 0f
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    dragStartWindowEnd = windowEnd
                                    totalDx = 0f
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    if (records.isNotEmpty()) {
                                        totalDx += dragAmount
                                        val chartW = (size.width - leftPx - rightPadPx).coerceAtLeast(60f)
                                        val span = dragStartWindowEnd - ChartWindow.start(dragStartWindowEnd, periodDays)
                                        val shifted = dragStartWindowEnd - ((totalDx / chartW) * span).toLong()
                                        onWindowEndChanged(shifted)
                                    }
                                },
                            )
                        }
                        .pointerInput(visibleRecords, windowStart, windowEnd) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                            }
                        }
                ) {
                    val rightPx = size.width - rightPadPx
                    val bottomPx = size.height - bottomPadPx
                    val chartW = (rightPx - leftPx).coerceAtLeast(1f)
                    val chartH = (bottomPx - topPx).coerceAtLeast(1f)
                    val span = (windowEnd - windowStart).coerceAtLeast(1L).toDouble()
                    val ySpan = (yBounds.second - yBounds.first).coerceAtLeast(0.01)

                    fun mapX(r: WeightRecord) = leftPx + ((r.timeMillis - windowStart) / span).toFloat() * chartW
                    fun mapY(w: Double) = bottomPx - ((w - yBounds.first) / ySpan).toFloat() * chartH

                    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = colors.textTertiary.toArgb()
                        textSize = 10.5.sp.toPx()
                        typeface = axisTypeface
                        fontFeatureSettings = "tnum"
                    }

                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(2.5.dp.toPx(), 3.5.dp.toPx()))
                    for (i in 0..3) {
                        val yPos = topPx + chartH * i / 3f
                        drawLine(
                            color = colors.hairline,
                            start = Offset(leftPx, yPos),
                            end = Offset(rightPx, yPos),
                            strokeWidth = 0.75.dp.toPx(),
                            pathEffect = if (i == 3) null else dashEffect,
                        )
                        val yVal = yBounds.second - (yBounds.second - yBounds.first) * i / 3.0
                        drawIntoCanvas { canvas ->
                            canvas.nativeCanvas.drawText(
                                String.format(Locale.US, "%.1f", yVal),
                                0f,
                                yPos + 3.5.dp.toPx(),
                                labelPaint,
                            )
                        }
                    }

                    data class SeriesGeom(
                        val morning: Boolean,
                        val dimmed: Boolean,
                        val color: Color,
                        val pts: List<Offset>,
                        val linePath: Path,
                        val areaPath: Path,
                    )

                    val seriesList = listOf(false, true).map { morning ->
                        val dimmed = (seriesFilter == ChartSeriesFilter.MORNING && !morning) ||
                            (seriesFilter == ChartSeriesFilter.AFTERNOON && morning)
                        val alphaMul = if (dimmed) 0.16f else 1f
                        val pts = allWindowRecords
                            .filter { periods.isMorning(it.timeMillis) == morning }
                            .map { Offset(mapX(it), mapY(it.weight)) }
                        val seriesColor = (if (morning) colors.accentPrimary else colors.accentAfternoon).copy(alpha = alphaMul)
                        val linePath = Path()
                        val areaPath = Path()
                        if (pts.size >= 2) {
                            linePath.moveTo(pts.first().x, pts.first().y)
                            areaPath.moveTo(pts.first().x, bottomPx)
                            areaPath.lineTo(pts.first().x, pts.first().y)
                            for (i in 1 until pts.size) {
                                val prev = pts[i - 1]
                                val curr = pts[i]
                                val midX = (prev.x + curr.x) / 2f
                                linePath.cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                                areaPath.cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                            }
                            areaPath.lineTo(pts.last().x, bottomPx)
                            areaPath.close()
                        }
                        SeriesGeom(morning, dimmed, seriesColor, pts, linePath, areaPath)
                    }

                    // Pass 1: Softly feathered area fill ONLY for morning (or isolated afternoon)
                    // Drawn strictly beneath all curves, with horizontal edge feathering to eliminate hard vertical cuts
                    for (s in seriesList) {
                        val drawArea = !s.dimmed && s.pts.size >= 2 &&
                            (s.morning || seriesFilter == ChartSeriesFilter.AFTERNOON)
                        if (drawArea) {
                            val startX = s.pts.first().x
                            val endX = s.pts.last().x
                            val spanX = (endX - startX).coerceAtLeast(1f)
                            val fadeFrac = (24.dp.toPx() / spanX).coerceIn(0.06f, 0.28f)
                            val layerBounds = Rect(0f, topPx, size.width, bottomPx)
                            drawIntoCanvas { canvas ->
                                val saveCount = canvas.nativeCanvas.saveLayer(
                                    layerBounds.left,
                                    layerBounds.top,
                                    layerBounds.right,
                                    layerBounds.bottom,
                                    null,
                                )
                                drawPath(
                                    path = s.areaPath,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(s.color.copy(alpha = 0.10f), Color.Transparent),
                                        startY = topPx,
                                        endY = bottomPx,
                                    ),
                                )
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        colorStops = arrayOf(
                                            0f to Color.Transparent,
                                            fadeFrac to Color.Black,
                                            (1f - fadeFrac) to Color.Black,
                                            1f to Color.Transparent,
                                        ),
                                        startX = startX,
                                        endX = endX,
                                    ),
                                    topLeft = Offset(startX, topPx),
                                    size = Size(spanX, bottomPx - topPx),
                                    blendMode = BlendMode.DstIn,
                                )
                                canvas.nativeCanvas.restoreToCount(saveCount)
                            }
                        }
                    }

                    // Pass 2: Draw curves in order (afternoon first, morning blue on top so orange never covers blue)
                    for (s in seriesList) {
                        if (s.pts.size >= 2) {
                            drawPath(
                                path = s.linePath,
                                color = s.color,
                                style = Stroke(
                                    width = (if (s.dimmed) 1.2f else 2.0f).dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round,
                                ),
                            )
                        }
                    }

                    val sel = selectedRecord?.takeIf { s -> allWindowRecords.any { it.id == s.id } }
                    if (sel != null) {
                        val sx = mapX(sel)
                        val selColor = if (periods.isMorning(sel.timeMillis)) colors.accentPrimary else colors.accentAfternoon
                        drawLine(
                            color = selColor.copy(alpha = 0.48f),
                            start = Offset(sx, topPx),
                            end = Offset(sx, bottomPx),
                            strokeWidth = 0.75.dp.toPx(),
                        )
                    }

                    for (r in allWindowRecords) {
                        val morning = periods.isMorning(r.timeMillis)
                        val dimmed = (seriesFilter == ChartSeriesFilter.MORNING && !morning) ||
                            (seriesFilter == ChartSeriesFilter.AFTERNOON && morning)
                        if (dimmed) continue

                        val isSel = sel != null && r.id == sel.id
                        if (allWindowRecords.size <= 55 || isSel || r.id == allWindowRecords.last().id) {
                            val px = mapX(r)
                            val py = mapY(r.weight)
                            val color = if (morning) colors.accentPrimary else colors.accentAfternoon
                            val outer = (if (isSel) 5.4f else 3.4f).dp.toPx()

                            if (isSel) {
                                drawCircle(
                                    color = color.copy(alpha = 0.16f),
                                    radius = 10.dp.toPx(),
                                    center = Offset(px, py),
                                )
                            }
                            if (morning) {
                                drawCircle(color = color, radius = outer, center = Offset(px, py))
                                drawCircle(color = colors.card, radius = outer * 0.46f, center = Offset(px, py))
                            } else {
                                fun diamond(radius: Float) = Path().apply {
                                    moveTo(px, py - radius)
                                    lineTo(px + radius, py)
                                    lineTo(px, py + radius)
                                    lineTo(px - radius, py)
                                    close()
                                }
                                drawPath(diamond(outer), color = color)
                                drawPath(diamond(outer * 0.46f), color = colors.card)
                            }
                        }
                    }

                    val tickFmt = if (periodDays == 365) monthFmt else dayFmt
                    for (i in 0..2) {
                        val ts = windowStart + (span * i / 2.0).toLong()
                        val text = tickFmt.format(Date(ts))
                        val xPos = leftPx + chartW * i / 2f
                        val tw = labelPaint.measureText(text)
                        val drawX = when (i) {
                            0 -> xPos
                            2 -> xPos - tw
                            else -> xPos - tw / 2f
                        }
                        drawIntoCanvas { canvas ->
                            canvas.nativeCanvas.drawText(text, drawX, bottomPx + 17.dp.toPx(), labelPaint)
                        }
                    }
                }
            }
        }
    }
}
