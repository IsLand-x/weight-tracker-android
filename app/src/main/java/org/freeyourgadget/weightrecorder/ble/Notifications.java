/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder.ble;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import org.freeyourgadget.weightrecorder.MainActivity;
import org.freeyourgadget.weightrecorder.R;
import org.freeyourgadget.weightrecorder.ScaleService;
import java.util.Locale;

public final class Notifications {
    private static final String CHANNEL_SCALE = "scale";
    private static final String CHANNEL_WEBHOOK = "webhook";

    private Notifications() {}

    public static void ensureChannels(Context c) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager manager = c.getSystemService(NotificationManager.class);
            if (manager == null) return;
            manager.createNotificationChannel(new NotificationChannel(CHANNEL_SCALE, "体重秤连接", NotificationManager.IMPORTANCE_LOW));
            manager.createNotificationChannel(new NotificationChannel(CHANNEL_WEBHOOK, "体重记录结果", NotificationManager.IMPORTANCE_DEFAULT));
        }
    }

    private static NotificationCompat.Builder builder(Context c, String channel) {
        PendingIntent intent = PendingIntent.getActivity(
                c, 0, new Intent(c, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT
        );
        return new NotificationCompat.Builder(c, channel)
                .setSmallIcon(R.drawable.ic_scale_notification)
                .setContentIntent(intent)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE);
    }

    public static Notification connection(Context c, String text) {
        PendingIntent stop = PendingIntent.getService(
                c, 1, new Intent(c, ScaleService.class).setAction("stop"),
                PendingIntent.FLAG_IMMUTABLE
        );
        return builder(c, CHANNEL_SCALE)
                .setContentTitle("体重秤已开启")
                .setContentText(text)
                .setOngoing(true)
                .addAction(0, "断开", stop)
                .build();
    }

    public static void weighing(Context c, double weight, boolean stable) {
        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        Intent open = new Intent(c, MainActivity.class)
                .setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra(MainActivity.EXTRA_INITIAL_WEIGHT, weight)
                .putExtra(MainActivity.EXTRA_INITIAL_STABLE, stable);
        PendingIntent content = PendingIntent.getActivity(
                c, 2, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT
        );
        String title = String.format(Locale.getDefault(), stable ? "体重已锁定 · %.2f kg" : "正在称重 · %.2f kg", weight);
        NotificationManager manager = c.getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.notify(2, builder(c, CHANNEL_SCALE)
                    .setContentIntent(content)
                    .setContentTitle(title)
                    .setContentText("点击查看实时称重仪表盘")
                    .setOnlyAlertOnce(true)
                    .setAutoCancel(true)
                    .build());
        }
    }

    public static void success(Context c, long id, String message) {
        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        NotificationManager manager = c.getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.notify((int) (id % (Integer.MAX_VALUE - 100)) + 100,
                    builder(c, CHANNEL_WEBHOOK)
                            .setContentTitle("体重记录成功")
                            .setContentText(message)
                            .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                            .setAutoCancel(true)
                            .build());
        }
    }
}
