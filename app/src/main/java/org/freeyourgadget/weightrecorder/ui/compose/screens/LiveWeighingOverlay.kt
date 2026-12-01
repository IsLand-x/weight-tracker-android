/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder.ui.compose.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.freeyourgadget.weightrecorder.domain.RecordState
import org.freeyourgadget.weightrecorder.domain.WeightRecord
import org.freeyourgadget.weightrecorder.ui.compose.LiveWeighingState
import org.freeyourgadget.weightrecorder.ui.compose.components.MiuixPillTag
import org.freeyourgadget.weightrecorder.ui.compose.components.WeightGaugeCanvas
import org.freeyourgadget.weightrecorder.ui.compose.components.formatSignedDelta
import org.freeyourgadget.weightrecorder.ui.compose.theme.LocalWeightAccents
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun LiveWeighingOverlay(
    live: LiveWeighingState,
    canRetryMatchedRecord: Boolean,
    onRetryMatchedRecord: (WeightRecord) -> Unit,
    onSelectMaximum: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val accents = LocalWeightAccents.current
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
            .background(colors.surface)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "实时称重",
                style = MiuixTheme.textStyles.title3,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            MiuixPillTag(
                text = if (live.isMorning) "● ${live.periodLabel}时段" else "◆ ${live.periodLabel}时段",
                containerColor = if (live.isMorning) accents.morningContainer else accents.afternoonContainer,
                contentColor = if (live.isMorning) accents.onMorningContainer else accents.onAfternoonContainer,
            )
        }

        // Main Gauge & Locked Comparison / Sync Receipt Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            insideMargin = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                MiuixPillTag(
                    text = if (live.stable) "✓ 重量已稳定锁定" else "请保持平稳站立…",
                    containerColor = if (live.stable) accents.successContainer else colors.secondaryContainer,
                    contentColor = if (live.stable) accents.onSuccessContainer else colors.onSurfaceVariantSummary,
                )

                Spacer(Modifier.height(8.dp))

                WeightGaugeCanvas(
                    weightKg = live.weightKg,
                    maximum = live.maximum,
                    stable = live.stable,
                )

                // Instant delta comparisons right on the live weighing stage!
                val deltaSame = live.deltaFromSamePeriod
                val deltaAny = live.deltaFromAny
                if (deltaSame != null || deltaAny != null) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (deltaSame != null) {
                            MiuixPillTag(
                                text = "较前次${live.periodLabel} ${formatSignedDelta(deltaSame)}",
                                containerColor = if (live.isMorning) accents.morningContainer else accents.afternoonContainer,
                                contentColor = if (live.isMorning) accents.onMorningContainer else accents.onAfternoonContainer,
                            )
                        } else if (deltaAny != null) {
                            MiuixPillTag(
                                text = "较上次 ${formatSignedDelta(deltaAny)}",
                                containerColor = colors.secondaryContainer,
                                contentColor = colors.onSurface,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Live Webhook / Local Persistence Receipt Strip once locked
                val matched = live.matchedRecord
                if (overflow) {
                    Text(
                        text = "当前体重超出表盘量程，请在下方切换至 200 kg",
                        color = accents.danger,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                    )
                } else if (live.stable && matched != null) {
                    val state = matched.parsedState()
                    val (receiptBg, receiptFg, receiptText) = when (state) {
                        RecordState.SUCCESS -> Triple(
                            accents.successContainer,
                            accents.onSuccessContainer,
                            "✓ Webhook 已同步" + if (matched.message.isNotEmpty()) " · ${matched.message}" else "",
                        )
                        RecordState.PENDING, RecordState.SENDING -> Triple(
                            accents.warningContainer,
                            accents.onWarningContainer,
                            "正在同步至 Webhook…",
                        )
                        RecordState.FAILED -> Triple(
                            accents.dangerContainer,
                            accents.danger,
                            if (canRetryMatchedRecord) "同步未确认 · 点击重试" else "同步未确认：${matched.message}",
                        )
                        RecordState.LOCAL -> Triple(
                            accents.subtleSurface,
                            colors.onSurfaceVariantSummary,
                            "✓ 已自动保存至本机记录",
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(receiptBg)
                            .then(
                                if (state == RecordState.FAILED && canRetryMatchedRecord) {
                                    Modifier.clickable { onRetryMatchedRecord(matched) }
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = receiptText,
                            color = receiptFg,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    Text(
                        text = if (live.stable) "本次称重已自动保存" else "秤面读数稳定后将自动锁定并同步",
                        color = colors.onSurfaceVariantSummary,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        // Bottom Controls: Range switcher + Primary Done CTA
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "表盘最大量程",
                    fontSize = 12.sp,
                    color = colors.onSurfaceVariantSummary,
                )
                Text(
                    text = "${live.maximum} kg",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurfaceVariantSummary,
                )
            }
            Spacer(Modifier.height(6.dp))
            TabRowWithContour(
                tabs = listOf("100 kg", "110 kg", "200 kg"),
                selectedTabIndex = selectedIdx,
                onTabSelected = { onSelectMaximum(choices[it]) },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(14.dp))
            TextButton(
                text = if (live.stable) "完成" else "收起",
                onClick = onDismiss,
                colors = if (live.stable) ButtonDefaults.textButtonColorsPrimary() else ButtonDefaults.textButtonColors(),
                modifier = Modifier.fillMaxWidth(),
                minHeight = 50.dp,
            )
        }
    }
}
