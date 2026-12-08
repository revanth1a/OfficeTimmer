package com.example.officetimer;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.view.View;
import android.view.animation.LinearInterpolator;

/** Animated progress ring with the time left in the middle. */
class RingView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final ValueAnimator loop = ValueAnimator.ofFloat(0f, 1f);
    private float target, shown, phase;
    private boolean running, done;
    private String big = "6:00:00", small = "";
    private int track, text, mute;

    RingView(Context c) {
        super(c);
        loop.setDuration(1600);
        loop.setRepeatCount(ValueAnimator.INFINITE);
        loop.setInterpolator(new LinearInterpolator());
        loop.addUpdateListener(a -> {
            phase = (float) a.getAnimatedValue();
            shown += (target - shown) * 0.08f;
            invalidate();
        });
    }

    void colors(int track, int text, int mute) {
        this.track = track;
        this.text = text;
        this.mute = mute;
    }

    void set(float progress, String big, String small, boolean running, boolean done) {
        this.target = progress;
        this.big = big;
        this.small = small;
        this.running = running;
        this.done = done;
        if (!ValueAnimator.areAnimatorsEnabled()) shown = progress;
        setContentDescription(big + " " + small);
        invalidate();
    }

    void animate(boolean on) {
        if (on) loop.start();
        else loop.cancel();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float d = getResources().getDisplayMetrics().density;
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float r = Math.min(cx, cy) - 22 * d;
        box.set(cx - r, cy - r, cx + r, cy + r);

        int from = done ? 0xFF1FB67A : 0xFF3D7BFF;
        int to = done ? 0xFF5BE3A8 : 0xFF9B5CFF;

        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(16 * d);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(track);
        canvas.drawCircle(cx, cy, r, paint);

        if (running) {
            SweepGradient gradient = new SweepGradient(cx, cy, new int[]{from, to, from}, null);
            Matrix turn = new Matrix();
            turn.setRotate(-90, cx, cy);
            gradient.setLocalMatrix(turn);
            paint.setShader(gradient);
            paint.setColor(0xFF000000);
            canvas.drawArc(box, -90, 360 * shown, false, paint);
            paint.setShader(null);

            // Pulsing dot at the head of the ring.
            double angle = Math.toRadians(-90 + 360 * shown);
            float x = cx + (float) Math.cos(angle) * r;
            float y = cy + (float) Math.sin(angle) * r;
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(to);
            paint.setAlpha((int) (120 * (1 - phase)));
            canvas.drawCircle(x, y, (9 + 12 * phase) * d, paint);
            paint.setAlpha(255);
            canvas.drawCircle(x, y, 9 * d, paint);
            paint.setColor(0xFFFFFFFF);
            canvas.drawCircle(x, y, 4 * d, paint);
        }

        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        paint.setColor(done ? from : text);
        paint.setTextSize(r * 0.38f);
        canvas.drawText(big, cx, cy + r * 0.08f, paint);
        paint.setTypeface(Typeface.DEFAULT);
        paint.setColor(mute);
        paint.setTextSize(r * 0.12f);
        canvas.drawText(small, cx, cy + r * 0.34f, paint);
    }
}
