package com.example.officetimer;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Alarms are lost on restart, so set it again. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        Store.schedule(c);
        Todos.scheduleAll(c);
        Plans.scheduleNext(c);
    }
}
