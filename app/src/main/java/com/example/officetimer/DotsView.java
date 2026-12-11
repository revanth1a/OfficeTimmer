package com.example.officetimer;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;
import android.view.View;

/** One dot per office day needed this week. When all are done, the dots bounce and confetti falls. */
class DotsView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private int done, target = 3, track, mute;

    DotsView(Context c) {
        super(c);
    }

    void set(int done, int target, int track, int mute) {
        this.done = done;
        this.target = target;
        this.track = track;
        this.mute = mute;
        setContentDescription(done + " of " + target + " office days done");
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        float d = getResources().getDisplayMetrics().density;
        float w = getWidth(), h = getHeight();
        double t = SystemClock.uptimeMillis() / 1000.0;
        boolean win = done >= target;

        if (win) {
            int[] colors = {0xFFFF6B81, 0xFFFFD66B, 0xFF4DB8FF, 0xFF5BE3A8, 0xFF9B5CFF};
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 26; i++) {
                float k = (float) ((t * 0.35 + i * 0.0384) % 1);
                float x = ((i * 37) % 100) / 100f * w + (float) Math.sin(t * 2 + i) * 6 * d;
                p.setColor(colors[i % colors.length]);
                c.save();
                c.translate(x, k * h);
                c.rotate((float) (t * 200 + i * 47));
                c.drawRect(-2.2f * d, -1.2f * d, 2.2f * d, 1.2f * d, p);
                c.restore();
            }
        }

        float r = Math.min(h / 2f - 6 * d, 20 * d);
        float gap = 2 * r + 18 * d;
        for (int i = 0; i < target; i++) {
            float cx = w / 2f + (i - (target - 1) / 2f) * gap;
            float cy = h / 2f - (win ? Math.abs((float) Math.sin(t * 3 + i * 0.9)) * 5 * d : 0);
            if (i < done) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFF1FB67A);
                c.drawCircle(cx, cy, r, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeWidth(3 * d);
                p.setColor(0xFFFFFFFF);
                path.reset();
                path.moveTo(cx - r * 0.42f, cy);
                path.lineTo(cx - r * 0.1f, cy + r * 0.32f);
                path.lineTo(cx + r * 0.46f, cy - r * 0.3f);
                c.drawPath(path, p);
            } else {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(3 * d);
                p.setColor(track);
                c.drawCircle(cx, cy, r, p);
                p.setStyle(Paint.Style.FILL);
                p.setColor(mute);
                p.setTextAlign(Paint.Align.CENTER);
                p.setTextSize(15 * d);
                c.drawText(String.valueOf(i + 1), cx, cy + 5.5f * d, p);
            }
        }
        if (win) postInvalidateOnAnimation();
    }
}
