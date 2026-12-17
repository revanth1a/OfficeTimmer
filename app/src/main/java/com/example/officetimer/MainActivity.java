package com.example.officetimer;

import android.Manifest;
import android.animation.LayoutTransition;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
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
import android.provider.AlarmClock;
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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.function.LongConsumer;

public class MainActivity extends Activity {
    private static final long DAY = 24 * 60 * 60 * 1000L;
    private boolean dark;
    private int bg, card, text, mute, line;
    private RingView ring;
    private WalkView walk;
    private TextView inValue, outValue, inNow, enter, logout;
    private LinearLayout weekPage, timerPage, todoPage, tasks, planCard, dayList;
    private DotsView summaryDots, weekDots;
    private TextView summaryText, todayText, weekTitle, weekSub, weekProgress, weekTab;
    private long weekShown;
    private String shownWeek;
    private TextView timerTab, todoTab, muteButton, dailyChoice, remindChoice, progressText;
    private PuppyView todoPuppy;
    private TextView breakButton;
    private AlertDialog breakDialog;
    private EditText input;
    private boolean newDaily;
    private int newMinute = -1;
    private String shownTasks;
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
        timerTab = tab(tabs, "Timer", 0);
        weekTab = tab(tabs, "Shifts", 1);
        todoTab = tab(tabs, "To-do", 2);
        add(page, tabs, -2, 16);
        timerPage = column();
        weekPage = column();
        todoPage = column();
        add(page, timerPage, -2, 0);
        add(page, weekPage, -2, 0);
        add(page, todoPage, -2, 0);
        add(page, footer(), -2, 28);

        ring = new RingView(this);
        ring.colors(line, text, mute);
        add(timerPage, ring, dp(270), 8);

        walk = new WalkView(this);
        walk.colors(text, mute);
        walk.backdrop(card);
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

        LinearLayout summary = column();
        summary.setBackground(round(18, card));
        summary.setPadding(dp(16), dp(14), dp(16), dp(14));
        summary.setOnClickListener(v -> {
            Store.prefs(this).edit().putInt("tab", 1).apply();
            showTab(1);
        });
        summary.addView(label("THIS WEEK", 12, mute, true));
        summaryDots = new DotsView(this);
        add(summary, summaryDots, dp(64), 4);
        summaryText = label("", 16, text, true);
        summaryText.setGravity(Gravity.CENTER);
        add(summary, summaryText, -2, 2);
        todayText = label("", 13, mute, false);
        todayText.setGravity(Gravity.CENTER);
        add(summary, todayText, -2, 4);
        add(timerPage, summary, -2, 16);

        PuppyView puppy = new PuppyView(this);
        puppy.colors(mute);
        puppy.setBackground(round(18, card));
        add(timerPage, puppy, dp(170), 16);
        LinearLayout switches = new LinearLayout(this);
        muteButton = chip(switches, 0, v -> {
            boolean off = !Store.prefs(this).getBoolean("mute", false);
            Store.prefs(this).edit().putBoolean("mute", off).apply();
            drawMute();
        });
        breakButton = chip(switches, 10, v -> {
            boolean on = !Store.prefs(this).getBoolean("breaks", true);
            Store.prefs(this).edit().putBoolean("breaks", on).apply();
            Store.scheduleBreak(this, 0);
            drawBreakChoice();
        });
        add(timerPage, switches, -2, 12);
        drawMute();
        drawBreakChoice();

        weekShown = Plans.weekStart(System.currentTimeMillis());
        buildWeekPage();
        // Sections slide up one after another when the app opens.
        for (int i = 0; i < timerPage.getChildCount(); i++) {
            View v = timerPage.getChildAt(i);
            v.setAlpha(0f);
            v.setTranslationY(dp(28));
            v.animate().alpha(1f).translationY(0).setStartDelay(60L * i).setDuration(350);
        }

        buildTodoPage();
        showTab(Store.prefs(this).getInt("tab", Store.prefs(this).getBoolean("todoTab", false) ? 2 : 0));
        page.setLayoutTransition(new LayoutTransition());
        todoPage.setLayoutTransition(new LayoutTransition());

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setBackgroundColor(bg);
        scroll.addView(page);
        setContentView(scroll);

        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
        Plans.scheduleNext(this); // keeps tap-in reminders alive after an update
        handleIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    @Override
    protected void onDestroy() {
        if (breakDialog != null) breakDialog.dismiss();
        super.onDestroy();
    }

    /** Tapping a break notification opens the matching water or stretch scene. */
    private void handleIntent(Intent intent) {
        if (intent.getBooleanExtra("wake", false)) {
            intent.removeExtra("wake");
            if (Build.VERSION.SDK_INT >= 27) { // show over the lock screen and turn the screen on
                setShowWhenLocked(true);
                setTurnScreenOn(true);
            }
        }
        int k = intent.getIntExtra("break_k", 0);
        if (k <= 0) return;
        long in = intent.getLongExtra("in", 0);
        intent.removeExtra("break_k");
        if (in != 0 && in == Store.inTime(this)) {
            markBreak(in, k);
            showBreak(k);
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

    private TextView tab(LinearLayout row, String name, int index) {
        TextView t = label(name, 15, mute, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(10), 0, dp(10));
        t.setOnClickListener(v -> {
            Store.prefs(this).edit().putInt("tab", index).apply();
            showTab(index);
        });
        row.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        return t;
    }

    private void showTab(int index) {
        timerPage.setVisibility(index == 0 ? View.VISIBLE : View.GONE);
        weekPage.setVisibility(index == 1 ? View.VISIBLE : View.GONE);
        todoPage.setVisibility(index == 2 ? View.VISIBLE : View.GONE);
        TextView[] tabs = {timerTab, weekTab, todoTab};
        for (int i = 0; i < tabs.length; i++) {
            tabs[i].setBackground(i == index ? round(18, 0xFF3D7BFF) : null);
            tabs[i].setTextColor(i == index ? 0xFFFFFFFF : mute);
        }
        if (index == 1) {
            shownWeek = null;
            drawWeek();
        }
    }

    private void drawBreakChoice() {
        boolean on = Store.prefs(this).getBoolean("breaks", true);
        breakButton.setText(on ? "💧 Breaks: on" : "💧 Breaks: off");
        breakButton.setBackground(round(14, on ? 0xFF3D7BFF : card));
        breakButton.setTextColor(on ? 0xFFFFFFFF : text);
    }

    private void markBreak(long in, int k) {
        Store.prefs(this).edit().putLong("breakIn", in).putInt("breakK", k).apply();
    }

    private int lastBreak(long in) {
        return Store.prefs(this).getLong("breakIn", 0) == in
                ? Store.prefs(this).getInt("breakK", 0) : 0;
    }

    /** Every 45 minutes: stretch first, then water, then stretch again. */
    private void showBreak(int k) {
        if (breakDialog != null && breakDialog.isShowing()) return;
        boolean water = k % 2 == 0;
        LinearLayout box = column();
        box.setBackgroundColor(card);
        box.setPadding(dp(20), dp(20), dp(20), dp(8));
        box.addView(new BreakView(this, water), new LinearLayout.LayoutParams(-1, dp(230)));
        TextView message = label(water ? "Time for a glass of water" : "Time to stand up and stretch",
                18, text, true);
        message.setGravity(Gravity.CENTER);
        add(box, message, -2, 12);
        breakDialog = new AlertDialog.Builder(this).setView(box)
                .setPositiveButton("Done, thanks!", null).create();
        breakDialog.show();
    }

    /** When the app is open as 45 minutes pass, the scene pops up by itself. */
    private void drawBreaks(long in, boolean working) {
        if (!working || !Store.prefs(this).getBoolean("breaks", true) || !Plans.breaksAllowed(this, in)) return;
        long elapsed = System.currentTimeMillis() - in;
        int due = (int) (elapsed / Store.BREAK);
        if (due >= 1 && due != 8 && elapsed - due * Store.BREAK < 15 * 60 * 1000L && lastBreak(in) < due) {
            markBreak(in, due);
            showBreak(due);
        }
    }

    private void drawMute() {
        boolean on = !Store.prefs(this).getBoolean("mute", false);
        muteButton.setText(on ? "🔊 Sound: on" : "🔇 Sound: off");
        muteButton.setBackground(round(14, on ? 0xFF3D7BFF : card));
        muteButton.setTextColor(on ? 0xFFFFFFFF : text);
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
        Todos.Task added = Todos.add(this, title, newDaily, newMinute);
        if (newMinute >= 0 && setPhoneAlarm(title, newMinute, newDaily)) {
            Todos.markPhoneAlarm(this, added.id);
            toast("Alarm set for " + minuteText(newMinute) + " in your Clock app.");
        }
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
                        if (t.phoneAlarm) deletePhoneAlarm(t.title);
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
        drawBreaks(in, working);
        drawWeekSummary();
        drawWeek();
        drawTasks();
    }

    private static final String[] DAY_NAMES = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};

    private static String dayRange(long ws) {
        SimpleDateFormat f = new SimpleDateFormat("d MMM", Locale.getDefault());
        return f.format(new Date(ws)) + " – " + f.format(new Date(Plans.addDays(ws, 6)));
    }

    /** Progress and today's plan on the Timer tab. */
    private void drawWeekSummary() {
        long now = System.currentTimeMillis();
        long ws = Plans.weekStart(now);
        int done = Plans.officeDays(this, ws);
        boolean complete = done >= Plans.TARGET;
        summaryDots.set(done, Plans.TARGET, line, mute);
        summaryText.setText(complete ? "3 office days complete! 🎉"
                : done + " of " + Plans.TARGET + " office days done");
        summaryText.setTextColor(complete ? 0xFF1FB67A : text);
        Plans.Plan plan = Plans.get(this, ws);
        char type = Plans.dayType(this, now);
        String today;
        if (plan == null) today = "No shift set for this week. Tap to set it.";
        else if (type == 'O') today = "Today: office day • shift starts " + minuteText(plan.start);
        else if (type == 'H') today = "Today: work from home 🏠 • no reminders";
        else today = "Today: day off 🌴";
        todayText.setText(today);
        walk.homeNote(type == 'H' ? "Working from home today 🏠"
                : type == 'X' ? "Day off 🌴" : null);
    }

    private void buildWeekPage() {
        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER_VERTICAL);
        TextView prev = label("‹", 30, text, true);
        prev.setPadding(dp(16), 0, dp(16), dp(4));
        prev.setContentDescription("Previous week");
        prev.setOnClickListener(v -> moveWeek(-7));
        nav.addView(prev);
        LinearLayout mid = column();
        weekTitle = label("", 18, text, true);
        weekTitle.setGravity(Gravity.CENTER);
        weekSub = label("", 13, mute, false);
        weekSub.setGravity(Gravity.CENTER);
        mid.addView(weekTitle, new LinearLayout.LayoutParams(-1, -2));
        mid.addView(weekSub, new LinearLayout.LayoutParams(-1, -2));
        nav.addView(mid, new LinearLayout.LayoutParams(0, -2, 1));
        TextView next = label("›", 30, text, true);
        next.setPadding(dp(16), 0, dp(16), dp(4));
        next.setContentDescription("Next week");
        next.setOnClickListener(v -> moveWeek(7));
        nav.addView(next);
        add(weekPage, nav, -2, 16);

        LinearLayout progress = column();
        progress.setBackground(round(18, card));
        progress.setPadding(dp(16), dp(14), dp(16), dp(14));
        weekDots = new DotsView(this);
        add(progress, weekDots, dp(64), 0);
        weekProgress = label("", 16, text, true);
        weekProgress.setGravity(Gravity.CENTER);
        add(progress, weekProgress, -2, 2);
        add(weekPage, progress, -2, 12);

        planCard = column();
        planCard.setBackground(round(18, card));
        planCard.setPadding(dp(16), dp(14), dp(16), dp(14));
        add(weekPage, planCard, -2, 12);

        add(weekPage, label("Days", 16, text, true), -2, 20);
        dayList = column();
        add(weekPage, dayList, -2, 0);

        TextView clear = label("Clear all history", 14, 0xFF3D7BFF, true);
        clear.setGravity(Gravity.CENTER);
        clear.setPadding(dp(14), dp(14), dp(14), dp(14));
        clear.setOnClickListener(v -> clearHistory());
        add(weekPage, clear, -2, 16);
    }

    private void moveWeek(int days) {
        weekShown = Plans.addDays(weekShown, days);
        shownWeek = null;
        drawWeek();
    }

    /** Rebuilds the Week tab, but only when something it shows has changed. */
    private void drawWeek() {
        if (weekPage.getVisibility() != View.VISIBLE) return;
        long now = System.currentTimeMillis();
        long ws = weekShown, we = Plans.addDays(ws, 7);
        Plans.Plan plan = Plans.get(this, ws);
        int done = Plans.officeDays(this, ws);
        long running = Store.inTime(this);
        boolean remind = Store.prefs(this).getBoolean("shiftRem", true);
        StringBuilder key = new StringBuilder().append(ws).append('|').append(done).append('|')
                .append(running).append('|').append(Plans.dayKey(now)).append('|').append(remind);
        if (plan != null) key.append(plan.start).append(',').append(plan.hours).append(',').append(plan.days);
        for (long[] e : Store.history(this)) if (e[0] >= ws && e[0] < we) key.append(Arrays.toString(e));
        if (key.toString().equals(shownWeek)) return;
        shownWeek = key.toString();

        long thisWeek = Plans.weekStart(now);
        weekTitle.setText(dayRange(ws));
        weekSub.setText(ws == thisWeek ? "This week"
                : ws == Plans.addDays(thisWeek, 7) ? "Next week"
                : ws == Plans.addDays(thisWeek, -7) ? "Last week" : "");
        boolean complete = done >= Plans.TARGET;
        weekDots.set(done, Plans.TARGET, line, mute);
        weekProgress.setText(complete ? "3 office days complete! 🎉"
                : done + " of " + Plans.TARGET + " office days done");
        weekProgress.setTextColor(complete ? 0xFF1FB67A : text);

        planCard.removeAllViews();
        if (plan == null) {
            planCard.addView(label("No shift set for this week", 17, text, true));
            add(planCard, label("Pick your start time and which days you go to the office.", 14, mute, false), -2, 4);
            button(planCard, "Set this week's shift", true, v -> editShift(ws));
        } else {
            int endMinute = (plan.start + plan.hours * 60) % 1440;
            planCard.addView(label("Shift  " + minuteText(plan.start) + " – " + minuteText(endMinute), 18, text, true));
            add(planCard, label(plan.hours + " hours • at least 6 hours in the office on office days", 14, mute, false), -2, 2);
            LinearLayout chips = new LinearLayout(this);
            int offices = 0;
            for (int i = 0; i < 7; i++) {
                if (plan.days.charAt(i) == 'O') offices++;
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
                if (i > 0) lp.leftMargin = dp(6);
                chips.addView(dayChip(ws, plan, i), lp);
            }
            add(planCard, chips, -2, 14);
            add(planCard, label("🏢 Office   🏠 Home   – Off   •   tap a day to change it", 12, mute, false), -2, 8);
            if (offices != Plans.TARGET) {
                add(planCard, label(offices + " office days planned. " + Plans.TARGET + " are needed.", 13, 0xFFE0A030, true), -2, 4);
            }
            LinearLayout actions = new LinearLayout(this);
            TextView edit = chip(actions, 0, v -> editShift(ws));
            edit.setText("Edit shift time");
            edit.setBackground(round(14, line));
            TextView bell = chip(actions, 10, v -> {
                Store.prefs(this).edit().putBoolean("shiftRem", !remind).apply();
                Plans.scheduleNext(this);
                shownWeek = null;
                drawWeek();
            });
            bell.setText(remind ? "🔔 Tap-in alerts: on" : "🔔 Tap-in alerts: off");
            bell.setBackground(round(14, remind ? 0xFF3D7BFF : line));
            bell.setTextColor(remind ? 0xFFFFFFFF : text);
            add(planCard, actions, -2, 12);
        }

        dayList.removeAllViews();
        String todayKey = Plans.dayKey(now);
        for (int i = 0; i < 7; i++) {
            long day = Plans.addDays(ws, i);
            char type = plan == null ? (char) 0 : plan.days.charAt(i);
            boolean isToday = Plans.dayKey(day).equals(todayKey);
            LinearLayout row = column();
            GradientDrawable shape = round(16, card);
            if (isToday) shape.setStroke(dp(2), 0xFF3D7BFF);
            row.setBackground(shape);
            row.setPadding(dp(16), dp(12), dp(16), dp(12));
            LinearLayout head = new LinearLayout(this);
            head.setGravity(Gravity.CENTER_VERTICAL);
            head.addView(label(Store.day(day) + (isToday ? "  • today" : ""), 15, text, true),
                    new LinearLayout.LayoutParams(0, -2, 1));
            head.addView(label(type == 'O' ? "🏢 Office" : type == 'H' ? "🏠 Home"
                    : type == 'X' ? "Off" : "", 13, mute, false));
            row.addView(head);
            List<long[]> shifts = Plans.shiftsOn(this, day);
            for (long[] e : shifts) row.addView(shiftLine(e, running));
            if (shifts.isEmpty() && type == 'O') {
                add(row, label(day < Plans.dayStart(now) ? "No shift recorded" : "Upcoming", 13, mute, false), -2, 4);
            }
            add(dayList, row, -2, 8);
        }
    }

    private TextView dayChip(long ws, Plans.Plan plan, int i) {
        char t = plan.days.charAt(i);
        TextView v = label(DAY_NAMES[i] + "\n" + (t == 'O' ? "🏢" : t == 'H' ? "🏠" : "–"),
                12, t == 'X' ? mute : 0xFFFFFFFF, true);
        v.setGravity(Gravity.CENTER);
        v.setPadding(0, dp(8), 0, dp(8));
        v.setBackground(round(12, t == 'O' ? 0xFF3D7BFF : t == 'H' ? 0xFF14805A : line));
        v.setContentDescription(DAY_NAMES[i] + ": " + (t == 'O' ? "office" : t == 'H' ? "work from home" : "day off")
                + ". Tap to change.");
        v.setOnClickListener(x -> {
            Plans.cycleDay(this, ws, i);
            shownWeek = null;
            drawWeek();
        });
        return v;
    }

    private View shiftLine(long[] e, long running) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(10), 0, dp(2));
        String span = clock(e[0]);
        String total;
        int color = 0xFF3D7BFF;
        if (e[1] != 0) {
            span += " to " + clock(e[1]);
            long m = (e[1] - e[0]) / 60000;
            total = m / 60 + "h " + m % 60 + "m";
            if (e[1] - e[0] >= Store.SIX_HOURS) {
                color = 0xFF1FB67A;
                total += " ✓";
            }
        } else if (e[0] == running) {
            total = "In office";
        } else {
            total = "No logout";
        }
        r.addView(label(span, 14, text, false), new LinearLayout.LayoutParams(0, -2, 1));
        r.addView(label(total, 14, color, true));
        r.setOnClickListener(v -> entryMenu(e));
        return r;
    }

    /** Start time, then shift length. A new week starts from last week's plan. */
    private void editShift(long ws) {
        Plans.Plan current = Plans.get(this, ws);
        Plans.Plan base = current != null ? current : Plans.latestBefore(this, ws);
        int startMinute = base != null ? base.start : 9 * 60;
        int hours = base != null ? base.hours : 9;
        String days = base != null ? base.days : "OOOHHXX";
        TimePickerDialog clockDialog = new TimePickerDialog(this, (view, hour, minute) -> {
            String[] labels = {"6 hours", "7 hours", "8 hours", "9 hours", "10 hours", "11 hours", "12 hours"};
            int[] pick = {hours};
            new AlertDialog.Builder(this)
                    .setTitle("How long is the shift?")
                    .setSingleChoiceItems(labels, hours - 6, (dialog, which) -> pick[0] = which + 6)
                    .setPositiveButton("Save", (dialog, which) -> {
                        Plans.Plan p = new Plans.Plan();
                        p.start = hour * 60 + minute;
                        p.hours = pick[0];
                        p.days = days;
                        Plans.put(this, ws, p);
                        shownWeek = null;
                        draw();
                        toast("Shift saved.");
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        }, startMinute / 60, startMinute % 60, false);
        clockDialog.setTitle("Shift starts at");
        clockDialog.show();
    }

    private void entryMenu(long[] e) {
        boolean current = e[0] == Store.inTime(this);
        List<String> items = new ArrayList<>();
        items.add("Edit In time");
        if (!current) items.add(e[1] == 0 ? "Add Out time" : "Edit Out time");
        items.add(current ? "Delete (stops the timer)" : "Delete");
        new AlertDialog.Builder(this)
                .setTitle(Store.day(e[0]) + "  " + clock(e[0]))
                .setItems(items.toArray(new String[0]), (dialog, which) -> {
                    String pick = items.get(which);
                    if (pick.startsWith("Edit In")) {
                        pickMoment(e[0], in -> changeEntry(e, in, e[1], current));
                    } else if (pick.contains("Out time")) {
                        pickMoment(e[1] != 0 ? e[1] : e[0], out -> changeEntry(e, e[0], out, current));
                    } else {
                        new AlertDialog.Builder(this)
                                .setMessage(current ? "Delete this shift? The timer will stop."
                                        : "Delete this shift?")
                                .setPositiveButton("Delete", (d2, w2) -> {
                                    Store.delete(this, e[0]);
                                    draw();
                                })
                                .setNegativeButton("Keep", null)
                                .show();
                    }
                })
                .show();
    }

    private void changeEntry(long[] e, long in, long out, boolean current) {
        long now = System.currentTimeMillis();
        if (in > now) {
            toast("The In time can't be in the future.");
        } else if (out != 0 && out > now) {
            toast("The Out time can't be in the future.");
        } else if (out != 0 && out <= in) {
            toast("The Out time must be after the In time.");
        } else if (out != 0 && out - in > DAY) {
            toast("A shift can't be longer than 24 hours.");
        } else if (current && now - in >= DAY) {
            toast("That In time is more than 24 hours ago.");
        } else {
            Store.change(this, e[0], in, out);
            draw();
            toast("Saved.");
        }
    }

    /** Any date up to today, then a time. */
    private void pickMoment(long initial, LongConsumer done) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(initial);
        DatePickerDialog dialog = new DatePickerDialog(this, (view, year, month, date) ->
                new TimePickerDialog(this, (tv, hour, minute) -> {
                    Calendar r = Calendar.getInstance();
                    r.set(year, month, date, hour, minute, 0);
                    r.set(Calendar.MILLISECOND, 0);
                    done.accept(r.getTimeInMillis());
                }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), false).show(),
                c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        dialog.getDatePicker().setMaxDate(System.currentTimeMillis());
        dialog.show();
    }

    private void clearHistory() {
        long running = Store.inTime(this);
        int past = 0;
        for (long[] e : Store.history(this)) if (e[0] != running) past++;
        if (past == 0) {
            toast("No past shifts to clear.");
            return;
        }
        new AlertDialog.Builder(this)
                .setMessage("Clear " + past + (past == 1 ? " past shift?" : " past shifts?")
                        + (running != 0 ? " Your running shift stays." : ""))
                .setPositiveButton("Clear", (d2, w2) -> {
                    Store.clearPast(this);
                    draw();
                })
                .setNegativeButton("Keep", null)
                .show();
    }

    private static final String[][] PRIVACY = {
        {"1. Your data stays on your phone",
         "Office Timer keeps your In and Out times for every week until you delete them, your weekly shift plans, your to-do tasks and reminders, and your settings (theme, puppy sound, break reminders) in the app's private storage on this phone. There is no account, no sign-in and no server. The developer cannot see your data."},
        {"2. No internet",
         "The app has no permission to use the internet, so it cannot send your timings, tasks or anything else anywhere. It has no ads and no trackers."},
        {"3. Permissions we ask for",
         "Notifications: to tell you when 6 hours are complete, to ask you to tap in on office days, for to-do reminders, for the stretch and water breaks every 45 minutes on office days, and for a friendly nudge every 15 minutes if you stay after your 6 hours until you log out. Alarms: so those reminders arrive on time, even when the app is closed. Clock app alarm: when you ask for a to-do reminder, the app can add an alarm in your phone's Clock app, and it only does this when you set that reminder. Lock screen and wake: reminders may turn your screen on for a few seconds and show over the lock screen. Start after restart: so your reminders are set again when the phone restarts. The app never asks for your contacts, location, camera, photos or microphone. Your shift plan, office and work-from-home days, and the tap-in reminders are all worked out on your phone from what you enter. The app does not detect where you are."},
        {"4. Sounds",
         "The puppy sounds are made by the app on your phone. Nothing is recorded."},
        {"5. You are in control",
         "Open the Shifts tab to change a week's shift, switch tap-in alerts on or off, and tap any shift to edit or delete it, or tap Clear all history to remove every past shift. Delete a task with its ✕ button. The Breaks button turns the stretch and water reminders off. Uninstalling the app, or clearing its storage in Android settings, removes everything. If Android backup is on for your phone, Android may keep a copy in your own Google account backup."},
        {"6. Changes",
         "If a future version changes how your data is handled, this page will be updated in that version."}};

    private static final String[][] DISCLAIMER = {
        {"1. Not your official attendance record",
         "Office Timer is a personal helper. It counts 6 hours from the In time you enter. It is not connected to your company's attendance, HR or payroll system, so always follow your company's official record for working hours."},
        {"2. Reminders can be late",
         "Reminders depend on your phone. Battery saver, Do Not Disturb, blocked notifications, or a phone maker's app-closing settings can delay or hide them. Please allow notifications and alarms for this app, and keep your own backup alarm on important days."},
        {"3. Check your times",
         "The countdown is only as correct as the In time you enter and your phone's clock. If you change the time, date or time zone on your phone, the countdown can be off."},
        {"4. Shifts and tap-in reminders",
         "Your weekly shift, office days and work-from-home days are whatever you enter. The app does not check that you are really in the office, and the \"office days done\" count is only a personal tracker based on shifts of 6 hours or more that you log. Tap-in reminders are sent only on days you mark as office days, and a reminder does not log you in unless you tap Tap in now."},
        {"5. Breaks are friendly nudges",
         "Stretch and water reminders every 45 minutes on office days are general wellbeing tips, not medical advice. Do what feels right for your body, and follow your doctor's advice if you have a health condition."},
        {"6. Provided as is",
         "The app is free and provided as is, without any promise that it will always work. The developer is not responsible for missed reminders, wrong time entries or lost data."}};

    /** Adds a real alarm to the phone's Clock app. Returns false if the Clock app can't take it. */
    private boolean setPhoneAlarm(String title, int minute, boolean daily) {
        Intent alarm = new Intent(AlarmClock.ACTION_SET_ALARM)
                .putExtra(AlarmClock.EXTRA_HOUR, minute / 60)
                .putExtra(AlarmClock.EXTRA_MINUTES, minute % 60)
                .putExtra(AlarmClock.EXTRA_MESSAGE, title)
                .putExtra(AlarmClock.EXTRA_SKIP_UI, true);
        if (daily) {
            alarm.putIntegerArrayListExtra(AlarmClock.EXTRA_DAYS,
                    new ArrayList<>(Arrays.asList(1, 2, 3, 4, 5, 6, 7)));
        }
        try {
            startActivity(alarm);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** Best effort. Some Clock apps ignore this, so the alarm may need deleting there. */
    private void deletePhoneAlarm(String title) {
        if (Build.VERSION.SDK_INT < 31) return;
        try {
            startActivity(new Intent("android.intent.action.DELETE_ALARM")
                    .putExtra(AlarmClock.EXTRA_ALARM_SEARCH_MODE, AlarmClock.ALARM_SEARCH_MODE_LABEL)
                    .putExtra(AlarmClock.EXTRA_MESSAGE, title)
                    .putExtra(AlarmClock.EXTRA_SKIP_UI, true));
        } catch (Exception e) {
            // the alarm stays in the Clock app
        }
    }

    private LinearLayout footer() {
        LinearLayout f = column();
        f.setGravity(Gravity.CENTER_HORIZONTAL);
        View rule = new View(this);
        rule.setBackgroundColor(line);
        add(f, rule, 1, 0);

        LinearLayout links = new LinearLayout(this);
        links.setGravity(Gravity.CENTER);
        links.addView(link("Privacy Policy", true));
        links.addView(label("•", 14, mute, false));
        links.addView(link("Disclaimer", false));
        add(f, links, -2, 16);

        String about = "Office Timer";
        try {
            about += " v" + getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            // version is only a label
        }
        add(f, label(about + "  •  Your data stays on this phone", 12, mute, false), -2, 0);
        for (int i = 0; i < f.getChildCount(); i++) {
            View v = f.getChildAt(i);
            if (v instanceof TextView) ((TextView) v).setGravity(Gravity.CENTER);
        }
        return f;
    }

    private TextView link(String name, boolean privacy) {
        TextView t = label(name, 14, 0xFF3D7BFF, true);
        t.setPaintFlags(t.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
        t.setPadding(dp(14), dp(10), dp(14), dp(10));
        t.setOnClickListener(v -> showPolicy(privacy));
        return t;
    }

    private void showPolicy(boolean privacy) {
        LinearLayout box = column();
        box.setBackgroundColor(card);
        box.setPadding(dp(20), dp(12), dp(20), dp(8));
        box.addView(label(privacy ? "Effective December 2026" : "A personal helper for shift workers",
                13, mute, false));
        for (String[] part : privacy ? PRIVACY : DISCLAIMER) {
            add(box, label(part[0], 16, text, true), -2, 16);
            TextView body = label(part[1], 14, mute, false);
            body.setLineSpacing(dp(2), 1f);
            add(box, body, -2, 4);
        }
        ScrollView sv = new ScrollView(this);
        sv.addView(box);
        new AlertDialog.Builder(this)
                .setTitle(privacy ? "Privacy Policy" : "Disclaimer")
                .setView(sv)
                .setPositiveButton(privacy ? "Got it" : "Close", null)
                .show();
    }
}
