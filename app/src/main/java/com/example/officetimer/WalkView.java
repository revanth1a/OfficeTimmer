package com.example.officetimer;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;
import android.view.View;

/** A person walking from the office to home as the 6 hours pass. */
class WalkView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private float progress;
    private boolean working, done;
    private int text, mute;

    WalkView(Context c) { super(c); }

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
        if (!working) return "Relaxing at home \uD83C\uDFE1";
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

    @Override
    protected void onDraw(Canvas c) {
        float d = getResources().getDisplayMetrics().density;
        float w = getWidth(), ground = getHeight() - 14 * d;
        double t = SystemClock.uptimeMillis() / 1000.0;

        fill(text);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(14 * d);
        c.drawText(message(), w / 2, 18 * d, p);

        stroke(mute, 2 * d);
        c.drawLine(0, ground, w, ground, p);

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

        postInvalidateOnAnimation();
    }
}
