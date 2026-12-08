package com.example.officetimer;

import android.Manifest;
import android.animation.LayoutTransition;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final long DAY = 24 * 60 * 60 * 1000L;
    private boolean dark;
    private int bg, card, text, mute, line;
    private RingView ring;
    private WalkView walk;
    private TextView inValue, outValue, inNow, enter, logout;
    private LinearLayout week, timerPage, todoPage, tasks;
    private TextView timerTab, todoTab, muteButton, dailyChoice, remindChoice, progressText;
    private PuppyView todoPuppy;
    private EditText input;
    private boolean newDaily;
    private int newMinute = -1;
    private String shownTasks;
    private String shownHistory;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            draw();
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        boolean systemDark = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        dark = Store.prefs(this).getBoolean("dark", systemDark);
        setTheme(dark ? android.R.style.Theme_DeviceDefault_NoActionBar
                : android.R.style.Theme_DeviceDefault_Light_NoActionBar);
        super.onCreate(state);

        bg = dark ? 0xFF0E1420 : 0xFFF2F5FC;
        card = dark ? 0xFF192234 : 0xFFFFFFFF;
        text = dark ? 0xFFF1F5FB : 0xFF16203A;
        mute = dark ? 0xFF93A0B8 : 0xFF65708A;
        line = dark ? 0xFF28344B : 0xFFE0E6F3;

        // Status bar matches the app, with readable clock and battery icons.
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        getWindow().getDecorView().setSystemUiVisibility(dark ? 0
                : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);

        LinearLayout page = column();
        page.setPadding(dp(20), dp(16), dp(20), dp(24));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = label("Office Timer", 22, text, true);
        top.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        top.addView(themeButton("\u2600 Light", false));
        top.addView(themeButton("\u263E Dark", true));
        page.addView(top);

        LinearLayout tabs = new LinearLayout(this);
        tabs.setBackground(round(22, card));
        tabs.setPadding(dp(4), dp(4), dp(4), dp(4));
        timerTab = tab(tabs, "Timer", false);
        todoTab = tab(tabs, "To-do", true);
        add(page, tabs, -2, 16);
        timerPage = column();
        todoPage = column();
        add(page, timerPage, -2, 0);
        add(page, todoPage, -2, 0);

        ring = new RingView(this);
        ring.colors(line, text, mute);
        add(timerPage, ring, dp(270), 8);

        walk = new WalkView(this);
        walk.colors(text, mute);
        walk.setBackground(round(18, card));
        walk.setClipToOutline(true);
        add(timerPage, walk, dp(104), 4);

        LinearLayout times = new LinearLayout(this);
        inValue = timeCard(times, "IN", 0);
        outValue = timeCard(times, "LOGOUT AT", 12);
        add(timerPage, times, -2, 12);

        inNow = button(timerPage, "In now", true, v -> begin(System.currentTimeMillis()));
        enter = button(timerPage, "", false, v -> pickDate());
        logout = button(timerPage, "Log out", true, v -> { Store.logout(this); draw(); });

        PuppyView puppy = new PuppyView(this);
        puppy.colors(mute);
        puppy.setBackground(round(18, card));
        add(timerPage, puppy, dp(170), 16);
        muteButton = button(timerPage, "", false, v -> {
            boolean off = !Store.prefs(this).getBoolean("mute", false);
            Store.prefs(this).edit().putBoolean("mute", off).apply();
            drawMute();
        });
        drawMute();

        add(timerPage, label("Last 7 days", 16, text, true), -2, 24);
        week = column();
        add(timerPage, week, -2, 0);
        // Sections slide up one after another when the app opens.
        for (int i = 0; i < timerPage.getChildCount(); i++) {
            View v = timerPage.getChildAt(i);
            v.setAlpha(0f);
            v.setTranslationY(dp(28));
            v.animate().alpha(1f).translationY(0).setStartDelay(60L * i).setDuration(350);
        }

        buildTodoPage();
        showTab(Store.prefs(this).getBoolean("todoTab", false));
        page.setLayoutTransition(new LayoutTransition());
        todoPage.setLayoutTransition(new LayoutTransition());

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(bg);
        scroll.addView(page);
        setContentView(scroll);

        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    @Override protected void onResume() {
        super.onResume();
        ring.animate(true);
        handler.post(tick);
    }

    @Override protected void onPause() {
        super.onPause();
        ring.animate(false);
        handler.removeCallbacks(tick);
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private void add(LinearLayout parent, View child, int height, int topMargin) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, height);
        p.topMargin = dp(topMargin);
        parent.addView(child, p);
    }

    private TextView label(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return t;
    }

    private GradientDrawable round(int radius, int... colors) {
        GradientDrawable g = new GradientDrawable();
        if (colors.length == 1) {
            g.setColor(colors[0]);
        } else {
            g.setOrientation(GradientDrawable.Orientation.LEFT_RIGHT);
            g.setColors(colors);
        }
        g.setCornerRadius(dp(radius));
        return g;
    }

    private TextView themeButton(String name, boolean forDark) {
        boolean selected = dark == forDark;
        TextView t = label(name, 13, selected ? 0xFFFFFFFF : mute, true);
        t.setBackground(round(20, selected ? 0xFF3D7BFF : card));
        t.setPadding(dp(12), dp(8), dp(12), dp(8));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.leftMargin = dp(6);
        t.setLayoutParams(p);
        t.setOnClickListener(v -> {
            if (selected) return;
            Store.prefs(this).edit().putBoolean("dark", forDark).apply();
            recreate();
        });
        return t;
    }

    private TextView tab(LinearLayout row, String name, boolean todo) {
        TextView t = label(name, 15, mute, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(10), 0, dp(10));
        t.setOnClickListener(v -> {
            Store.prefs(this).edit().putBoolean("todoTab", todo).apply();
            showTab(todo);
        });
        row.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        return t;
    }

    private void showTab(boolean todo) {
        timerPage.setVisibility(todo ? View.GONE : View.VISIBLE);
        todoPage.setVisibility(todo ? View.VISIBLE : View.GONE);
        timerTab.setBackground(todo ? null : round(18, 0xFF3D7BFF));
        todoTab.setBackground(todo ? round(18, 0xFF3D7BFF) : null);
        timerTab.setTextColor(todo ? mute : 0xFFFFFFFF);
        todoTab.setTextColor(todo ? 0xFFFFFFFF : mute);
    }

    private void drawMute() {
        boolean off = Store.prefs(this).getBoolean("mute", false);
        muteButton.setText(off ? "\uD83D\uDD07 Puppy sound off" : "\uD83D\uDD0A Puppy sound on");
    }

    private void buildTodoPage() {
        todoPuppy = new PuppyView(this);
        todoPuppy.colors(mute);
        todoPuppy.setBackground(round(18, card));
        add(todoPage, todoPuppy, dp(170), 16);

        input = new EditText(this);
        input.setId(View.generateViewId());
        input.setHint("What do you need to do?");
        input.setTextColor(text);
        input.setHintTextColor(mute);
        input.setSingleLine(true);
        input.setImeOptions(EditorInfo.IME_ACTION_DONE);
        input.setBackground(round(16, card));
        input.setPadding(dp(16), dp(14), dp(16), dp(14));
        input.setOnEditorActionListener((v, action, event) -> { addTask(); return true; });
        add(todoPage, input, -2, 12);

        LinearLayout options = new LinearLayout(this);
        dailyChoice = chip(options, 0, v -> { newDaily = !newDaily; drawChoices(); });
        remindChoice = chip(options, 10, v -> {
            if (newMinute >= 0) {
                newMinute = -1;
                drawChoices();
                return;
            }
            Calendar now = Calendar.getInstance();
            new TimePickerDialog(this, (view, hour, minute) -> {
                newMinute = hour * 60 + minute;
                drawChoices();
            }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), false).show();
        });
        drawChoices();
        add(todoPage, options, -2, 10);
        button(todoPage, "Add task", true, v -> addTask());

        progressText = label("", 16, text, true);
        add(todoPage, progressText, -2, 20);
        tasks = column();
        add(todoPage, tasks, -2, 0);
    }

    private TextView chip(LinearLayout row, int leftMargin, View.OnClickListener click) {
        TextView t = label("", 14, text, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(8), dp(12), dp(8), dp(12));
        t.setOnClickListener(click);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.leftMargin = dp(leftMargin);
        row.addView(t, p);
        return t;
    }

    private void drawChoices() {
        dailyChoice.setText(newDaily ? "\u2713 Repeats daily" : "Repeat daily");
        remindChoice.setText(newMinute < 0 ? "Set reminder" : "\u23F0 " + minuteText(newMinute) + "  \u2715");
        dailyChoice.setBackground(round(14, newDaily ? 0xFF3D7BFF : card));
        remindChoice.setBackground(round(14, newMinute >= 0 ? 0xFF3D7BFF : card));
        dailyChoice.setTextColor(newDaily ? 0xFFFFFFFF : text);
        remindChoice.setTextColor(newMinute >= 0 ? 0xFFFFFFFF : text);
    }

    private static String minuteText(int minute) {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, minute / 60);
        c.set(Calendar.MINUTE, minute % 60);
        return clock(c.getTimeInMillis());
    }

    private void addTask() {
        String title = input.getText().toString().trim();
        if (title.isEmpty()) {
            toast("Type a task first.");
            return;
        }
        Todos.add(this, title, newDaily, newMinute);
        input.setText("");
        newDaily = false;
        newMinute = -1;
        drawChoices();
        drawTasks();
    }

    private void drawTasks() {
        List<Todos.Task> list = Todos.load(this);
        String key = Todos.today() + Store.prefs(this).getString("todos", "[]");
        if (key.equals(shownTasks)) return;
        shownTasks = key;

        tasks.removeAllViews();
        int done = 0;
        for (Todos.Task t : list) {
            boolean ticked = t.done();
            if (ticked) done++;
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(round(16, card));
            row.setPadding(dp(16), dp(12), dp(8), dp(12));
            row.addView(label(ticked ? "\u2705" : "\u2B1C", 20, text, false));

            LinearLayout words = column();
            words.setPadding(dp(12), 0, 0, 0);
            TextView title = label(t.title, 16, ticked ? mute : text, true);
            if (ticked) title.setPaintFlags(title.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            words.addView(title);
            String note = t.daily ? "Daily" : "One time";
            if (t.minute >= 0) note += "  \u23F0 " + minuteText(t.minute);
            words.addView(label(note, 13, mute, false));
            row.addView(words, new LinearLayout.LayoutParams(0, -2, 1));

            TextView delete = label("\u2715", 18, mute, false);
            delete.setPadding(dp(14), dp(8), dp(14), dp(8));
            delete.setContentDescription("Delete " + t.title);
            delete.setOnClickListener(v -> new AlertDialog.Builder(this)
                    .setMessage("Delete \"" + t.title + "\"?")
                    .setPositiveButton("Delete", (dialog, which) -> {
                        Todos.remove(this, t.id);
                        drawTasks();
                    })
                    .setNegativeButton("Keep", null)
                    .show());
            row.addView(delete);

            row.setOnClickListener(v -> {
                if (Todos.toggle(this, t.id)) {
                    todoPuppy.perform(3);
                    toast("All tasks done! \uD83C\uDF89");
                }
                drawTasks();
            });
            add(tasks, row, -2, 8);
        }
        progressText.setText(list.isEmpty() ? "No tasks yet. Add your first one."
                : done + " of " + list.size() + " done");
    }

    private TextView timeCard(LinearLayout row, String heading, int leftMargin) {
        LinearLayout box = column();
        box.setBackground(round(18, card));
        box.setPadding(dp(16), dp(12), dp(16), dp(12));
        box.addView(label(heading, 12, mute, true));
        TextView value = label("", 18, text, true);
        box.addView(value);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1);
        p.leftMargin = dp(leftMargin);
        row.addView(box, p);
        return value;
    }

    private TextView button(LinearLayout page, String name, boolean filled, View.OnClickListener click) {
        TextView b = label(name, 17, filled ? 0xFFFFFFFF : text, true);
        b.setGravity(Gravity.CENTER);
        GradientDrawable shape = filled ? round(18, 0xFF3D7BFF, 0xFF8A55F7) : round(18, card);
        if (!filled) shape.setStroke(dp(1), line);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), shape, null));
        b.setClickable(true);
        b.setFocusable(true);
        b.setOnClickListener(click);
        // Button shrinks a little while pressed.
        b.setOnTouchListener((v, e) -> {
            int a = e.getAction();
            float scale = a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_MOVE ? 0.96f : 1f;
            v.animate().scaleX(scale).scaleY(scale).setStartDelay(0).setDuration(90);
            return false;
        });
        add(page, b, dp(56), 12);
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
        boolean working = in != 0;
        inNow.setVisibility(working ? View.GONE : View.VISIBLE);
        logout.setVisibility(working ? View.VISIBLE : View.GONE);
        enter.setText(working ? "Edit In time" : "Enter In date and time");
        if (!working) {
            ring.set(0f, "6:00:00", "Not logged in", false, false);
            walk.set(0f, false, false);
            inValue.setText("--");
            outValue.setText("--");
        } else {
            long end = in + Store.SIX_HOURS;
            long ms = Math.max(0, end - System.currentTimeMillis());
            long s = (ms + 999) / 1000;
            boolean done = s == 0;
            ring.set(1f - (float) ms / Store.SIX_HOURS,
                    done ? "Done" : String.format(Locale.US, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60),
                    done ? "You can log out" : "left to complete", true, done);
            walk.set(1f - (float) ms / Store.SIX_HOURS, true, done);
            inValue.setText(clock(in) + "\n" + Store.day(in));
            outValue.setText(clock(end) + "\n" + Store.day(end));
        }
        drawHistory(in);
        drawTasks();
    }

    private void drawHistory(long current) {
        List<long[]> list = Store.history(this);
        StringBuilder key = new StringBuilder().append(current);
        for (long[] e : list) key.append(Arrays.toString(e));
        if (key.toString().equals(shownHistory)) return;
        shownHistory = key.toString();

        week.removeAllViews();
        if (list.isEmpty()) add(week, label("Your shifts will appear here.", 14, mute, false), -2, 8);
        for (long[] e : list) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(round(16, card));
            row.setPadding(dp(16), dp(12), dp(16), dp(12));

            LinearLayout left = column();
            left.addView(label(Store.day(e[0]), 15, text, true));
            String span = clock(e[0]);
            String total;
            if (e[1] != 0) {
                span += " to " + clock(e[1]);
                long m = (e[1] - e[0]) / 60000;
                total = m / 60 + "h " + m % 60 + "m";
            } else if (e[0] == current) {
                total = "In office";
            } else {
                total = "No logout";
            }
            left.addView(label(span, 14, mute, false));
            row.addView(left, new LinearLayout.LayoutParams(0, -2, 1));

            boolean full = e[1] != 0 && e[1] - e[0] >= Store.SIX_HOURS;
            row.addView(label(total, 15, full ? 0xFF1FB67A : 0xFF3D7BFF, true));
            add(week, row, -2, 8);
        }
    }
}
