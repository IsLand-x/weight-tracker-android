/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder.data;

import android.content.Context;
import android.content.SharedPreferences;
import org.freeyourgadget.weightrecorder.domain.ScaleProtocol;
import org.freeyourgadget.weightrecorder.domain.WeighingPeriods;

/**
 * Typed repository wrapping SharedPreferences("settings") with 100% key compatibility.
 */
public final class SettingsRepository {
    public static final String PREFS_NAME = "settings";

    public static final String KEY_PERIOD = "period";
    public static final String KEY_ADDRESS = "address";
    public static final String KEY_NAME = "name";
    public static final String KEY_KIND = "kind";
    public static final String KEY_TYPE_LABEL = "type_label";
    public static final String KEY_MODEL = "model";
    public static final String KEY_TRACKING = "tracking";
    public static final String KEY_CONNECTION = "connection";
    public static final String KEY_WEBHOOK_ENABLED = "webhook_enabled";
    public static final String KEY_ENDPOINT = "endpoint";
    public static final String KEY_MORNING_START = "morning_start";
    public static final String KEY_MORNING_END = "morning_end";
    public static final String KEY_MORNING_WEBHOOK = "morning_webhook";
    public static final String KEY_AFTERNOON_WEBHOOK = "afternoon_webhook";
    public static final String KEY_GAUGE_MAXIMUM = "gauge_maximum";

    private final SharedPreferences prefs;

    public SettingsRepository(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static SharedPreferences rawPrefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public SharedPreferences raw() {
        return prefs;
    }

    public int getChartPeriod() {
        int value = prefs.getInt(KEY_PERIOD, 7);
        return (value == 7 || value == 30 || value == 365) ? value : 7;
    }

    public void setChartPeriod(int period) {
        prefs.edit().putInt(KEY_PERIOD, period).apply();
    }

    public int getGaugeMaximum() {
        int value = prefs.getInt(KEY_GAUGE_MAXIMUM, 110);
        return (value == 100 || value == 110 || value == 200) ? value : 110;
    }

    public void setGaugeMaximum(int maximum) {
        prefs.edit().putInt(KEY_GAUGE_MAXIMUM, maximum).apply();
    }

    public WeighingPeriods getPeriods() {
        int start = prefs.getInt(KEY_MORNING_START, WeighingPeriods.DEFAULT_START);
        int end = prefs.getInt(KEY_MORNING_END, WeighingPeriods.DEFAULT_END);
        if (start == end || start < 0 || start >= 1440 || end < 0 || end >= 1440) {
            return new WeighingPeriods(WeighingPeriods.DEFAULT_START, WeighingPeriods.DEFAULT_END);
        }
        return new WeighingPeriods(start, end);
    }

    public boolean isWebhookEnabled() {
        return prefs.getBoolean(KEY_WEBHOOK_ENABLED, false);
    }

    public String getRawEndpoint() {
        return prefs.getString(KEY_ENDPOINT, "");
    }

    public String getActiveEndpoint() {
        return isWebhookEnabled() ? getRawEndpoint() : "";
    }

    public boolean isMorningWebhookEnabled() {
        return prefs.getBoolean(KEY_MORNING_WEBHOOK, true);
    }

    public boolean isAfternoonWebhookEnabled() {
        return prefs.getBoolean(KEY_AFTERNOON_WEBHOOK, true);
    }

    public String getEndpointForTime(long timeMillis) {
        boolean periodEnabled = getPeriods().isMorning(timeMillis)
                ? isMorningWebhookEnabled()
                : isAfternoonWebhookEnabled();
        return periodEnabled ? getActiveEndpoint() : "";
    }

    public void saveUserSettings(
            String endpoint,
            boolean webhookEnabled,
            int morningStart,
            int morningEnd,
            boolean morningWebhook,
            boolean afternoonWebhook
    ) {
        prefs.edit()
                .putString(KEY_ENDPOINT, endpoint)
                .putBoolean(KEY_WEBHOOK_ENABLED, webhookEnabled)
                .putInt(KEY_MORNING_START, morningStart)
                .putInt(KEY_MORNING_END, morningEnd)
                .putBoolean(KEY_MORNING_WEBHOOK, morningWebhook)
                .putBoolean(KEY_AFTERNOON_WEBHOOK, afternoonWebhook)
                .apply();
    }

    public String getDeviceAddress() {
        return prefs.getString(KEY_ADDRESS, "");
    }

    public String getDeviceName() {
        return prefs.getString(KEY_NAME, "未选择体重秤");
    }

    public String getDeviceTypeLabel() {
        return prefs.getString(KEY_TYPE_LABEL, "");
    }

    public String getDeviceModel() {
        return prefs.getString(KEY_MODEL, "");
    }

    public ScaleProtocol.Kind getDeviceKind() {
        try {
            return ScaleProtocol.Kind.valueOf(prefs.getString(KEY_KIND, ScaleProtocol.Kind.MI_BODY.name()));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public boolean isTracking() {
        return prefs.getBoolean(KEY_TRACKING, false);
    }

    public void setTracking(boolean tracking) {
        prefs.edit().putBoolean(KEY_TRACKING, tracking).apply();
    }

    public String getConnectionStatus() {
        return prefs.getString(KEY_CONNECTION, "点击图标选择体重秤");
    }

    public void setConnectionStatus(String status) {
        prefs.edit().putString(KEY_CONNECTION, status).apply();
    }

    public void setDeviceModel(String model) {
        prefs.edit().putString(KEY_MODEL, model).apply();
    }

    public void selectDevice(String address, String name, ScaleProtocol.Kind kind) {
        prefs.edit()
                .putString(KEY_ADDRESS, address)
                .putString(KEY_NAME, name)
                .putString(KEY_KIND, kind.name())
                .putString(KEY_TYPE_LABEL, kind.label)
                .putString(KEY_MODEL, "")
                .putBoolean(KEY_TRACKING, false)
                .apply();
    }

    public void markDisconnected() {
        prefs.edit()
                .putBoolean(KEY_TRACKING, false)
                .putString(KEY_CONNECTION, "未连接")
                .apply();
    }
}
