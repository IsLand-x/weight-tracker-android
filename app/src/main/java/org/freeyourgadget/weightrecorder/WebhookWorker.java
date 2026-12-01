/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.work.Constraints;
import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import org.freeyourgadget.weightrecorder.ble.Notifications;
import org.freeyourgadget.weightrecorder.data.SettingsRepository;
import org.freeyourgadget.weightrecorder.data.WeightRepository;
import org.freeyourgadget.weightrecorder.domain.RecordState;
import org.freeyourgadget.weightrecorder.domain.WeightRecord;
import org.freeyourgadget.weightrecorder.sync.WebhookTransport;

/**
 * WorkManager worker for asynchronous Webhook delivery.
 * Kept in the root package so persisted WorkManager jobs survive app upgrades.
 */
public class WebhookWorker extends Worker {
    public WebhookWorker(@NonNull Context context, @NonNull WorkerParameters parameters) {
        super(context, parameters);
    }

    public static void enqueue(Context context, long id) {
        WorkManager.getInstance(context).enqueueUniqueWork(
                "weight-" + id,
                ExistingWorkPolicy.KEEP,
                new OneTimeWorkRequest.Builder(WebhookWorker.class)
                        .setInputData(new Data.Builder().putLong("id", id).build())
                        .setConstraints(new Constraints.Builder()
                                .setRequiredNetworkType(NetworkType.CONNECTED)
                                .build())
                        .build()
        );
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        AppContainer container = AppContainer.from(context);
        WeightRepository weights = container.weights();
        SettingsRepository settings = container.settings();

        long id = getInputData().getLong("id", -1);
        WeightRecord record = weights.findRecord(id);
        if (record == null) return Result.success();

        RecordState state = record.parsedState();
        if (state == RecordState.SUCCESS || state == RecordState.LOCAL || state == RecordState.FAILED) {
            return Result.success();
        }
        if (state == RecordState.SENDING) {
            weights.updateRecordState(id, RecordState.FAILED, "上次发送中断，结果未知。请确认服务端记录后再重试。");
            return Result.success();
        }
        if (settings.getEndpointForTime(record.timeMillis).isEmpty()) {
            weights.updateRecordState(id, RecordState.LOCAL, "Webhook 或该称重时段的发送已关闭，仅保存在本机");
            return Result.success();
        }

        weights.updateRecordState(id, RecordState.SENDING, "正在发送");
        String message;
        try {
            message = WebhookTransport.send(record.endpoint, record.timeMillis, record.weight);
        } catch (Exception e) {
            // The server may already have processed a timed-out request. Never retry it silently.
            String reason = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            weights.updateRecordState(id, RecordState.FAILED, "发送未确认：" + reason);
            return Result.success();
        }

        weights.updateRecordState(id, RecordState.SUCCESS, message);
        // Notification permission may be revoked during the HTTP request. Delivery still succeeded.
        try {
            Notifications.success(context, id, message);
        } catch (SecurityException ignored) {}
        return Result.success();
    }
}
