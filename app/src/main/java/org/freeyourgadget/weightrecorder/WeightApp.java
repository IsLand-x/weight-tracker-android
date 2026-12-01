/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder;

import android.app.Application;
import org.freeyourgadget.weightrecorder.ble.Notifications;

public class WeightApp extends Application {
    private AppContainer container;

    @Override
    public void onCreate() {
        super.onCreate();
        Notifications.ensureChannels(this);
        container = new AppContainer(this);
        container.liveWeighing().register(this);
        container.weights().resumePendingWebhooks();
    }

    public AppContainer container() {
        if (container == null) {
            container = new AppContainer(this);
        }
        return container;
    }
}
