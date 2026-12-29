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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.freeyourgadget.weightrecorder.domain.RecordState
import org.freeyourgadget.weightrecorder.domain.WeightRecord
import org.freeyourgadget.weightrecorder.ui.compose.ChartSeriesFilter
import org.freeyourgadget.weightrecorder.ui.compose.ScaleLinkState
import org.freeyourgadget.weightrecorder.ui.compose.WeightUiState
import org.freeyourgadget.weightrecorder.ui.compose.components.DeviceStatusPlate
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanButton
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanButtonStyle
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanCard
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanDivider
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanIcon
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanRecordRow
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanSectionHeader
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanSegmentedControl
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanTag
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanText
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanTopBar
import org.freeyourgadget.weightrecorder.ui.compose.components.SplitWeightReadout
import org.freeyourgadget.weightrecorder.ui.compose.components.SyncAlertBanner
import org.freeyourgadget.weightrecorder.ui.compose.components.WeightChartCanvas
import org.freeyourgadget.weightrecorder.ui.compose.components.WeightIcons
import org.freeyourgadget.weightrecorder.ui.compose.components.formatDate
import org.freeyourgadget.weightrecorder.ui.compose.components.formatSignedDelta
import org.freeyourgadget.weightrecorder.ui.compose.theme.SmartisanTheme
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
    val colors = SmartisanTheme.colors
    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 4 }
    }
    val isFreshUnbound = state.linkState == ScaleLinkState.UNBOUND && state.allRecords.isEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        SmartisanTopBar(
            title = "体重记录",
            scrolled = isScrolled,
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(top = 10.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (isFreshUnbound) {
                item(key = "onboarding") {
                    UnboundWelcomeStage(
                        onStartBinding = onOpenScanner,
                        modifier = Modifier.padding(horizontal = 14.dp),
                    )
                }
            } else {
                item(key = "status_plate") {
                    DeviceStatusPlate(
                        linkState = state.linkState,
                        deviceName = state.deviceName,
                        rawStatus = state.deviceStatus,
                        justRefreshed = state.linkRefreshHint,
                        onBodyClick = onStatusCapsuleBodyClick,
                        onActionClick = onStatusCapsuleActionClick,
                        modifier = Modifier.padding(horizontal = 14.dp),
                    )
                }

                if (state.failedSyncRecords.isNotEmpty()) {
                    item(key = "sync_alert") {
                        SyncAlertBanner(
                            failedCount = state.failedSyncRecords.size,
                            onActionClick = onJumpToFailedRecords,
                            modifier = Modifier.padding(horizontal = 14.dp),
                        )
                    }
                }

                item(key = "unified_stage") {
                    UnifiedWeightTrendStage(
                        state = state,
                        onSelectPeriod = onSelectPeriod,
                        onSelectSeriesFilter = onSelectSeriesFilter,
                        onSelectChartRecord = onSelectChartRecord,
                        onWindowEndChanged = onWindowEndChanged,
                        onResetToToday = onResetToToday,
                        onOpenRecordDetail = onOpenRecordDetail,
                        modifier = Modifier.padding(horizontal = 14.dp),
                    )
                }

                item(key = "recent_stream") {
                    Column {
                        SmartisanSectionHeader(
                            text = "最近称重",
                            trailing = if (state.allRecords.isNotEmpty()) {
                                {
                                    SmartisanText(
                                        text = "全部 ${state.allRecords.size} 条 ›",
                                        color = colors.accentPrimary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFeatureSettings = "tnum",
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable(onClick = onOpenAllRecords)
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            } else {
                                null
                            },
                        )

                        SmartisanCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp),
                        ) {
                            if (state.recentItems.isEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp, vertical = 20.dp),
                                ) {
                                    SmartisanText(
                                        text = "等待首次上秤记录",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textPrimary,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    SmartisanText(
                                        text = "站上已绑定的体重秤，稳定后自动保存并绘制趋势。",
                                        fontSize = 13.sp,
                                        color = colors.textSecondary,
                                    )
                                }
                            } else {
                                state.recentItems.forEachIndexed { idx, item ->
                                    SmartisanRecordRow(
                                        item = item,
                                        showDate = true,
                                        canQuickRetry = canManualSend(item.record),
                                        onQuickRetry = { onQuickRetryRecord(item.record) },
                                        onClick = { onOpenRecordDetail(item.record) },
                                    )
                                    if (idx < state.recentItems.lastIndex) {
                                        SmartisanDivider(startIndent = 64.dp, endIndent = 16.dp)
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

@Composable
private fun UnboundWelcomeStage(
    onStartBinding: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SmartisanTheme.colors

    SmartisanCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 22.dp),
    ) {
        val trayShape = RoundedCornerShape(12.dp)
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(trayShape)
                .background(colors.recessedSubtle)
                .border(0.5.dp, colors.cardBorder, trayShape),
            contentAlignment = Alignment.Center,
        ) {
            SmartisanIcon(
                imageVector = WeightIcons.Overview,
                contentDescription = null,
                tint = colors.accentPrimary,
                modifier = Modifier.size(26.dp),
            )
        }

        Spacer(Modifier.height(16.dp))

        SmartisanText(
            text = "连接蓝牙体重秤",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
        )
        Spacer(Modifier.height(6.dp))
        SmartisanText(
            text = "绑定后保持后台守候，每天直接上秤即可实时查看变化、自动区分早晚曲线并同步数据。",
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = colors.textSecondary,
        )

        Spacer(Modifier.height(18.dp))

        val boardShape = RoundedCornerShape(10.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(boardShape)
                .background(colors.recessedSubtle)
                .border(0.5.dp, colors.cardBorder, boardShape)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OnboardingStepRow("1", "允许蓝牙发现权限", "仅用于本地直连体重秤，不收集位置信息")
            OnboardingStepRow("2", "轻踩唤醒体重秤", "待秤面数字亮起，广播信号即会自动识别")
            OnboardingStepRow("3", "点选设备完成绑定", "后续每次上秤自动弹出实时秤盘并保存")
        }

        Spacer(Modifier.height(18.dp))

        SmartisanButton(
            text = "开始搜索体重秤",
            onClick = onStartBinding,
            style = SmartisanButtonStyle.Primary,
            height = 46.dp,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(10.dp))

        SmartisanText(
            text = "兼容小米体重秤 1/2、小米/华米体脂秤 (MIBFS/MIBCS) 及标准蓝牙秤 (0x181D)",
            fontSize = 11.sp,
            color = colors.textTertiary,
        )
    }
}

@Composable
private fun OnboardingStepRow(number: String, title: String, subtitle: String) {
    val colors = SmartisanTheme.colors
    val badgeShape = RoundedCornerShape(6.dp)

    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .padding(top = 1.dp)
                .size(20.dp)
                .clip(badgeShape)
                .background(colors.card)
                .border(0.5.dp, colors.cardBorder, badgeShape),
            contentAlignment = Alignment.Center,
        ) {
            SmartisanText(
                text = number,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum",
                color = colors.accentPrimary,
            )
        }
        Spacer(Modifier.width(10.dp))
        Column {
            SmartisanText(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary,
            )
            SmartisanText(
                text = subtitle,
                fontSize = 12.sp,
                color = colors.textSecondary,
            )
        }
    }
}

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
    val colors = SmartisanTheme.colors
    val latest = state.allRecords.lastOrNull()
    val target = state.selectedChartRecord ?: latest
    val targetItem = target?.let { state.recordItemsById[it.id] }
    val isInspecting = state.selectedChartRecord != null

    val weightStr = target?.let { String.format(Locale.US, "%.2f", it.weight) } ?: "—"
    val morning = target?.let { state.periods.isMorning(it.timeMillis) } ?: true

    SmartisanCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SmartisanText(
                    text = if (isInspecting) "选中快照" else "最新体重",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isInspecting) colors.accentPrimary else colors.textSecondary,
                )
                if (target != null) {
                    Spacer(Modifier.width(8.dp))
                    SmartisanText(
                        text = "${formatDate(target.timeMillis, "MM月dd日 HH:mm")} · ${if (morning) "上午" else "下午"}",
                        fontSize = 12.sp,
                        fontFeatureSettings = "tnum",
                        color = colors.textSecondary,
                    )
                }
            }

            if (isInspecting && target != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmartisanTag(
                        text = "详情",
                        containerColor = Color.Transparent,
                        contentColor = colors.textPrimary,
                        borderColor = colors.cardBorder,
                        onClick = { onOpenRecordDetail(target) },
                    )
                    SmartisanTag(
                        text = "返回最新",
                        containerColor = Color.Transparent,
                        contentColor = colors.accentPrimary,
                        borderColor = colors.accentPrimary.copy(alpha = 0.40f),
                        onClick = { onSelectChartRecord(null) },
                    )
                }
            } else if (target != null) {
                val parsed = target.parsedState()
                val statusLabel = when (parsed) {
                    RecordState.SUCCESS -> "已同步"
                    RecordState.FAILED -> "同步未确认"
                    RecordState.PENDING, RecordState.SENDING -> "同步中"
                    RecordState.LOCAL -> "已存本机"
                }
                val statusFg = when (parsed) {
                    RecordState.FAILED -> colors.accentHammerRed
                    else -> colors.textTertiary
                }
                SmartisanText(
                    text = statusLabel,
                    fontSize = 12.sp,
                    fontWeight = if (parsed == RecordState.FAILED) FontWeight.Medium else FontWeight.Normal,
                    color = statusFg,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onOpenRecordDetail(target) }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                )
            }
        }

        Spacer(Modifier.height(6.dp))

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
                unitSize = 16.sp,
                textColor = colors.textPrimary,
                mutedColor = colors.textSecondary,
                showUnit = target != null,
            )

            if (target != null) {
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.padding(bottom = 6.dp),
                ) {
                    val primaryDeltaText = when {
                        isInspecting && latest != null && target.id != latest.id ->
                            "距最新 ${formatSignedDelta(target.weight - latest.weight)}"
                        targetItem?.deltaFromPrevSamePeriod != null ->
                            "较前次${targetItem.periodLabel} ${formatSignedDelta(targetItem.deltaFromPrevSamePeriod)}"
                        targetItem?.deltaFromPrevAny != null ->
                            "较上次 ${formatSignedDelta(targetItem.deltaFromPrevAny)}"
                        else -> null
                    }
                    if (primaryDeltaText != null) {
                        SmartisanTag(
                            text = primaryDeltaText,
                            containerColor = Color.Transparent,
                            contentColor = colors.textSecondary,
                            borderColor = colors.cardBorder,
                        )
                    }

                    if (!isInspecting && targetItem?.deltaFromPrevSamePeriod != null && targetItem.deltaFromPrevAny != null &&
                        state.allRecords.size >= 2 && state.allRecords[state.allRecords.size - 2].let { prev ->
                            state.periods.isMorning(prev.timeMillis) != morning
                        }
                    ) {
                        Spacer(Modifier.height(4.dp))
                        SmartisanText(
                            text = "较上次称重 ${formatSignedDelta(targetItem.deltaFromPrevAny)}",
                            fontSize = 11.sp,
                            fontFeatureSettings = "tnum",
                            color = colors.textTertiary,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        val periodValues = listOf(7, 30, 365)
        val selectedIdx = periodValues.indexOf(state.chartPeriod).coerceAtLeast(0)
        SmartisanSegmentedControl(
            tabs = listOf("近 7 天", "近 30 天", "近一年"),
            selectedTabIndex = selectedIdx,
            onTabSelected = { onSelectPeriod(periodValues[it]) },
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(12.dp))

        val insight = state.windowInsight
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CircadianSummaryTile(
                marker = "●",
                title = "上午曲线",
                latestWeight = insight.morningLatest?.weight ?: state.latestMorning?.weight,
                avgWeight = insight.morningStats.takeIf { it.count > 0 }?.average,
                active = state.chartSeriesFilter == ChartSeriesFilter.MORNING,
                accentColor = colors.accentPrimary,
                onClick = { onSelectSeriesFilter(ChartSeriesFilter.MORNING) },
                modifier = Modifier.weight(1f),
            )
            CircadianSummaryTile(
                marker = "◆",
                title = "下午曲线",
                latestWeight = insight.afternoonLatest?.weight ?: state.latestAfternoon?.weight,
                avgWeight = insight.afternoonStats.takeIf { it.count > 0 }?.average,
                active = state.chartSeriesFilter == ChartSeriesFilter.AFTERNOON,
                accentColor = colors.accentAfternoon,
                onClick = { onSelectSeriesFilter(ChartSeriesFilter.AFTERNOON) },
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(12.dp))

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

        if (insight.overallStats.count > 0) {
            Spacer(Modifier.height(12.dp))
            SmartisanDivider(startIndent = 0.dp, endIndent = 0.dp)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CompactStatItem("区间最低", String.format(Locale.US, "%.2f", insight.overallStats.min), Modifier.weight(1f))
                CompactStatItem("区间均值", String.format(Locale.US, "%.2f", insight.overallStats.average), Modifier.weight(1f))
                CompactStatItem("区间最高", String.format(Locale.US, "%.2f", insight.overallStats.max), Modifier.weight(1f))
                CompactStatItem(
                    label = if (insight.circadianGapKg != null) "早晚均差" else "记录次数",
                    value = insight.circadianGapKg?.let { formatSignedDelta(it, includeUnit = false) }
                        ?: "${insight.overallStats.count} 次",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun CircadianSummaryTile(
    marker: String,
    title: String,
    latestWeight: Double?,
    avgWeight: Double?,
    active: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SmartisanTheme.colors
    val shape = RoundedCornerShape(10.dp)

    Column(
        modifier = modifier
            .clip(shape)
            .background(if (active) colors.card else colors.recessedSubtle)
            .border(
                width = if (active) 1.dp else 0.5.dp,
                color = if (active) accentColor else colors.cardBorder,
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SmartisanText(
                    text = marker,
                    fontSize = 10.sp,
                    color = accentColor,
                )
                Spacer(Modifier.width(5.dp))
                SmartisanText(
                    text = title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary,
                )
            }
            if (active) {
                SmartisanText(
                    text = "单看中",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = accentColor,
                )
            }
        }
        Spacer(Modifier.height(3.dp))
        SmartisanText(
            text = when {
                avgWeight != null -> String.format(Locale.US, "均值 %.2f kg", avgWeight)
                latestWeight != null -> String.format(Locale.US, "最新 %.2f kg", latestWeight)
                else -> "暂无该段记录"
            },
            fontSize = 12.sp,
            fontFeatureSettings = "tnum",
            color = if (avgWeight != null || latestWeight != null) colors.textSecondary else colors.textTertiary,
        )
    }
}

@Composable
private fun CompactStatItem(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = SmartisanTheme.colors
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SmartisanText(
            text = label,
            fontSize = 11.sp,
            color = colors.textSecondary,
        )
        Spacer(Modifier.height(2.dp))
        SmartisanText(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum",
            color = colors.textPrimary,
        )
    }
}
