/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder.data;

import android.content.Context;
import org.freeyourgadget.weightrecorder.WebhookWorker;
import org.freeyourgadget.weightrecorder.domain.RecordState;
import org.freeyourgadget.weightrecorder.domain.ScaleProtocol;
import org.freeyourgadget.weightrecorder.domain.WeightRecord;
import org.freeyourgadget.weightrecorder.sync.AppEvents;
import java.util.List;

/**
 * Coordinates weight persistence, webhook scheduling, and change notifications.
 */
public final class WeightRepository {
    private final Context appContext;
    private final WeightDatabase database;
    private final SettingsRepository settings;

    public WeightRepository(Context context, WeightDatabase database, SettingsRepository settings) {
        this.appContext = context.getApplicationContext();
        this.database = database;
        this.settings = settings;
    }

    public List<WeightRecord> getAllRecords() {
        return database.all();
    }

    public WeightRecord findRecord(long id) {
        return database.find(id);
    }

    public long saveMeasurement(ScaleProtocol.Measurement sample, String device, boolean historical) {
        String endpoint = historical ? "" : settings.getEndpointForTime(sample.timeMillis);
        long id = database.save(sample, device, endpoint, historical);
        if (id >= 0 && !endpoint.isEmpty()) {
            WebhookWorker.enqueue(appContext, id);
        }
        return id;
    }

    public void updateRecordState(long id, RecordState state, String message) {
        database.update(id, state.code, message);
        AppEvents.notifyDataChanged(appContext);
    }

    public boolean retryOrSendRecord(WeightRecord record) {
        String endpoint = settings.getEndpointForTime(record.timeMillis);
        if (endpoint.isEmpty()) return false;
        if (database.prepareRetry(record.id, endpoint)) {
            WebhookWorker.enqueue(appContext, record.id);
            AppEvents.notifyDataChanged(appContext);
            return true;
        }
        return false;
    }

    public boolean deleteRecord(long id) {
        boolean deleted = database.delete(id);
        if (deleted) {
            AppEvents.notifyDataChanged(appContext);
        }
        return deleted;
    }

    public void resumePendingWebhooks() {
        for (WeightRecord record : database.all()) {
            RecordState state = record.parsedState();
            if (state == RecordState.PENDING || state == RecordState.SENDING) {
                WebhookWorker.enqueue(appContext, record.id);
            }
        }
    }
}
