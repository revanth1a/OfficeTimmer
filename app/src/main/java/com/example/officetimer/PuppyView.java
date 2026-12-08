package com.example.officetimer;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;
import android.view.View;

/** A puppy that wags its tail, and does a trick each time it is touched. */
class PuppyView extends View {
    private static final String[] TRICKS = {"Jump!", "Take a bow", "Roll over!", "Happy dance"};
    private static final long TRICK_MS = 1600;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private int trick = -1;
    private long startedAt;
    private int text;
    private final Sounds sounds = new Sounds();

    PuppyView(Context c) {
        super(c);
        setContentDescription("Puppy. Touch to see a trick.");
        setOnClickListener(v -> perform((trick + 1) % TRICKS.length));
    }

    void perform(int next) {
        trick = next;
        startedAt = SystemClock.uptimeMillis();
        if (!Store.prefs(getContext()).getBoolean("mute", false)) sounds.play(next);
        invalidate();
    }

    @Override
    protected void onDetachedFromWindow() {
        sounds.stop();
        super.onDetachedFromWindow();
    }

    void colors(int text) { this.text = text; }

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

    private void heart(Canvas c, float x, float y, float s) {
        path.reset();
        path.moveTo(x, y + s);
        path.quadTo(x - 2 * s, y - s * 0.3f, x - s * 0.8f, y - s * 0.8f);
        path.quadTo(x, y - s, x, y - s * 0.2f);
        path.quadTo(x, y - s, x + s * 0.8f, y - s * 0.8f);
        path.quadTo(x + 2 * s, y - s * 0.3f, x, y + s);
        path.close();
        c.drawPath(path, p);
    }

    @Override
    protected void onDraw(Canvas c) {
        float d = getResources().getDisplayMetrics().density;
        float cx = getWidth() / 2f, ground = getHeight() - 30 * d;
        long now = SystemClock.uptimeMillis();
        double t = now / 1000.0;
        long since = now - startedAt;
        boolean busy = trick >= 0 && since < TRICK_MS;
        float k = busy ? since / (float) TRICK_MS : 0;
        float wave = (float) Math.sin(Math.PI * k); // 0, up to 1, back to 0

        float jump = 0, shift = 0, turn = 0, lean = 0, bow = 0;
        if (busy && trick == 0) jump = Math.abs((float) Math.sin(2 * Math.PI * k)) * 44 * d;
        if (busy && trick == 1) bow = Math.min(1, wave * 1.8f);
        if (busy && trick == 2) {
            turn = 360 * k;
            shift = (float) Math.sin(2 * Math.PI * k) * 50 * d;
        }
        if (busy && trick == 3) {
            lean = (float) Math.sin(6 * Math.PI * k) * 14;
            jump = Math.abs((float) Math.sin(6 * Math.PI * k)) * 10 * d;
        }

        fill(0x33808890);
        float shadow = 42 * d - jump * 0.4f;
        c.drawOval(cx + shift - shadow, ground - 5 * d, cx + shift + shadow, ground + 5 * d, p);

        c.save();
        c.translate(cx + shift, ground - jump);
        c.rotate(turn, 0, -40 * d);
        c.rotate(lean);

        int coat = 0xFFD9964F, dark = 0xFF9C5F2C, cream = 0xFFFFF0DA;

        // Tail
        c.save();
        c.translate(24 * d, -18 * d - bow * 14 * d);
        c.rotate((float) Math.sin(t * (busy ? 22 : 9)) * 24);
        stroke(coat, 9 * d);
        c.drawLine(0, 0, 22 * d, -22 * d, p);
        fill(cream);
        c.drawCircle(22 * d, -22 * d, 4.5f * d, p);
        c.restore();

        // Body and paws
        fill(coat);
        c.drawOval(-28 * d, -50 * d + bow * 14 * d, 28 * d, -2 * d, p);
        fill(cream);
        c.drawOval(-15 * d, -36 * d + bow * 10 * d, 15 * d, -4 * d, p);
        float reach = bow * 12 * d;
        c.drawOval(-22 * d - reach, -10 * d, -5 * d - reach, 2 * d, p);
        c.drawOval(5 * d + reach, -10 * d, 22 * d + reach, 2 * d, p);

        // Head
        c.translate(0, bow * 26 * d);
        fill(coat);
        c.drawCircle(0, -62 * d, 26 * d, p);
        fill(dark);
        float flap = jump * 0.12f;
        c.drawOval(-35 * d, -82 * d - flap, -17 * d, -46 * d - flap, p);
        c.drawOval(17 * d, -82 * d - flap, 35 * d, -46 * d - flap, p);
        fill(cream);
        c.drawOval(-15 * d, -62 * d, 15 * d, -40 * d, p);
        if (busy || now % 3500 < 150) { // happy or blinking eyes
            stroke(0xFF33231A, 2.5f * d);
            c.drawLine(-13 * d, -68 * d, -6 * d, -68 * d, p);
            c.drawLine(6 * d, -68 * d, 13 * d, -68 * d, p);
        } else {
            fill(0xFF33231A);
            c.drawCircle(-9.5f * d, -68 * d, 3.8f * d, p);
            c.drawCircle(9.5f * d, -68 * d, 3.8f * d, p);
            fill(0xFFFFFFFF);
            c.drawCircle(-8.3f * d, -69.4f * d, 1.3f * d, p);
            c.drawCircle(10.7f * d, -69.4f * d, 1.3f * d, p);
        }
        fill(0xFFF27E8E);
        float pant = busy ? 3 * d : (float) Math.abs(Math.sin(t * 4)) * 2 * d;
        c.drawOval(-4.5f * d, -50 * d, 4.5f * d, -41 * d + pant, p);
        fill(0xFF33231A);
        c.drawOval(-6 * d, -59 * d, 6 * d, -51 * d, p);
        stroke(0xFF33231A, 1.8f * d);
        c.drawLine(0, -52 * d, 0, -48 * d, p);
        c.drawLine(0, -48 * d, -6 * d, -47 * d, p);
        c.drawLine(0, -48 * d, 6 * d, -47 * d, p);
        c.restore();

        if (busy) {
            fill(0xFFFF6B81);
            p.setAlpha((int) (255 * (1 - k)));
            heart(c, cx - 62 * d, ground - 45 * d - 50 * d * k, 8 * d);
            heart(c, cx + 66 * d, ground - 65 * d - 40 * d * k, 6 * d);
            p.setAlpha(255);
        }

        fill(text);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(13 * d);
        c.drawText(busy ? "Woof! " + TRICKS[trick] : "Touch the puppy", cx, getHeight() - 6 * d, p);

        postInvalidateOnAnimation();
    }
}
