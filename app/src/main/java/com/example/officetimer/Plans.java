package com.example.officetimer;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import org.json.JSONException;
import org.json.JSONObject;

/** Weekly shift plans (Monday to Sunday) and the tap-in reminders that follow them. */
class Plans {
    static final int TARGET = 3; // office days needed each week
    private static final int FLAGS = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;

    static class Plan {
        int start = 9 * 60;        // minutes after midnight
        int hours = 9;
        String days = "OOOHHXX";   // Monday to Sunday: O office, H work from home, X day off
    }

    static long dayStart(long t) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(t);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    static long addDays(long t, int n) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(t);
        c.add(Calendar.DAY_OF_MONTH, n);
        return c.getTimeInMillis();
    }

    /** 0 for Monday up to 6 for Sunday. */
    static int dayIndex(long t) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(t);
        return (c.get(Calendar.DAY_OF_WEEK) + 5) % 7;
    }

    static long weekStart(long t) {
        return addDays(dayStart(t), -dayIndex(t));
    }

    static long atMinute(long day, int minute) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(day);
        c.set(Calendar.HOUR_OF_DAY, minute / 60);
        c.set(Calendar.MINUTE, minute % 60);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    static String dayKey(long t) {
        return new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date(t));
    }

    static Plan get(Context c, long weekStart) {
        try {
            JSONObject all = new JSONObject(Store.prefs(c).getString("plans", "{}"));
            JSONObject o = all.optJSONObject(dayKey(weekStart));
            if (o == null) return null;
            Plan p = new Plan();
            p.start = o.getInt("s");
            p.hours = o.getInt("h");
            p.days = o.getString("d");
            return p;
        } catch (JSONException e) {
            return null;
        }
    }

    static void put(Context c, long weekStart, Plan p) {
        try {
            JSONObject all = new JSONObject(Store.prefs(c).getString("plans", "{}"));
            all.put(dayKey(weekStart), new JSONObject().put("s", p.start).put("h", p.hours).put("d", p.days));
            Store.prefs(c).edit().putString("plans", all.toString()).apply();
        } catch (JSONException e) {
            return;
        }
        scheduleNext(c);
    }

    /** The most recent plan before this week, used to fill in a new week. */
    static Plan latestBefore(Context c, long weekStart) {
        long w = weekStart;
        for (int i = 0; i < 52; i++) {
            w = addDays(w, -7);
            Plan p = get(c, w);
            if (p != null) return p;
        }
        return null;
    }

    /** Office, home, off, then office again. */
    static void cycleDay(Context c, long weekStart, int index) {
        Plan p = get(c, weekStart);
        if (p == null) return;
        char now = p.days.charAt(index);
        char next = now == 'O' ? 'H' : now == 'H' ? 'X' : 'O';
        StringBuilder s = new StringBuilder(p.days);
        s.setCharAt(index, next);
        p.days = s.toString();
        put(c, weekStart, p);
    }

    /** 'O', 'H' or 'X' for the day, or (char) 0 when that week has no plan. */
    static char dayType(Context c, long t) {
        Plan p = get(c, weekStart(t));
        return p == null ? (char) 0 : p.days.charAt(dayIndex(t));
    }

    /** No water or stretch breaks on work-from-home days. */
    static boolean breaksAllowed(Context c, long in) {
        return dayType(c, in) != 'H';
    }

    /** Shifts of 6 hours or more that began this week. A running shift counts once it passes 6 hours. */
    static int officeDays(Context c, long weekStart) {
        long end = addDays(weekStart, 7), now = System.currentTimeMillis(), running = Store.inTime(c);
        int n = 0;
        for (long[] e : Store.history(c)) {
            if (e[0] < weekStart || e[0] >= end) continue;
            long out = e[1] != 0 ? e[1] : (e[0] == running ? now : 0);
            if (out - e[0] >= Store.SIX_HOURS) n++;
        }
        return n;
    }

    static List<long[]> shiftsOn(Context c, long day) {
        long from = dayStart(day), to = addDays(from, 1);
        List<long[]> list = new ArrayList<>();
        for (long[] e : Store.history(c)) if (e[0] >= from && e[0] < to) list.add(e);
        return list;
    }

    static PendingIntent shiftAlarm(Context c) {
        return PendingIntent.getBroadcast(c, 4, new Intent(c, ShiftReceiver.class), FLAGS);
    }

    static PendingIntent followUpAlarm(Context c) {
        return PendingIntent.getBroadcast(c, 5, new Intent(c, ShiftReceiver.class), FLAGS);
    }

    private static void setExact(AlarmManager am, long when, PendingIntent pi) {
        try {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pi);
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pi);
        }
    }

    /** Sets one alarm for the next office day's shift start. Called again after each reminder. */
    static void scheduleNext(Context c) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        am.cancel(shiftAlarm(c));
        if (!Store.prefs(c).getBoolean("shiftRem", true)) return;
        long now = System.currentTimeMillis();
        for (int i = 0; i < 28; i++) {
            long day = addDays(dayStart(now), i);
            Plan p = get(c, weekStart(day));
            if (p == null || p.days.charAt(dayIndex(day)) != 'O') continue;
            long at = atMinute(day, p.start);
            if (at <= now + 1000 || Store.prefs(c).getBoolean("skip_" + dayKey(day), false)) continue;
            setExact(am, at, PendingIntent.getBroadcast(c, 4,
                    new Intent(c, ShiftReceiver.class)
                            .putExtra("kind", 0).putExtra("at", at).putExtra("day", dayKey(day)),
                    FLAGS));
            return;
        }
    }

    static void scheduleFollowUp(Context c, long when, long at, String day) {
        if (when <= System.currentTimeMillis()) return;
        setExact(c.getSystemService(AlarmManager.class), when, PendingIntent.getBroadcast(c, 5,
                new Intent(c, ShiftReceiver.class)
                        .putExtra("kind", 1).putExtra("at", at).putExtra("day", day),
                FLAGS));
    }
}
