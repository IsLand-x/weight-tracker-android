/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder.ui.compose.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.freeyourgadget.weightrecorder.domain.RecordState
import org.freeyourgadget.weightrecorder.domain.WeighingPeriods
import org.freeyourgadget.weightrecorder.ui.compose.RecordItemUi
import org.freeyourgadget.weightrecorder.ui.compose.ScaleLinkState
import org.freeyourgadget.weightrecorder.ui.compose.theme.SmartisanCompactFontFamily
import org.freeyourgadget.weightrecorder.ui.compose.theme.SmartisanTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

fun formatDate(millis: Long, pattern: String): String =
    SimpleDateFormat(pattern, Locale.SIMPLIFIED_CHINESE).format(Date(millis))

fun formatSignedDelta(delta: Double, includeUnit: Boolean = true): String {
    val clean = if (abs(delta) < 0.005) 0.0 else delta
    val suffix = if (includeUnit) " kg" else ""
    return when {
        clean > 0.0 -> String.format(Locale.US, "+%.2f%s", clean, suffix)
        clean < 0.0 -> String.format(Locale.US, "%.2f%s", clean, suffix)
        else -> "0.00$suffix"
    }
}

@Composable
fun SplitWeightReadout(
    formattedWeight: String,
    mainSize: TextUnit = 52.sp,
    unitSize: TextUnit = 16.sp,
    textColor: Color = SmartisanTheme.colors.textPrimary,
    mutedColor: Color = SmartisanTheme.colors.textSecondary,
    showUnit: Boolean = true,
) {
    val isInstrumentHero = mainSize.value >= 32f
    val intWeight = if (isInstrumentHero) FontWeight.Light else FontWeight.Medium
    val fracWeight = if (isInstrumentHero) FontWeight.Light else FontWeight.Normal
    val dot = formattedWeight.indexOf('.')
    val styled = buildAnnotatedString {
        if (dot > 0) {
            withStyle(
                SpanStyle(
                    fontFamily = SmartisanCompactFontFamily,
                    color = textColor,
                    fontSize = mainSize,
                    fontWeight = intWeight,
                    letterSpacing = if (isInstrumentHero) (-1.2).sp else (-0.4).sp,
                    fontFeatureSettings = "tnum",
                )
            ) {
                append(formattedWeight.substring(0, dot))
            }
            withStyle(
                SpanStyle(
                    fontFamily = SmartisanCompactFontFamily,
                    color = textColor.copy(alpha = 0.82f),
                    fontSize = mainSize * if (isInstrumentHero) 0.62f else 0.68f,
                    fontWeight = fracWeight,
                    letterSpacing = (-0.2).sp,
                    fontFeatureSettings = "tnum",
                )
            ) {
                append(formattedWeight.substring(dot))
            }
        } else {
            withStyle(
                SpanStyle(
                    fontFamily = SmartisanCompactFontFamily,
                    color = textColor,
                    fontSize = mainSize,
                    fontWeight = intWeight,
                    fontFeatureSettings = "tnum",
                )
            ) {
                append(formattedWeight)
            }
        }
        if (showUnit) {
            withStyle(
                SpanStyle(
                    fontFamily = SmartisanCompactFontFamily,
                    color = mutedColor,
                    fontSize = unitSize,
                    fontWeight = if (isInstrumentHero) FontWeight.Light else FontWeight.Normal,
                )
            ) {
                append(" kg")
            }
        }
    }
    SmartisanText(text = styled, maxLines = 1)
}

@Composable
fun DeviceStatusPlate(
    linkState: ScaleLinkState,
    deviceName: String,
    rawStatus: String,
    justRefreshed: Boolean,
    onBodyClick: () -> Unit,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SmartisanTheme.colors

    val pulseTransition = rememberInfiniteTransition(label = "blePulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseAlpha",
    )

    data class PlatePresentation(
        val ledColor: Color,
        val pulsing: Boolean,
        val glow: Boolean,
        val title: String,
        val subtitle: String,
        val actionLabel: String,
        val actionBg: Color,
        val actionFg: Color,
        val actionBorder: Color,
        val showRefreshIcon: Boolean,
    )

    val presentation = when (linkState) {
        ScaleLinkState.UNBOUND -> PlatePresentation(
            ledColor = colors.textTertiary,
            pulsing = false,
            glow = false,
            title = "尚未绑定体重秤",
            subtitle = "绑定后每次上秤自动唤醒记录",
            actionLabel = "绑定设备",
            actionBg = colors.recessedSubtle,
            actionFg = colors.accentPrimary,
            actionBorder = colors.cardBorder,
            showRefreshIcon = false,
        )
        ScaleLinkState.PERMISSION_MISSING -> PlatePresentation(
            ledColor = colors.textSecondary,
            pulsing = false,
            glow = false,
            title = "$deviceName · 缺少蓝牙权限",
            subtitle = "授权蓝牙发现与连接权限后即可自动监听",
            actionLabel = "去授权",
            actionBg = colors.recessedSubtle,
            actionFg = colors.accentPrimary,
            actionBorder = colors.cardBorder,
            showRefreshIcon = false,
        )
        ScaleLinkState.BLUETOOTH_OFF -> PlatePresentation(
            ledColor = colors.textSecondary,
            pulsing = false,
            glow = false,
            title = "$deviceName · 系统蓝牙未开启",
            subtitle = "开启手机蓝牙后自动恢复上秤监听",
            actionLabel = "开启蓝牙",
            actionBg = colors.recessedSubtle,
            actionFg = colors.accentPrimary,
            actionBorder = colors.cardBorder,
            showRefreshIcon = false,
        )
        ScaleLinkState.PAUSED -> PlatePresentation(
            ledColor = colors.textTertiary,
            pulsing = false,
            glow = false,
            title = "$deviceName · 已暂停监听",
            subtitle = "开启监听后，踩秤亮屏即可自动记录",
            actionLabel = "恢复监听",
            actionBg = colors.recessedSubtle,
            actionFg = colors.accentPrimary,
            actionBorder = colors.cardBorder,
            showRefreshIcon = false,
        )
        ScaleLinkState.CONNECTED -> PlatePresentation(
            ledColor = colors.accentPrimary,
            pulsing = false,
            glow = true,
            title = deviceName,
            subtitle = if (justRefreshed) "已刷新低延迟蓝牙链路" else rawStatus.ifBlank { "已连接秤面 · 实时同步就绪" },
            actionLabel = "刷新",
            actionBg = colors.recessedSubtle,
            actionFg = colors.textPrimary,
            actionBorder = colors.cardBorder,
            showRefreshIcon = true,
        )
        ScaleLinkState.LISTENING -> PlatePresentation(
            ledColor = colors.accentPrimary,
            pulsing = true,
            glow = false,
            title = deviceName,
            subtitle = if (justRefreshed) {
                "正在重新搜索唤醒信号…"
            } else if (rawStatus.isNotBlank() && !rawStatus.contains("未连接")) {
                rawStatus
            } else {
                "守候上秤中 · 轻踩亮屏自动连接"
            },
            actionLabel = if (justRefreshed) "唤醒中" else "重连",
            actionBg = colors.recessedSubtle,
            actionFg = colors.textPrimary,
            actionBorder = colors.cardBorder,
            showRefreshIcon = true,
        )
    }

    SmartisanCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(0.dp),
    ) {
        val interactionSource = remember { MutableInteractionSource() }
        val pressed by interactionSource.collectIsPressedAsState()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (pressed) colors.cardPressed else Color.Transparent)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onBodyClick,
                )
                .padding(start = 14.dp, end = 12.dp, top = 11.dp, bottom = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(18.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (presentation.pulsing) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(presentation.ledColor.copy(alpha = 0.20f * pulseAlpha)),
                    )
                } else if (presentation.glow) {
                    Box(
                        modifier = Modifier
                            .size(15.dp)
                            .clip(CircleShape)
                            .background(presentation.ledColor.copy(alpha = 0.18f)),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(colors.recessed)
                        .border(1.dp, colors.cardBorder, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(
                                if (presentation.pulsing) {
                                    presentation.ledColor.copy(alpha = 0.35f + 0.65f * pulseAlpha)
                                } else {
                                    presentation.ledColor
                                }
                            ),
                    )
                }
            }

            Spacer(Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                SmartisanText(
                    text = presentation.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(1.dp))
                SmartisanText(
                    text = presentation.subtitle,
                    fontSize = 12.sp,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(10.dp))

            val actionShape = RoundedCornerShape(7.dp)
            Row(
                modifier = Modifier
                    .height(32.dp)
                    .clip(actionShape)
                    .background(presentation.actionBg)
                    .border(0.5.dp, presentation.actionBorder, actionShape)
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (presentation.showRefreshIcon) {
                    SmartisanIcon(
                        imageVector = WeightIcons.Refresh,
                        contentDescription = presentation.actionLabel,
                        tint = presentation.actionFg,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                }
                SmartisanText(
                    text = presentation.actionLabel,
                    color = presentation.actionFg,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun SyncAlertBanner(
    failedCount: Int,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (failedCount <= 0) return
    val colors = SmartisanTheme.colors
    val shape = RoundedCornerShape(10.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.card)
            .border(0.5.dp, colors.cardBorder, shape)
            .clickable(onClick = onActionClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(colors.accentHammerRed),
        )
        Spacer(Modifier.width(10.dp))
        SmartisanText(
            text = if (failedCount == 1) {
                "1 条称重记录 Webhook 同步未确认"
            } else {
                "$failedCount 条称重记录 Webhook 同步未确认"
            },
            color = colors.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Normal,
            fontFeatureSettings = "tnum",
            modifier = Modifier.weight(1f),
        )
        SmartisanText(
            text = if (failedCount == 1) "查看重试 ›" else "去处理 ›",
            color = colors.accentHammerRed,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
fun SmartisanRecordRow(
    item: RecordItemUi,
    showDate: Boolean,
    canQuickRetry: Boolean = false,
    onQuickRetry: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val colors = SmartisanTheme.colors
    val record = item.record
    val morning = item.isMorning
    val badgeBg = colors.recessedSubtle
    val badgeFg = if (morning) colors.accentPrimary else colors.textSecondary
    val badgeBorder = colors.cardBorder
    val state = record.parsedState()
    val weightStr = String.format(Locale.US, "%.2f", record.weight)

    val deltaPart = item.deltaFromPrevSamePeriod?.let { delta ->
        "同段 ${formatSignedDelta(delta, includeUnit = true)}"
    } ?: if ("history" == record.source) {
        "秤端历史"
    } else {
        "${item.periodLabel}记录"
    }

    val syncText = when (state) {
        RecordState.SUCCESS -> "已同步"
        RecordState.PENDING -> "等待网络"
        RecordState.SENDING -> "同步中…"
        RecordState.FAILED -> "未确认"
        RecordState.LOCAL -> "本机"
    }
    val syncColor = when (state) {
        RecordState.SUCCESS -> colors.textTertiary
        RecordState.PENDING, RecordState.SENDING -> colors.textSecondary
        RecordState.FAILED -> colors.accentHammerRed
        RecordState.LOCAL -> colors.textTertiary
    }

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (pressed) colors.cardPressed else Color.Transparent)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val badgeShape = RoundedCornerShape(8.dp)
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(badgeShape)
                .background(badgeBg)
                .border(0.5.dp, badgeBorder, badgeShape),
            contentAlignment = Alignment.Center,
        ) {
            SmartisanText(
                text = if (morning) "早" else "晚",
                color = badgeFg,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
        }

        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SmartisanText(
                    text = formatDate(record.timeMillis, if (showDate) "MM月dd日 HH:mm" else "HH:mm"),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum",
                    color = colors.textPrimary,
                )
                Spacer(Modifier.width(8.dp))
                SmartisanText(
                    text = syncText,
                    fontSize = 11.5.sp,
                    fontWeight = if (state == RecordState.FAILED) FontWeight.Medium else FontWeight.Normal,
                    color = syncColor,
                )
            }
            Spacer(Modifier.height(2.dp))
            SmartisanText(
                text = deltaPart,
                fontSize = 12.sp,
                fontFeatureSettings = "tnum",
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (state == RecordState.FAILED && canQuickRetry && onQuickRetry != null) {
            SmartisanTag(
                text = "重试",
                containerColor = Color.Transparent,
                contentColor = colors.accentHammerRed,
                borderColor = colors.accentHammerRed.copy(alpha = 0.45f),
                onClick = onQuickRetry,
                modifier = Modifier.padding(end = 10.dp),
            )
        }

        SplitWeightReadout(
            formattedWeight = weightStr,
            mainSize = 20.sp,
            unitSize = 11.5.sp,
            textColor = colors.textPrimary,
            mutedColor = colors.textSecondary,
            showUnit = true,
        )
    }
}

@Composable
fun PeriodTimelineBar(
    morningStart: Int,
    morningEnd: Int,
    modifier: Modifier = Modifier,
) {
    val colors = SmartisanTheme.colors
    val crossMidnight = morningStart > morningEnd

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SmartisanText(
                text = "● 上午 ${WeighingPeriods.time(morningStart)} – ${WeighingPeriods.time(morningEnd)}" +
                    if (crossMidnight) " (跨午夜)" else "",
                color = colors.accentPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum",
            )
            SmartisanText(
                text = "◆ 下午 其余时段",
                color = colors.accentAfternoon,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
        }
        Spacer(Modifier.height(8.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
        ) {
            val radius = size.height / 2f
            val corner = CornerRadius(radius, radius)
            val clip = Path().apply {
                addRoundRect(RoundRect(0f, 0f, size.width, size.height, corner))
            }
            clipPath(clip) {
                drawRect(color = colors.accentAfternoon.copy(alpha = 0.82f))
                if (morningStart != morningEnd) {
                    val startX = (morningStart / 1440f) * size.width
                    val endX = (morningEnd / 1440f) * size.width
                    if (morningStart < morningEnd) {
                        drawRect(
                            color = colors.accentPrimary,
                            topLeft = Offset(startX, 0f),
                            size = Size(endX - startX, size.height),
                        )
                    } else {
                        drawRect(
                            color = colors.accentPrimary,
                            topLeft = Offset(startX, 0f),
                            size = Size(size.width - startX, size.height),
                        )
                        drawRect(
                            color = colors.accentPrimary,
                            topLeft = Offset(0f, 0f),
                            size = Size(endX, size.height),
                        )
                    }
                    if (startX > 2f && startX < size.width - 2f) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.85f),
                            start = Offset(startX, 0f),
                            end = Offset(startX, size.height),
                            strokeWidth = 1.5f,
                        )
                    }
                    if (endX > 2f && endX < size.width - 2f) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.85f),
                            start = Offset(endX, 0f),
                            end = Offset(endX, size.height),
                            strokeWidth = 1.5f,
                        )
                    }
                }
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0x24000000), Color.Transparent),
                        startY = 0f,
                        endY = 3.dp.toPx(),
                    ),
                )
            }
            drawRoundRect(
                color = colors.cardBorder,
                cornerRadius = corner,
                style = Stroke(width = 0.5.dp.toPx()),
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            listOf("00:00", "06:00", "12:00", "18:00", "24:00").forEach { tick ->
                SmartisanText(
                    text = tick,
                    style = SmartisanTheme.typography.caption,
                    color = colors.textTertiary,
                )
            }
        }
    }
}
