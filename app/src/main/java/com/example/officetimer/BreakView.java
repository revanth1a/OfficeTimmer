package com.example.officetimer;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;
import android.view.View;

/** Animated scenes for the hourly breaks: a person drinking water, or stretching. */
class BreakView extends View {
    // Stretch poses: body lean, left arm, right arm (degrees, 0 = hanging down).
    private static final float[][] STRETCH = {
            {0, 12, 12}, {0, 150, 150}, {13, 150, 150}, {-13, 150, 150},
            {0, 150, 150}, {0, 92, 92}, {0, 12, 12}};
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final boolean water;
    private float d;

    BreakView(Context c, boolean water) {
        super(c);
        this.water = water;
        setContentDescription(water ? "Animation of a person drinking water"
                : "Animation of a person stretching");
    }

    private static float ease(float x) {
        x = Math.max(0, Math.min(1, x));
        return x * x * (3 - 2 * x);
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

    @Override
    protected void onDraw(Canvas c) {
        d = getResources().getDisplayMetrics().density;
        float w = getWidth(), h = getHeight();
        double t = SystemClock.uptimeMillis() / 1000.0;

        fill(water ? 0x253D9BFF : 0x259B5CFF);
        c.drawCircle(w / 2, h * 0.5f, Math.min(w, h) * 0.46f, p);

        float k = (h - 34 * d) / (56 * d);
        c.save();
        c.translate(w / 2, h - 20 * d);
        c.scale(k, k);
        fill(0x33808890);
        c.drawOval(-26 * d, -3 * d, 26 * d, 3 * d, p);
        if (water) drinking(c, t);
        else stretching(c, t);
        c.restore();

        postInvalidateOnAnimation();
    }

    private void arm(Canvas c, int side, float angle) {
        double a = Math.toRadians(angle);
        float sy = -29 * d, len = 17 * d;
        c.drawLine(0, sy, side * (float) Math.sin(a) * len, sy + (float) Math.cos(a) * len, p);
    }

    private void person(Canvas c, float lean, float armL, float armR) {
        int skin = 0xFFF2C19B, ink = 0xFF2B2B33;
        stroke(0xFF50628C, 5 * d);
        c.drawLine(0, -17 * d, -6 * d, 0, p);
        c.drawLine(0, -17 * d, 6 * d, 0, p);
        c.save();
        c.rotate(lean, 0, -17 * d);
        stroke(skin, 4 * d);
        arm(c, -1, armL);
        if (!Float.isNaN(armR)) arm(c, 1, armR);
        stroke(0xFF3D7BFF, 10 * d);
        c.drawLine(0, -17 * d, 0, -29 * d, p);
        fill(skin);
        c.drawCircle(0, -41 * d, 7 * d, p);
        fill(ink);
        c.drawOval(-7 * d, -50 * d, 7 * d, -43 * d, p);
        c.drawCircle(-2.6f * d, -41.5f * d, 0.9f * d, p);
        c.drawCircle(2.6f * d, -41.5f * d, 0.9f * d, p);
        stroke(ink, 1.1f * d);
        path.reset();
        path.moveTo(-2.6f * d, -38.6f * d);
        path.quadTo(0, -36.4f * d, 2.6f * d, -38.6f * d);
        c.drawPath(path, p);
        c.restore();
    }

    private void drinking(Canvas c, double t) {
        float ph = (float) ((t % 3.8) / 3.8);
        float raise = ease(ph / 0.22f) - ease((ph - 0.76f) / 0.18f);
        float tilt = ease((ph - 0.26f) / 0.16f) - ease((ph - 0.58f) / 0.14f);
        float level = 0.9f - 0.55f * ease((ph - 0.3f) / 0.26f) + 0.55f * ease((ph - 0.92f) / 0.08f);

        // Water drops drifting up around the person.
        fill(0x884DB8FF);
        for (int i = 0; i < 5; i++) {
            float rise = (float) ((t * 9 + i * 14) % 70);
            c.drawCircle((-40 + i * 20) * d + (float) Math.sin(t + i) * 3 * d,
                    (-6 - rise) * d, (1.6f + (i % 2)) * d, p);
        }

        person(c, 0, 14, Float.NaN);

        float hx = (5.8f + 2.2f * raise) * d, hy = (-13f - 23f * raise) * d;
        stroke(0xFFF2C19B, 4 * d);
        c.drawLine(0, -29 * d, hx, hy, p);

        c.save();
        c.translate(hx, hy);
        c.rotate(-38 * tilt);
        fill(0x30FFFFFF);
        glass();
        c.drawPath(path, p);
        float yw = 11 * d - level * 22 * d;
        float hw = 6 * d + 2 * d * (11 * d - yw) / (22 * d);
        fill(0xCC4DB8FF);
        path.reset();
        path.moveTo(-hw, yw);
        path.lineTo(hw, yw);
        path.lineTo(6 * d, 11 * d);
        path.lineTo(-6 * d, 11 * d);
        path.close();
        c.drawPath(path, p);
        stroke(0xCCFFFFFF, 1.4f * d);
        glass();
        c.drawPath(path, p);
        c.restore();

        fill(0xFFF2C19B);
        c.drawCircle(hx, hy, 2.8f * d, p);
    }

    private void glass() {
        path.reset();
        path.moveTo(-8 * d, -11 * d);
        path.lineTo(8 * d, -11 * d);
        path.lineTo(6 * d, 11 * d);
        path.lineTo(-6 * d, 11 * d);
        path.close();
    }

    private void stretching(Canvas c, double t) {
        float seg = (float) ((t % 4.5) / 0.75);
        int i = Math.min(5, (int) seg);
        float f = ease(seg - i);
        float[] a = STRETCH[i], b = STRETCH[i + 1];
        person(c, a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f, a[2] + (b[2] - a[2]) * f);

        fill(0xFFFFD66B);
        float[][] spots = {{-30, -52}, {30, -56}, {-26, -14}, {28, -22}};
        for (int s = 0; s < spots.length; s++) {
            float r = (1.2f + Math.abs((float) Math.sin(t * 3 + s * 1.7)) * 1.8f) * d;
            c.drawCircle(spots[s][0] * d, spots[s][1] * d, r, p);
        }
    }
}
