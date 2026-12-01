/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder.ble;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.widget.Toast;
import androidx.core.content.ContextCompat;
import org.freeyourgadget.weightrecorder.ScaleService;
import org.freeyourgadget.weightrecorder.data.SettingsRepository;

/**
 * Coordinates Bluetooth permission checks, adapter readiness, and ScaleService lifecycle.
 */
public final class ScaleConnectionManager {
    public static final int REQUEST_BLUETOOTH_PERMISSIONS = 10;
    public static final int REQUEST_NOTIFICATION_PERMISSION = 20;

    private final SettingsRepository settings;

    public ScaleConnectionManager(SettingsRepository settings) {
        this.settings = settings;
    }

    public boolean hasBluetoothPermissions(Context context) {
        if (Build.VERSION.SDK_INT >= 31) {
            return ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
                    && ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
        }
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    public boolean isBluetoothEnabled(Context context) {
        BluetoothManager manager = context.getSystemService(BluetoothManager.class);
        BluetoothAdapter adapter = manager == null ? null : manager.getAdapter();
        if (adapter == null) return false;
        try {
            return adapter.isEnabled();
        } catch (SecurityException e) {
            return false;
        }
    }

    public void requestBluetoothPermissions(Activity activity) {
        String[] permissions = Build.VERSION.SDK_INT >= 31
                ? new String[]{Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT}
                : new String[]{Manifest.permission.ACCESS_FINE_LOCATION};
        activity.requestPermissions(permissions, REQUEST_BLUETOOTH_PERMISSIONS);
    }

    public boolean ensureBluetoothReady(Activity activity) {
        BluetoothManager manager = activity.getSystemService(BluetoothManager.class);
        BluetoothAdapter adapter = manager == null ? null : manager.getAdapter();
        if (adapter == null) {
            Toast.makeText(activity, "此设备不支持蓝牙", Toast.LENGTH_LONG).show();
            return false;
        }
        try {
            if (!adapter.isEnabled()) {
                activity.startActivity(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE));
                Toast.makeText(activity, "开启蓝牙后，再点击连接", Toast.LENGTH_SHORT).show();
                return false;
            }
        } catch (SecurityException e) {
            Toast.makeText(activity, "请允许蓝牙权限后再连接", Toast.LENGTH_LONG).show();
            return false;
        }
        return true;
    }

    public boolean startTracking(Activity activity) {
        if (!hasBluetoothPermissions(activity)) {
            requestBluetoothPermissions(activity);
            return false;
        }
        if (!ensureBluetoothReady(activity)) {
            return false;
        }
        settings.setTracking(true);
        ensureServiceRunning(activity);
        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            activity.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_NOTIFICATION_PERMISSION);
        }
        return true;
    }

    public void stopTracking(Context context) {
        context.stopService(new Intent(context, ScaleService.class));
        settings.setTracking(false);
    }

    /**
     * Unconditionally ensures ScaleService is alive and actively scanning/connected.
     * Recovers cleanly from OS process kills or stale/zombie BLE connections without
     * requiring the user to manually disconnect and reconnect.
     */
    public void ensureServiceRunning(Context context) {
        Intent intent = new Intent(context, ScaleService.class).setAction(ScaleService.ACTION_ENSURE);
        ContextCompat.startForegroundService(context, intent);
    }
}
