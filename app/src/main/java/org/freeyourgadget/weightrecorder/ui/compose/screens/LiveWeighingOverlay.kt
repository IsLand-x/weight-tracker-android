/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder.ui.compose.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.freeyourgadget.weightrecorder.domain.RecordState
import org.freeyourgadget.weightrecorder.domain.WeightRecord
import org.freeyourgadget.weightrecorder.ui.compose.LiveWeighingState
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanButton
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanButtonStyle
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanCard
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanSegmentedControl
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanText
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanTopBar
import org.freeyourgadget.weightrecorder.ui.compose.components.WeightGaugeCanvas
import org.freeyourgadget.weightrecorder.ui.compose.components.formatSignedDelta
import org.freeyourgadget.weightrecorder.ui.compose.theme.SmartisanTheme

@Composable
fun LiveWeighingOverlay(
    live: LiveWeighingState,
    canRetryMatchedRecord: Boolean,
    onRetryMatchedRecord: (WeightRecord) -> Unit,
    onSelectMaximum: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SmartisanTheme.colors
    val haptic = LocalHapticFeedback.current

    BackHandler(onBack = onDismiss)

    LaunchedEffect(live.stable) {
        if (live.stable) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val overflow = live.weightKg > live.maximum
    val choices = listOf(100, 110, 200)
    val selectedIdx = choices.indexOf(live.maximum).coerceAtLeast(1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SmartisanTopBar(
            title = "实时称重",
            trailing = {
                SmartisanText(
                    text = "${live.periodLabel}时段",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textSecondary,
                )
            },
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            SmartisanCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 14.dp,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 22.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    val statusShape = RoundedCornerShape(6.dp)
                    Row(
                        modifier = Modifier
                            .clip(statusShape)
                            .border(0.5.dp, colors.cardBorder, statusShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        overflow -> colors.accentHammerRed
                                        live.stable -> colors.accentPrimary
                                        else -> colors.textTertiary
                                    }
                                ),
                        )
                        Spacer(Modifier.width(6.dp))
                        SmartisanText(
                            text = if (live.stable) "重量已稳定锁定" else "请保持平稳站立…",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (live.stable) colors.textPrimary else colors.textSecondary,
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    WeightGaugeCanvas(
                        weightKg = live.weightKg,
                        maximum = live.maximum,
                        stable = live.stable,
                    )

                    val deltaSame = live.deltaFromSamePeriod
                    val deltaAny = live.deltaFromAny
                    if (deltaSame != null || deltaAny != null) {
                        Spacer(Modifier.height(14.dp))
                        val deltaText = when {
                            deltaSame != null -> "较前次${live.periodLabel} ${formatSignedDelta(deltaSame)}"
                            deltaAny != null -> "较上次 ${formatSignedDelta(deltaAny)}"
                            else -> ""
                        }
                        if (deltaText.isNotEmpty()) {
                            val tagShape = RoundedCornerShape(6.dp)
                            Box(
                                modifier = Modifier
                                    .clip(tagShape)
                                    .border(0.5.dp, colors.cardBorder, tagShape)
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                SmartisanText(
                                    text = deltaText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = "tnum",
                                    color = colors.textSecondary,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    val matched = live.matchedRecord
                    if (overflow) {
                        SmartisanText(
                            text = "当前体重超出表盘量程，请在下方切换至 200 kg",
                            color = colors.accentHammerRed,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                        )
                    } else if (live.stable && matched != null) {
                        val state = matched.parsedState()
                        val isError = state == RecordState.FAILED
                        val cleanMsg = matched.message.trim()
                        val showMsg = cleanMsg.isNotEmpty() &&
                            !cleanMsg.equals("OK", ignoreCase = true) &&
                            !cleanMsg.equals("success", ignoreCase = true)
                        val receiptText = when (state) {
                            RecordState.SUCCESS -> "Webhook 已同步" + if (showMsg) " · $cleanMsg" else ""
                            RecordState.PENDING, RecordState.SENDING -> "正在同步至 Webhook…"
                            RecordState.FAILED -> if (canRetryMatchedRecord) {
                                "同步未确认 · 点击重试"
                            } else {
                                "同步未确认：$cleanMsg"
                            }
                            RecordState.LOCAL -> "已自动保存至本机记录"
                        }
                        val stripShape = RoundedCornerShape(8.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(stripShape)
                                .background(colors.recessedSubtle)
                                .border(0.5.dp, colors.cardBorder, stripShape)
                                .then(
                                    if (isError && canRetryMatchedRecord) {
                                        Modifier.clickable { onRetryMatchedRecord(matched) }
                                    } else {
                                        Modifier
                                    }
                                )
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (isError) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(colors.accentHammerRed),
                                )
                                Spacer(Modifier.width(7.dp))
                            }
                            SmartisanText(
                                text = receiptText,
                                color = if (isError) colors.accentHammerRed else colors.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (isError) FontWeight.Medium else FontWeight.Normal,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        SmartisanText(
                            text = if (live.stable) "本次称重已自动保存" else "秤面读数稳定后将自动锁定并同步",
                            color = colors.textTertiary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SmartisanText(
                    text = "表盘最大量程",
                    fontSize = 12.sp,
                    color = colors.textSecondary,
                )
                SmartisanText(
                    text = "${live.maximum} kg",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum",
                    color = colors.textSecondary,
                )
            }
            Spacer(Modifier.height(6.dp))
            SmartisanSegmentedControl(
                tabs = listOf("100 kg", "110 kg", "200 kg"),
                selectedTabIndex = selectedIdx,
                onTabSelected = { onSelectMaximum(choices[it]) },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            SmartisanButton(
                text = if (live.stable) "完成" else "收起",
                onClick = onDismiss,
                style = if (live.stable) SmartisanButtonStyle.Primary else SmartisanButtonStyle.Secondary,
                height = 48.dp,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
