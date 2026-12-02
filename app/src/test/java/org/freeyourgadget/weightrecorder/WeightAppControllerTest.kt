/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder

import android.app.Application
import android.content.Context
import org.freeyourgadget.weightrecorder.ble.ScaleConnectionManager
import org.freeyourgadget.weightrecorder.data.SettingsRepository
import org.freeyourgadget.weightrecorder.data.WeightDatabase
import org.freeyourgadget.weightrecorder.data.WeightRepository
import org.freeyourgadget.weightrecorder.domain.RecordState
import org.freeyourgadget.weightrecorder.domain.ScaleProtocol
import org.freeyourgadget.weightrecorder.ui.compose.AppTab
import org.freeyourgadget.weightrecorder.ui.compose.ChartSeriesFilter
import org.freeyourgadget.weightrecorder.ui.compose.ScaleLinkState
import org.freeyourgadget.weightrecorder.ui.compose.WeightAppController
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class)
class WeightAppControllerTest {
    private lateinit var context: Context
    private lateinit var db: WeightDatabase
    private lateinit var settings: SettingsRepository
    private lateinit var weights: WeightRepository
    private lateinit var controller: WeightAppController

    @Before
    fun setup() {
        context = RuntimeEnvironment.getApplication()
        SettingsRepository.rawPrefs(context).edit().clear().apply()
        WeightDatabase.resetForTest()
        context.deleteDatabase(WeightDatabase.DB_NAME)
        db = WeightDatabase.get(context)
        settings = SettingsRepository(context)
        weights = WeightRepository(context, db, settings)
        controller = WeightAppController(weights, settings)
    }

    @After
    fun tearDown() {
        WeightDatabase.resetForTest()
    }

    @Test
    fun overviewComputesRecentThreeSamePeriodDeltasAndCircadianGap() {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 8)
        cal.set(Calendar.MINUTE, 0)
        val morningToday = cal.timeInMillis
        cal.set(Calendar.HOUR_OF_DAY, 20)
        val afternoonToday = cal.timeInMillis

        db.save(ScaleProtocol.Measurement(morningToday - 3 * 86400000L, 72.0, true), "scale", "")
        db.save(ScaleProtocol.Measurement(morningToday - 2 * 86400000L, 71.5, true), "scale", "")
        db.save(ScaleProtocol.Measurement(morningToday - 86400000L, 71.0, true), "scale", "")
        db.save(ScaleProtocol.Measurement(morningToday, 70.1, true), "scale", "")
        val latestId = db.save(ScaleProtocol.Measurement(afternoonToday, 70.85, true), "scale", "")

        controller.refreshAll()
        val state = controller.state.value
        assertEquals(3, state.recentRecords.size)
        assertEquals(70.85, state.recentRecords.first().weight, 0.001)
        assertEquals(70.1, state.latestMorning!!.weight, 0.001)
        assertEquals(70.85, state.latestAfternoon!!.weight, 0.001)
        assertEquals(5, state.windowStats.count)
        assertEquals(70.1, state.windowStats.min, 0.001)
        assertEquals(72.0, state.windowStats.max, 0.001)
        assertNotNull(state.windowInsight.circadianGapKg)

        // Morning today (70.1) vs yesterday morning (71.0) = -0.9 kg
        val morningUi = state.recordItemsById[state.latestMorning!!.id]!!
        assertEquals(-0.9, morningUi.deltaFromPrevSamePeriod!!, 0.001)

        // First afternoon record has no prior afternoon, but has deltaFromPrevAny (+0.75 kg)
        val afternoonUi = state.recordItemsById[latestId]!!
        assertNull(afternoonUi.deltaFromPrevSamePeriod)
        assertEquals(0.75, afternoonUi.deltaFromPrevAny!!, 0.001)
    }

    @Test
    fun linkStateResolvesAllSixStatesDeterministically() {
        assertEquals(ScaleLinkState.UNBOUND, controller.state.value.linkState)

        settings.selectDevice("AA:BB:CC:DD:EE:FF", "MIBFS", ScaleProtocol.Kind.MI_BODY)
        controller.refreshAll()
        assertEquals(ScaleLinkState.PAUSED, controller.state.value.linkState)

        controller.updateEnvironment(
            hasBluetoothPermission = false,
            isBluetoothEnabled = true,
            needsNotificationPermission = false,
        )
        assertEquals(ScaleLinkState.PERMISSION_MISSING, controller.state.value.linkState)

        controller.updateEnvironment(
            hasBluetoothPermission = true,
            isBluetoothEnabled = false,
            needsNotificationPermission = false,
        )
        assertEquals(ScaleLinkState.BLUETOOTH_OFF, controller.state.value.linkState)

        settings.setTracking(true)
        settings.setConnectionStatus("等待体重秤唤醒")
        controller.updateEnvironment(
            hasBluetoothPermission = true,
            isBluetoothEnabled = true,
            needsNotificationPermission = false,
        )
        controller.refreshAll()
        assertEquals(ScaleLinkState.LISTENING, controller.state.value.linkState)

        settings.setConnectionStatus("已连接，等待稳定体重")
        controller.refreshAll()
        assertEquals(ScaleLinkState.CONNECTED, controller.state.value.linkState)
    }

    @Test
    fun recordsTabFiltersPeriodsAndFailedSyncRecords() {
        settings.saveUserSettings("https://example.com/hook", true, 0, 720, true, true)
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 8)
        val id1 = db.save(ScaleProtocol.Measurement(cal.timeInMillis, 70.0, true), "scale", "https://example.com/hook")
        cal.set(Calendar.HOUR_OF_DAY, 19)
        val id2 = db.save(ScaleProtocol.Measurement(cal.timeInMillis, 71.0, true), "scale", "https://example.com/hook")
        db.update(id2, RecordState.FAILED.code, "发送未确认：timeout")
        db.update(id1, RecordState.SUCCESS.code, "OK")

        controller.refreshAll()
        assertEquals(2, controller.state.value.visibleRecordCount)
        assertEquals(1, controller.state.value.failedSyncRecords.size)

        controller.setRecordsFilter(2)
        assertEquals(1, controller.state.value.visibleRecordCount)
        assertEquals(71.0, controller.state.value.groupedRecords.first().records.first().weight, 0.001)

        controller.setRecordsFilter(3)
        assertEquals(1, controller.state.value.visibleRecordCount)
        assertEquals(id2, controller.state.value.groupedRecords.first().records.first().id)

        // Single failed record jumps directly to detail sheet
        controller.setRecordsFilter(0)
        controller.jumpToFailedRecords()
        assertEquals(id2, controller.state.value.detailRecord?.id)
    }

    @Test
    fun instantSaveSettingsValidatesPeriodsAndWebhookUrl() {
        controller.selectTab(AppTab.SETTINGS)

        // Invalid equal start & end rejected
        assertFalse(controller.updateMorningPeriod(360, 360))
        assertNotNull(controller.state.value.settingsState.periodError)

        // Valid period saves immediately
        assertTrue(controller.updateMorningPeriod(300, 720))
        assertEquals(300, settings.getPeriods().morningStart)
        assertEquals(720, settings.getPeriods().morningEnd)

        // Enabling Webhook without URL enters guided pending state without corrupting repo
        assertFalse(controller.setWebhookEnabled(true))
        assertTrue(controller.state.value.settingsState.pendingEnableAfterUrlSave)
        assertFalse(settings.isWebhookEnabled())

        // Invalid URL draft rejected
        controller.updateEndpointDraft("not-a-valid-url")
        assertFalse(controller.saveEndpointDraft())
        assertNotNull(controller.state.value.settingsState.endpointError)

        // Valid URL draft saves AND auto-completes pending Webhook enablement
        controller.updateEndpointDraft("https://example.com/hook")
        assertTrue(controller.saveEndpointDraft())
        assertFalse(controller.state.value.settingsState.isEndpointDirty)
        assertTrue(settings.isWebhookEnabled())
        assertEquals("https://example.com/hook", settings.getRawEndpoint())

        // Period switches take effect immediately
        controller.setAfternoonWebhookEnabled(false)
        assertFalse(settings.isAfternoonWebhookEnabled())
        assertTrue(settings.isMorningWebhookEnabled())
    }

    @Test
    fun liveWeighingPreservesBaselineDeltaLocksOnStableAndMatchesSavedRecord() {
        val now = System.currentTimeMillis()
        db.save(ScaleProtocol.Measurement(now - 86400000L, 70.55, true), "scale", "")
        controller.refreshAll()

        controller.onLiveReading(69.8, false)
        assertEquals(69.8, controller.state.value.liveWeighing!!.weightKg, 0.001)
        assertFalse(controller.state.value.liveWeighing!!.stable)

        // Simulate ScaleService saving the locked measurement and controller refreshing
        val savedId = db.save(ScaleProtocol.Measurement(now, 70.2, true), "scale", "")
        controller.onLiveReading(70.2, true)
        controller.refreshAll()

        val live = controller.state.value.liveWeighing!!
        assertTrue(live.stable)
        assertEquals(70.2, live.weightKg, 0.001)
        assertEquals(-0.35, live.deltaFromAny!!, 0.001)
        assertEquals(savedId, live.matchedRecord?.id)

        // Subsequent fluctuating reading is ignored once locked
        controller.onLiveReading(12.0, false)
        assertEquals(70.2, controller.state.value.liveWeighing!!.weightKg, 0.001)

        controller.setGaugeMaximum(200)
        assertEquals(200, settings.getGaugeMaximum())
        assertEquals(200, controller.state.value.liveWeighing!!.maximum)

        controller.dismissLiveWeighing()
        assertNull(controller.state.value.liveWeighing)
    }

    @Test
    fun chartSeriesFilterTogglesAndResetsCleanly() {
        assertEquals(ChartSeriesFilter.ALL, controller.state.value.chartSeriesFilter)
        controller.setChartSeriesFilter(ChartSeriesFilter.MORNING)
        assertEquals(ChartSeriesFilter.MORNING, controller.state.value.chartSeriesFilter)
        // Tapping active filter again returns to ALL
        controller.setChartSeriesFilter(ChartSeriesFilter.MORNING)
        assertEquals(ChartSeriesFilter.ALL, controller.state.value.chartSeriesFilter)
    }

    @Test
    fun checkScaleLinkOnAppEntryShowsSheetOnlyWhenNotConnectedAndAutoClosesOnConnect() {
        // 1. Unbound -> opens scanner sheet
        assertEquals(ScaleLinkState.UNBOUND, controller.checkScaleLinkOnAppEntry())
        assertTrue(controller.state.value.showScaleScanner)
        assertFalse(controller.state.value.showDeviceSheet)
        controller.closeScaleScanner()

        // 2. Bound but waiting for wake-up (not yet connected) -> opens DeviceControlSheet
        settings.selectDevice("AA:BB:CC:DD:EE:FF", "MIBFS", ScaleProtocol.Kind.MI_BODY)
        settings.setTracking(true)
        settings.setConnectionStatus("等待体重秤唤醒")
        assertEquals(ScaleLinkState.LISTENING, controller.checkScaleLinkOnAppEntry())
        assertTrue(controller.state.value.showDeviceSheet)

        // 3. Once scale connects, DeviceControlSheet auto-closes!
        settings.setConnectionStatus("已连接，等待稳定体重")
        controller.refreshAll()
        assertEquals(ScaleLinkState.CONNECTED, controller.state.value.linkState)
        assertFalse(controller.state.value.showDeviceSheet)

        // 4. Re-entering app while already connected does NOT pop any sheet
        assertEquals(ScaleLinkState.CONNECTED, controller.checkScaleLinkOnAppEntry())
        assertFalse(controller.state.value.showDeviceSheet)
        assertFalse(controller.state.value.showScaleScanner)
    }

    @Test
    fun ensureServiceRunningAlwaysIssuesEnsureActionRegardlessOfStaleStatus() {
        settings.setTracking(true)
        settings.setConnectionStatus("体重已保存 · 本次称重")
        val manager = ScaleConnectionManager(settings)
        manager.ensureServiceRunning(context)
        val started = shadowOf(RuntimeEnvironment.getApplication()).nextStartedService
        assertNotNull(started)
        assertEquals(ScaleService::class.java.name, started.component?.className)
        assertEquals(ScaleService.ACTION_ENSURE, started.action)
    }
}
