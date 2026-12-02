/* SPDX-License-Identifier: AGPL-3.0-or-later
 * Xiaomi UUIDs, time sync and history handshake adapted from Gadgetbridge MiSmartScaleDeviceSupport
 * (Copyright (C) 2024 Severin von Wnuck-Lipinski) under AGPL-3.0-or-later.
 */
package org.freeyourgadget.weightrecorder;

import android.app.NotificationManager;
import android.app.Service;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattDescriptor;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.bluetooth.BluetoothStatusCodes;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanFilter;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import org.freeyourgadget.weightrecorder.ble.Notifications;
import org.freeyourgadget.weightrecorder.data.SettingsRepository;
import org.freeyourgadget.weightrecorder.data.WeightRepository;
import org.freeyourgadget.weightrecorder.domain.ScaleProtocol;
import org.freeyourgadget.weightrecorder.sync.AppEvents;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Foreground BLE service listening for live and historical weight readings.
 * Kept in the root package so running service bindings survive upgrades.
 */
public class ScaleService extends Service {
    public static final String ACTION_STOP = "stop";
    public static final String ACTION_ENSURE = "ensure";

    private static volatile boolean running;
    private static volatile boolean gattConnected;

    public static boolean isRunning() {
        return running;
    }

    public static boolean isGattConnected() {
        return running && gattConnected;
    }

    private final Handler handler = new Handler(Looper.getMainLooper());
    private SettingsRepository settings;
    private WeightRepository weights;
    private BluetoothGatt gatt;
    private BluetoothLeScanner scanner;
    private boolean stopped;
    private boolean scanning;
    private boolean busy;
    private ScaleProtocol.Kind kind;
    private String address;
    private final ArrayDeque<Operation> operations = new ArrayDeque<>();

    private interface Operation {
        boolean start();
    }

    private final Runnable retryScanTask = this::scan;

    private final Runnable operationTimeout = () -> {
        if (busy) disconnect("体重秤响应超时，等待再次唤醒");
    };

    private final Runnable scanTimeout = () -> {
        stopScan();
        status("未发现体重秤，请踩一下唤醒");
        if (!stopped) handler.postDelayed(retryScanTask, 3000);
    };

    @Override
    public void onCreate() {
        super.onCreate();
        running = true;
        Notifications.ensureChannels(this);
        AppContainer container = AppContainer.from(this);
        settings = container.settings();
        weights = container.weights();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? null : intent.getAction();
        if (ACTION_STOP.equals(action)) {
            settings.setTracking(false);
            stopSelf();
            return START_NOT_STICKY;
        }
        String selectedAddress = settings.getDeviceAddress();
        if (address != null && !address.equals(selectedAddress)) {
            resetConnectionState();
        }
        address = selectedAddress;
        if (address.isEmpty() || !settings.isTracking()) {
            stopSelf();
            return START_NOT_STICKY;
        }
        kind = settings.getDeviceKind();
        if (kind == null) {
            stopSelf();
            return START_NOT_STICKY;
        }
        try {
            startForeground(1, Notifications.connection(this, "等待体重秤唤醒"));
        } catch (SecurityException | IllegalStateException e) {
            stopSelf();
            return START_NOT_STICKY;
        }

        if (ACTION_ENSURE.equals(action)) {
            ensureActiveLink();
        } else if (gatt == null && !scanning) {
            scan();
        }
        return START_STICKY;
    }

    /**
     * Checks whether the current GATT connection is genuinely active according to the OS.
     * Closes zombie GATT handles and restarts a fresh low-latency scan when needed.
     */
    private void ensureActiveLink() {
        if (gatt != null) {
            boolean alive = false;
            try {
                BluetoothManager manager = getSystemService(BluetoothManager.class);
                if (manager != null && gatt.getDevice() != null) {
                    int state = manager.getConnectionState(gatt.getDevice(), BluetoothProfile.GATT);
                    alive = (state == BluetoothProfile.STATE_CONNECTED || state == BluetoothProfile.STATE_CONNECTING);
                }
            } catch (SecurityException ignored) {}

            if (alive) {
                return;
            }
            // Zombie GATT handle: drop it and start scanning immediately.
            resetConnectionState();
        }

        // Refresh scan immediately (cancels any delayed retry or throttled background scan).
        handler.removeCallbacks(retryScanTask);
        if (scanning) {
            stopScan();
        }
        scan();
    }

    private void resetConnectionState() {
        gattConnected = false;
        handler.removeCallbacksAndMessages(null);
        stopScan();
        busy = false;
        operations.clear();
        if (gatt != null) {
            try { gatt.close(); } catch (SecurityException ignored) {}
            gatt = null;
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void status(String text) {
        settings.setConnectionStatus(text);
        if (!stopped) {
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.notify(1, Notifications.connection(this, text));
            }
        }
        AppEvents.notifyDataChanged(this);
    }

    private void scan() {
        if (stopped || scanning || gatt != null) return;
        try {
            BluetoothManager manager = getSystemService(BluetoothManager.class);
            BluetoothAdapter adapter = manager == null ? null : manager.getAdapter();
            if (adapter == null || !adapter.isEnabled()) {
                status("请开启蓝牙");
                handler.postDelayed(retryScanTask, 10000);
                return;
            }
            scanner = adapter.getBluetoothLeScanner();
            if (scanner == null) {
                handler.postDelayed(retryScanTask, 10000);
                return;
            }
            scanning = true;
            status("等待体重秤唤醒");
            scanner.startScan(
                    Collections.singletonList(new ScanFilter.Builder().setDeviceAddress(address).build()),
                    new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),
                    scanCallback
            );
            handler.postDelayed(scanTimeout, 20000);
        } catch (SecurityException | IllegalArgumentException | IllegalStateException e) {
            status("无法扫描，请检查蓝牙权限");
            stopSelf();
        }
    }

    private void stopScan() {
        handler.removeCallbacks(scanTimeout);
        if (scanning && scanner != null) {
            try { scanner.stopScan(scanCallback); } catch (SecurityException ignored) {}
        }
        scanning = false;
    }

    private final ScanCallback scanCallback = new ScanCallback() {
        @Override
        public void onScanResult(int callbackType, ScanResult result) {
            handler.post(() -> {
                if (stopped || !scanning) return;
                if (result.getScanRecord() != null) {
                    byte[] rawBytes = result.getScanRecord().getBytes();
                    ScaleProtocol.LiveReading live = ScaleProtocol.decodeAdvertisement(kind, rawBytes);
                    if (live != null) {
                        AppEvents.broadcastLiveWeight(ScaleService.this, live.weightKg, live.stable);
                    }
                    if (live != null && live.stable) {
                        List<ScaleProtocol.Measurement> samples = ScaleProtocol.decodeAdvertisementSamples(
                                kind, rawBytes, System.currentTimeMillis()
                        );
                        for (ScaleProtocol.Measurement decoded : samples) {
                            ScaleProtocol.Measurement sample = ScaleProtocol.liveTime(decoded, System.currentTimeMillis());
                            weights.saveMeasurement(sample, address, false);
                        }
                        if (!samples.isEmpty()) {
                            status("体重已保存 · 本次称重");
                        }
                    }
                }
                if (gatt != null) return;
                stopScan();
                status("正在连接体重秤");
                try {
                    gatt = result.getDevice().connectGatt(ScaleService.this, false, callback, BluetoothDevice.TRANSPORT_LE);
                } catch (SecurityException e) {
                    status("连接权限不足");
                    stopSelf();
                }
                handler.postDelayed(operationTimeout, 15000);
                busy = true;
            });
        }

        @Override
        public void onScanFailed(int errorCode) {
            handler.post(() -> {
                stopScan();
                status("扫描失败，请重新连接（" + errorCode + "）");
                stopSelf();
            });
        }
    };

    private final BluetoothGattCallback callback = new BluetoothGattCallback() {
        @Override
        public void onConnectionStateChange(BluetoothGatt connection, int result, int state) {
            handler.post(() -> {
                if (connection != gatt || stopped) return;
                if (result == BluetoothGatt.GATT_SUCCESS && state == BluetoothProfile.STATE_CONNECTED) {
                    try {
                        if (!gatt.discoverServices()) disconnect("发现服务失败");
                    } catch (SecurityException e) {
                        disconnect("蓝牙权限不足");
                    }
                } else if (state == BluetoothProfile.STATE_DISCONNECTED || result != BluetoothGatt.GATT_SUCCESS) {
                    disconnect("体重秤休眠，等待再次唤醒");
                }
            });
        }

        @Override
        public void onServicesDiscovered(BluetoothGatt connection, int result) {
            handler.post(() -> {
                if (connection != gatt || stopped) return;
                handler.removeCallbacks(operationTimeout);
                busy = false;
                if (result != BluetoothGatt.GATT_SUCCESS) {
                    disconnect("发现服务失败");
                    return;
                }
                BluetoothGattCharacteristic measure = characteristic(
                        kind == ScaleProtocol.Kind.MI_BODY ? ScaleProtocol.BODY : ScaleProtocol.WEIGHT
                );
                if (measure == null) {
                    status("该设备没有可读取的体重服务");
                    stopSelf();
                    return;
                }
                busy = true;
                if (kind == ScaleProtocol.Kind.MI_WEIGHT) {
                    write(ScaleProtocol.CURRENT_TIME, ScaleProtocol.currentTime());
                }
                subscribe(measure);
                if (kind == ScaleProtocol.Kind.MI_WEIGHT && characteristic(ScaleProtocol.HISTORY) != null) {
                    subscribe(characteristic(ScaleProtocol.HISTORY));
                    write(ScaleProtocol.HISTORY, new byte[]{1, 0, 0, 0, 1});
                    write(ScaleProtocol.HISTORY, new byte[]{2});
                }
                BluetoothGattCharacteristic model = characteristic(ScaleProtocol.MODEL_NUMBER);
                if (model != null && (model.getProperties() & BluetoothGattCharacteristic.PROPERTY_READ) != 0) {
                    enqueue(() -> {
                        try { return gatt.readCharacteristic(model); }
                        catch (SecurityException e) { return false; }
                    });
                }
                gattConnected = true;
                status("已连接，等待稳定体重");
                busy = false;
                next();
            });
        }

        @Override
        public void onDescriptorWrite(BluetoothGatt connection, BluetoothGattDescriptor descriptor, int status) {
            completed(connection, status);
        }

        @Override
        public void onCharacteristicWrite(BluetoothGatt connection, BluetoothGattCharacteristic characteristic, int status) {
            completed(connection, status);
        }

        @Override
        @SuppressWarnings("deprecation")
        public void onCharacteristicRead(BluetoothGatt connection, BluetoothGattCharacteristic characteristic, int status) {
            handleRead(connection, characteristic.getValue(), status);
        }

        @Override
        public void onCharacteristicRead(BluetoothGatt connection, BluetoothGattCharacteristic characteristic, byte[] value, int status) {
            handleRead(connection, value, status);
        }

        @Override
        @SuppressWarnings("deprecation")
        public void onCharacteristicChanged(BluetoothGatt connection, BluetoothGattCharacteristic characteristic) {
            received(connection, characteristic.getUuid(), characteristic.getValue());
        }

        @Override
        public void onCharacteristicChanged(BluetoothGatt connection, BluetoothGattCharacteristic characteristic, byte[] value) {
            received(connection, characteristic.getUuid(), value);
        }
    };

    private void handleRead(BluetoothGatt connection, byte[] value, int result) {
        handler.post(() -> {
            if (connection != gatt || stopped) return;
            if (result == BluetoothGatt.GATT_SUCCESS && value != null) {
                String model = new String(value, StandardCharsets.UTF_8).replace("\u0000", "").trim();
                settings.setDeviceModel(model);
                AppEvents.notifyDataChanged(this);
            }
            complete();
        });
    }

    private void completed(BluetoothGatt connection, int result) {
        handler.post(() -> {
            if (connection != gatt || stopped) return;
            if (result != BluetoothGatt.GATT_SUCCESS) {
                disconnect("蓝牙操作失败（" + result + "），等待重连");
                return;
            }
            complete();
        });
    }

    private void received(BluetoothGatt connection, UUID characteristic, byte[] data) {
        byte[] bytes = data == null ? null : data.clone();
        handler.post(() -> {
            if (connection != gatt || stopped || bytes == null) return;
            if (characteristic.equals(ScaleProtocol.HISTORY) && bytes.length == 1 && bytes[0] == 3) {
                write(ScaleProtocol.HISTORY, new byte[]{3});
                write(ScaleProtocol.HISTORY, new byte[]{4, 0, 0, 0, 1});
                return;
            }
            if (!characteristic.equals(ScaleProtocol.HISTORY)
                    && !characteristic.equals(ScaleProtocol.WEIGHT)
                    && !characteristic.equals(ScaleProtocol.BODY)) {
                return;
            }
            boolean historical = characteristic.equals(ScaleProtocol.HISTORY);
            if (!historical) {
                ScaleProtocol.LiveReading live = ScaleProtocol.decodeLive(kind, bytes);
                if (live != null) {
                    AppEvents.broadcastLiveWeight(this, live.weightKg, live.stable);
                }
            }
            List<ScaleProtocol.Measurement> samples = ScaleProtocol.decode(kind, bytes, System.currentTimeMillis());
            for (ScaleProtocol.Measurement decoded : samples) {
                ScaleProtocol.Measurement sample = historical
                        ? decoded
                        : ScaleProtocol.liveTime(decoded, System.currentTimeMillis());
                weights.saveMeasurement(sample, address, historical);
            }
            if (!samples.isEmpty()) {
                status("体重已保存 · " + (historical ? "历史数据" : "本次称重"));
            }
        });
    }

    private BluetoothGattCharacteristic characteristic(UUID uuid) {
        if (gatt == null) return null;
        for (BluetoothGattService service : gatt.getServices()) {
            BluetoothGattCharacteristic c = service.getCharacteristic(uuid);
            if (c != null) return c;
        }
        return null;
    }

    @SuppressWarnings("deprecation")
    private void subscribe(BluetoothGattCharacteristic c) {
        enqueue(() -> {
            try {
                BluetoothGattDescriptor descriptor = c.getDescriptor(ScaleProtocol.CCCD);
                if (descriptor == null || !gatt.setCharacteristicNotification(c, true)) return false;
                byte[] value = (c.getProperties() & BluetoothGattCharacteristic.PROPERTY_INDICATE) != 0
                        ? BluetoothGattDescriptor.ENABLE_INDICATION_VALUE
                        : BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE;
                if (Build.VERSION.SDK_INT >= 33) {
                    return gatt.writeDescriptor(descriptor, value) == BluetoothStatusCodes.SUCCESS;
                }
                descriptor.setValue(value);
                return gatt.writeDescriptor(descriptor);
            } catch (SecurityException e) {
                return false;
            }
        });
    }

    @SuppressWarnings("deprecation")
    private void write(UUID uuid, byte[] value) {
        BluetoothGattCharacteristic c = characteristic(uuid);
        if (c == null) return;
        enqueue(() -> {
            try {
                if (Build.VERSION.SDK_INT >= 33) {
                    return gatt.writeCharacteristic(c, value, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT)
                            == BluetoothStatusCodes.SUCCESS;
                }
                c.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
                c.setValue(value);
                return gatt.writeCharacteristic(c);
            } catch (SecurityException e) {
                return false;
            }
        });
    }

    private void enqueue(Operation operation) {
        operations.add(operation);
        next();
    }

    private void next() {
        if (busy || stopped || gatt == null || operations.isEmpty()) return;
        busy = true;
        try {
            if (!operations.remove().start()) {
                disconnect("体重秤操作未完成，请重新唤醒");
                return;
            }
            handler.postDelayed(operationTimeout, 15000);
        } catch (SecurityException e) {
            disconnect("蓝牙权限不足");
        }
    }

    private void complete() {
        handler.removeCallbacks(operationTimeout);
        busy = false;
        next();
    }

    private void disconnect(String text) {
        gattConnected = false;
        handler.removeCallbacks(operationTimeout);
        busy = false;
        operations.clear();
        if (gatt != null) {
            try { gatt.close(); } catch (SecurityException ignored) {}
            gatt = null;
        }
        if (!stopped) {
            status(text);
            handler.postDelayed(retryScanTask, 3000);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onDestroy() {
        running = false;
        gattConnected = false;
        stopped = true;
        handler.removeCallbacksAndMessages(null);
        stopScan();
        disconnect("");
        settings.markDisconnected();
        if (Build.VERSION.SDK_INT >= 24) {
            stopForeground(STOP_FOREGROUND_REMOVE);
        } else {
            stopForeground(true);
        }
        AppEvents.notifyDataChanged(this);
        super.onDestroy();
    }
}
