/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder.ble;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanRecord;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelUuid;
import org.freeyourgadget.weightrecorder.domain.ScaleProtocol;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Encapsulates BLE discovery for supported weight scales.
 */
public final class ScaleScanner {
    public static final class Candidate {
        public final String address;
        public final String name;
        public final ScaleProtocol.Kind kind;

        public Candidate(String address, String name, ScaleProtocol.Kind kind) {
            this.address = address;
            this.name = name;
            this.kind = kind;
        }
    }

    public interface Listener {
        void onCandidatesUpdated(List<Candidate> candidates);
        void onStatusChanged(String status, boolean scanning);
    }

    private static final long SCAN_TIMEOUT_MS = 20000L;

    private final Context appContext;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<String, Candidate> candidates = new LinkedHashMap<>();
    private BluetoothLeScanner scanner;
    private Listener listener;
    private boolean scanning;

    private final Runnable timeoutTask = () -> {
        stop();
        if (listener != null) {
            listener.onStatusChanged(
                    candidates.isEmpty() ? "未发现支持的秤，请唤醒后重新扫描" : "点击下方体重秤连接",
                    false
            );
        }
    };

    private final ScanCallback callback = new ScanCallback() {
        @Override
        public void onScanResult(int callbackType, ScanResult result) {
            handler.post(() -> {
                if (!scanning) return;
                ScanRecord record = result.getScanRecord();
                if (record == null) return;
                List<UUID> services = new ArrayList<>();
                if (record.getServiceUuids() != null) {
                    for (ParcelUuid uuid : record.getServiceUuids()) {
                        services.add(uuid.getUuid());
                    }
                }
                String name = record.getDeviceName();
                if (name == null) {
                    try {
                        name = result.getDevice().getName();
                    } catch (SecurityException ignored) {}
                }
                ScaleProtocol.Kind kind = ScaleProtocol.identify(
                        name, services, record.getManufacturerSpecificData(0x0157) != null
                );
                if (kind == null) return;

                Candidate candidate = new Candidate(
                        result.getDevice().getAddress(),
                        name == null ? "未命名体重秤" : name,
                        kind
                );
                candidates.put(candidate.address, candidate);
                if (listener != null) {
                    listener.onCandidatesUpdated(new ArrayList<>(candidates.values()));
                }
            });
        }

        @Override
        public void onScanFailed(int errorCode) {
            handler.post(() -> {
                scanning = false;
                if (listener != null) {
                    listener.onStatusChanged("扫描失败（" + errorCode + "），请稍后再试", false);
                }
            });
        }
    };

    public ScaleScanner(Context context) {
        this.appContext = context.getApplicationContext();
    }

    public void start(Listener listener) {
        stop();
        this.listener = listener;
        candidates.clear();

        BluetoothManager manager = appContext.getSystemService(BluetoothManager.class);
        BluetoothAdapter adapter = manager == null ? null : manager.getAdapter();
        scanner = adapter == null ? null : adapter.getBluetoothLeScanner();
        if (scanner == null) {
            if (listener != null) listener.onStatusChanged("无法扫描，请开启蓝牙", false);
            return;
        }
        try {
            scanning = true;
            if (listener != null) listener.onStatusChanged("请踩一下体重秤，保持屏幕亮起", true);
            scanner.startScan(
                    null,
                    new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),
                    callback
            );
            handler.postDelayed(timeoutTask, SCAN_TIMEOUT_MS);
        } catch (SecurityException | IllegalStateException e) {
            scanning = false;
            if (listener != null) listener.onStatusChanged("无法扫描，请检查权限和蓝牙", false);
        }
    }

    public void stop() {
        handler.removeCallbacks(timeoutTask);
        if (scanning && scanner != null) {
            try {
                scanner.stopScan(callback);
            } catch (SecurityException ignored) {}
        }
        scanning = false;
    }

    public void release() {
        stop();
        handler.removeCallbacksAndMessages(null);
        listener = null;
    }
}
