package com.example.officetimer;

import android.app.AlarmManager;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

/** The two buttons on the tap-in reminder: Tap in now, and Skip today. */
public class ShiftActionReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        c.getSystemService(NotificationManager.class).cancel(3000);
        c.getSystemService(AlarmManager.class).cancel(Plans.followUpAlarm(c));
        if ("logout".equals(intent.getAction())) {
            c.getSystemService(NotificationManager.class).cancel(1);
            c.getSystemService(NotificationManager.class).cancel(4000);
            Store.logout(c);
            Toast.makeText(c, "Logged out. Have a good evening!", Toast.LENGTH_LONG).show();
        } else if ("tapin".equals(intent.getAction())) {
            if (Store.inTime(c) == 0) {
                Store.start(c, System.currentTimeMillis());
                Toast.makeText(c, "Tapped in. Your 6 hours have started.", Toast.LENGTH_LONG).show();
            }
        } else {
            String day = intent.getStringExtra("day");
            if (day != null) Store.prefs(c).edit().putBoolean("skip_" + day, true).apply();
        }
    }
}
