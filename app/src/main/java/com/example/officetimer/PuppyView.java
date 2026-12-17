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

        int coat = 0xFFE3A55E, ear = 0xFFB9702F, cream = 0xFFFFF4E2, ink = 0xFF2B1B14;
        float idleTilt = busy ? 0 : (float) Math.sin(t * 1.3) * 3f;
        float breathe = busy ? 0 : (float) Math.sin(t * 2.2) * 0.8f * d;

        // Tail
        c.save();
        c.translate(21 * d, -14 * d - bow * 14 * d);
        c.rotate((float) Math.sin(t * (busy ? 22 : 9)) * 26);
        path.reset();
        path.moveTo(0, 0);
        path.quadTo(15 * d, -3 * d, 16 * d, -22 * d);
        stroke(coat, 8 * d);
        c.drawPath(path, p);
        fill(cream);
        c.drawCircle(16 * d, -22 * d, 4.6f * d, p);
        c.restore();

        // Back paws, body, chest
        float reach = bow * 12 * d;
        fill(cream);
        c.drawOval(-31 * d, -10 * d, -13 * d, 1 * d, p);
        c.drawOval(13 * d, -10 * d, 31 * d, 1 * d, p);
        fill(coat);
        c.drawOval(-27 * d, -46 * d + bow * 14 * d - breathe, 27 * d, -3 * d, p);
        fill(cream);
        c.drawOval(-14 * d, -38 * d + bow * 10 * d, 14 * d, -5 * d, p);

        // Front legs with cream paws
        fill(coat);
        c.drawOval(-17 * d - reach, -24 * d, -6 * d - reach, -2 * d, p);
        c.drawOval(6 * d + reach, -24 * d, 17 * d + reach, -2 * d, p);
        fill(cream);
        c.drawOval(-19 * d - reach, -11 * d, -4 * d - reach, 1.5f * d, p);
        c.drawOval(4 * d + reach, -11 * d, 19 * d + reach, 1.5f * d, p);
        stroke(0x22000000, 1.2f * d);
        c.drawLine(-11.5f * d - reach, -9 * d, -11.5f * d - reach, -3 * d, p);
        c.drawLine(11.5f * d + reach, -9 * d, 11.5f * d + reach, -3 * d, p);

        // Collar and tag
        c.save();
        c.translate(0, bow * 26 * d);
        path.reset();
        path.moveTo(-18 * d, -45 * d);
        path.quadTo(0, -35 * d, 18 * d, -45 * d);
        stroke(0xFFE5484D, 5 * d);
        c.drawPath(path, p);
        fill(0xFFFFC94A);
        c.drawCircle(0, -36.5f * d, 4.6f * d, p);
        fill(0xFFFFE9A0);
        c.drawCircle(-1.2f * d, -37.7f * d, 1.5f * d, p);

        // Head
        c.rotate(idleTilt + lean * 0.4f, 0, -42 * d);
        float flap = jump * 0.12f + (float) Math.sin(t * 3) * (busy ? 4 : 1.5f);
        fill(ear);
        c.save();
        c.translate(-24 * d, -84 * d);
        c.rotate(18 + flap);
        c.drawOval(-9 * d, -5 * d, 9 * d, 28 * d, p);
        fill(0xFFD58B4B);
        c.drawOval(-5 * d, -1 * d, 5 * d, 22 * d, p);
        c.restore();
        fill(ear);
        c.save();
        c.translate(24 * d, -84 * d);
        c.rotate(-18 - flap);
        c.drawOval(-9 * d, -5 * d, 9 * d, 28 * d, p);
        fill(0xFFD58B4B);
        c.drawOval(-5 * d, -1 * d, 5 * d, 22 * d, p);
        c.restore();

        fill(coat);
        c.drawCircle(0, -64 * d, 31 * d, p);
        fill(cream); // blaze and muzzle
        c.drawOval(-5.5f * d, -94 * d, 5.5f * d, -70 * d, p);
        c.drawOval(-15 * d, -63 * d, 15 * d, -41 * d, p);
        fill(0x55FF7A90); // cheeks
        c.drawOval(-27 * d, -62 * d, -16 * d, -52 * d, p);
        c.drawOval(16 * d, -62 * d, 27 * d, -52 * d, p);

        if (busy || now % 3500 < 150) { // happy or blinking eyes
            stroke(ink, 2.6f * d);
            for (int side = -1; side <= 1; side += 2) {
                float x = side * 12 * d;
                path.reset();
                path.moveTo(x - 5 * d, -66 * d);
                path.quadTo(x, -74 * d, x + 5 * d, -66 * d);
                c.drawPath(path, p);
            }
        } else {
            for (int side = -1; side <= 1; side += 2) {
                float x = side * 12 * d;
                fill(ink);
                c.drawOval(x - 4.8f * d, -74 * d, x + 4.8f * d, -62 * d, p);
                fill(0xFFFFFFFF);
                c.drawCircle(x + 1.4f * d, -71 * d, 2 * d, p);
                c.drawCircle(x - 1.6f * d, -65.5f * d, 1 * d, p);
            }
        }

        // Nose, mouth and tongue
        fill(ink);
        c.drawOval(-6.5f * d, -59 * d, 6.5f * d, -50 * d, p);
        fill(0x66FFFFFF);
        c.drawOval(-3.5f * d, -58 * d, 0, -55 * d, p);
        float pant = busy ? 7 * d : 3 * d + (float) Math.abs(Math.sin(t * 4)) * 3 * d;
        fill(0xFFF27E8E);
        c.drawOval(-4.5f * d, -47 * d, 4.5f * d, -42 * d + pant, p);
        stroke(ink, 1.9f * d);
        c.drawLine(0, -50 * d, 0, -46 * d, p);
        path.reset();
        path.moveTo(-8 * d, -47.5f * d);
        path.quadTo(-4 * d, -42 * d, 0, -46 * d);
        path.quadTo(4 * d, -42 * d, 8 * d, -47.5f * d);
        c.drawPath(path, p);
        c.restore(); // head and collar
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
