/*
 * This is the source code of Telegram for Android v. 1.3.x.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 *
 * Copyright Nikolai Kudashov, 2013-2018.
 */

package org.telegram.messenger;

import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.IBinder;

public class NotificationsService extends Service {

    @Override
    public void onCreate() {
        super.onCreate();
        ApplicationLoader.postInitApplication();
        startForegroundNotice();
    }

    // FastGram: doimiy kichik bildirishnoma bilan tizim ulanishni o'ldirmaydi
    private void startForegroundNotice() {
        try {
            final String channel = "fastgram_service";
            android.app.NotificationManager nm = (android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (android.os.Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(channel) == null) {
                android.app.NotificationChannel ch = new android.app.NotificationChannel(channel, "Fon ulanishi", android.app.NotificationManager.IMPORTANCE_MIN);
                ch.setDescription("Yangi xabarlar o'z vaqtida kelishi uchun. Bu bildirishnomani shu yerda yashirishingiz mumkin.");
                ch.setShowBadge(false);
                nm.createNotificationChannel(ch);
            }
            Intent open = new Intent(this, org.telegram.ui.LaunchActivity.class);
            android.app.PendingIntent pi = android.app.PendingIntent.getActivity(this, 0, open, android.app.PendingIntent.FLAG_IMMUTABLE);
            android.app.Notification n = new androidx.core.app.NotificationCompat.Builder(this, channel)
                    .setSmallIcon(R.drawable.notification)
                    .setColor(0xff5b62e0)
                    .setContentTitle("FastGram yangi xabarlarni kutmoqda")
                    .setContentText("Bosib yashirish: Sozlamalar → Bildirishnomalar → Fon ulanishi")
                    .setPriority(androidx.core.app.NotificationCompat.PRIORITY_MIN)
                    .setOngoing(true)
                    .setShowWhen(false)
                    .setContentIntent(pi)
                    .build();
            if (android.os.Build.VERSION.SDK_INT >= 34) {
                startForeground(9071, n, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(9071, n);
            }
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // har startForegroundService dan keyin 5 soniya ichida startForeground shart (xizmat avval fonda ochilgan bo'lsa ham)
        startForegroundNotice();
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    public void onDestroy() {
        super.onDestroy();
        SharedPreferences preferences = MessagesController.getGlobalNotificationsSettings();
        if (preferences.getBoolean("pushService", true)) {
            Intent intent = new Intent("org.telegram.start");
            intent.setPackage(getPackageName());
            sendBroadcast(intent);
        }
    }
}
