/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder.ui.compose.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.freeyourgadget.weightrecorder.BuildConfig
import org.freeyourgadget.weightrecorder.domain.WeighingPeriods
import org.freeyourgadget.weightrecorder.ui.compose.ScaleLinkState
import org.freeyourgadget.weightrecorder.ui.compose.TimePickerTarget
import org.freeyourgadget.weightrecorder.ui.compose.WeightUiState
import org.freeyourgadget.weightrecorder.ui.compose.components.PeriodTimelineBar
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanButton
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanButtonStyle
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanCard
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanDivider
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanSectionHeader
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanSettingRow
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanSwitchRow
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanText
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanTextField
import org.freeyourgadget.weightrecorder.ui.compose.components.SmartisanTopBar
import org.freeyourgadget.weightrecorder.ui.compose.theme.SmartisanTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: WeightUiState,
    onOpenTimePicker: (TimePickerTarget) -> Unit,
    onApplyPeriodPreset: (Int, Int) -> Unit,
    onSetWebhookEnabled: (Boolean) -> Unit,
    onSetMorningWebhook: (Boolean) -> Unit,
    onSetAfternoonWebhook: (Boolean) -> Unit,
    onUpdateEndpointDraft: (String) -> Unit,
    onSaveEndpointDraft: () -> Unit,
    onDiscardEndpointDraft: () -> Unit,
    onOpenDeviceControl: () -> Unit,
    onOpenScanner: () -> Unit,
    onRequestBluetoothPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onCheckUpdate: () -> Unit,
) {
    val colors = SmartisanTheme.colors
    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 4 }
    }
    val focusManager = LocalFocusManager.current
    val cfg = state.settingsState

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        SmartisanTopBar(
            title = "设置",
            scrolled = isScrolled,
            trailing = {
                SmartisanText(
                    text = "即时生效",
                    fontSize = 12.sp,
                    color = colors.textTertiary,
                )
            },
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item(key = "periods") {
                Column {
                    SmartisanSectionHeader(text = "昼夜称重节律")
                    SmartisanCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = 16.dp,
                                bottom = 14.dp,
                            )
                        ) {
                            PeriodTimelineBar(
                                morningStart = cfg.morningStart,
                                morningEnd = cfg.morningEnd,
                            )

                            Spacer(Modifier.height(12.dp))

                            val presets = listOf(
                                Triple("标准 00–12", 0, 12 * 60),
                                Triple("早起 05–12", 5 * 60, 12 * 60),
                                Triple("晚起 06–14", 6 * 60, 14 * 60),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                presets.forEach { (label, pStart, pEnd) ->
                                    val selected = cfg.morningStart == pStart && cfg.morningEnd == pEnd
                                    val chipShape = RoundedCornerShape(7.dp)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(32.dp)
                                            .clip(chipShape)
                                            .background(if (selected) colors.card else colors.recessedSubtle)
                                            .border(
                                                width = if (selected) 1.dp else 0.5.dp,
                                                color = if (selected) colors.accentPrimary else colors.cardBorder,
                                                shape = chipShape,
                                            )
                                            .clickable { onApplyPeriodPreset(pStart, pEnd) }
                                            .padding(horizontal = 6.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        SmartisanText(
                                            text = label,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            fontFeatureSettings = "tnum",
                                            color = if (selected) colors.accentPrimary else colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }

                            if (cfg.periodError != null) {
                                Spacer(Modifier.height(8.dp))
                                SmartisanText(
                                    text = cfg.periodError,
                                    color = colors.accentHammerRed,
                                    fontSize = 12.sp,
                                )
                            }
                        }

                        SmartisanDivider()

                        SmartisanSettingRow(
                            title = "上午开始时间",
                            summary = "包含该时刻",
                            onClick = { onOpenTimePicker(TimePickerTarget.MORNING_START) },
                            endContent = {
                                SmartisanText(
                                    text = WeighingPeriods.time(cfg.morningStart),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = "tnum",
                                    color = colors.accentPrimary,
                                )
                            },
                        )

                        SmartisanDivider()

                        SmartisanSettingRow(
                            title = "上午结束时间",
                            summary = "该时刻起归入下午时段",
                            onClick = { onOpenTimePicker(TimePickerTarget.MORNING_END) },
                            endContent = {
                                SmartisanText(
                                    text = WeighingPeriods.time(cfg.morningEnd),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = "tnum",
                                    color = colors.accentPrimary,
                                )
                            },
                        )

                        SmartisanDivider()

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 54.dp)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                itemVerticalAlignment = Alignment.CenterVertically,
                            ) {
                                SmartisanText(
                                    text = "下午时段（自动计算）",
                                    style = SmartisanTheme.typography.rowTitle,
                                    color = colors.textPrimary,
                                    modifier = Modifier.padding(end = 12.dp),
                                )
                                SmartisanText(
                                    text = cfg.afternoonRangeText,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = "tnum",
                                    color = colors.textSecondary,
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            SmartisanText(
                                text = "调整后历史记录会自动按新时段重算曲线归属",
                                style = SmartisanTheme.typography.rowSubtitle,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }
            }

            item(key = "webhook") {
                Column {
                    SmartisanSectionHeader(text = "Webhook 自动同步")
                    SmartisanCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                    ) {
                        SmartisanSwitchRow(
                            title = "启用 Webhook 推送",
                            summary = "每次实时称重锁定后自动通过 HTTP/HTTPS POST 推送",
                            checked = cfg.webhookEnabled || cfg.pendingEnableAfterUrlSave,
                            onCheckedChange = onSetWebhookEnabled,
                        )

                        Column(
                            modifier = Modifier.padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = 2.dp,
                                bottom = 14.dp,
                            )
                        ) {
                            SmartisanTextField(
                                value = cfg.endpointDraft,
                                onValueChange = onUpdateEndpointDraft,
                                placeholder = "https://your-server.example/webhook",
                                isError = cfg.endpointError != null,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Uri,
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        focusManager.clearFocus()
                                        onSaveEndpointDraft()
                                    },
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )

                            if (cfg.endpointError != null) {
                                Spacer(Modifier.height(6.dp))
                                SmartisanText(
                                    text = cfg.endpointError,
                                    color = colors.accentHammerRed,
                                    fontSize = 12.sp,
                                )
                            } else if (cfg.endpointSavedHint != null) {
                                Spacer(Modifier.height(6.dp))
                                SmartisanText(
                                    text = cfg.endpointSavedHint,
                                    color = colors.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }

                            if (cfg.isEndpointDirty) {
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    SmartisanButton(
                                        text = "还原",
                                        onClick = {
                                            focusManager.clearFocus()
                                            onDiscardEndpointDraft()
                                        },
                                        style = SmartisanButtonStyle.Secondary,
                                        height = 38.dp,
                                        fontSize = 13.5.sp,
                                        modifier = Modifier.weight(0.8f),
                                    )
                                    SmartisanButton(
                                        text = if (cfg.pendingEnableAfterUrlSave) "保存并启用" else "保存地址",
                                        onClick = {
                                            focusManager.clearFocus()
                                            onSaveEndpointDraft()
                                        },
                                        style = SmartisanButtonStyle.Primary,
                                        height = 38.dp,
                                        fontSize = 13.5.sp,
                                        modifier = Modifier.weight(1.4f),
                                    )
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            val noteShape = RoundedCornerShape(8.dp)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(noteShape)
                                    .background(colors.recessedSubtle)
                                    .border(0.5.dp, colors.cardBorder, noteShape)
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                SmartisanText(
                                    text = "请求体：{\"timestamp\": 1791244800, \"weight\": 70.25}",
                                    style = SmartisanTheme.typography.caption,
                                    color = colors.textSecondary,
                                )
                                SmartisanText(
                                    text = "成功响应：HTTP 2xx 且 {\"status\": 0, \"message\": \"...\"}",
                                    style = SmartisanTheme.typography.caption,
                                    color = colors.textSecondary,
                                )
                            }
                        }

                        SmartisanDivider()

                        Column(modifier = Modifier.alpha(if (cfg.webhookEnabled) 1f else 0.45f)) {
                            SmartisanSwitchRow(
                                title = "上午记录自动推送",
                                summary = if (!cfg.morningWebhook) "关闭后上午记录仅保存在本机" else null,
                                checked = cfg.morningWebhook,
                                onCheckedChange = onSetMorningWebhook,
                            )

                            SmartisanDivider()

                            SmartisanSwitchRow(
                                title = "下午记录自动推送",
                                summary = if (!cfg.afternoonWebhook) "关闭后下午记录仅保存在本机" else null,
                                checked = cfg.afternoonWebhook,
                                onCheckedChange = onSetAfternoonWebhook,
                            )
                        }
                    }
                }
            }

            item(key = "device_and_permissions") {
                Column {
                    SmartisanSectionHeader(text = "设备与权限健康度")
                    SmartisanCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                    ) {
                        val isBound = state.linkState != ScaleLinkState.UNBOUND
                        SmartisanSettingRow(
                            title = if (isBound) state.deviceName else "尚未绑定体重秤",
                            summary = if (isBound) {
                                listOfNotNull(
                                    state.deviceTypeLabel.takeIf { it.isNotEmpty() },
                                    state.deviceModel.takeIf { it.isNotEmpty() },
                                    state.deviceAddress.takeIf { it.isNotEmpty() },
                                ).joinToString(" · ")
                            } else {
                                "点击扫描附近的小米体重秤/体脂秤或标准蓝牙秤"
                            },
                            onClick = if (isBound) onOpenDeviceControl else onOpenScanner,
                            endContent = {
                                SmartisanText(
                                    text = if (isBound) "管理" else "绑定",
                                    fontSize = 13.sp,
                                    color = colors.accentPrimary,
                                    fontWeight = FontWeight.Medium,
                                )
                            },
                        )

                        SmartisanDivider()

                        SmartisanSettingRow(
                            title = "蓝牙发现与连接权限",
                            summary = if (state.hasBluetoothPermission) "已授权 · 支持前台与后台自动监听" else "未授权 · 无法发现或连接体重秤",
                            onClick = { if (!state.hasBluetoothPermission) onRequestBluetoothPermission() },
                            showChevron = !state.hasBluetoothPermission,
                            endContent = {
                                SmartisanText(
                                    text = if (state.hasBluetoothPermission) "已就绪" else "去授权",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (state.hasBluetoothPermission) colors.textSecondary else colors.accentPrimary,
                                )
                            },
                        )

                        SmartisanDivider()

                        SmartisanSettingRow(
                            title = "常驻守候与同步结果通知",
                            summary = if (!state.needsNotificationPermission) {
                                "已允许 · 后台上秤与 Webhook 回执可在通知栏查看"
                            } else {
                                "建议开启，以便后台称重时通过通知栏进入仪表盘"
                            },
                            onClick = { if (state.needsNotificationPermission) onRequestNotificationPermission() },
                            showChevron = state.needsNotificationPermission,
                            endContent = {
                                SmartisanText(
                                    text = if (!state.needsNotificationPermission) "已就绪" else "去开启",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (!state.needsNotificationPermission) colors.textSecondary else colors.accentPrimary,
                                )
                            },
                        )
                    }
                }
            }

            item(key = "about") {
                Column {
                    SmartisanSectionHeader(text = "关于与版本更新")
                    SmartisanCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                    ) {
                        SmartisanSettingRow(
                            title = if (state.isCheckingUpdate) "正在检查新版本…" else "检查应用更新",
                            summary = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · 源自 Gadgetbridge · AGPL-3.0",
                            onClick = onCheckUpdate,
                            endContent = {
                                SmartisanText(
                                    text = "v${BuildConfig.VERSION_NAME}",
                                    fontSize = 13.sp,
                                    fontFeatureSettings = "tnum",
                                    color = colors.textSecondary,
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}
