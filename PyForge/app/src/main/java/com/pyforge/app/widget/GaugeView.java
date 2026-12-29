package com.pyforge.app.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

import com.pyforge.app.R;

/** Arc gauge for CPU and memory. */
public final class GaugeView extends View {
    private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bounds = new RectF();
    private int percent;
    private String label = "";

    public GaugeView(Context context, AttributeSet attrs) {
        super(context, attrs);
        arc.setStyle(Paint.Style.STROKE);
        arc.setStrokeCap(Paint.Cap.ROUND);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTypeface(Typeface.MONOSPACE);
    }

    public void set(int percent, String label) {
        this.percent = Math.max(0, Math.min(100, percent));
        this.label = label;
        setContentDescription(label + " " + this.percent + "%");
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float density = getResources().getDisplayMetrics().density;
        float stroke = 7 * density;
        float size = Math.min(getWidth(), getHeight()) - stroke;
        float left = (getWidth() - size) / 2f;
        float top = (getHeight() - size) / 2f;
        bounds.set(left, top, left + size, top + size);
        arc.setStrokeWidth(stroke);
        arc.setColor(getContext().getColor(R.color.forge_stroke));
        canvas.drawArc(bounds, 135, 270, false, arc);
        arc.setColor(getContext().getColor(percent > 80 ? R.color.forge_orange : R.color.forge_cyan));
        canvas.drawArc(bounds, 135, 270 * percent / 100f, false, arc);
        text.setColor(getContext().getColor(R.color.forge_text));
        text.setTextSize(size * 0.22f);
        canvas.drawText(percent + "%", getWidth() / 2f, getHeight() / 2f + size * 0.06f, text);
        text.setColor(getContext().getColor(R.color.forge_muted));
        text.setTextSize(size * 0.12f);
        canvas.drawText(label, getWidth() / 2f, top + size * 0.88f, text);
    }
}
