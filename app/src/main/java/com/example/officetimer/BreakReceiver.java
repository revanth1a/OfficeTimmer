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
        long mins = k * 45L;
        String span = ((mins >= 60 ? mins / 60 + "h " : "") + (mins % 60 != 0 ? mins % 60 + "m" : "")).trim();
        String since = "You have been in the office for " + span + ". ";
        PendingIntent open = Notify.open(c, 100 + k,
                new Intent().putExtra("break_k", k).putExtra("in", in));
        if (water) {
            Notify.show(c, "breaks2", "Water and stretch breaks", 2000 + k, "\uD83D\uDCA7", Notify.SKY,
                    "Time for a sip of water \uD83D\uDCA7", since + "Drink a glass of water and stay fresh.", open);
        } else {
            Notify.show(c, "breaks2", "Water and stretch breaks", 2000 + k, "\uD83E\uDDD8", Notify.PURPLE,
                    "Stretch break \uD83E\uDDD8", since + "Stand up, roll your shoulders and stretch your body.", open);
        }
        Store.scheduleBreak(c, k);
    }
}
