package com.vishal.prankcall;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

/**
 * The two angled slabs from his Vivo dialer: a yellow band across the top and a grey panel that
 * carries the call controls. Drawn from the view's own size so it fits any phone.
 */
public class CallBackdrop extends View {

    private final Paint bandPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint panelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path band = new Path();
    private final Path panel = new Path();

    public CallBackdrop(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public void setColors(int bandColor, int panelColor) {
        bandPaint.setColor(bandColor);
        panelPaint.setColor(panelColor);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        band.reset();
        band.moveTo(0f, 0f);
        band.lineTo(w, 0f);
        band.lineTo(w, h * 0.395f);
        band.lineTo(w * 0.56f, h * 0.445f);
        band.lineTo(0f, h * 0.365f);
        band.close();

        panel.reset();
        panel.moveTo(0f, h * 0.455f);
        panel.lineTo(w * 0.34f, h * 0.412f);
        panel.lineTo(w, h * 0.452f);
        panel.lineTo(w, h);
        panel.lineTo(0f, h);
        panel.close();

        canvas.drawPath(band, bandPaint);
        canvas.drawPath(panel, panelPaint);
    }
}
