/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder.ui.compose.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.freeyourgadget.weightrecorder.domain.RecordState
import org.freeyourgadget.weightrecorder.domain.WeightRecord
import org.freeyourgadget.weightrecorder.ui.compose.ChartSeriesFilter
import org.freeyourgadget.weightrecorder.ui.compose.ScaleLinkState
import org.freeyourgadget.weightrecorder.ui.compose.WeightUiState
import org.freeyourgadget.weightrecorder.ui.compose.components.DeviceStatusCapsule
import org.freeyourgadget.weightrecorder.ui.compose.components.MiuixPillTag
import org.freeyourgadget.weightrecorder.ui.compose.components.MiuixRecordRow
import org.freeyourgadget.weightrecorder.ui.compose.components.SplitWeightReadout
import org.freeyourgadget.weightrecorder.ui.compose.components.SyncAlertBanner
import org.freeyourgadget.weightrecorder.ui.compose.components.WeightChartCanvas
import org.freeyourgadget.weightrecorder.ui.compose.components.WeightIcons
import org.freeyourgadget.weightrecorder.ui.compose.components.formatDate
import org.freeyourgadget.weightrecorder.ui.compose.components.formatSignedDelta
import org.freeyourgadget.weightrecorder.ui.compose.theme.LocalWeightAccents
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import java.util.Locale

@Composable
fun OverviewScreen(
    state: WeightUiState,
    onStatusCapsuleBodyClick: () -> Unit,
    onStatusCapsuleActionClick: () -> Unit,
    onOpenScanner: () -> Unit,
    onSelectPeriod: (Int) -> Unit,
    onSelectSeriesFilter: (ChartSeriesFilter) -> Unit,
    onSelectChartRecord: (WeightRecord?) -> Unit,
    onWindowEndChanged: (Long) -> Unit,
    onResetToToday: () -> Unit,
    onOpenRecordDetail: (WeightRecord) -> Unit,
    onQuickRetryRecord: (WeightRecord) -> Unit,
    canManualSend: (WeightRecord) -> Boolean,
    onJumpToFailedRecords: () -> Unit,
    onOpenAllRecords: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val scrollBehavior = MiuixScrollBehavior()
    val isFreshUnbound = state.linkState == ScaleLinkState.UNBOUND && state.allRecords.isEmpty()

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = "体重记录",
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .overScrollVertical()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 4.dp,
                bottom = 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (isFreshUnbound) {
                item(key = "onboarding") {
                    UnboundWelcomeStage(
                        onStartBinding = onOpenScanner,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
            } else {
                // Always-reachable top BLE connection status & instant recovery capsule
                item(key = "status_capsule") {
                    DeviceStatusCapsule(
                        linkState = state.linkState,
                        deviceName = state.deviceName,
                        rawStatus = state.deviceStatus,
                        justRefreshed = state.linkRefreshHint,
                        onBodyClick = onStatusCapsuleBodyClick,
                        onActionClick = onStatusCapsuleActionClick,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }

                // Conditional non-intrusive failed sync banner
                if (state.failedSyncRecords.isNotEmpty()) {
                    item(key = "sync_alert") {
                        SyncAlertBanner(
                            failedCount = state.failedSyncRecords.size,
                            onActionClick = onJumpToFailedRecords,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                    }
                }

                // Unified Weight Readout + Circadian Dual-Curve Stage
                item(key = "unified_stage") {
                    UnifiedWeightTrendStage(
                        state = state,
                        onSelectPeriod = onSelectPeriod,
                        onSelectSeriesFilter = onSelectSeriesFilter,
                        onSelectChartRecord = onSelectChartRecord,
                        onWindowEndChanged = onWindowEndChanged,
                        onResetToToday = onResetToToday,
                        onOpenRecordDetail = onOpenRecordDetail,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }

                // Compact Recent Weighings Stream
                item(key = "recent_stream") {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SmallTitle(
                                text = "最近称重",
                                modifier = Modifier.weight(1f),
                            )
                            if (state.allRecords.isNotEmpty()) {
                                Text(
                                    text = "全部 ${state.allRecords.size} 条 ›",
                                    color = colors.primary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(onClick = onOpenAllRecords)
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                        ) {
                            if (state.recentItems.isEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp, vertical = 20.dp),
                                ) {
                                    Text(
                                        text = "等待首次上秤记录",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.onSurface,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "站在已绑定的体重秤上，稳定后将自动锁定保存并描绘趋势曲线。",
                                        style = MiuixTheme.textStyles.body2,
                                        color = colors.onSurfaceVariantSummary,
                                    )
                                }
                            } else {
                                Column {
                                    state.recentItems.forEachIndexed { idx, item ->
                                        MiuixRecordRow(
                                            item = item,
                                            showDate = true,
                                            canQuickRetry = canManualSend(item.record),
                                            onQuickRetry = { onQuickRetryRecord(item.record) },
                                            onClick = { onOpenRecordDetail(item.record) },
                                        )
                                        if (idx < state.recentItems.lastIndex) {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(horizontal = 16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Calm, zero-clutter first-run onboarding stage shown when no device is paired and DB is empty.
 */
@Composable
private fun UnboundWelcomeStage(
    onStartBinding: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val accents = LocalWeightAccents.current

    Card(
        modifier = modifier.fillMaxWidth(),
        insideMargin = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Start,
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(accents.morningContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = WeightIcons.Overview,
                    contentDescription = null,
                    tint = accents.morning,
                    modifier = Modifier.size(28.dp),
                )
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = "连接你的蓝牙体重秤",
                style = MiuixTheme.textStyles.title3,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "绑定后保持后台守候，每天直接上秤即可实时查看变化、自动区分早晚曲线并同步数据。",
                style = MiuixTheme.textStyles.body2,
                color = colors.onSurfaceVariantSummary,
            )

            Spacer(Modifier.height(20.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(accents.subtleSurface)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OnboardingStepRow("1", "允许蓝牙发现权限", "仅用于本地直连体重秤，不收集位置信息")
                OnboardingStepRow("2", "轻踩唤醒体重秤", "待秤面数字亮起，广播信号即会自动识别")
                OnboardingStepRow("3", "点选设备完成绑定", "后续每次上秤自动弹出实时表盘并保存")
            }

            Spacer(Modifier.height(20.dp))

            TextButton(
                text = "开始搜索体重秤",
                onClick = onStartBinding,
                colors = ButtonDefaults.textButtonColorsPrimary(),
                modifier = Modifier.fillMaxWidth(),
                minHeight = 50.dp,
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = "兼容小米体重秤 1/2、小米/华米体脂秤 (MIBFS/MIBCS) 及标准蓝牙秤 (0x181D)",
                fontSize = 11.sp,
                color = colors.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
private fun OnboardingStepRow(number: String, title: String, subtitle: String) {
    val colors = MiuixTheme.colorScheme
    val accents = LocalWeightAccents.current

    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .padding(top = 1.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(accents.morningContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = number,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = accents.onMorningContainer,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = colors.onSurface,
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = colors.onSurfaceVariantSummary,
            )
        }
    }
}

/**
 * Unified Weight Readout + Circadian Dual-Curve Stage eliminating fragmented card stacking.
 */
@Composable
private fun UnifiedWeightTrendStage(
    state: WeightUiState,
    onSelectPeriod: (Int) -> Unit,
    onSelectSeriesFilter: (ChartSeriesFilter) -> Unit,
    onSelectChartRecord: (WeightRecord?) -> Unit,
    onWindowEndChanged: (Long) -> Unit,
    onResetToToday: () -> Unit,
    onOpenRecordDetail: (WeightRecord) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val accents = LocalWeightAccents.current
    val latest = state.allRecords.lastOrNull()
    val target = state.selectedChartRecord ?: latest
    val targetItem = target?.let { state.recordItemsById[it.id] }
    val isInspecting = state.selectedChartRecord != null

    val weightStr = target?.let { String.format(Locale.US, "%.2f", it.weight) } ?: "—"
    val morning = target?.let { state.periods.isMorning(it.timeMillis) } ?: true

    Card(
        modifier = modifier.fillMaxWidth(),
        insideMargin = PaddingValues(18.dp),
    ) {
        Column {
            // 1. Dynamic Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isInspecting) "选中快照" else "最新体重",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isInspecting) colors.primary else colors.onSurfaceVariantSummary,
                    )
                    if (target != null) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = formatDate(target.timeMillis, "MM月dd日 HH:mm"),
                            fontSize = 12.sp,
                            color = colors.onSurfaceVariantSummary,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (morning) "● 上午" else "◆ 下午",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (morning) accents.morning else accents.afternoon,
                        )
                    }
                }

                if (isInspecting && target != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MiuixPillTag(
                            text = "详情",
                            containerColor = colors.secondaryContainer,
                            contentColor = colors.onSurface,
                            onClick = { onOpenRecordDetail(target) },
                        )
                        MiuixPillTag(
                            text = "返回最新",
                            containerColor = accents.morningContainer,
                            contentColor = accents.onMorningContainer,
                            onClick = { onSelectChartRecord(null) },
                        )
                    }
                } else if (target != null) {
                    val parsed = target.parsedState()
                    val statusLabel = when (parsed) {
                        RecordState.SUCCESS -> "✓ 已同步"
                        RecordState.FAILED -> "! 同步未确认"
                        RecordState.PENDING, RecordState.SENDING -> "同步中"
                        RecordState.LOCAL -> "已存本机"
                    }
                    val statusFg = when (parsed) {
                        RecordState.SUCCESS -> accents.success
                        RecordState.FAILED -> accents.danger
                        RecordState.PENDING, RecordState.SENDING -> accents.warning
                        RecordState.LOCAL -> colors.onSurfaceVariantSummary
                    }
                    Text(
                        text = statusLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = statusFg,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenRecordDetail(target) }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // 2. Main Tabular Weight Readout + Contextual Deltas
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (target != null) Modifier.clickable { onOpenRecordDetail(target) } else Modifier),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SplitWeightReadout(
                    formattedWeight = weightStr,
                    mainSize = 52.sp,
                    unitSize = 17.sp,
                    textColor = colors.onSurface,
                    mutedColor = colors.onSurfaceVariantSummary,
                    showUnit = target != null,
                )

                if (target != null) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier.padding(bottom = 6.dp),
                    ) {
                        if (isInspecting && latest != null && target.id != latest.id) {
                            MiuixPillTag(
                                text = "距最新 ${formatSignedDelta(target.weight - latest.weight)}",
                                containerColor = colors.secondaryContainer,
                                contentColor = colors.onSurface,
                            )
                        } else if (targetItem?.deltaFromPrevSamePeriod != null) {
                            MiuixPillTag(
                                text = "较前次${targetItem.periodLabel} ${formatSignedDelta(targetItem.deltaFromPrevSamePeriod)}",
                                containerColor = if (morning) accents.morningContainer else accents.afternoonContainer,
                                contentColor = if (morning) accents.onMorningContainer else accents.onAfternoonContainer,
                            )
                        } else if (targetItem?.deltaFromPrevAny != null) {
                            MiuixPillTag(
                                text = "较上次 ${formatSignedDelta(targetItem.deltaFromPrevAny)}",
                                containerColor = colors.secondaryContainer,
                                contentColor = colors.onSurface,
                            )
                        }

                        if (!isInspecting && targetItem?.deltaFromPrevSamePeriod != null && targetItem.deltaFromPrevAny != null &&
                            state.allRecords.size >= 2 && state.allRecords[state.allRecords.size - 2].let { prev ->
                                state.periods.isMorning(prev.timeMillis) != morning
                            }
                        ) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "较上次称重 ${formatSignedDelta(targetItem.deltaFromPrevAny)}",
                                fontSize = 11.sp,
                                color = colors.onSurfaceVariantSummary,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // 3. Period Window Selector (7d / 30d / 1y)
            val periodValues = listOf(7, 30, 365)
            val selectedIdx = periodValues.indexOf(state.chartPeriod).coerceAtLeast(0)
            TabRowWithContour(
                tabs = listOf("近 7 天", "近 30 天", "近一年"),
                selectedTabIndex = selectedIdx,
                onTabSelected = { onSelectPeriod(periodValues[it]) },
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(12.dp))

            // 4. Interactive Circadian Dual Summary Tiles (Tap to isolate Morning / Afternoon curve)
            val insight = state.windowInsight
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircadianSummaryChip(
                    title = "● 上午曲线",
                    latestWeight = insight.morningLatest?.weight ?: state.latestMorning?.weight,
                    avgWeight = insight.morningStats.takeIf { it.count > 0 }?.average,
                    active = state.chartSeriesFilter == ChartSeriesFilter.MORNING,
                    accentColor = accents.morning,
                    activeBg = accents.morningContainer,
                    onClick = { onSelectSeriesFilter(ChartSeriesFilter.MORNING) },
                    modifier = Modifier.weight(1f),
                )
                CircadianSummaryChip(
                    title = "◆ 下午曲线",
                    latestWeight = insight.afternoonLatest?.weight ?: state.latestAfternoon?.weight,
                    avgWeight = insight.afternoonStats.takeIf { it.count > 0 }?.average,
                    active = state.chartSeriesFilter == ChartSeriesFilter.AFTERNOON,
                    accentColor = accents.afternoon,
                    activeBg = accents.afternoonContainer,
                    onClick = { onSelectSeriesFilter(ChartSeriesFilter.AFTERNOON) },
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(12.dp))

            // 5. Natural Gesture Dual-Curve Canvas
            WeightChartCanvas(
                records = state.allRecords,
                periods = state.periods,
                periodDays = state.chartPeriod,
                windowEnd = state.chartWindowEnd,
                isAtToday = insight.isAtToday,
                seriesFilter = state.chartSeriesFilter,
                selectedRecord = state.selectedChartRecord,
                onSelectRecord = onSelectChartRecord,
                onWindowEndChanged = onWindowEndChanged,
                onResetToToday = onResetToToday,
            )

            // 6. Compact Window Stats Footer
            if (insight.overallStats.count > 0) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CompactStatItem("区间最低", String.format(Locale.US, "%.2f", insight.overallStats.min))
                    CompactStatItem("区间均值", String.format(Locale.US, "%.2f", insight.overallStats.average))
                    CompactStatItem("区间最高", String.format(Locale.US, "%.2f", insight.overallStats.max))
                    CompactStatItem(
                        label = if (insight.circadianGapKg != null) "早晚均差" else "记录次数",
                        value = insight.circadianGapKg?.let { formatSignedDelta(it, includeUnit = false) }
                            ?: "${insight.overallStats.count} 次",
                    )
                }
            }
        }
    }
}

@Composable
private fun CircadianSummaryChip(
    title: String,
    latestWeight: Double?,
    avgWeight: Double?,
    active: Boolean,
    accentColor: androidx.compose.ui.graphics.Color,
    activeBg: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val accents = LocalWeightAccents.current

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) activeBg else accents.subtleSurface)
            .border(
                width = 1.dp,
                color = if (active) accentColor.copy(alpha = 0.55f) else androidx.compose.ui.graphics.Color.Transparent,
                shape = RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = accentColor,
            )
            if (active) {
                Text(
                    text = "单看中",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = accentColor,
                )
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = when {
                avgWeight != null -> String.format(Locale.US, "均值 %.2f kg", avgWeight)
                latestWeight != null -> String.format(Locale.US, "最新 %.2f kg", latestWeight)
                else -> "暂无该段记录"
            },
            fontSize = 12.sp,
            color = if (avgWeight != null || latestWeight != null) colors.onSurface else colors.onSurfaceVariantSummary,
        )
    }
}

@Composable
private fun CompactStatItem(label: String, value: String) {
    val colors = MiuixTheme.colorScheme
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = colors.onSurfaceVariantSummary,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurface,
        )
    }
}
