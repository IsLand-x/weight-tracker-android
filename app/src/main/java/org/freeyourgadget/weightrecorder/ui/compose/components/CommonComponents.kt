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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
import org.freeyourgadget.weightrecorder.ui.compose.theme.LocalWeightAccents
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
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
    textColor: Color = MiuixTheme.colorScheme.onSurface,
    mutedColor: Color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
    showUnit: Boolean = true,
) {
    val dot = formattedWeight.indexOf('.')
    val styled = buildAnnotatedString {
        if (dot > 0) {
            withStyle(
                SpanStyle(
                    color = textColor,
                    fontSize = mainSize,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-1.2).sp,
                    fontFeatureSettings = "tnum",
                )
            ) {
                append(formattedWeight.substring(0, dot))
            }
            withStyle(
                SpanStyle(
                    color = textColor.copy(alpha = 0.78f),
                    fontSize = mainSize * 0.64f,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = (-0.4).sp,
                    fontFeatureSettings = "tnum",
                )
            ) {
                append(formattedWeight.substring(dot))
            }
        } else {
            withStyle(
                SpanStyle(
                    color = textColor,
                    fontSize = mainSize,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                )
            ) {
                append(formattedWeight)
            }
        }
        if (showUnit) {
            withStyle(
                SpanStyle(
                    color = mutedColor,
                    fontSize = unitSize,
                    fontWeight = FontWeight.Normal,
                )
            ) {
                append(" kg")
            }
        }
    }
    Text(text = styled, maxLines = 1)
}

@Composable
fun MiuixPillTag(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(containerColor)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = contentColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * First-screen top status capsule representing all 6 Bluetooth link states clearly.
 * Left body opens device control sheet (or scanner when unbound); right button executes immediate recovery/refresh.
 */
@Composable
fun DeviceStatusCapsule(
    linkState: ScaleLinkState,
    deviceName: String,
    rawStatus: String,
    justRefreshed: Boolean,
    onBodyClick: () -> Unit,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val accents = LocalWeightAccents.current

    val pulseTransition = rememberInfiniteTransition(label = "blePulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseAlpha",
    )

    data class CapsulePresentation(
        val dotColor: Color,
        val pulsing: Boolean,
        val title: String,
        val subtitle: String,
        val actionLabel: String,
        val actionBg: Color,
        val actionFg: Color,
        val showRefreshIcon: Boolean,
    )

    val presentation = when (linkState) {
        ScaleLinkState.UNBOUND -> CapsulePresentation(
            dotColor = colors.onSurfaceVariantSummary,
            pulsing = false,
            title = "尚未绑定体重秤",
            subtitle = "绑定后每次上秤自动唤醒记录",
            actionLabel = "绑定设备",
            actionBg = colors.primary,
            actionFg = colors.onPrimary,
            showRefreshIcon = false,
        )
        ScaleLinkState.PERMISSION_MISSING -> CapsulePresentation(
            dotColor = accents.warning,
            pulsing = false,
            title = "$deviceName · 缺少蓝牙权限",
            subtitle = "授权蓝牙发现与连接权限后即可自动监听",
            actionLabel = "去授权",
            actionBg = accents.warningContainer,
            actionFg = accents.onWarningContainer,
            showRefreshIcon = false,
        )
        ScaleLinkState.BLUETOOTH_OFF -> CapsulePresentation(
            dotColor = accents.warning,
            pulsing = false,
            title = "$deviceName · 系统蓝牙未开启",
            subtitle = "开启手机蓝牙后自动恢复上秤监听",
            actionLabel = "开启蓝牙",
            actionBg = accents.warningContainer,
            actionFg = accents.onWarningContainer,
            showRefreshIcon = false,
        )
        ScaleLinkState.PAUSED -> CapsulePresentation(
            dotColor = colors.onSurfaceVariantSummary,
            pulsing = false,
            title = "$deviceName · 已暂停监听",
            subtitle = "开启监听后，踩秤亮屏即可自动记录",
            actionLabel = "恢复监听",
            actionBg = colors.primary,
            actionFg = colors.onPrimary,
            showRefreshIcon = false,
        )
        ScaleLinkState.CONNECTED -> CapsulePresentation(
            dotColor = accents.success,
            pulsing = false,
            title = deviceName,
            subtitle = if (justRefreshed) "已刷新低延迟蓝牙链路" else rawStatus.ifBlank { "已连接秤面 · 实时同步就绪" },
            actionLabel = "刷新",
            actionBg = accents.successContainer,
            actionFg = accents.onSuccessContainer,
            showRefreshIcon = true,
        )
        ScaleLinkState.LISTENING -> CapsulePresentation(
            dotColor = accents.morning,
            pulsing = true,
            title = deviceName,
            subtitle = if (justRefreshed) {
                "正在重新搜索唤醒信号…"
            } else if (rawStatus.isNotBlank() && !rawStatus.contains("未连接")) {
                rawStatus
            } else {
                "守候上秤中 · 轻踩亮屏自动连接"
            },
            actionLabel = if (justRefreshed) "唤醒中" else "重连",
            actionBg = accents.subtleSurface,
            actionFg = colors.onSurface,
            showRefreshIcon = true,
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surfaceContainer)
            .border(1.dp, accents.hairlineBorder.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
            .clickable(onClick = onBodyClick)
            .padding(start = 14.dp, end = 10.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(22.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (presentation.pulsing) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(presentation.dotColor.copy(alpha = 0.22f * pulseAlpha)),
                )
            }
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(
                        if (presentation.pulsing) {
                            presentation.dotColor.copy(alpha = 0.55f + 0.45f * pulseAlpha)
                        } else {
                            presentation.dotColor
                        }
                    ),
            )
        }

        Spacer(Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = presentation.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = presentation.subtitle,
                fontSize = 12.sp,
                color = colors.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.width(10.dp))

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(presentation.actionBg)
                .clickable(onClick = onActionClick)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (presentation.showRefreshIcon) {
                Icon(
                    imageVector = WeightIcons.Refresh,
                    contentDescription = presentation.actionLabel,
                    tint = presentation.actionFg,
                    modifier = Modifier.size(13.dp),
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = presentation.actionLabel,
                color = presentation.actionFg,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

/**
 * Calm, conditional banner surfaced only when unconfirmed/failed Webhook deliveries exist.
 */
@Composable
fun SyncAlertBanner(
    failedCount: Int,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (failedCount <= 0) return
    val accents = LocalWeightAccents.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(accents.dangerContainer)
            .clickable(onClick = onActionClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(accents.danger),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = if (failedCount == 1) {
                "1 条称重记录 Webhook 同步未确认"
            } else {
                "$failedCount 条称重记录 Webhook 同步未确认"
            },
            color = accents.onDangerContainer,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = if (failedCount == 1) "查看重试 ›" else "去处理 ›",
            color = accents.danger,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/**
 * Refined record row with neutral tabular weight digits, circadian badge, same-period delta,
 * and unobtrusive delivery indicator (retry pill only on FAILED).
 */
@Composable
fun MiuixRecordRow(
    item: RecordItemUi,
    showDate: Boolean,
    canQuickRetry: Boolean = false,
    onQuickRetry: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val accents = LocalWeightAccents.current
    val record = item.record
    val morning = item.isMorning
    val badgeBg = if (morning) accents.morningContainer else accents.afternoonContainer
    val badgeFg = if (morning) accents.onMorningContainer else accents.onAfternoonContainer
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
        RecordState.SUCCESS -> "✓ 已同步"
        RecordState.PENDING -> "等待网络"
        RecordState.SENDING -> "同步中…"
        RecordState.FAILED -> "未确认"
        RecordState.LOCAL -> "本机"
    }
    val syncColor = when (state) {
        RecordState.SUCCESS -> accents.success
        RecordState.PENDING, RecordState.SENDING -> accents.warning
        RecordState.FAILED -> accents.danger
        RecordState.LOCAL -> colors.onSurfaceVariantSummary
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(badgeBg),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (morning) "早" else "晚",
                color = badgeFg,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = formatDate(record.timeMillis, if (showDate) "MM月dd日 HH:mm" else "HH:mm"),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurface,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = syncText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = syncColor,
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = deltaPart,
                fontSize = 12.sp,
                color = colors.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (state == RecordState.FAILED && canQuickRetry && onQuickRetry != null) {
            MiuixPillTag(
                text = "重试",
                containerColor = accents.dangerContainer,
                contentColor = accents.danger,
                onClick = onQuickRetry,
                modifier = Modifier.padding(end = 10.dp),
            )
        }

        SplitWeightReadout(
            formattedWeight = weightStr,
            mainSize = 20.sp,
            unitSize = 12.sp,
            textColor = colors.onSurface,
            mutedColor = colors.onSurfaceVariantSummary,
            showUnit = true,
        )
    }
}

/**
 * 24-hour circadian visual bar clearly depicting Morning vs Afternoon segments and boundary times.
 */
@Composable
fun PeriodTimelineBar(
    morningStart: Int,
    morningEnd: Int,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val accents = LocalWeightAccents.current
    val crossMidnight = morningStart > morningEnd

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "● 上午 ${WeighingPeriods.time(morningStart)} – ${WeighingPeriods.time(morningEnd)}" +
                    if (crossMidnight) " (跨午夜)" else "",
                color = accents.morning,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = "◆ 下午 其余时段",
                color = accents.afternoon,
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
            val clip = Path().apply {
                addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(radius, radius)))
            }
            clipPath(clip) {
                drawRect(color = accents.afternoon.copy(alpha = 0.85f))
                if (morningStart != morningEnd) {
                    val startX = (morningStart / 1440f) * size.width
                    val endX = (morningEnd / 1440f) * size.width
                    if (morningStart < morningEnd) {
                        drawRect(
                            color = accents.morning,
                            topLeft = Offset(startX, 0f),
                            size = Size(endX - startX, size.height),
                        )
                    } else {
                        drawRect(
                            color = accents.morning,
                            topLeft = Offset(startX, 0f),
                            size = Size(size.width - startX, size.height),
                        )
                        drawRect(
                            color = accents.morning,
                            topLeft = Offset(0f, 0f),
                            size = Size(endX, size.height),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            listOf("00:00", "06:00", "12:00", "18:00", "24:00").forEach { tick ->
                Text(
                    text = tick,
                    color = colors.onSurfaceVariantSummary,
                    fontSize = 11.sp,
                )
            }
        }
    }
}
