/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder.sync;

import android.content.Context;
import android.content.Intent;

/**
 * Centralized internal broadcast event contract.
 * Keeps exact action strings (.CHANGED, .LIVE_WEIGHT) for full compatibility.
 */
public final class AppEvents {
    public static final String EXTRA_WEIGHT = "weight";
    public static final String EXTRA_STABLE = "stable";

    private AppEvents() {}

    public static String actionChanged(Context context) {
        return context.getPackageName() + ".CHANGED";
    }

    public static String actionLiveWeight(Context context) {
        return context.getPackageName() + ".LIVE_WEIGHT";
    }

    public static void notifyDataChanged(Context context) {
        context.sendBroadcast(new Intent(actionChanged(context)).setPackage(context.getPackageName()));
    }

    public static void broadcastLiveWeight(Context context, double weightKg, boolean stable) {
        Intent intent = new Intent(actionLiveWeight(context))
                .setPackage(context.getPackageName())
                .putExtra(EXTRA_WEIGHT, weightKg)
                .putExtra(EXTRA_STABLE, stable);
        context.sendBroadcast(intent);
    }
}
