package com.example.officetimer;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;

/** Asks you to tap in when an office-day shift starts, and once more 30 minutes later. */
public class ShiftReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        int kind = intent.getIntExtra("kind", 0);
        long at = intent.getLongExtra("at", 0);
        String day = intent.getStringExtra("day");
        if (kind == 0) Plans.scheduleNext(c); // line up the next office day first
        if (day == null || at == 0 || !Store.prefs(c).getBoolean("shiftRem", true)) return;
        if (Store.prefs(c).getBoolean("skip_" + day, false)) return;
        if (Plans.dayType(c, at) != 'O' || tappedIn(c, at)) return;

        NotificationManager nm = c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(
                "shift", "Tap-in reminders", NotificationManager.IMPORTANCE_HIGH));
        PendingIntent open = PendingIntent.getActivity(c, 20, new Intent(c, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Action tapIn = new Notification.Action.Builder(
                Icon.createWithResource(c, R.drawable.ic_stat), "Tap in now", action(c, 21, "tapin", day)).build();
        Notification.Action skip = new Notification.Action.Builder(
                Icon.createWithResource(c, R.drawable.ic_stat), "Skip today", action(c, 22, "skip", day)).build();
        nm.notify(3000, new Notification.Builder(c, "shift")
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(kind == 0 ? "Your shift starts now" : "Haven't tapped in yet?")
                .setContentText("It is an office day. Tap in when you reach the office.")
                .setContentIntent(open)
                .setAutoCancel(true)
                .addAction(tapIn)
                .addAction(skip)
                .build());
        if (kind == 0) Plans.scheduleFollowUp(c, at + 30 * 60 * 1000L, at, day);
    }

    private static PendingIntent action(Context c, int code, String name, String day) {
        return PendingIntent.getBroadcast(c, code,
                new Intent(c, ShiftActionReceiver.class).setAction(name).putExtra("day", day),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Already in, or a shift around this start time was already recorded. */
    private static boolean tappedIn(Context c, long at) {
        long running = Store.inTime(c);
        if (running != 0 && running > at - 12 * Store.HOUR) return true;
        for (long[] e : Store.history(c)) {
            if (e[0] >= at - 3 * Store.HOUR && e[0] < at + 12 * Store.HOUR) return true;
        }
        return false;
    }
}
