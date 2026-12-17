package com.example.officetimer;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** After 6 hours, a playful nudge every 15 minutes until you log out. */
public class OvertimeReceiver extends BroadcastReceiver {
    static final long STEP = 15 * 60 * 1000L;
    private static final int FLAGS = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;

    private static final String[][] NUDGES = {
        {"\uD83C\uDFE1", "Let's go home!", "Your 6 hours are done. The sofa is waiting for you."},
        {"\uD83E\uDD14", "Are you working more?", "Nobody gives a medal for extra minutes. Log out and relax."},
        {"\u2615", "Your chai is getting cold", "Leave the laptop. Go find a real cup of chai."},
        {"\uD83D\uDECB\uFE0F", "Your sofa misses you", "It has been sitting alone all day. Be a good friend and go home."},
        {"\uD83D\uDC36", "Even the puppy went home", "Woof! Time to log out, human."},
        {"\uD83C\uDF5B", "Dinner is calling", "Someone at home is wondering where you are. Go eat!"},
        {"\uD83D\uDCBB", "The laptop needs a rest too", "Be kind to it. Close the lid and walk out."},
        {"\uD83D\uDECF\uFE0F", "Your bed is asking about you", "It says: \"Where are you? I'm lonely.\""},
        {"\uD83E\uDDB8", "Hero mode: OFF", "You already saved the day. Time to go home."},
        {"\uD83D\uDE34", "Sleepy yet?", "The office chair is not a bed. Your bed is much better."},
        {"\uD83C\uDFB6", "Home sweet home...", "Put on your favourite song and start walking out."},
        {"\uD83D\uDE80", "Mission complete", "Tap Log out now and take off for home."}};

    static PendingIntent alarm(Context c) {
        return PendingIntent.getBroadcast(c, 6, new Intent(c, OvertimeReceiver.class), FLAGS);
    }

    /** Sets the alarm for the nudge number {@code k}, which is k x 15 minutes after the 6 hours end. */
    static void schedule(Context c, int k) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        am.cancel(alarm(c));
        long in = Store.inTime(c);
        if (in == 0) return;
        long end = in + Store.SIX_HOURS;
        int next = Math.max(k, (int) Math.max(0, (System.currentTimeMillis() - end) / STEP) + 1);
        long when = end + next * STEP;
        if (when - in >= Store.DAY) return;
        PendingIntent pi = PendingIntent.getBroadcast(c, 6,
                new Intent(c, OvertimeReceiver.class).putExtra("in", in).putExtra("k", next), FLAGS);
        try {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pi);
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pi);
        }
    }

    @Override
    public void onReceive(Context c, Intent intent) {
        long in = Store.inTime(c);
        int k = intent.getIntExtra("k", 0);
        if (in == 0 || in != intent.getLongExtra("in", 0) || k < 1) return;
        String[] n = NUDGES[(k - 1) % NUDGES.length];
        long over = k * 15L;
        String span = over >= 60 ? over / 60 + "h " + (over % 60 != 0 ? over % 60 + "m" : "") : over + " min";
        PendingIntent logout = PendingIntent.getBroadcast(c, 23,
                new Intent(c, ShiftActionReceiver.class).setAction("logout"), FLAGS);
        Notify.show(c, "over2", "Time to go home", 4000, n[0], Notify.ORANGE, n[1],
                n[2] + "\n\u23F1 " + span.trim() + " over your 6 hours.",
                Notify.open(c, 0, null), Notify.action(c, "Log out now", logout));
        schedule(c, k + 1);
    }
}
