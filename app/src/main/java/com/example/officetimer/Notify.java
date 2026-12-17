package com.example.officetimer;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.PowerManager;

/** One place that builds every notification, so they all look alike and wake the screen. */
class Notify {
    static final int GREEN = 0xFF1FB67A, BLUE = 0xFF3D7BFF, SKY = 0xFF2FA7FF, PURPLE = 0xFF9B5CFF, ORANGE = 0xFFFF8A3D;

    /** Opens the app, and lets it show over the lock screen and turn the screen on. */
    static PendingIntent open(Context c, int code, Intent extras) {
        Intent i = extras != null ? extras : new Intent();
        i.setClass(c, MainActivity.class).putExtra("wake", true);
        return PendingIntent.getActivity(c, code, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** A round coloured badge with an emoji in it, used as the big picture on the notification. */
    static Bitmap badge(String emoji, int color) {
        int size = 192;
        Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, p);
        p.setColor(0xFFFFFFFF);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(size * 0.52f);
        canvas.drawText(emoji, size / 2f, size / 2f + size * 0.18f, p);
        return b;
    }

    /** Turns the screen on for a few seconds so the notification is seen. */
    @SuppressWarnings("deprecation")
    static void wake(Context c) {
        try {
            PowerManager pm = c.getSystemService(PowerManager.class);
            PowerManager.WakeLock lock = pm.newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK
                    | PowerManager.ACQUIRE_CAUSES_WAKEUP, "officetimer:notify");
            lock.acquire(8000);
        } catch (RuntimeException e) {
            // Waking the screen is a bonus. The notification is still sent.
        }
    }

    static Notification.Action action(Context c, String label, PendingIntent pi) {
        return new Notification.Action.Builder(
                android.graphics.drawable.Icon.createWithResource(c, R.drawable.ic_stat), label, pi).build();
    }

    static void show(Context c, String channel, String channelName, int id, String emoji, int color,
                     String title, String text, PendingIntent open, Notification.Action... actions) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        NotificationChannel ch = new NotificationChannel(channel, channelName, NotificationManager.IMPORTANCE_HIGH);
        ch.enableVibration(true);
        ch.setVibrationPattern(new long[]{0, 250, 150, 250});
        ch.enableLights(true);
        ch.setLightColor(color);
        ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(ch);

        Notification.Builder b = new Notification.Builder(c, channel)
                .setSmallIcon(R.drawable.ic_stat)
                .setLargeIcon(badge(emoji, color))
                .setColor(color)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setSubText("Office Timer")
                .setShowWhen(true)
                .setCategory(Notification.CATEGORY_ALARM)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setContentIntent(open)
                .setFullScreenIntent(open, true)
                .setAutoCancel(true);
        for (Notification.Action a : actions) b.addAction(a);
        wake(c);
        nm.notify(id, b.build());
    }
}
