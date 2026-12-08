package com.example.officetimer;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class TodoReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        int id = intent.getIntExtra("id", 0);
        for (Todos.Task t : Todos.load(c)) {
            if (t.id != id) continue;
            if (!t.done()) {
                NotificationManager nm = c.getSystemService(NotificationManager.class);
                nm.createNotificationChannel(new NotificationChannel(
                        "todo", "To-do reminders", NotificationManager.IMPORTANCE_HIGH));
                PendingIntent open = PendingIntent.getActivity(c, 0,
                        new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
                nm.notify(1000 + id, new Notification.Builder(c, "todo")
                        .setSmallIcon(R.drawable.ic_stat)
                        .setContentTitle("To-do reminder")
                        .setContentText(t.title)
                        .setContentIntent(open)
                        .setAutoCancel(true)
                        .build());
            }
            if (t.daily) Todos.schedule(c, t); // set tomorrow's reminder
        }
    }
}
