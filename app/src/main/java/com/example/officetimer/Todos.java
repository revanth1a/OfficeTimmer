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
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Saved tasks. Daily tasks become unticked again after midnight. */
class Todos {
    static class Task {
        int id;
        String title;
        boolean daily;
        boolean phoneAlarm;   // an alarm was also added to the Clock app
        int minute = -1;      // reminder as minutes after midnight, -1 for none
        long at;              // reminder time of a one-time task
        String doneOn = "";   // date it was ticked, empty if not ticked

        boolean done() {
            return daily ? doneOn.equals(today()) : !doneOn.isEmpty();
        }
    }

    static String today() {
        return new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date());
    }

    static List<Task> load(Context c) {
        List<Task> list = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(Store.prefs(c).getString("todos", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                Task t = new Task();
                t.id = o.getInt("id");
                t.title = o.getString("title");
                t.daily = o.getBoolean("daily");
                t.minute = o.getInt("minute");
                t.at = o.getLong("at");
                t.doneOn = o.getString("doneOn");
                t.phoneAlarm = o.optBoolean("phoneAlarm", false);
                list.add(t);
            }
        } catch (JSONException e) {
            list.clear();
        }
        return list;
    }

    private static void save(Context c, List<Task> list) {
        JSONArray a = new JSONArray();
        try {
            for (Task t : list) {
                a.put(new JSONObject().put("id", t.id).put("title", t.title).put("daily", t.daily)
                        .put("minute", t.minute).put("at", t.at).put("doneOn", t.doneOn)
                        .put("phoneAlarm", t.phoneAlarm));
            }
        } catch (JSONException e) {
            return;
        }
        Store.prefs(c).edit().putString("todos", a.toString()).apply();
    }

    static Task add(Context c, String title, boolean daily, int minute) {
        Task t = new Task();
        t.id = Store.prefs(c).getInt("nextTodo", 1);
        Store.prefs(c).edit().putInt("nextTodo", t.id + 1).apply();
        t.title = title;
        t.daily = daily;
        t.minute = minute;
        if (minute >= 0) t.at = next(minute, false);
        List<Task> list = load(c);
        list.add(t);
        save(c, list);
        schedule(c, t);
        return t;
    }

    static void markPhoneAlarm(Context c, int id) {
        List<Task> list = load(c);
        for (Task t : list) if (t.id == id) t.phoneAlarm = true;
        save(c, list);
    }

    /** Ticks or unticks. Returns true when this finished the last open task. */
    static boolean toggle(Context c, int id) {
        List<Task> list = load(c);
        boolean ticked = false, allDone = true;
        for (Task t : list) {
            if (t.id == id) {
                ticked = !t.done();
                t.doneOn = ticked ? today() : "";
                schedule(c, t);
            }
            allDone &= t.done();
        }
        save(c, list);
        return ticked && allDone;
    }

    static void remove(Context c, int id) {
        List<Task> list = load(c);
        list.removeIf(t -> t.id == id);
        save(c, list);
        c.getSystemService(AlarmManager.class).cancel(alarm(c, id));
    }

    private static long next(int minute, boolean skipToday) {
        Calendar at = Calendar.getInstance();
        at.set(Calendar.HOUR_OF_DAY, minute / 60);
        at.set(Calendar.MINUTE, minute % 60);
        at.set(Calendar.SECOND, 0);
        at.set(Calendar.MILLISECOND, 0);
        if (skipToday || at.getTimeInMillis() <= System.currentTimeMillis()) {
            at.add(Calendar.DAY_OF_MONTH, 1);
        }
        return at.getTimeInMillis();
    }

    private static PendingIntent alarm(Context c, int id) {
        return PendingIntent.getBroadcast(c, 1000 + id,
                new Intent(c, TodoReceiver.class).putExtra("id", id),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void schedule(Context c, Task t) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        am.cancel(alarm(c, t.id));
        if (t.minute < 0) return;
        long when = t.daily ? next(t.minute, t.done()) : t.at;
        if (!t.daily && (t.done() || when <= System.currentTimeMillis())) return;
        PendingIntent open = PendingIntent.getActivity(c, 2, new Intent(c, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE);
        try {
            am.setAlarmClock(new AlarmManager.AlarmClockInfo(when, open), alarm(c, t.id));
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, alarm(c, t.id));
        }
    }

    static void scheduleAll(Context c) {
        for (Task t : load(c)) schedule(c, t);
    }
}
