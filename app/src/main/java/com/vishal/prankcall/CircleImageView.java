package com.vishal.prankcall;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.widget.ImageView;

/** ImageView that draws its bitmap centre-cropped inside a circle. */
public class CircleImageView extends ImageView {

    private final Path clip = new Path();
    private final RectF dst = new RectF();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private Bitmap bitmap;

    public CircleImageView(Context context) {
        super(context);
    }

    public CircleImageView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public void setBitmap(Bitmap b) {
        this.bitmap = b;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (bitmap == null || bitmap.isRecycled()) {
            return;
        }
        int w = getWidth();
        int h = getHeight();
        if (w == 0 || h == 0) {
            return;
        }
        float r = Math.min(w, h) / 2f;
        clip.reset();
        clip.addCircle(w / 2f, h / 2f, r, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(clip);
        float scale = Math.max(w / (float) bitmap.getWidth(), h / (float) bitmap.getHeight());
        float dw = bitmap.getWidth() * scale;
        float dh = bitmap.getHeight() * scale;
        dst.set((w - dw) / 2f, (h - dh) / 2f, (w + dw) / 2f, (h + dh) / 2f);
        canvas.drawBitmap(bitmap, null, dst, paint);
        canvas.restore();
    }
}
