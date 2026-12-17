package com.example.officetimer;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        PendingIntent logout = PendingIntent.getBroadcast(c, 23,
                new Intent(c, ShiftActionReceiver.class).setAction("logout"),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notify.show(c, "done2", "6 hours completed", 1, "\uD83C\uDF89", Notify.GREEN,
                "6 hours completed! \uD83C\uDF89",
                "Great job today. You can log out now and head home.",
                Notify.open(c, 0, null), Notify.action(c, "Log out now", logout));
    }
}
