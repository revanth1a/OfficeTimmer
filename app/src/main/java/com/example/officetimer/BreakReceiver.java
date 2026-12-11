package com.example.officetimer;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Hourly reminder to drink water or stretch, from login until logout. */
public class BreakReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        long in = Store.inTime(c);
        int k = intent.getIntExtra("k", 0);
        // Ignore a leftover alarm from a shift that has ended or changed.
        if (in == 0 || in != intent.getLongExtra("in", 0) || k < 1) return;
        if (!Plans.breaksAllowed(c, in)) return; // work-from-home day

        boolean water = k % 2 == 0; // 1st is stretch, 2nd is water, and so on
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(
                "breaks", "Water and stretch breaks", NotificationManager.IMPORTANCE_HIGH));
        PendingIntent open = PendingIntent.getActivity(c, 100 + k,
                new Intent(c, MainActivity.class).putExtra("break_k", k).putExtra("in", in),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        long mins = k * 45L;
        String span = ((mins >= 60 ? mins / 60 + "h " : "") + (mins % 60 != 0 ? mins % 60 + "m" : "")).trim();
        String since = "It has been " + span + " since you logged in. ";
        nm.notify(2000 + k, new Notification.Builder(c, "breaks")
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(water ? "Water break 💧" : "Stretch break 🧘")
                .setContentText(since + (water ? "Drink a glass of water." : "Stand up and stretch your body."))
                .setCategory(Notification.CATEGORY_ALARM)
                .setFullScreenIntent(open, true)
                .setContentIntent(open)
                .setAutoCancel(true)
                .build());
        Store.scheduleBreak(c, k);
    }
}
