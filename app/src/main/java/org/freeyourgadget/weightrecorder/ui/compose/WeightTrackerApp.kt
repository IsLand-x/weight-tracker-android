/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder.ui.compose

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import org.freeyourgadget.weightrecorder.ble.ScaleScanner
import org.freeyourgadget.weightrecorder.sync.AppUpdateManager
import org.freeyourgadget.weightrecorder.ui.compose.components.AppUpdateDialog
import org.freeyourgadget.weightrecorder.ui.compose.components.DeviceControlSheet
import org.freeyourgadget.weightrecorder.ui.compose.components.MiuixTimePickerSheet
import org.freeyourgadget.weightrecorder.ui.compose.components.RecordDetailSheet
import org.freeyourgadget.weightrecorder.ui.compose.components.ScaleScanSheet
import org.freeyourgadget.weightrecorder.ui.compose.components.WeightIcons
import org.freeyourgadget.weightrecorder.ui.compose.screens.LiveWeighingOverlay
import org.freeyourgadget.weightrecorder.ui.compose.screens.OverviewScreen
import org.freeyourgadget.weightrecorder.ui.compose.screens.RecordsScreen
import org.freeyourgadget.weightrecorder.ui.compose.screens.SettingsScreen
import org.freeyourgadget.weightrecorder.ui.compose.theme.WeightTrackerTheme
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun WeightTrackerApp(
    controller: WeightAppController,
    onPrimaryLinkAction: () -> Unit,
    onRefreshLink: () -> Unit,
    onResumeTracking: () -> Unit,
    onPauseTracking: () -> Unit,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onSelectCandidate: (ScaleScanner.Candidate) -> Unit,
    onRequestBluetoothPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onCheckUpdate: () -> Unit,
    onConfirmUpdate: (AppUpdateManager.UpdateInfo) -> Unit,
) {
    WeightTrackerTheme {
        val colors = MiuixTheme.colorScheme
        val state by controller.state.collectAsState()

        BackHandler(enabled = state.liveWeighing == null && state.activeTab != AppTab.OVERVIEW) {
            controller.selectTab(AppTab.OVERVIEW)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.surface)
        ) {
            Scaffold(
                bottomBar = {
                    NavigationBar(showDivider = true) {
                        val items = listOf(
                            Triple(AppTab.OVERVIEW, "概览", WeightIcons.Overview),
                            Triple(AppTab.RECORDS, "记录", WeightIcons.Records),
                            Triple(AppTab.SETTINGS, "设置", WeightIcons.Settings),
                        )
                        items.forEach { (tab, title, icon) ->
                            NavigationBarItem(
                                selected = state.activeTab == tab,
                                onClick = { controller.selectTab(tab) },
                                icon = icon,
                                label = title,
                            )
                        }
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = innerPadding.calculateBottomPadding())
                ) {
                    AnimatedContent(
                        targetState = state.activeTab,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(140))
                        },
                        label = "tabTransition",
                    ) { tab ->
                        when (tab) {
                            AppTab.OVERVIEW -> OverviewScreen(
                                state = state,
                                onStatusCapsuleBodyClick = {
                                    when (state.linkState) {
                                        ScaleLinkState.UNBOUND -> onStartScan()
                                        ScaleLinkState.PERMISSION_MISSING -> onRequestBluetoothPermission()
                                        ScaleLinkState.BLUETOOTH_OFF -> onPrimaryLinkAction()
                                        else -> controller.openDeviceSheet()
                                    }
                                },
                                onStatusCapsuleActionClick = onPrimaryLinkAction,
                                onOpenScanner = onStartScan,
                                onSelectPeriod = controller::setChartPeriod,
                                onSelectSeriesFilter = controller::setChartSeriesFilter,
                                onSelectChartRecord = controller::selectChartRecord,
                                onWindowEndChanged = controller::setChartWindowEnd,
                                onResetToToday = controller::resetChartWindowToToday,
                                onOpenRecordDetail = controller::openRecordDetail,
                                onQuickRetryRecord = { controller.retryRecord(it) },
                                canManualSend = controller::canManualSend,
                                onJumpToFailedRecords = controller::jumpToFailedRecords,
                                onOpenAllRecords = { controller.selectTab(AppTab.RECORDS) },
                            )
                            AppTab.RECORDS -> RecordsScreen(
                                state = state,
                                onSelectFilter = controller::setRecordsFilter,
                                onOpenRecordDetail = controller::openRecordDetail,
                                onQuickRetryRecord = { controller.retryRecord(it) },
                                canManualSend = controller::canManualSend,
                            )
                            AppTab.SETTINGS -> SettingsScreen(
                                state = state,
                                onOpenTimePicker = controller::openTimePicker,
                                onApplyPeriodPreset = { start, end -> controller.updateMorningPeriod(start, end) },
                                onSetWebhookEnabled = { controller.setWebhookEnabled(it) },
                                onSetMorningWebhook = controller::setMorningWebhookEnabled,
                                onSetAfternoonWebhook = controller::setAfternoonWebhookEnabled,
                                onUpdateEndpointDraft = controller::updateEndpointDraft,
                                onSaveEndpointDraft = { controller.saveEndpointDraft() },
                                onDiscardEndpointDraft = controller::discardEndpointDraft,
                                onOpenDeviceControl = controller::openDeviceSheet,
                                onOpenScanner = onStartScan,
                                onRequestBluetoothPermission = onRequestBluetoothPermission,
                                onRequestNotificationPermission = onRequestNotificationPermission,
                                onCheckUpdate = onCheckUpdate,
                            )
                        }
                    }
                }
            }

            RecordDetailSheet(
                record = state.detailRecord,
                recordItem = state.detailRecord?.let { state.recordItemsById[it.id] },
                periods = state.periods,
                canManualSend = state.detailRecord?.let { controller.canManualSend(it) } ?: false,
                onDismiss = controller::closeRecordDetail,
                onRetrySend = { state.detailRecord?.let { controller.retryRecord(it) } },
                onDelete = { state.detailRecord?.let { controller.deleteRecord(it) } },
            )

            DeviceControlSheet(
                show = state.showDeviceSheet,
                deviceName = state.deviceName,
                deviceAddress = state.deviceAddress,
                deviceTypeLabel = state.deviceTypeLabel,
                deviceModel = state.deviceModel,
                deviceStatus = state.deviceStatus,
                linkState = state.linkState,
                onPrimaryLinkAction = onPrimaryLinkAction,
                onRefreshLink = onRefreshLink,
                onResumeTracking = onResumeTracking,
                onPauseTracking = onPauseTracking,
                onSwitchDevice = onStartScan,
                onDismiss = controller::closeDeviceSheet,
            )

            ScaleScanSheet(
                show = state.showScaleScanner,
                candidates = state.scanCandidates,
                status = state.scanStatus,
                isScanning = state.isScanning,
                onSelect = { candidate ->
                    controller.closeScaleScanner()
                    onSelectCandidate(candidate)
                },
                onRescan = onStartScan,
                onDismiss = {
                    onStopScan()
                    controller.closeScaleScanner()
                },
            )

            MiuixTimePickerSheet(
                target = state.timePickerTarget,
                morningStart = state.settingsState.morningStart,
                morningEnd = state.settingsState.morningEnd,
                onConfirm = { newStart, newEnd ->
                    controller.updateMorningPeriod(newStart, newEnd)
                },
                onDismiss = controller::closeTimePicker,
            )

            AppUpdateDialog(
                updateInfo = state.availableUpdate,
                onConfirm = onConfirmUpdate,
                onDismiss = { controller.setAvailableUpdate(null) },
            )

            AnimatedVisibility(
                visible = state.liveWeighing != null,
                enter = fadeIn(tween(200)) + slideInVertically(tween(240)) { it / 7 },
                exit = fadeOut(tween(160)) + slideOutVertically(tween(200)) { it / 7 },
            ) {
                state.liveWeighing?.let { live ->
                    LiveWeighingOverlay(
                        live = live,
                        canRetryMatchedRecord = live.matchedRecord?.let { controller.canManualSend(it) } ?: false,
                        onRetryMatchedRecord = { controller.retryRecord(it) },
                        onSelectMaximum = controller::setGaugeMaximum,
                        onDismiss = controller::dismissLiveWeighing,
                    )
                }
            }
        }
    }
}
