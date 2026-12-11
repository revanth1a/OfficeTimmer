package com.example.officetimer;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;
import java.util.Calendar;
import android.view.View;

/** A person walking from the office to home as the 6 hours pass. */
class WalkView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private float progress;
    private boolean working, done;
    private int text, mute, backdrop = 0xFF192234;
    private String homeNote;

    WalkView(Context c) { super(c); }

    /** Shown instead of the default message when you are not in the office (work from home, day off). */
    void homeNote(String note) {
        homeNote = note;
    }

    void backdrop(int color) {
        backdrop = color;
    }

    void colors(int text, int mute) {
        this.text = text;
        this.mute = mute;
    }

    void set(float progress, boolean working, boolean done) {
        this.progress = progress;
        this.working = working;
        this.done = done;
        setContentDescription(message());
        invalidate();
    }

    private String message() {
        if (!working) return homeNote != null ? homeNote : "Relaxing at home \uD83C\uDFE1";
        if (done) return "Home time! You did it 🎉";
        if (progress < 0.25f) return "Day started, off we go";
        if (progress < 0.5f) return "Good going";
        if (progress < 0.75f) return "Halfway home ☕";
        return "Almost home!";
    }

    private void fill(int color) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
    }

    private void stroke(int color, float width) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(width);
        p.setColor(color);
    }

    /** Asleep beside the house, with floating Zzz. */
    private void drawSleeper(Canvas c, float d, float headX, float ground, double t) {
        float breathe = (float) Math.sin(t * 2) * d;
        stroke(0xFF3A4A6B, 6 * d);
        c.drawLine(headX - 50 * d, ground - 5 * d, headX - 30 * d, ground - 6 * d, p);
        stroke(0xFF3D7BFF, 11 * d + breathe);
        c.drawLine(headX - 28 * d, ground - 7 * d, headX - 12 * d, ground - 7 * d, p);
        fill(0xFFE9E4F5);
        c.drawOval(headX - 10 * d, ground - 7 * d, headX + 11 * d, ground, p);
        fill(0xFFF2C19B);
        c.drawCircle(headX, ground - 11 * d, 7 * d, p);
        fill(0xFF2B2B33);
        c.drawOval(headX - 6 * d, ground - 20 * d, headX + 8 * d, ground - 13 * d, p);
        stroke(0xFF2B2B33, 1.5f * d);
        c.drawLine(headX - 4 * d, ground - 11 * d, headX, ground - 11 * d, p);
        fill(mute);
        p.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < 3; i++) {
            float k = (float) ((t * 0.5 + i / 3.0) % 1);
            p.setTextSize((9 + 8 * k) * d);
            p.setAlpha((int) (255 * (1 - k)));
            c.drawText("z", headX - 8 * d - 26 * d * k, ground - 22 * d - 28 * d * k, p);
        }
        p.setAlpha(255);
    }

    private static boolean isNight() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        return hour >= 19 || hour < 6;
    }

    /** Sun with turning rays and drifting clouds by day; moon and twinkling stars at night. */
    private void drawSky(Canvas c, float d, float w, double t, boolean night) {
        float sx = w - 86 * d, sy = 50 * d;
        if (night) {
            fill(0x33FFD866);
            c.drawCircle(sx, sy, 14 * d, p);
            fill(0xFFFFE9A8);
            c.drawCircle(sx, sy, 8.5f * d, p);
            fill(backdrop);
            c.drawCircle(sx + 4 * d, sy - 2.5f * d, 7.5f * d, p);
            fill(text);
            float[][] star = {{0.1f, 0.35f}, {0.22f, 0.15f}, {0.33f, 0.42f}, {0.62f, 0.12f},
                    {0.7f, 0.4f}, {0.46f, 0.3f}, {0.82f, 0.18f}};
            for (int i = 0; i < star.length; i++) {
                p.setAlpha((int) (70 + 185 * Math.abs(Math.sin(t * 1.3 + i * 1.9))));
                c.drawCircle(star[i][0] * w, star[i][1] * 70 * d, (1 + i % 2 * 0.6f) * d, p);
            }
            p.setAlpha(255);
            return;
        }
        fill(0xFFFFC94D);
        c.drawCircle(sx, sy, 8 * d, p);
        stroke(0xAAFFC94D, 2 * d);
        for (int i = 0; i < 8; i++) {
            double a = t * 0.5 + i * Math.PI / 4;
            c.drawLine(sx + (float) Math.cos(a) * 12 * d, sy + (float) Math.sin(a) * 12 * d,
                    sx + (float) Math.cos(a) * 16 * d, sy + (float) Math.sin(a) * 16 * d, p);
        }
        fill(0x30FFFFFF);
        for (int i = 0; i < 2; i++) {
            float x = (float) (((t * 6 + i * 150) % (w / d + 80)) - 40) * d;
            float y = (28 + i * 18) * d;
            c.drawOval(x - 14 * d, y - 4 * d, x + 14 * d, y + 5 * d, p);
            c.drawOval(x - 6 * d, y - 9 * d, x + 8 * d, y + 2 * d, p);
        }
        // A bird crossing the sky
        float bx = (float) (((t * 22) % (w / d + 60)) - 30) * d, by = 46 * d + (float) Math.sin(t * 2) * 4 * d;
        float flap = (float) Math.sin(t * 12) * 3 * d;
        stroke(mute, 1.5f * d);
        c.drawLine(bx - 6 * d, by - flap, bx, by, p);
        c.drawLine(bx, by, bx + 6 * d, by - flap, p);
    }

    private void drawTree(Canvas c, float d, float x, float ground, double t) {
        stroke(0xFF7A4A2A, 4 * d);
        c.drawLine(x, ground, x, ground - 16 * d, p);
        c.save();
        c.rotate((float) Math.sin(t * 1.4) * 3, x, ground - 14 * d);
        fill(0xFF3E9B5F);
        c.drawCircle(x, ground - 26 * d, 11 * d, p);
        fill(0xFF4FB372);
        c.drawCircle(x - 4 * d, ground - 29 * d, 6 * d, p);
        c.restore();
    }

    private void drawSmoke(Canvas c, float d, float hx, float ground, double t) {
        fill(0xFF8A5A3C);
        c.drawRect(hx + 28 * d, ground - 46 * d, hx + 34 * d, ground - 32 * d, p);
        fill(mute);
        for (int i = 0; i < 3; i++) {
            float k = (float) ((t * 0.4 + i / 3.0) % 1);
            p.setAlpha((int) (140 * (1 - k)));
            c.drawCircle(hx + 31 * d + (float) Math.sin(t + i) * 4 * d * k,
                    ground - 48 * d - 26 * d * k, (2.5f + 4 * k) * d, p);
        }
        p.setAlpha(255);
    }

    private void drawConfetti(Canvas c, float d, float w, float ground, double t) {
        int[] colors = {0xFFFF6B81, 0xFFFFD66B, 0xFF4DB8FF, 0xFF5BE3A8, 0xFF9B5CFF};
        for (int i = 0; i < 18; i++) {
            float k = (float) ((t * 0.45 + i * 0.137) % 1);
            float x = w - 70 * d + (float) Math.sin(i * 2.3 + t) * 36 * d;
            fill(colors[i % colors.length]);
            c.save();
            c.translate(x, 22 * d + (ground - 28 * d) * k);
            c.rotate((float) (t * 180 + i * 40));
            c.drawRect(-2 * d, -1.2f * d, 2 * d, 1.2f * d, p);
            c.restore();
        }
    }

    @Override
    protected void onDraw(Canvas c) {
        float d = getResources().getDisplayMetrics().density;
        float w = getWidth(), ground = getHeight() - 14 * d;
        double t = SystemClock.uptimeMillis() / 1000.0;

        fill(text);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(14 * d);
        c.drawText(message(), w / 2, 18 * d, p);

        drawSky(c, d, w, t, isNight());

        stroke(mute, 2 * d);
        c.drawLine(0, ground, w, ground, p);
        drawTree(c, d, w * 0.5f, ground, t);

        // Office
        fill(0xFF5B78B8);
        c.drawRect(4 * d, ground - 52 * d, 38 * d, ground, p);
        fill(0xFFFFE08A);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 2; col++) {
                float x = (10 + col * 14) * d, y = ground - (46 - row * 14) * d;
                c.drawRect(x, y, x + 8 * d, y + 8 * d, p);
            }
        }

        // Home
        float hx = w - 44 * d;
        fill(0xFFE8A35C);
        c.drawRect(hx + 4 * d, ground - 28 * d, hx + 36 * d, ground, p);
        fill(0xFFD65A5A);
        path.reset();
        path.moveTo(hx - 2 * d, ground - 27 * d);
        path.lineTo(hx + 20 * d, ground - 48 * d);
        path.lineTo(hx + 42 * d, ground - 27 * d);
        path.close();
        c.drawPath(path, p);
        fill(done ? 0xFFFFE08A : 0xFF7A4A2A);
        c.drawRect(hx + 15 * d, ground - 16 * d, hx + 25 * d, ground, p);

        drawSmoke(c, d, hx, ground, t);

        if (!working) {
            drawSleeper(c, d, hx - 14 * d, ground, t);
            postInvalidateOnAnimation();
            return;
        }

        // Walker
        boolean walking = working && !done;
        float x = 54 * d + (w - 112 * d) * progress;
        float swing = walking ? (float) Math.sin(t * 7) : 0;
        float bob = walking ? Math.abs((float) Math.cos(t * 7)) * 2 * d
                : done ? Math.abs((float) Math.sin(t * 5)) * 8 * d : 0;
        float hip = ground - 17 * d - bob;
        float neck = hip - 17 * d;

        stroke(0xFF3A4A6B, 5 * d);
        c.drawLine(x, hip, x + swing * 9 * d, ground - bob, p);
        c.drawLine(x, hip, x - swing * 9 * d, ground - bob, p);
        stroke(0xFF3D7BFF, 9 * d);
        c.drawLine(x, hip, x, neck + 3 * d, p);
        stroke(0xFFF2C19B, 4 * d);
        float handY = done ? neck - 9 * d : neck + 14 * d;
        c.drawLine(x, neck + 4 * d, x + (done ? 11 * d : -swing * 9 * d), handY, p);
        c.drawLine(x, neck + 4 * d, x + (done ? -11 * d : swing * 9 * d), handY, p);
        fill(0xFFF2C19B);
        c.drawCircle(x, neck - 7 * d, 7 * d, p);
        fill(0xFF2B2B33);
        c.drawOval(x - 7 * d, neck - 16 * d, x + 7 * d, neck - 9 * d, p);
        c.drawCircle(x + 3 * d, neck - 7 * d, 1.2f * d, p);

        if (done) drawConfetti(c, d, w, ground, t);
        postInvalidateOnAnimation();
    }
}
