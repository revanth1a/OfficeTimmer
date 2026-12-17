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

        int gold = 0xFFE8B36A, light = 0xFFF8DDA8, cream = 0xFFFCEACB, deep = 0xFFC98A42;
        int ink = 0xFF2A1C18, tongue = 0xFFFF8FA0;
        float idleTilt = busy ? 0 : (float) Math.sin(t * 1.3) * 3f;
        float breathe = busy ? 0 : (float) Math.sin(t * 2.2) * 0.9f;
        float reach = bow * 10;

        // Feathered tail
        c.save();
        c.translate(24 * d, (-10 - bow * 10) * d);
        c.rotate((float) Math.sin(t * (busy ? 22 : 7)) * 24 - 10);
        path.reset();
        path.moveTo(0, 0);
        path.quadTo(18 * d, -2 * d, 27 * d, -19 * d);
        stroke(deep, 11 * d);
        c.drawPath(path, p);
        stroke(gold, 7.5f * d);
        c.drawPath(path, p);
        fill(light);
        c.drawOval(21 * d, -26 * d, 32 * d, -12 * d, p);
        c.restore();

        // Haunches and hind paws
        fill(deep);
        c.drawOval(-35 * d, -31 * d, -8 * d, 1 * d, p);
        c.drawOval(8 * d, -31 * d, 35 * d, 1 * d, p);
        fill(gold);
        c.drawOval(-34 * d, -32 * d, -9 * d, -1 * d, p);
        c.drawOval(9 * d, -32 * d, 34 * d, -1 * d, p);
        fill(cream);
        c.drawOval(-31 * d, -8 * d, -14 * d, 1.5f * d, p);
        c.drawOval(14 * d, -8 * d, 31 * d, 1.5f * d, p);

        // Body and chest
        fill(gold);
        c.drawOval(-23 * d, (-60 + bow * 10) * d - breathe, 23 * d, -4 * d, p);
        fill(cream);
        c.drawOval(-14 * d, (-56 + bow * 8) * d - breathe, 14 * d, -9 * d, p);
        fill(light);
        c.drawOval(-8 * d, (-50 + bow * 8) * d, 8 * d, -14 * d, p);

        // Front legs and paws
        fill(gold);
        c.drawOval((-19 - reach) * d, -40 * d, (-6 - reach) * d, -2 * d, p);
        c.drawOval((6 + reach) * d, -40 * d, (19 + reach) * d, -2 * d, p);
        fill(light);
        c.drawOval((-16 - reach) * d, -36 * d, (-9 - reach) * d, -6 * d, p);
        c.drawOval((9 + reach) * d, -36 * d, (16 + reach) * d, -6 * d, p);
        fill(cream);
        c.drawOval((-22 - reach) * d, -11 * d, (-3 - reach) * d, 1.5f * d, p);
        c.drawOval((3 + reach) * d, -11 * d, (22 + reach) * d, 1.5f * d, p);
        stroke(deep, 1.2f * d);
        for (int i = -1; i <= 1; i++) {
            c.drawLine((-12.5f - reach + i * 4) * d, -6 * d, (-12.5f - reach + i * 4) * d, -1 * d, p);
            c.drawLine((12.5f + reach + i * 4) * d, -6 * d, (12.5f + reach + i * 4) * d, -1 * d, p);
        }

        // Head
        c.translate(0, bow * 24 * d);
        c.rotate(idleTilt + lean * 0.4f, 0, -46 * d);
        float flap = jump * 0.15f + (float) Math.sin(t * 3) * (busy ? 5 : 1.5f);
        for (int side = -1; side <= 1; side += 2) { // long floppy ears
            c.save();
            c.translate(side * 26 * d, -88 * d);
            c.rotate(side * (-8 - flap));
            fill(deep);
            c.drawOval(-10 * d, -6 * d, 10 * d, 38 * d, p);
            fill(0xFFD99B52);
            c.drawOval(-7 * d, -3 * d, 7 * d, 32 * d, p);
            stroke(0x44FFFFFF, 1.5f * d);
            c.drawLine(-2 * d, 2 * d, -3 * d, 24 * d, p);
            c.drawLine(2 * d, 4 * d, 3 * d, 22 * d, p);
            c.restore();
        }
        fill(gold);
        c.drawOval(-28 * d, -100 * d, 28 * d, -48 * d, p);
        fill(0x33FFFFFF); // soft light on the forehead
        c.drawOval(-15 * d, -98 * d, 9 * d, -84 * d, p);
        fill(gold); // cheek fur tufts
        for (int side = -1; side <= 1; side += 2) {
            path.reset();
            path.moveTo(side * 26 * d, -66 * d);
            path.lineTo(side * 34 * d, -57 * d);
            path.lineTo(side * 27 * d, -58 * d);
            path.lineTo(side * 31 * d, -50 * d);
            path.lineTo(side * 22 * d, -53 * d);
            path.close();
            c.drawPath(path, p);
        }
        fill(light); // muzzle
        c.drawOval(-16 * d, -74 * d, 16 * d, -43 * d, p);

        if (busy || now % 3500 < 150) { // happy or blinking eyes
            stroke(ink, 2.6f * d);
            for (int side = -1; side <= 1; side += 2) {
                float x = side * 13 * d;
                path.reset();
                path.moveTo(x - 5.5f * d, -77 * d);
                path.quadTo(x, -86 * d, x + 5.5f * d, -77 * d);
                c.drawPath(path, p);
            }
        } else {
            for (int side = -1; side <= 1; side += 2) {
                float x = side * 13 * d;
                fill(0x66FFF3D0); // lighter brow patch
                c.drawOval(x - 5.5f * d, -93 * d, x + 5.5f * d, -87 * d, p);
                fill(0xFF35201A);
                c.drawOval(x - 5 * d, -85 * d, x + 5 * d, -72 * d, p);
                fill(0xFFFFFFFF);
                c.drawCircle(x + 1.6f * d, -80.5f * d, 2.1f * d, p);
                c.drawCircle(x - 1.8f * d, -75 * d, 1 * d, p);
            }
        }

        // Nose, open smile and tongue
        float pant = busy ? 6 * d : 1.5f * d + (float) Math.abs(Math.sin(t * 4)) * 3 * d;
        fill(0xFF6B2D2D);
        c.drawOval(-7 * d, -58 * d, 7 * d, -48 * d + pant * 0.5f, p);
        fill(tongue);
        c.drawOval(-4.8f * d, -54 * d, 4.8f * d, -45 * d + pant, p);
        stroke(0xFFE0657C, 1.1f * d);
        c.drawLine(0, -53 * d, 0, -46 * d + pant, p);
        stroke(ink, 1.9f * d);
        c.drawLine(0, -63 * d, 0, -58 * d, p);
        path.reset();
        path.moveTo(-12 * d, -60 * d);
        path.quadTo(-7 * d, -50 * d, 0, -58 * d);
        path.quadTo(7 * d, -50 * d, 12 * d, -60 * d);
        c.drawPath(path, p);
        fill(ink);
        c.drawOval(-7 * d, -71 * d, 7 * d, -62 * d, p);
        fill(0x88FFFFFF);
        c.drawOval(-4 * d, -70 * d, 0.5f * d, -67 * d, p);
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
