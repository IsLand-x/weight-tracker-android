/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder.ble;

import android.app.Activity;
import android.app.Application;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import androidx.core.content.ContextCompat;
import org.freeyourgadget.weightrecorder.domain.ScaleProtocol;
import org.freeyourgadget.weightrecorder.sync.AppEvents;

/**
 * Tracks foreground state and posts a weighing notification when a live reading arrives in background.
 * When in foreground, MainActivity directly displays the seamless Compose LiveWeighingOverlay.
 */
public final class LiveWeighingLauncher extends BroadcastReceiver implements Application.ActivityLifecycleCallbacks {
    private Activity foreground;
    public ScaleProtocol.LiveReading latest;

    public void register(Application application) {
        application.registerActivityLifecycleCallbacks(this);
        ContextCompat.registerReceiver(
                application,
                this,
                new IntentFilter(AppEvents.actionLiveWeight(application)),
                ContextCompat.RECEIVER_NOT_EXPORTED
        );
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        double weight = intent.getDoubleExtra(AppEvents.EXTRA_WEIGHT, 0);
        boolean stable = intent.getBooleanExtra(AppEvents.EXTRA_STABLE, false);
        if (!Double.isFinite(weight) || weight < 3 || weight > 300) return;

        latest = new ScaleProtocol.LiveReading(weight, stable);
        if (foreground == null) {
            Notifications.weighing(context, weight, stable);
        }
    }

    @Override public void onActivityResumed(Activity activity) { foreground = activity; }
    @Override public void onActivityPaused(Activity activity) { if (foreground == activity) foreground = null; }
    @Override public void onActivityDestroyed(Activity activity) { if (foreground == activity) foreground = null; }
    @Override public void onActivityCreated(Activity activity, Bundle state) {}
    @Override public void onActivityStarted(Activity activity) {}
    @Override public void onActivityStopped(Activity activity) {}
    @Override public void onActivitySaveInstanceState(Activity activity, Bundle state) {}
}
