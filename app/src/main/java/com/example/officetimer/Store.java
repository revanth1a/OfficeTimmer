package com.example.officetimer;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Saved data (current In time and the last 7 days) and the 6-hour alarm. */
class Store {
    static final long HOUR = 60 * 60 * 1000L;
    static final long SIX_HOURS = 6 * HOUR;
    static final long DAY = 24 * HOUR;

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("office", Context.MODE_PRIVATE);
    }

    static long inTime(Context c) { return prefs(c).getLong("in", 0); }

    static String day(long t) {
        return new SimpleDateFormat("EEE d MMM", Locale.getDefault()).format(new Date(t));
    }

    /** Each entry is {in, out}; out is 0 when logout was not recorded. */
    static List<long[]> history(Context c) {
        Calendar cut = Calendar.getInstance();
        cut.add(Calendar.DAY_OF_MONTH, -6);
        cut.set(Calendar.HOUR_OF_DAY, 0);
        cut.set(Calendar.MINUTE, 0);
        cut.set(Calendar.SECOND, 0);
        cut.set(Calendar.MILLISECOND, 0);
        List<long[]> list = new ArrayList<>();
        for (String row : prefs(c).getString("history", "").split(";")) {
            if (row.isEmpty()) continue;
            String[] p = row.split(",");
            long in = Long.parseLong(p[0]);
            if (in >= cut.getTimeInMillis()) list.add(new long[]{in, Long.parseLong(p[1])});
        }
        return list;
    }

    /** One entry per shift, newest first. Older than 7 days is dropped. */
    static void record(Context c, long in, long out) {
        List<long[]> list = history(c);
        // In times less than 6 hours apart are a correction of the same shift.
        list.removeIf(e -> Math.abs(e[0] - in) < SIX_HOURS);
        list.add(new long[]{in, out});
        list.sort((a, b) -> Long.compare(b[0], a[0]));
        StringBuilder s = new StringBuilder();
        for (long[] e : list) s.append(e[0]).append(',').append(e[1]).append(';');
        prefs(c).edit().putString("history", s.toString()).apply();
    }

    private static void saveHistory(Context c, List<long[]> list) {
        list.sort((a, b) -> Long.compare(b[0], a[0]));
        StringBuilder s = new StringBuilder();
        for (long[] e : list) s.append(e[0]).append(',').append(e[1]).append(';');
        prefs(c).edit().putString("history", s.toString()).apply();
    }

    /** Removes one shift. Deleting the running shift also stops its timer and reminders. */
    static void delete(Context c, long in) {
        List<long[]> list = history(c);
        list.removeIf(e -> e[0] == in);
        saveHistory(c, list);
        if (inTime(c) == in) stop(c);
    }

    /** Changes the In and Out time of one shift. Out is 0 for a shift that is still running. */
    static void change(Context c, long oldIn, long newIn, long newOut) {
        List<long[]> list = history(c);
        list.removeIf(e -> e[0] == oldIn || e[0] == newIn);
        list.add(new long[]{newIn, newOut});
        saveHistory(c, list);
        if (inTime(c) == oldIn) {
            prefs(c).edit().putLong("in", newIn).apply();
            schedule(c);
        }
    }

    /** Removes every finished shift. The running shift stays. */
    static void clearPast(Context c) {
        long running = inTime(c);
        List<long[]> list = history(c);
        list.removeIf(e -> e[0] != running);
        saveHistory(c, list);
    }

    private static void stop(Context c) {
        prefs(c).edit().remove("in").apply();
        AlarmManager am = c.getSystemService(AlarmManager.class);
        am.cancel(alarm(c));
        am.cancel(breakAlarm(c));
    }

    static PendingIntent breakAlarm(Context c) {
        return PendingIntent.getBroadcast(c, 3, new Intent(c, BreakReceiver.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Next hourly break, counted in hours since In. The 6-hour mark has its own alert. */
    static int nextBreak(long in, long now) {
        int k = (int) ((now - in) / HOUR) + 1;
        return k == 6 ? 7 : k;
    }

    /** Sets the alarm for the next water or stretch break, after break number {@code after}. */
    static void scheduleBreak(Context c, int after) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        am.cancel(breakAlarm(c));
        long in = inTime(c);
        if (in == 0 || !prefs(c).getBoolean("breaks", true)) return;
        int k = Math.max(after + 1, nextBreak(in, System.currentTimeMillis()));
        if (k == 6) k = 7;
        long when = in + k * HOUR;
        if (when - in >= DAY) return;
        PendingIntent pi = PendingIntent.getBroadcast(c, 3,
                new Intent(c, BreakReceiver.class).putExtra("in", in).putExtra("k", k),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        try {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pi);
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pi);
        }
    }

    static void start(Context c, long in) {
        prefs(c).edit().putLong("in", in).apply();
        record(c, in, 0);
        schedule(c);
    }

    static void logout(Context c) {
        long in = inTime(c);
        if (in == 0) return;
        record(c, in, System.currentTimeMillis());
        stop(c);
    }

    static PendingIntent alarm(Context c) {
        return PendingIntent.getBroadcast(c, 1, new Intent(c, AlarmReceiver.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void schedule(Context c) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        am.cancel(alarm(c));
        scheduleBreak(c, 0);
        long in = inTime(c);
        long end = in + SIX_HOURS;
        if (in == 0 || end <= System.currentTimeMillis()) return;
        PendingIntent open = PendingIntent.getActivity(c, 2, new Intent(c, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE);
        try {
            am.setAlarmClock(new AlarmManager.AlarmClockInfo(end, open), alarm(c));
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, end, alarm(c));
        }
    }
}
