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

    /** Soft white fluff: circles given as x, y, radius in dp, drawn with a pale rim. */
    private void puffs(Canvas c, float d, float... v) {
        fill(0xFFC3CDE0);
        for (int i = 0; i + 2 < v.length; i += 3) c.drawCircle(v[i] * d, v[i + 1] * d, (v[i + 2] + 1.7f) * d, p);
        fill(0xFFFFFFFF);
        for (int i = 0; i + 2 < v.length; i += 3) c.drawCircle(v[i] * d, v[i + 1] * d, v[i + 2] * d, p);
    }

    private void ovalRim(Canvas c, float d, float l, float t, float r, float b) {
        fill(0xFFC3CDE0);
        c.drawOval((l - 1.7f) * d, (t - 1.7f) * d, (r + 1.7f) * d, (b + 1.7f) * d, p);
        fill(0xFFFFFFFF);
        c.drawOval(l * d, t * d, r * d, b * d, p);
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

        int pink = 0xFFFF8FA3, ink = 0xFF2B2B3A, bowColor = 0xFFFF6B9A;
        float idleTilt = busy ? 0 : (float) Math.sin(t * 1.3) * 3f;
        float breathe = busy ? 0 : (float) Math.sin(t * 2.2) * 0.9f;
        float reach = bow * 10;

        // Fluffy tail
        c.save();
        c.translate(22 * d, (-14 - bow * 12) * d);
        c.rotate((float) Math.sin(t * (busy ? 22 : 8)) * 26 - 15);
        puffs(c, d, 9, -5, 8, 14, -15, 7.5f, 16, -24, 6);
        c.restore();

        // Body
        puffs(c, d, -15, -17, 19, 15, -17, 19, 0, -26 + bow * 8 - breathe, 21);

        // Front paws
        ovalRim(c, d, -18 - reach, -12, -4 - reach, 1);
        ovalRim(c, d, 4 + reach, -12, 18 + reach, 1);
        stroke(0xFFC3CDE0, 1.2f * d);
        c.drawLine((-11 - reach) * d, -8 * d, (-11 - reach) * d, -3 * d, p);
        c.drawLine((11 + reach) * d, -8 * d, (11 + reach) * d, -3 * d, p);

        // Head
        c.translate(0, bow * 24 * d);
        c.rotate(idleTilt + lean * 0.4f, 0, -40 * d);
        float flap = jump * 0.15f + (float) Math.sin(t * 3) * (busy ? 5 : 2);
        for (int side = -1; side <= 1; side += 2) {
            c.save();
            c.translate(side * 33 * d, -74 * d);
            c.rotate(side * (-22 - flap));
            ovalRim(c, d, -9, -6, 9, 27);
            fill(0xFFFFC7D1);
            c.drawOval(-5 * d, -1 * d, 5 * d, 20 * d, p);
            c.restore();
        }
        puffs(c, d, -14, -63, 22, 14, -63, 22, 0, -69, 24, -25, -54, 10, 25, -54, 10,
                0, -90, 7, -8, -88, 6, 8, -88, 6);

        fill(0x44FF7A90); // cheeks
        c.drawOval(-27 * d, -59 * d, -15 * d, -51 * d, p);
        c.drawOval(15 * d, -59 * d, 27 * d, -51 * d, p);

        if (busy || now % 3500 < 150) { // happy or blinking eyes
            stroke(ink, 2.6f * d);
            for (int side = -1; side <= 1; side += 2) {
                float x = side * 12 * d;
                path.reset();
                path.moveTo(x - 5 * d, -62 * d);
                path.quadTo(x, -70 * d, x + 5 * d, -62 * d);
                c.drawPath(path, p);
            }
        } else {
            for (int side = -1; side <= 1; side += 2) {
                float x = side * 12 * d;
                fill(ink);
                c.drawCircle(x, -64 * d, 4.6f * d, p);
                fill(0xFFFFFFFF);
                c.drawCircle(x + 1.5f * d, -65.8f * d, 1.7f * d, p);
                c.drawCircle(x - 1.5f * d, -62 * d, 0.8f * d, p);
            }
        }

        // Nose, mouth and tongue
        float pant = busy ? 6 * d : 2 * d + (float) Math.abs(Math.sin(t * 4)) * 3 * d;
        fill(pink);
        c.drawOval(-4 * d, -48 * d, 4 * d, -43 * d + pant, p);
        stroke(ink, 1.8f * d);
        c.drawLine(0, -53 * d, 0, -49 * d, p);
        path.reset();
        path.moveTo(-7 * d, -49 * d);
        path.quadTo(-3.5f * d, -43 * d, 0, -48 * d);
        path.quadTo(3.5f * d, -43 * d, 7 * d, -49 * d);
        c.drawPath(path, p);
        fill(ink);
        c.drawOval(-5.5f * d, -59 * d, 5.5f * d, -52 * d, p);
        fill(0x77FFFFFF);
        c.drawOval(-3 * d, -58 * d, 0.5f * d, -55.5f * d, p);

        // Bow
        c.save();
        c.translate(19 * d, -92 * d);
        c.rotate(18);
        fill(bowColor);
        path.reset();
        path.moveTo(0, 0);
        path.lineTo(-10 * d, -6.5f * d);
        path.lineTo(-10 * d, 6.5f * d);
        path.close();
        c.drawPath(path, p);
        path.reset();
        path.moveTo(0, 0);
        path.lineTo(10 * d, -6.5f * d);
        path.lineTo(10 * d, 6.5f * d);
        path.close();
        c.drawPath(path, p);
        fill(0xFFE0457A);
        c.drawCircle(0, 0, 3.2f * d, p);
        c.restore();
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
