/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder;

import android.content.Context;
import org.freeyourgadget.weightrecorder.ble.LiveWeighingLauncher;
import org.freeyourgadget.weightrecorder.ble.ScaleConnectionManager;
import org.freeyourgadget.weightrecorder.data.SettingsRepository;
import org.freeyourgadget.weightrecorder.data.WeightDatabase;
import org.freeyourgadget.weightrecorder.data.WeightRepository;
import org.freeyourgadget.weightrecorder.ui.compose.WeightAppController;

/**
 * Lightweight manual dependency container.
 * Lazily resolves cleanly even in Robolectric tests using plain android.app.Application.
 */
public final class AppContainer {
    private final WeightDatabase database;
    private final SettingsRepository settingsRepository;
    private final WeightRepository weightRepository;
    private final ScaleConnectionManager connectionManager;
    private final LiveWeighingLauncher liveWeighingLauncher;
    private final WeightAppController appController;

    public AppContainer(Context context) {
        Context appContext = context.getApplicationContext();
        this.database = WeightDatabase.get(appContext);
        this.settingsRepository = new SettingsRepository(appContext);
        this.weightRepository = new WeightRepository(appContext, database, settingsRepository);
        this.connectionManager = new ScaleConnectionManager(settingsRepository);
        this.liveWeighingLauncher = new LiveWeighingLauncher();
        this.appController = new WeightAppController(weightRepository, settingsRepository);
    }

    public static AppContainer from(Context context) {
        Context app = context.getApplicationContext();
        if (app instanceof WeightApp) {
            return ((WeightApp) app).container();
        }
        return new AppContainer(app);
    }

    public WeightDatabase database() {
        return database;
    }

    public SettingsRepository settings() {
        return settingsRepository;
    }

    public WeightRepository weights() {
        return weightRepository;
    }

    public ScaleConnectionManager connections() {
        return connectionManager;
    }

    public LiveWeighingLauncher liveWeighing() {
        return liveWeighingLauncher;
    }

    public WeightAppController controller() {
        return appController;
    }
}
