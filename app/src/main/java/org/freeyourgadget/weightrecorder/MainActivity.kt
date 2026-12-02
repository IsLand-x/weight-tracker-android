/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import org.freeyourgadget.weightrecorder.ble.ScaleConnectionManager
import org.freeyourgadget.weightrecorder.ble.ScaleScanner
import org.freeyourgadget.weightrecorder.data.SettingsRepository
import org.freeyourgadget.weightrecorder.sync.AppEvents
import org.freeyourgadget.weightrecorder.sync.AppUpdateManager
import org.freeyourgadget.weightrecorder.ui.compose.ScaleLinkState
import org.freeyourgadget.weightrecorder.ui.compose.WeightAppController
import org.freeyourgadget.weightrecorder.ui.compose.WeightTrackerApp

/**
 * Single-Activity Jetpack Compose entry point hosting Overview, Records, Settings,
 * contextual Bottom Sheets, and the seamless Live Weighing stage.
 */
class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_INITIAL_WEIGHT = "initial_weight"
        const val EXTRA_INITIAL_STABLE = "initial_stable"
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private lateinit var settings: SettingsRepository
    private lateinit var connections: ScaleConnectionManager
    private lateinit var scanner: ScaleScanner
    lateinit var controller: WeightAppController
        private set

    private var receiversRegistered = false
    private var scanAfterPermission = false
    private var entryLinkCheckedInSession = false
    private var systemPromptInFlight = false

    private val changedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            syncEnvironmentState()
            controller.refreshAll()
        }
    }

    private val liveWeightReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val weight = intent.getDoubleExtra(AppEvents.EXTRA_WEIGHT, 0.0)
            val stable = intent.getBooleanExtra(AppEvents.EXTRA_STABLE, false)
            controller.onLiveReading(weight, stable)
        }
    }

    private val bluetoothStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (BluetoothAdapter.ACTION_STATE_CHANGED != intent.action) return
            syncEnvironmentState()
            val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
            if (state == BluetoothAdapter.STATE_ON &&
                settings.getDeviceAddress().isNotEmpty() &&
                settings.isTracking() &&
                connections.hasBluetoothPermissions(this@MainActivity)
            ) {
                connections.ensureServiceRunning(this@MainActivity)
            }
            controller.refreshAll()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val container = AppContainer.from(this)
        settings = container.settings()
        connections = container.connections()
        scanner = ScaleScanner(this)
        controller = container.controller()
        controller.refreshAll()
        syncEnvironmentState()

        handleLiveIntent(intent)

        setContent {
            val uiState by controller.state.collectAsState()

            LaunchedEffect(uiState.liveWeighing != null) {
                if (uiState.liveWeighing != null) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            WeightTrackerApp(
                controller = controller,
                onPrimaryLinkAction = ::handlePrimaryLinkAction,
                onRefreshLink = ::refreshActiveLinkNow,
                onResumeTracking = ::startTracking,
                onPauseTracking = ::pauseTracking,
                onStartScan = ::beginScanWithPermissions,
                onStopScan = { scanner.stop() },
                onSelectCandidate = { candidate ->
                    scanner.stop()
                    settings.selectDevice(candidate.address, candidate.name, candidate.kind)
                    startTracking()
                },
                onRequestBluetoothPermission = {
                    scanAfterPermission = false
                    systemPromptInFlight = true
                    connections.requestBluetoothPermissions(this)
                },
                onRequestNotificationPermission = {
                    if (Build.VERSION.SDK_INT >= 33) {
                        systemPromptInFlight = true
                        requestPermissions(
                            arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                            ScaleConnectionManager.REQUEST_NOTIFICATION_PERMISSION,
                        )
                    }
                },
                onCheckUpdate = { triggerUpdateCheck(silent = false) },
                onConfirmUpdate = { info ->
                    controller.setAvailableUpdate(null)
                    AppUpdateManager.downloadAndInstall(this, info)
                },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLiveIntent(intent)
    }

    private fun handleLiveIntent(intent: Intent?) {
        if (intent == null || !intent.hasExtra(EXTRA_INITIAL_WEIGHT)) return
        val weight = intent.getDoubleExtra(EXTRA_INITIAL_WEIGHT, 0.0)
        val stable = intent.getBooleanExtra(EXTRA_INITIAL_STABLE, false)
        controller.onLiveReading(weight, stable)
        intent.removeExtra(EXTRA_INITIAL_WEIGHT)
        intent.removeExtra(EXTRA_INITIAL_STABLE)
    }

    private fun needsNotificationPermission(): Boolean {
        return Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
    }

    private fun syncEnvironmentState() {
        controller.updateEnvironment(
            hasBluetoothPermission = connections.hasBluetoothPermissions(this),
            isBluetoothEnabled = connections.isBluetoothEnabled(this),
            needsNotificationPermission = needsNotificationPermission(),
        )
    }

    private fun ensureBoundScaleOnForeground() {
        syncEnvironmentState()
        // Never blind-prompt permissions when no scale has been bound yet.
        if (settings.getDeviceAddress().isEmpty()) return
        if (!connections.hasBluetoothPermissions(this)) return
        if (!connections.isBluetoothEnabled(this)) return
        if (settings.isTracking()) {
            connections.ensureServiceRunning(this)
        }
    }

    private fun handlePrimaryLinkAction() {
        syncEnvironmentState()
        when (controller.state.value.linkState) {
            ScaleLinkState.UNBOUND -> beginScanWithPermissions()
            ScaleLinkState.PERMISSION_MISSING -> {
                scanAfterPermission = false
                systemPromptInFlight = true
                connections.requestBluetoothPermissions(this)
            }
            ScaleLinkState.BLUETOOTH_OFF -> {
                systemPromptInFlight = true
                connections.ensureBluetoothReady(this)
            }
            ScaleLinkState.PAUSED -> startTracking()
            ScaleLinkState.LISTENING,
            ScaleLinkState.CONNECTED,
            -> refreshActiveLinkNow()
        }
    }

    private fun refreshActiveLinkNow() {
        syncEnvironmentState()
        if (settings.getDeviceAddress().isEmpty()) {
            beginScanWithPermissions()
            return
        }
        if (!connections.hasBluetoothPermissions(this)) {
            scanAfterPermission = false
            connections.requestBluetoothPermissions(this)
            return
        }
        if (!connections.ensureBluetoothReady(this)) return

        settings.setTracking(true)
        connections.ensureServiceRunning(this)
        controller.markLinkRefreshed(true)
        controller.refreshAll()
        mainHandler.removeCallbacksAndMessages("link_refresh")
        mainHandler.postAtTime(
            { controller.markLinkRefreshed(false) },
            "link_refresh",
            android.os.SystemClock.uptimeMillis() + 1600L,
        )
    }

    private fun startTracking() {
        if (connections.startTracking(this)) {
            syncEnvironmentState()
            controller.refreshAll()
        } else {
            syncEnvironmentState()
        }
    }

    private fun pauseTracking() {
        connections.stopTracking(this)
        syncEnvironmentState()
        controller.refreshAll()
    }

    private fun beginScanWithPermissions() {
        if (!connections.hasBluetoothPermissions(this)) {
            scanAfterPermission = true
            systemPromptInFlight = true
            connections.requestBluetoothPermissions(this)
            return
        }
        if (!connections.ensureBluetoothReady(this)) {
            systemPromptInFlight = true
            syncEnvironmentState()
            return
        }

        startActiveBleDiscovery()
    }

    private fun startActiveBleDiscovery() {
        scanner.stop()
        controller.openScaleScanner()
        scanner.start(object : ScaleScanner.Listener {
            override fun onCandidatesUpdated(candidates: List<ScaleScanner.Candidate>) {
                controller.updateScanCandidates(candidates)
            }

            override fun onStatusChanged(status: String, scanning: Boolean) {
                controller.updateScanStatus(status, scanning)
            }
        })
    }

    private fun triggerUpdateCheck(silent: Boolean) {
        if (!silent) controller.setCheckingUpdate(true)
        AppUpdateManager.checkForUpdates(
            this,
            silent,
            object : AppUpdateManager.Listener {
                override fun onUpdateAvailable(update: AppUpdateManager.UpdateInfo) {
                    controller.setAvailableUpdate(update)
                }

                override fun onUpToDate(isSilent: Boolean) {
                    controller.setCheckingUpdate(false)
                    if (!isSilent) {
                        Toast.makeText(this@MainActivity, "当前已是最新版本", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onCheckFailed(isSilent: Boolean) {
                    controller.setCheckingUpdate(false)
                    if (!isSilent) {
                        Toast.makeText(this@MainActivity, "检查更新失败，请稍后再试", Toast.LENGTH_SHORT).show()
                    }
                }
            },
        )
    }

    @Deprecated("Deprecated in Java")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        @Suppress("DEPRECATION")
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        syncEnvironmentState()
        if (requestCode == ScaleConnectionManager.REQUEST_BLUETOOTH_PERMISSIONS) {
            if (connections.hasBluetoothPermissions(this)) {
                if (scanAfterPermission) {
                    scanAfterPermission = false
                    beginScanWithPermissions()
                } else if (settings.getDeviceAddress().isNotEmpty()) {
                    startTracking()
                }
            } else {
                scanAfterPermission = false
                Toast.makeText(this, "需要蓝牙权限才能发现与连接体重秤", Toast.LENGTH_LONG).show()
            }
        }
        controller.refreshAll()
    }

    override fun onStart() {
        super.onStart()
        ContextCompat.registerReceiver(
            this,
            changedReceiver,
            IntentFilter(AppEvents.actionChanged(this)),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        ContextCompat.registerReceiver(
            this,
            liveWeightReceiver,
            IntentFilter(AppEvents.actionLiveWeight(this)),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        ContextCompat.registerReceiver(
            this,
            bluetoothStateReceiver,
            IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED),
            ContextCompat.RECEIVER_EXPORTED,
        )
        receiversRegistered = true
        ensureBoundScaleOnForeground()
        controller.refreshAll()
        if (!entryLinkCheckedInSession) {
            entryLinkCheckedInSession = true
            val entryLink = controller.checkScaleLinkOnAppEntry()
            if (entryLink == ScaleLinkState.UNBOUND &&
                connections.hasBluetoothPermissions(this) &&
                connections.isBluetoothEnabled(this)
            ) {
                startActiveBleDiscovery()
            }
        }
        triggerUpdateCheck(silent = true)
    }

    override fun onResume() {
        super.onResume()
        systemPromptInFlight = false
        syncEnvironmentState()
        controller.refreshAll()
    }

    override fun onStop() {
        scanner.stop()
        if (!isChangingConfigurations && !systemPromptInFlight) {
            entryLinkCheckedInSession = false
        }
        if (receiversRegistered) {
            unregisterReceiver(changedReceiver)
            unregisterReceiver(liveWeightReceiver)
            unregisterReceiver(bluetoothStateReceiver)
            receiversRegistered = false
        }
        super.onStop()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        scanner.release()
        super.onDestroy()
    }
}
