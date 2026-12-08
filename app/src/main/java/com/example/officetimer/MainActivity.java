package com.example.officetimer;

import android.Manifest;
import android.app.Activity;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final long DAY = 24 * 60 * 60 * 1000L;
    private TextView left, info, week;
    private Button logout;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            draw();
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (24 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad, pad, pad);

        left = text(box, 48);
        info = text(box, 18);
        button(box, "Enter In date and time", v -> pickDate());
        button(box, "In now", v -> begin(System.currentTimeMillis()));
        logout = button(box, "Log out", v -> { Store.logout(this); draw(); });
        week = text(box, 16);
        week.setPadding(0, pad, 0, 0);

        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.addView(box);
        setContentView(scroll);

        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    @Override protected void onResume() { super.onResume(); handler.post(tick); }

    @Override protected void onPause() { super.onPause(); handler.removeCallbacks(tick); }

    private TextView text(LinearLayout box, int size) {
        TextView t = new TextView(this);
        t.setTextSize(size);
        t.setGravity(Gravity.CENTER);
        box.addView(t);
        return t;
    }

    private Button button(LinearLayout box, String label, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(label);
        b.setOnClickListener(click);
        box.addView(b);
        return b;
    }

    /** Date first (today or yesterday, for night shifts), then time. */
    private void pickDate() {
        Calendar now = Calendar.getInstance();
        DatePickerDialog dialog = new DatePickerDialog(this,
                (view, year, month, date) -> pickTime(year, month, date),
                now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH));
        Calendar yesterday = Calendar.getInstance();
        yesterday.add(Calendar.DAY_OF_MONTH, -1);
        yesterday.set(Calendar.HOUR_OF_DAY, 0);
        yesterday.set(Calendar.MINUTE, 0);
        dialog.getDatePicker().setMinDate(yesterday.getTimeInMillis());
        dialog.getDatePicker().setMaxDate(now.getTimeInMillis());
        dialog.show();
    }

    private void pickTime(int year, int month, int date) {
        Calendar now = Calendar.getInstance();
        new TimePickerDialog(this, (view, hour, minute) -> {
            Calendar in = Calendar.getInstance();
            in.set(year, month, date, hour, minute, 0);
            in.set(Calendar.MILLISECOND, 0);
            long age = System.currentTimeMillis() - in.getTimeInMillis();
            if (age < 0) {
                toast("That time is later than now. Check the date and AM or PM.");
            } else if (age >= DAY) {
                toast("That is more than 24 hours ago. Check the date.");
            } else {
                begin(in.getTimeInMillis());
            }
        }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), false).show();
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private void begin(long in) {
        Store.start(this, in);
        draw();
    }

    private static String clock(long t) {
        return new SimpleDateFormat("h:mm a", Locale.getDefault()).format(new Date(t));
    }

    private void draw() {
        long in = Store.inTime(this);
        // Forgot to log out: start fresh, history keeps the In time.
        if (in != 0 && System.currentTimeMillis() - in >= DAY) {
            Store.prefs(this).edit().remove("in").apply();
            in = 0;
        }
        logout.setEnabled(in != 0);
        if (in == 0) {
            left.setText("6:00:00");
            info.setText("Enter your In time");
        } else {
            long end = in + Store.SIX_HOURS;
            long s = Math.max(0, (end - System.currentTimeMillis() + 999) / 1000);
            left.setText(s == 0 ? "Done" : String.format(Locale.US, "%d:%02d:%02d",
                    s / 3600, s / 60 % 60, s % 60));
            info.setText("In: " + Store.day(in) + ", " + clock(in)
                    + "\nLogout at: " + Store.day(end) + ", " + clock(end));
        }
        StringBuilder out = new StringBuilder("Last 7 days");
        for (long[] e : Store.history(this)) {
            out.append("\n\n").append(Store.day(e[0])).append("\n").append(clock(e[0])).append(" to ");
            if (e[1] == 0) {
                out.append("not logged out");
            } else {
                long m = (e[1] - e[0]) / 60000;
                out.append(clock(e[1])).append("  (").append(m / 60).append("h ").append(m % 60).append("m)");
            }
        }
        week.setText(out);
    }
}
