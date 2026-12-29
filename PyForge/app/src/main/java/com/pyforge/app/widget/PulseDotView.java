package com.pyforge.app.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

/** Status dot with an expanding halo while the process is alive. */
public final class PulseDotView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
    private float phase;
    private int color = 0xFF30363D;
    private boolean pulsing;

    public PulseDotView(Context context, AttributeSet attrs) {
        super(context, attrs);
        animator.setDuration(1400);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.addUpdateListener(a -> {
            phase = (float) a.getAnimatedValue();
            invalidate();
        });
    }

    public void setState(int color, boolean pulsing) {
        this.color = color;
        this.pulsing = pulsing;
        if (pulsing && !animator.isStarted() && isAttachedToWindow()) animator.start();
        if (!pulsing) animator.cancel();
        invalidate();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (pulsing) animator.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        animator.cancel();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float radius = Math.min(cx, cy) * 0.45f;
        paint.setColor(color);
        if (pulsing) {
            paint.setAlpha((int) (130 * (1 - phase)));
            canvas.drawCircle(cx, cy, radius * (1 + 1.2f * phase), paint);
        }
        paint.setAlpha(255);
        canvas.drawCircle(cx, cy, radius, paint);
    }
}
