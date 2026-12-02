/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder.ui.compose

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.freeyourgadget.weightrecorder.ScaleService
import org.freeyourgadget.weightrecorder.ble.ScaleScanner
import org.freeyourgadget.weightrecorder.data.SettingsRepository
import org.freeyourgadget.weightrecorder.data.WeightRepository
import org.freeyourgadget.weightrecorder.domain.ChartWindow
import org.freeyourgadget.weightrecorder.domain.RecordState
import org.freeyourgadget.weightrecorder.domain.WebhookContract
import org.freeyourgadget.weightrecorder.domain.WeighingPeriods
import org.freeyourgadget.weightrecorder.domain.WeightRecord
import org.freeyourgadget.weightrecorder.domain.WeightStats
import org.freeyourgadget.weightrecorder.sync.AppUpdateManager
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

enum class AppTab(val label: String) {
    OVERVIEW("概览"),
    RECORDS("记录"),
    SETTINGS("设置"),
}

enum class ScaleLinkState {
    UNBOUND,
    PERMISSION_MISSING,
    BLUETOOTH_OFF,
    PAUSED,
    LISTENING,
    CONNECTED,
}

enum class ChartSeriesFilter {
    ALL,
    MORNING,
    AFTERNOON,
}

enum class TimePickerTarget {
    MORNING_START,
    MORNING_END,
}

data class RecordItemUi(
    val record: WeightRecord,
    val isMorning: Boolean,
    val periodLabel: String,
    val deltaFromPrevSamePeriod: Double?,
    val deltaFromPrevAny: Double?,
)

data class DayRecordGroup(
    val dayKey: String,
    val dayLabel: String,
    val relativeTag: String?,
    val items: List<RecordItemUi>,
) {
    val records: List<WeightRecord> get() = items.map { it.record }
}

data class WindowInsightState(
    val windowStart: Long = 0L,
    val windowEnd: Long = 0L,
    val isAtToday: Boolean = true,
    val overallStats: WeightStats = WeightStats.compute(emptyList()),
    val morningStats: WeightStats = WeightStats.compute(emptyList()),
    val afternoonStats: WeightStats = WeightStats.compute(emptyList()),
    val morningLatest: WeightRecord? = null,
    val afternoonLatest: WeightRecord? = null,
    val circadianGapKg: Double? = null,
)

data class SettingsState(
    val morningStart: Int = WeighingPeriods.DEFAULT_START,
    val morningEnd: Int = WeighingPeriods.DEFAULT_END,
    val webhookEnabled: Boolean = false,
    val savedEndpoint: String = "",
    val endpointDraft: String = "",
    val pendingEnableAfterUrlSave: Boolean = false,
    val endpointError: String? = null,
    val endpointSavedHint: String? = null,
    val morningWebhook: Boolean = true,
    val afternoonWebhook: Boolean = true,
    val periodError: String? = null,
) {
    val isEndpointDirty: Boolean
        get() = endpointDraft.trim() != savedEndpoint || pendingEnableAfterUrlSave

    val afternoonRangeText: String
        get() = if (morningStart != morningEnd) {
            WeighingPeriods(morningStart, morningEnd).afternoonRange()
        } else {
            "开始与结束时间不能相同"
        }

    val morningRangeText: String
        get() = if (morningStart != morningEnd) {
            WeighingPeriods(morningStart, morningEnd).morningRange()
        } else {
            "--:--"
        }
}

data class LiveWeighingState(
    val sessionStartedAt: Long,
    val weightKg: Double,
    val stable: Boolean,
    val maximum: Int,
    val isMorning: Boolean,
    val periodLabel: String,
    val baselineAnyWeight: Double?,
    val baselineSamePeriodWeight: Double?,
    val matchedRecord: WeightRecord? = null,
) {
    val deltaFromAny: Double?
        get() = baselineAnyWeight?.let { weightKg - it }

    val deltaFromSamePeriod: Double?
        get() = baselineSamePeriodWeight?.let { weightKg - it }
}

data class WeightUiState(
    val activeTab: AppTab = AppTab.OVERVIEW,
    val allRecords: List<WeightRecord> = emptyList(),
    val recordItemsById: Map<Long, RecordItemUi> = emptyMap(),
    val recentItems: List<RecordItemUi> = emptyList(),
    val latestMorning: WeightRecord? = null,
    val latestAfternoon: WeightRecord? = null,
    val failedSyncRecords: List<WeightRecord> = emptyList(),
    val periods: WeighingPeriods = WeighingPeriods(WeighingPeriods.DEFAULT_START, WeighingPeriods.DEFAULT_END),
    val chartPeriod: Int = 7,
    val chartWindowEnd: Long = ChartWindow.dayEnd(System.currentTimeMillis()),
    val chartSeriesFilter: ChartSeriesFilter = ChartSeriesFilter.ALL,
    val selectedChartRecord: WeightRecord? = null,
    val windowStats: WeightStats = WeightStats.compute(emptyList()),
    val windowInsight: WindowInsightState = WindowInsightState(),
    val recordsFilter: Int = 0, // 0 = All, 1 = Morning, 2 = Afternoon, 3 = Failed Sync
    val groupedRecords: List<DayRecordGroup> = emptyList(),
    val visibleRecordCount: Int = 0,
    val deviceAddress: String = "",
    val deviceName: String = "未选择体重秤",
    val deviceTypeLabel: String = "",
    val deviceModel: String = "",
    val deviceStatus: String = "点击选择体重秤",
    val deviceTracking: Boolean = false,
    val deviceConnected: Boolean = false,
    val hasBluetoothPermission: Boolean = true,
    val isBluetoothEnabled: Boolean = true,
    val needsNotificationPermission: Boolean = false,
    val linkState: ScaleLinkState = ScaleLinkState.UNBOUND,
    val linkRefreshHint: Boolean = false,
    val settingsState: SettingsState = SettingsState(),
    val detailRecord: WeightRecord? = null,
    val showDeviceSheet: Boolean = false,
    val showScaleScanner: Boolean = false,
    val scanCandidates: List<ScaleScanner.Candidate> = emptyList(),
    val scanStatus: String = "请轻踩体重秤唤醒，保持秤面亮起",
    val isScanning: Boolean = false,
    val timePickerTarget: TimePickerTarget? = null,
    val liveWeighing: LiveWeighingState? = null,
    val isCheckingUpdate: Boolean = false,
    val availableUpdate: AppUpdateManager.UpdateInfo? = null,
) {
    val recentRecords: List<WeightRecord> get() = recentItems.map { it.record }
}

class WeightAppController(
    private val weights: WeightRepository,
    private val settings: SettingsRepository,
) {
    private val _state = MutableStateFlow(WeightUiState())
    val state: StateFlow<WeightUiState> = _state.asStateFlow()

    init {
        refreshAll(resetSettingsDraft = true)
    }

    fun selectTab(tab: AppTab) {
        _state.update { it.copy(activeTab = tab) }
        if (tab == AppTab.SETTINGS && !_state.value.settingsState.isEndpointDirty) {
            syncSettingsFromRepo(preserveDraft = false)
        }
    }

    fun updateEnvironment(
        hasBluetoothPermission: Boolean,
        isBluetoothEnabled: Boolean,
        needsNotificationPermission: Boolean,
    ) {
        _state.update { current ->
            val nextLink = resolveLinkState(
                address = current.deviceAddress,
                hasPermission = hasBluetoothPermission,
                btEnabled = isBluetoothEnabled,
                tracking = current.deviceTracking,
                connected = current.deviceConnected,
            )
            current.copy(
                hasBluetoothPermission = hasBluetoothPermission,
                isBluetoothEnabled = isBluetoothEnabled,
                needsNotificationPermission = needsNotificationPermission,
                linkState = nextLink,
            )
        }
    }

    fun refreshAll(resetSettingsDraft: Boolean = false) {
        val records = weights.getAllRecords()
        val periods = settings.getPeriods()
        val chartPeriod = settings.getChartPeriod()

        // Enrich chronological records with deltas vs previous overall & previous same-period
        val itemMap = LinkedHashMap<Long, RecordItemUi>(records.size)
        val itemList = ArrayList<RecordItemUi>(records.size)
        var lastAnyWeight: Double? = null
        var lastMorningWeight: Double? = null
        var lastAfternoonWeight: Double? = null
        var latestMorning: WeightRecord? = null
        var latestAfternoon: WeightRecord? = null

        for (r in records) {
            val morning = periods.isMorning(r.timeMillis)
            val prevSame = if (morning) lastMorningWeight else lastAfternoonWeight
            val prevAny = lastAnyWeight
            val ui = RecordItemUi(
                record = r,
                isMorning = morning,
                periodLabel = periods.label(r.timeMillis),
                deltaFromPrevSamePeriod = prevSame?.let { r.weight - it },
                deltaFromPrevAny = prevAny?.let { r.weight - it },
            )
            itemMap[r.id] = ui
            itemList.add(ui)

            lastAnyWeight = r.weight
            if (morning) {
                lastMorningWeight = r.weight
                latestMorning = r
            } else {
                lastAfternoonWeight = r.weight
                latestAfternoon = r
            }
        }

        val recentItems = itemList.takeLast(3).reversed()
        val failedRecords = if (settings.isWebhookEnabled()) {
            records.filter { it.parsedState() == RecordState.FAILED }.reversed()
        } else {
            emptyList()
        }

        val current = _state.value
        val todayEnd = ChartWindow.dayEnd(System.currentTimeMillis())
        val effectiveWindowEnd = if (current.chartPeriod != chartPeriod || current.windowInsight.isAtToday) {
            todayEnd
        } else {
            current.chartWindowEnd.coerceAtMost(todayEnd)
        }
        val insight = computeWindowInsight(records, periods, effectiveWindowEnd, chartPeriod, todayEnd)

        val preservedSelected = current.selectedChartRecord?.let { sel ->
            records.find { it.id == sel.id }
        }
        val preservedDetail = current.detailRecord?.let { det ->
            records.find { it.id == det.id }
        }

        var activeRecordsFilter = current.recordsFilter
        if (activeRecordsFilter == 3 && failedRecords.isEmpty()) {
            activeRecordsFilter = 0
        }
        val (groups, visibleCount) = buildRecordGroups(itemList, activeRecordsFilter)

        val address = settings.getDeviceAddress()
        val tracking = settings.isTracking()
        val status = settings.getConnectionStatus()
        val connected = tracking && (
            ScaleService.isGattConnected() ||
                (!ScaleService.isRunning() && status.startsWith("已连接"))
            )
        val linkState = resolveLinkState(
            address = address,
            hasPermission = current.hasBluetoothPermission,
            btEnabled = current.isBluetoothEnabled,
            tracking = tracking,
            connected = connected,
        )
        // Auto-dismiss connection prompt sheet as soon as the scale links up!
        val autoCloseLinkSheets = !current.deviceConnected && connected

        val updatedLive = current.liveWeighing?.let { live ->
            val matched = records.lastOrNull { r ->
                r.timeMillis >= live.sessionStartedAt - 15_000L &&
                    abs(r.weight - live.weightKg) < 0.02
            }
            live.copy(matchedRecord = matched)
        }

        _state.update { st ->
            st.copy(
                allRecords = records,
                recordItemsById = itemMap,
                recentItems = recentItems,
                latestMorning = latestMorning,
                latestAfternoon = latestAfternoon,
                failedSyncRecords = failedRecords,
                periods = periods,
                chartPeriod = chartPeriod,
                chartWindowEnd = effectiveWindowEnd,
                selectedChartRecord = preservedSelected,
                windowStats = insight.overallStats,
                windowInsight = insight,
                recordsFilter = activeRecordsFilter,
                groupedRecords = groups,
                visibleRecordCount = visibleCount,
                deviceAddress = address,
                deviceName = settings.getDeviceName(),
                deviceTypeLabel = settings.getDeviceTypeLabel(),
                deviceModel = settings.getDeviceModel(),
                deviceStatus = status,
                deviceTracking = tracking,
                deviceConnected = connected,
                linkState = linkState,
                showDeviceSheet = if (autoCloseLinkSheets) false else st.showDeviceSheet,
                showScaleScanner = if (autoCloseLinkSheets) false else st.showScaleScanner,
                detailRecord = preservedDetail,
                liveWeighing = updatedLive,
            )
        }

        syncSettingsFromRepo(preserveDraft = !resetSettingsDraft)
    }

    // --- Chart & Trend Controls ---

    fun setChartPeriod(period: Int) {
        settings.setChartPeriod(period)
        val todayEnd = ChartWindow.dayEnd(System.currentTimeMillis())
        val current = _state.value
        val insight = computeWindowInsight(current.allRecords, current.periods, todayEnd, period, todayEnd)
        _state.update {
            it.copy(
                chartPeriod = period,
                chartWindowEnd = todayEnd,
                selectedChartRecord = null,
                windowStats = insight.overallStats,
                windowInsight = insight,
            )
        }
    }

    fun setChartWindowEnd(windowEnd: Long) {
        val current = _state.value
        val todayEnd = ChartWindow.dayEnd(System.currentTimeMillis())
        val boundedEnd = if (current.allRecords.isEmpty()) {
            todayEnd
        } else {
            val earliest = minOf(
                todayEnd,
                ChartWindow.endForFirstDay(current.allRecords.first().timeMillis, current.chartPeriod),
            )
            windowEnd.coerceIn(earliest, todayEnd)
        }
        val insight = computeWindowInsight(
            current.allRecords,
            current.periods,
            boundedEnd,
            current.chartPeriod,
            todayEnd,
        )
        _state.update {
            it.copy(
                chartWindowEnd = boundedEnd,
                selectedChartRecord = null,
                windowStats = insight.overallStats,
                windowInsight = insight,
            )
        }
    }

    fun resetChartWindowToToday() {
        setChartWindowEnd(ChartWindow.dayEnd(System.currentTimeMillis()))
    }

    fun setChartSeriesFilter(filter: ChartSeriesFilter) {
        _state.update { current ->
            val toggled = if (current.chartSeriesFilter == filter && filter != ChartSeriesFilter.ALL) {
                ChartSeriesFilter.ALL
            } else {
                filter
            }
            current.copy(chartSeriesFilter = toggled)
        }
    }

    fun selectChartRecord(record: WeightRecord?) {
        _state.update { it.copy(selectedChartRecord = record) }
    }

    // --- Records List & Detail Controls ---

    fun setRecordsFilter(filter: Int) {
        val items = _state.value.allRecords.mapNotNull { _state.value.recordItemsById[it.id] }
        val (groups, count) = buildRecordGroups(items, filter)
        _state.update {
            it.copy(
                recordsFilter = filter,
                groupedRecords = groups,
                visibleRecordCount = count,
            )
        }
    }

    fun jumpToFailedRecords() {
        val failed = _state.value.failedSyncRecords
        if (failed.size == 1) {
            openRecordDetail(failed.first())
        } else if (failed.isNotEmpty()) {
            setRecordsFilter(3)
            selectTab(AppTab.RECORDS)
        }
    }

    fun openRecordDetail(record: WeightRecord) {
        _state.update { it.copy(detailRecord = record) }
    }

    fun closeRecordDetail() {
        _state.update { it.copy(detailRecord = null) }
    }

    fun canManualSend(record: WeightRecord): Boolean {
        return record.parsedState().canManualSend() &&
            settings.getEndpointForTime(record.timeMillis).isNotEmpty()
    }

    fun retryRecord(record: WeightRecord): Boolean {
        val enqueued = weights.retryOrSendRecord(record)
        if (enqueued) {
            refreshAll()
        }
        return enqueued
    }

    fun deleteRecord(record: WeightRecord) {
        weights.deleteRecord(record.id)
        _state.update {
            it.copy(
                detailRecord = if (it.detailRecord?.id == record.id) null else it.detailRecord,
                selectedChartRecord = if (it.selectedChartRecord?.id == record.id) null else it.selectedChartRecord,
            )
        }
        refreshAll()
    }

    // --- Device Control & Scanner Sheets ---

    /**
     * Checks scale connection upon entering the app. If not actively connected (and not currently in
     * live weighing), presents the reusable connection/scanner sheet (which the user can dismiss anytime).
     */
    fun checkScaleLinkOnAppEntry(): ScaleLinkState {
        refreshAll()
        val current = _state.value
        if (current.liveWeighing != null || current.linkState == ScaleLinkState.CONNECTED) {
            return current.linkState
        }
        if (current.linkState == ScaleLinkState.UNBOUND) {
            val initialPrompt = when {
                !current.hasBluetoothPermission -> "请点击右侧按钮授权蓝牙权限以搜索体重秤"
                !current.isBluetoothEnabled -> "请先开启系统蓝牙，再搜索附近体重秤"
                else -> "请轻踩体重秤唤醒，保持秤面亮起"
            }
            _state.update {
                it.copy(
                    showDeviceSheet = false,
                    showScaleScanner = true,
                    scanCandidates = emptyList(),
                    scanStatus = initialPrompt,
                    isScanning = current.hasBluetoothPermission && current.isBluetoothEnabled,
                )
            }
        } else {
            _state.update {
                it.copy(
                    showScaleScanner = false,
                    showDeviceSheet = true,
                )
            }
        }
        return current.linkState
    }

    fun openDeviceSheet() {
        _state.update { it.copy(showDeviceSheet = true) }
    }

    fun closeDeviceSheet() {
        _state.update { it.copy(showDeviceSheet = false) }
    }

    fun markLinkRefreshed(active: Boolean) {
        _state.update { it.copy(linkRefreshHint = active) }
    }

    fun openScaleScanner() {
        _state.update {
            it.copy(
                showDeviceSheet = false,
                showScaleScanner = true,
                scanCandidates = emptyList(),
                scanStatus = "请轻踩体重秤唤醒，保持秤面亮起",
                isScanning = true,
            )
        }
    }

    fun closeScaleScanner() {
        _state.update { it.copy(showScaleScanner = false, isScanning = false) }
    }

    fun updateScanCandidates(candidates: List<ScaleScanner.Candidate>) {
        _state.update { it.copy(scanCandidates = candidates) }
    }

    fun updateScanStatus(status: String, scanning: Boolean) {
        _state.update { it.copy(scanStatus = status, isScanning = scanning) }
    }

    // --- Instant-Save Settings Controls ---

    private fun syncSettingsFromRepo(preserveDraft: Boolean) {
        val periods = settings.getPeriods()
        val savedEndpoint = settings.getRawEndpoint()
        val webhookEnabled = settings.isWebhookEnabled()
        val morningWebhook = settings.isMorningWebhookEnabled()
        val afternoonWebhook = settings.isAfternoonWebhookEnabled()

        _state.update { current ->
            val prev = current.settingsState
            val draft = if (preserveDraft && prev.isEndpointDirty) prev.endpointDraft else savedEndpoint
            val pendingEnable = if (preserveDraft) prev.pendingEnableAfterUrlSave else false
            current.copy(
                settingsState = SettingsState(
                    morningStart = periods.morningStart,
                    morningEnd = periods.morningEnd,
                    webhookEnabled = webhookEnabled,
                    savedEndpoint = savedEndpoint,
                    endpointDraft = draft,
                    pendingEnableAfterUrlSave = pendingEnable,
                    endpointError = if (preserveDraft) prev.endpointError else null,
                    endpointSavedHint = if (preserveDraft) prev.endpointSavedHint else null,
                    morningWebhook = morningWebhook,
                    afternoonWebhook = afternoonWebhook,
                    periodError = null,
                )
            )
        }
    }

    fun openTimePicker(target: TimePickerTarget) {
        _state.update { it.copy(timePickerTarget = target) }
    }

    fun closeTimePicker() {
        _state.update { it.copy(timePickerTarget = null) }
    }

    fun updateMorningPeriod(startMinutes: Int, endMinutes: Int): Boolean {
        if (startMinutes !in 0..1439 || endMinutes !in 0..1439 || startMinutes == endMinutes) {
            _state.update {
                it.copy(
                    settingsState = it.settingsState.copy(
                        periodError = "上午开始与结束时间不能相同",
                    )
                )
            }
            return false
        }
        persistSettings(
            morningStart = startMinutes,
            morningEnd = endMinutes,
        )
        _state.update { it.copy(timePickerTarget = null) }
        return true
    }

    fun setWebhookEnabled(enabled: Boolean): Boolean {
        val current = _state.value.settingsState
        if (enabled) {
            val candidateUrl = current.endpointDraft.trim().ifEmpty { current.savedEndpoint.trim() }
            if (!WebhookContract.validUrl(candidateUrl)) {
                _state.update {
                    it.copy(
                        settingsState = current.copy(
                            pendingEnableAfterUrlSave = true,
                            endpointError = "请先输入并保存完整的 HTTP/HTTPS 地址",
                            endpointSavedHint = null,
                        )
                    )
                }
                return false
            }
            persistSettings(
                endpoint = candidateUrl,
                webhookEnabled = true,
            )
            _state.update {
                it.copy(
                    settingsState = it.settingsState.copy(
                        pendingEnableAfterUrlSave = false,
                        endpointError = null,
                        endpointSavedHint = "Webhook 自动同步已开启",
                    )
                )
            }
            return true
        } else {
            persistSettings(webhookEnabled = false)
            _state.update {
                it.copy(
                    settingsState = it.settingsState.copy(
                        pendingEnableAfterUrlSave = false,
                        endpointError = null,
                        endpointSavedHint = null,
                    )
                )
            }
            return true
        }
    }

    fun setMorningWebhookEnabled(enabled: Boolean) {
        persistSettings(morningWebhook = enabled)
    }

    fun setAfternoonWebhookEnabled(enabled: Boolean) {
        persistSettings(afternoonWebhook = enabled)
    }

    fun updateEndpointDraft(draft: String) {
        _state.update {
            it.copy(
                settingsState = it.settingsState.copy(
                    endpointDraft = draft,
                    endpointError = null,
                    endpointSavedHint = null,
                )
            )
        }
    }

    fun saveEndpointDraft(): Boolean {
        val current = _state.value.settingsState
        val trimmed = current.endpointDraft.trim()
        if (trimmed.isEmpty()) {
            if (current.pendingEnableAfterUrlSave) {
                _state.update {
                    it.copy(
                        settingsState = current.copy(
                            endpointError = "请输入完整的 HTTP 或 HTTPS 地址",
                            endpointSavedHint = null,
                        )
                    )
                }
                return false
            }
            persistSettings(endpoint = "", webhookEnabled = false)
            _state.update {
                it.copy(
                    settingsState = it.settingsState.copy(
                        endpointDraft = "",
                        pendingEnableAfterUrlSave = false,
                        endpointError = null,
                        endpointSavedHint = "已清空 Webhook 地址并关闭同步",
                    )
                )
            }
            return true
        }

        if (!WebhookContract.validUrl(trimmed)) {
            _state.update {
                it.copy(
                    settingsState = current.copy(
                        endpointError = "地址格式无效，需以 http:// 或 https:// 开头",
                        endpointSavedHint = null,
                    )
                )
            }
            return false
        }

        val shouldEnable = current.webhookEnabled || current.pendingEnableAfterUrlSave
        persistSettings(endpoint = trimmed, webhookEnabled = shouldEnable)
        _state.update {
            it.copy(
                settingsState = it.settingsState.copy(
                    endpointDraft = trimmed,
                    pendingEnableAfterUrlSave = false,
                    endpointError = null,
                    endpointSavedHint = if (shouldEnable) "地址已保存并开启自动同步" else "Webhook 地址已保存",
                )
            )
        }
        return true
    }

    fun discardEndpointDraft() {
        _state.update {
            val saved = it.settingsState.savedEndpoint
            it.copy(
                settingsState = it.settingsState.copy(
                    endpointDraft = saved,
                    pendingEnableAfterUrlSave = false,
                    endpointError = null,
                    endpointSavedHint = null,
                )
            )
        }
    }

    private fun persistSettings(
        endpoint: String = settings.getRawEndpoint(),
        webhookEnabled: Boolean = settings.isWebhookEnabled(),
        morningStart: Int = settings.getPeriods().morningStart,
        morningEnd: Int = settings.getPeriods().morningEnd,
        morningWebhook: Boolean = settings.isMorningWebhookEnabled(),
        afternoonWebhook: Boolean = settings.isAfternoonWebhookEnabled(),
    ) {
        settings.saveUserSettings(
            endpoint,
            webhookEnabled,
            morningStart,
            morningEnd,
            morningWebhook,
            afternoonWebhook,
        )
        refreshAll(resetSettingsDraft = true)
    }

    // --- Live Weighing Stage ---

    fun onLiveReading(weightKg: Double, stable: Boolean) {
        if (!weightKg.isFinite() || weightKg < 3.0 || weightKg > 300.0) return
        val currentLive = _state.value.liveWeighing
        if (currentLive != null && currentLive.stable) return

        val now = System.currentTimeMillis()
        val periods = _state.value.periods
        val morning = periods.isMorning(now)
        val periodLabel = periods.label(now)

        if (currentLive == null) {
            val records = _state.value.allRecords
            // Exclude any record just written within the last 3 seconds of the same live packet burst
            val baselineRecords = records.filter { now - it.timeMillis > 3_000L || abs(it.weight - weightKg) > 0.02 }
            val prevAny = baselineRecords.lastOrNull()?.weight
            val prevSame = baselineRecords.lastOrNull { periods.isMorning(it.timeMillis) == morning }?.weight
            val matched = if (stable) {
                records.lastOrNull { now - it.timeMillis <= 15_000L && abs(it.weight - weightKg) < 0.02 }
            } else {
                null
            }
            _state.update {
                it.copy(
                    showDeviceSheet = false,
                    showScaleScanner = false,
                    liveWeighing = LiveWeighingState(
                        sessionStartedAt = now,
                        weightKg = weightKg,
                        stable = stable,
                        maximum = settings.getGaugeMaximum(),
                        isMorning = morning,
                        periodLabel = periodLabel,
                        baselineAnyWeight = prevAny,
                        baselineSamePeriodWeight = prevSame,
                        matchedRecord = matched,
                    )
                )
            }
        } else {
            val matched = if (stable) {
                _state.value.allRecords.lastOrNull {
                    it.timeMillis >= currentLive.sessionStartedAt - 15_000L &&
                        abs(it.weight - weightKg) < 0.02
                }
            } else {
                currentLive.matchedRecord
            }
            _state.update {
                it.copy(
                    liveWeighing = currentLive.copy(
                        weightKg = weightKg,
                        stable = stable,
                        matchedRecord = matched,
                    )
                )
            }
        }
    }

    fun setGaugeMaximum(maximum: Int) {
        settings.setGaugeMaximum(maximum)
        _state.update { state ->
            state.copy(liveWeighing = state.liveWeighing?.copy(maximum = maximum))
        }
    }

    fun dismissLiveWeighing() {
        _state.update { it.copy(liveWeighing = null) }
        refreshAll()
    }

    // --- App Update State ---

    fun setCheckingUpdate(checking: Boolean) {
        _state.update { it.copy(isCheckingUpdate = checking) }
    }

    fun setAvailableUpdate(update: AppUpdateManager.UpdateInfo?) {
        _state.update { it.copy(isCheckingUpdate = false, availableUpdate = update) }
    }

    // --- Helpers ---

    private fun resolveLinkState(
        address: String,
        hasPermission: Boolean,
        btEnabled: Boolean,
        tracking: Boolean,
        connected: Boolean,
    ): ScaleLinkState = when {
        address.isEmpty() -> ScaleLinkState.UNBOUND
        !hasPermission -> ScaleLinkState.PERMISSION_MISSING
        !btEnabled -> ScaleLinkState.BLUETOOTH_OFF
        !tracking -> ScaleLinkState.PAUSED
        connected -> ScaleLinkState.CONNECTED
        else -> ScaleLinkState.LISTENING
    }

    private fun computeWindowInsight(
        allRecords: List<WeightRecord>,
        periods: WeighingPeriods,
        windowEnd: Long,
        periodDays: Int,
        todayEnd: Long,
    ): WindowInsightState {
        val windowStart = ChartWindow.start(windowEnd, periodDays)
        val visible = allRecords.filter { it.timeMillis in windowStart..windowEnd }
        val morningList = visible.filter { periods.isMorning(it.timeMillis) }
        val afternoonList = visible.filter { !periods.isMorning(it.timeMillis) }
        val overall = WeightStats.compute(visible)
        val morningStats = WeightStats.compute(morningList)
        val afternoonStats = WeightStats.compute(afternoonList)
        val gap = if (morningStats.count > 0 && afternoonStats.count > 0) {
            afternoonStats.average - morningStats.average
        } else {
            null
        }
        return WindowInsightState(
            windowStart = windowStart,
            windowEnd = windowEnd,
            isAtToday = abs(todayEnd - windowEnd) < 60_000L,
            overallStats = overall,
            morningStats = morningStats,
            afternoonStats = afternoonStats,
            morningLatest = morningList.lastOrNull(),
            afternoonLatest = afternoonList.lastOrNull(),
            circadianGapKg = gap,
        )
    }

    private fun buildRecordGroups(
        chronologicalItems: List<RecordItemUi>,
        filter: Int,
    ): Pair<List<DayRecordGroup>, Int> {
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val labelFmt = SimpleDateFormat("MM月dd日 EEEE", Locale.SIMPLIFIED_CHINESE)
        val yearLabelFmt = SimpleDateFormat("yyyy年MM月dd日 EEEE", Locale.SIMPLIFIED_CHINESE)

        val nowCal = Calendar.getInstance()
        val currentYear = nowCal.get(Calendar.YEAR)
        val todayKey = keyFmt.format(nowCal.time)
        nowCal.add(Calendar.DAY_OF_YEAR, -1)
        val yesterdayKey = keyFmt.format(nowCal.time)

        val groups = mutableListOf<DayRecordGroup>()
        var currentKey = ""
        var currentLabel = ""
        var currentTag: String? = null
        var currentList = mutableListOf<RecordItemUi>()
        var count = 0

        for (i in chronologicalItems.indices.reversed()) {
            val item = chronologicalItems[i]
            val matches = when (filter) {
                1 -> item.isMorning
                2 -> !item.isMorning
                3 -> item.record.parsedState() == RecordState.FAILED
                else -> true
            }
            if (!matches) continue

            val date = Date(item.record.timeMillis)
            val key = keyFmt.format(date)
            if (key != currentKey) {
                if (currentList.isNotEmpty()) {
                    groups.add(DayRecordGroup(currentKey, currentLabel, currentTag, currentList))
                }
                val itemCal = Calendar.getInstance().apply { time = date }
                val sameYear = itemCal.get(Calendar.YEAR) == currentYear
                currentKey = key
                currentLabel = (if (sameYear) labelFmt else yearLabelFmt).format(date)
                currentTag = when (key) {
                    todayKey -> "今天"
                    yesterdayKey -> "昨天"
                    else -> null
                }
                currentList = mutableListOf()
            }
            currentList.add(item)
            count++
        }
        if (currentList.isNotEmpty()) {
            groups.add(DayRecordGroup(currentKey, currentLabel, currentTag, currentList))
        }
        return groups to count
    }
}
