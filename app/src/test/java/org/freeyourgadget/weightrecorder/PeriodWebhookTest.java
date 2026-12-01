/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder;

import android.content.Context;
import org.freeyourgadget.weightrecorder.data.SettingsRepository;
import org.freeyourgadget.weightrecorder.data.WeightDatabase;
import org.freeyourgadget.weightrecorder.domain.ScaleProtocol;
import java.util.Calendar;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = android.app.Application.class)
public class PeriodWebhookTest {
    private Context context;
    private WeightDatabase db;
    private SettingsRepository settings;

    private long time(int hour) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(2026, 9, 9, hour, 0);
        return c.getTimeInMillis();
    }

    @Before public void setup() {
        context = RuntimeEnvironment.getApplication();
        settings = new SettingsRepository(context);
        settings.raw().edit().clear()
                .putString("endpoint", "https://example.com/hook").putBoolean("webhook_enabled", true)
                .putInt("morning_start", 360).putInt("morning_end", 720).apply();
        context.deleteDatabase("weight.db");
        db = new WeightDatabase(context);
    }

    @After public void close() { db.close(); }

    @Test public void disabledPeriodSavesLocallyWithoutQueuingOrDuplicatePromotion() {
        settings.raw().edit().putBoolean("morning_webhook", false).apply();
        long morning = time(8), afternoon = time(18);
        ScaleProtocol.Measurement sample = new ScaleProtocol.Measurement(morning, 70, true);
        long id = db.save(sample, "scale", settings.getEndpointForTime(morning));
        assertEquals("local", db.find(id).state);
        assertEquals("", db.find(id).endpoint);
        assertEquals(-1, db.save(sample, "scale", settings.getEndpointForTime(morning)));
        long second = db.save(new ScaleProtocol.Measurement(afternoon, 71, true), "scale", settings.getEndpointForTime(afternoon));
        assertEquals("pending", db.find(second).state);
        settings.raw().edit().putBoolean("morning_webhook", true).apply();
        assertEquals(-1, db.save(sample, "scale", settings.getEndpointForTime(morning)));
        assertEquals("local", db.find(id).state);
    }

    @Test public void globalAndPeriodSwitchesAreIndependentAndBoundaryIsAfternoon() {
        settings.raw().edit().putBoolean("afternoon_webhook", false).apply();
        assertFalse(settings.getEndpointForTime(time(8)).isEmpty());
        assertEquals("", settings.getEndpointForTime(time(12)));
        assertEquals("", settings.getEndpointForTime(time(23)));
        settings.raw().edit().putBoolean("webhook_enabled", false).apply();
        assertEquals("", settings.getEndpointForTime(time(8)));
    }

    @Test public void queuedRecordPolicyReflectsChangedPeriodsAndSwitches() {
        long morning = time(8);
        assertFalse(settings.getEndpointForTime(morning).isEmpty());
        settings.raw().edit().putBoolean("afternoon_webhook", false).putInt("morning_start", 9 * 60).apply();
        assertEquals("下午", settings.getPeriods().label(morning));
        assertEquals("", settings.getEndpointForTime(morning));
    }
}
