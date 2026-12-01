/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder.ui.compose.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.freeyourgadget.weightrecorder.BuildConfig
import org.freeyourgadget.weightrecorder.domain.WeighingPeriods
import org.freeyourgadget.weightrecorder.ui.compose.ScaleLinkState
import org.freeyourgadget.weightrecorder.ui.compose.TimePickerTarget
import org.freeyourgadget.weightrecorder.ui.compose.WeightUiState
import org.freeyourgadget.weightrecorder.ui.compose.components.MiuixPillTag
import org.freeyourgadget.weightrecorder.ui.compose.components.PeriodTimelineBar
import org.freeyourgadget.weightrecorder.ui.compose.theme.LocalWeightAccents
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical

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
    val colors = MiuixTheme.colorScheme
    val accents = LocalWeightAccents.current
    val scrollBehavior = MiuixScrollBehavior()
    val focusManager = LocalFocusManager.current
    val cfg = state.settingsState

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = "设置",
                scrollBehavior = scrollBehavior,
                actions = {
                    Text(
                        text = "选项即时生效",
                        fontSize = 12.sp,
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
                top = innerPadding.calculateTopPadding() + 4.dp,
                bottom = 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // 1. Circadian Rhythm Configuration (Instant-save + 24h bar + Quick Presets)
            item(key = "periods") {
                Column {
                    SmallTitle(text = "昼夜称重节律")
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                    ) {
                        Column {
                            Column(
                                modifier = Modifier.padding(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 16.dp,
                                    bottom = 12.dp,
                                )
                            ) {
                                PeriodTimelineBar(
                                    morningStart = cfg.morningStart,
                                    morningEnd = cfg.morningEnd,
                                )

                                Spacer(Modifier.height(12.dp))

                                // Quick circadian schedule presets (concise labels, zero truncation)
                                val presets = listOf(
                                    Triple("标准 00–12", 0, 12 * 60),
                                    Triple("早起 05–12", 5 * 60, 12 * 60),
                                    Triple("晚起 06–14", 6 * 60, 14 * 60),
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    presets.forEach { (label, pStart, pEnd) ->
                                        val selected = cfg.morningStart == pStart && cfg.morningEnd == pEnd
                                        MiuixPillTag(
                                            text = label,
                                            containerColor = if (selected) accents.morningContainer else accents.subtleSurface,
                                            contentColor = if (selected) accents.onMorningContainer else colors.onSurfaceVariantSummary,
                                            onClick = { onApplyPeriodPreset(pStart, pEnd) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }

                                if (cfg.periodError != null) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = cfg.periodError,
                                        color = accents.danger,
                                        fontSize = 12.sp,
                                    )
                                }
                            }

                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                            ArrowPreference(
                                title = "上午开始时间",
                                summary = "包含该时刻",
                                onClick = { onOpenTimePicker(TimePickerTarget.MORNING_START) },
                                endActions = {
                                    Text(
                                        text = WeighingPeriods.time(cfg.morningStart),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.primary,
                                    )
                                },
                            )

                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                            ArrowPreference(
                                title = "上午结束时间",
                                summary = "该时刻起归入下午时段",
                                onClick = { onOpenTimePicker(TimePickerTarget.MORNING_END) },
                                endActions = {
                                    Text(
                                        text = WeighingPeriods.time(cfg.morningEnd),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.primary,
                                    )
                                },
                            )

                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "下午时段（自动计算）",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.onSurface,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "调整后历史记录会自动按新时段重算曲线归属",
                                        fontSize = 12.sp,
                                        color = colors.onSurfaceVariantSummary,
                                    )
                                }
                                MiuixPillTag(
                                    text = cfg.afternoonRangeText,
                                    containerColor = accents.afternoonContainer,
                                    contentColor = accents.onAfternoonContainer,
                                )
                            }
                        }
                    }
                }
            }

            // 2. Webhook Sync Configuration (Instant toggles + Inline URL save)
            item(key = "webhook") {
                Column {
                    SmallTitle(text = "Webhook 自动同步")
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                    ) {
                        Column {
                            SwitchPreference(
                                checked = cfg.webhookEnabled || cfg.pendingEnableAfterUrlSave,
                                onCheckedChange = onSetWebhookEnabled,
                                title = "启用 Webhook 推送",
                                summary = "每次实时称重锁定后自动通过 HTTP/HTTPS POST 推送",
                            )

                            Column(
                                modifier = Modifier.padding(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 4.dp,
                                    bottom = 12.dp,
                                )
                            ) {
                                TextField(
                                    value = cfg.endpointDraft,
                                    onValueChange = onUpdateEndpointDraft,
                                    label = "https://your-server.example/webhook",
                                    useLabelAsPlaceholder = true,
                                    singleLine = true,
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
                                    Text(
                                        text = cfg.endpointError,
                                        color = accents.danger,
                                        fontSize = 12.sp,
                                    )
                                } else if (cfg.endpointSavedHint != null) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "✓ ${cfg.endpointSavedHint}",
                                        color = accents.success,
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
                                        TextButton(
                                            text = "还原",
                                            onClick = {
                                                focusManager.clearFocus()
                                                onDiscardEndpointDraft()
                                            },
                                            minHeight = 40.dp,
                                            modifier = Modifier.weight(0.8f),
                                        )
                                        TextButton(
                                            text = if (cfg.pendingEnableAfterUrlSave) "保存并启用" else "保存地址",
                                            onClick = {
                                                focusManager.clearFocus()
                                                onSaveEndpointDraft()
                                            },
                                            colors = ButtonDefaults.textButtonColorsPrimary(),
                                            minHeight = 40.dp,
                                            modifier = Modifier.weight(1.4f),
                                        )
                                    }
                                }

                                Spacer(Modifier.height(10.dp))
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(accents.subtleSurface)
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                ) {
                                    Text(
                                        text = "请求体：{\"timestamp\": 1791244800, \"weight\": 70.25}",
                                        fontSize = 11.sp,
                                        color = colors.onSurfaceVariantSummary,
                                    )
                                    Text(
                                        text = "成功响应：HTTP 2xx 且 {\"status\": 0, \"message\": \"...\"}",
                                        fontSize = 11.sp,
                                        color = colors.onSurfaceVariantSummary,
                                    )
                                }
                            }

                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                            Column(modifier = Modifier.alpha(if (cfg.webhookEnabled) 1f else 0.6f)) {
                                SwitchPreference(
                                    checked = cfg.morningWebhook,
                                    onCheckedChange = onSetMorningWebhook,
                                    title = "上午记录自动推送",
                                    summary = if (!cfg.morningWebhook) "关闭后上午记录仅保存在本机" else null,
                                )

                                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                                SwitchPreference(
                                    checked = cfg.afternoonWebhook,
                                    onCheckedChange = onSetAfternoonWebhook,
                                    title = "下午记录自动推送",
                                    summary = if (!cfg.afternoonWebhook) "关闭后下午记录仅保存在本机" else null,
                                )
                            }
                        }
                    }
                }
            }

            // 3. Scale Device & System Permissions
            item(key = "device_and_permissions") {
                Column {
                    SmallTitle(text = "设备与权限健康度")
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                    ) {
                        Column {
                            val isBound = state.linkState != ScaleLinkState.UNBOUND
                            ArrowPreference(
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
                                endActions = {
                                    Text(
                                        text = if (isBound) "管理" else "绑定",
                                        fontSize = 13.sp,
                                        color = colors.primary,
                                        fontWeight = FontWeight.Medium,
                                    )
                                },
                            )

                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                            ArrowPreference(
                                title = "蓝牙发现与连接权限",
                                summary = if (state.hasBluetoothPermission) "已授权 · 支持前台与后台自动监听" else "未授权 · 无法发现或连接体重秤",
                                onClick = { if (!state.hasBluetoothPermission) onRequestBluetoothPermission() },
                                endActions = {
                                    MiuixPillTag(
                                        text = if (state.hasBluetoothPermission) "已就绪" else "去授权",
                                        containerColor = if (state.hasBluetoothPermission) accents.successContainer else accents.warningContainer,
                                        contentColor = if (state.hasBluetoothPermission) accents.onSuccessContainer else accents.onWarningContainer,
                                    )
                                },
                            )

                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                            ArrowPreference(
                                title = "常驻守候与同步结果通知",
                                summary = if (!state.needsNotificationPermission) {
                                    "已允许 · 后台上秤与 Webhook 回执可在通知栏查看"
                                } else {
                                    "建议开启，以便后台称重时通过通知栏进入仪表盘"
                                },
                                onClick = { if (state.needsNotificationPermission) onRequestNotificationPermission() },
                                endActions = {
                                    MiuixPillTag(
                                        text = if (!state.needsNotificationPermission) "已就绪" else "去开启",
                                        containerColor = if (!state.needsNotificationPermission) accents.successContainer else accents.warningContainer,
                                        contentColor = if (!state.needsNotificationPermission) accents.onSuccessContainer else accents.onWarningContainer,
                                    )
                                },
                            )
                        }
                    }
                }
            }

            // 4. About & Version Update
            item(key = "about") {
                Column {
                    SmallTitle(text = "关于与版本更新")
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                    ) {
                        ArrowPreference(
                            title = if (state.isCheckingUpdate) "正在检查新版本…" else "检查应用更新",
                            summary = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · 源自 Gadgetbridge · AGPL-3.0",
                            onClick = onCheckUpdate,
                            endActions = {
                                MiuixPillTag(
                                    text = "v${BuildConfig.VERSION_NAME}",
                                    containerColor = accents.subtleSurface,
                                    contentColor = colors.onSurfaceVariantSummary,
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}
