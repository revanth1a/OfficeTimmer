package com.example.officetimer;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(
                "done", "6 hours completed", NotificationManager.IMPORTANCE_HIGH));
        PendingIntent open = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE);
        nm.notify(1, new Notification.Builder(c, "done")
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("6 hours completed")
                .setContentText("You can log out now.")
                .setContentIntent(open)
                .setAutoCancel(true)
                .build());
    }
}
