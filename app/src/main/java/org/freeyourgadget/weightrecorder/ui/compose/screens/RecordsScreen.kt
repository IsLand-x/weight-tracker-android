/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder.ui.compose.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.freeyourgadget.weightrecorder.domain.WeightRecord
import org.freeyourgadget.weightrecorder.ui.compose.WeightUiState
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanCard
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanDivider
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanIcon
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanRecordRow
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanSegmentedControl
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanTag
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanText
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanTopBar
import org.freeyourgadget.weightrecorder.ui.compose.components.SyncAlertBanner
import org.freeyourgadget.weightrecorder.ui.compose.components.WeightIcons
import org.freeyourgadget.weightrecorder.ui.compose.theme.SmartisanTheme

@Composable
fun RecordsScreen(
    state: WeightUiState,
    onSelectFilter: (Int) -> Unit,
    onOpenRecordDetail: (WeightRecord) -> Unit,
    onQuickRetryRecord: (WeightRecord) -> Unit,
    canManualSend: (WeightRecord) -> Boolean,
) {
    val colors = SmartisanTheme.colors
    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 4 }
    }
    val hasFailed = state.failedSyncRecords.isNotEmpty()

    val tabs = if (hasFailed) {
        listOf("全部", "上午", "下午", "待确认 (${state.failedSyncRecords.size})")
    } else {
        listOf("全部", "上午", "下午")
    }
    val selectedIdx = state.recordsFilter.coerceIn(0, tabs.lastIndex)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        SmartisanTopBar(
            title = "称重记录",
            scrolled = isScrolled,
            trailing = {
                SmartisanText(
                    text = "共 ${state.visibleRecordCount} 条",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum",
                    color = colors.textSecondary,
                )
            },
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(top = 10.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "filter_bar") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                ) {
                    SmartisanSegmentedControl(
                        tabs = tabs,
                        selectedTabIndex = selectedIdx,
                        onTabSelected = onSelectFilter,
                        unselectedLabelColors = if (hasFailed) mapOf(3 to colors.accentHammerRed) else emptyMap(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (hasFailed && selectedIdx != 3) {
                item(key = "failed_banner") {
                    SyncAlertBanner(
                        failedCount = state.failedSyncRecords.size,
                        onActionClick = { onSelectFilter(3) },
                        modifier = Modifier.padding(horizontal = 14.dp),
                    )
                }
            }

            if (state.groupedRecords.isEmpty()) {
                item(key = "empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 76.dp, start = 32.dp, end = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        SmartisanIcon(
                            imageVector = if (state.allRecords.isEmpty()) WeightIcons.Overview else WeightIcons.Records,
                            contentDescription = null,
                            tint = colors.textTertiary,
                            modifier = Modifier.size(40.dp),
                        )
                        Spacer(Modifier.height(14.dp))
                        SmartisanText(
                            text = when (selectedIdx) {
                                1 -> "暂无上午时段记录"
                                2 -> "暂无下午时段记录"
                                3 -> "所有记录均已处理完毕"
                                else -> "暂无历史称重记录"
                            },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textPrimary,
                        )
                        Spacer(Modifier.height(6.dp))
                        SmartisanText(
                            text = if (state.allRecords.isEmpty()) {
                                "绑定体重秤后，每次上秤稳定数据将自动按日归档于此。"
                            } else {
                                "切换上方时段标签可查看其他时段的称重记录。"
                            },
                            fontSize = 13.sp,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                items(state.groupedRecords, key = { it.dayKey }) { group ->
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 16.dp, top = 4.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SmartisanText(
                                text = group.dayLabel,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum",
                                color = colors.textSecondary,
                            )
                            if (group.relativeTag != null) {
                                Spacer(Modifier.width(8.dp))
                                SmartisanTag(
                                    text = group.relativeTag,
                                    containerColor = Color.Transparent,
                                    contentColor = colors.textSecondary,
                                    borderColor = colors.cardBorder,
                                )
                            }
                        }

                        SmartisanCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp),
                        ) {
                            group.items.forEachIndexed { idx, item ->
                                SmartisanRecordRow(
                                    item = item,
                                    showDate = false,
                                    canQuickRetry = canManualSend(item.record),
                                    onQuickRetry = { onQuickRetryRecord(item.record) },
                                    onClick = { onOpenRecordDetail(item.record) },
                                )
                                if (idx < group.items.lastIndex) {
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
