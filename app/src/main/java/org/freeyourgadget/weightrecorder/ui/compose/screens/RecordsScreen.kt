/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder.ui.compose.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.freeyourgadget.weightrecorder.domain.WeightRecord
import org.freeyourgadget.weightrecorder.ui.compose.WeightUiState
import org.freeyourgadget.weightrecorder.ui.compose.components.MiuixPillTag
import org.freeyourgadget.weightrecorder.ui.compose.components.MiuixRecordRow
import org.freeyourgadget.weightrecorder.ui.compose.components.SyncAlertBanner
import org.freeyourgadget.weightrecorder.ui.compose.theme.LocalWeightAccents
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical

@Composable
fun RecordsScreen(
    state: WeightUiState,
    onSelectFilter: (Int) -> Unit,
    onOpenRecordDetail: (WeightRecord) -> Unit,
    onQuickRetryRecord: (WeightRecord) -> Unit,
    canManualSend: (WeightRecord) -> Boolean,
) {
    val colors = MiuixTheme.colorScheme
    val accents = LocalWeightAccents.current
    val scrollBehavior = MiuixScrollBehavior()
    val hasFailed = state.failedSyncRecords.isNotEmpty()

    val tabs = if (hasFailed) {
        listOf("全部", "上午", "下午", "待确认 (${state.failedSyncRecords.size})")
    } else {
        listOf("全部", "上午", "下午")
    }
    val selectedIdx = state.recordsFilter.coerceIn(0, tabs.lastIndex)

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = "称重记录",
                scrollBehavior = scrollBehavior,
                actions = {
                    Text(
                        text = "共 ${state.visibleRecordCount} 条",
                        fontSize = 13.sp,
                        color = colors.onSurfaceVariantSummary,
                        modifier = Modifier.padding(end = 16.dp),
                    )
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .overScrollVertical()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 6.dp,
                bottom = 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "filter_bar") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                ) {
                    TabRowWithContour(
                        tabs = tabs,
                        selectedTabIndex = selectedIdx,
                        onTabSelected = onSelectFilter,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (hasFailed && selectedIdx != 3) {
                item(key = "failed_banner") {
                    SyncAlertBanner(
                        failedCount = state.failedSyncRecords.size,
                        onActionClick = { onSelectFilter(3) },
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
            }

            if (state.groupedRecords.isEmpty()) {
                item(key = "empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 72.dp, start = 32.dp, end = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = when (selectedIdx) {
                                1 -> "暂无上午时段记录"
                                2 -> "暂无下午时段记录"
                                3 -> "所有记录均已处理完毕"
                                else -> "暂无历史称重记录"
                            },
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.onSurface,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (state.allRecords.isEmpty()) {
                                "绑定体重秤后，每次上秤稳定数据将自动按日归档于此。"
                            } else {
                                "切换上方时段标签可查看其他时段的称重记录。"
                            },
                            style = MiuixTheme.textStyles.body2,
                            color = colors.onSurfaceVariantSummary,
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
                            Text(
                                text = group.dayLabel,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurfaceVariantSummary,
                            )
                            if (group.relativeTag != null) {
                                Spacer(Modifier.width(8.dp))
                                MiuixPillTag(
                                    text = group.relativeTag,
                                    containerColor = accents.morningContainer,
                                    contentColor = accents.onMorningContainer,
                                )
                            }
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                        ) {
                            Column {
                                group.items.forEachIndexed { idx, item ->
                                    MiuixRecordRow(
                                        item = item,
                                        showDate = false,
                                        canQuickRetry = canManualSend(item.record),
                                        onQuickRetry = { onQuickRetryRecord(item.record) },
                                        onClick = { onOpenRecordDetail(item.record) },
                                    )
                                    if (idx < group.items.lastIndex) {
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
