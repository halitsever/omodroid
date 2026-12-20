package dev.omodroid.wallpaper;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

/** Shows the picture cut to the screen's shape, as the launcher will draw it, and lets a drag move the cut. */
public class CropView extends View {
    private static final float ASPECT = 1920f / 720f;
    /** The launcher's left bar covers this share of the screen, so the preview shades it. */
    private static final float BAR_SHARE = 235f / 1920f;

    private final Paint picture = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint dimPaint = new Paint();
    private final Paint barPaint = new Paint();
    private final Rect source = new Rect();
    private final RectF target = new RectF();
    private final float slop;
    private Bitmap bitmap;
    private boolean movable;
    private float cropX;
    private float cropY;
    private float cropWidth;
    private float cropHeight;
    private float downX;
    private float downY;
    private float lastX;
    private float lastY;
    private boolean dragging;

    public CropView(Context context, AttributeSet attrs) {
        super(context, attrs);
        slop = ViewConfiguration.get(context).getScaledTouchSlop();
        barPaint.setColor(0x59000000);
    }

    void setBitmap(Bitmap bitmap, boolean movable) {
        this.bitmap = bitmap;
        this.movable = movable;
        float width = bitmap.getWidth();
        float height = bitmap.getHeight();
        if (width / height > ASPECT) {
            cropHeight = height;
            cropWidth = height * ASPECT;
        } else {
            cropWidth = width;
            cropHeight = width / ASPECT;
        }
        cropX = (width - cropWidth) / 2f;
        cropY = (height - cropHeight) / 2f;
        invalidate();
    }

    void setDim(int alpha) {
        dimPaint.setColor(alpha << 24);
        invalidate();
    }

    /** The picture as the launcher will get it: the visible cut, scaled to the screen, with the dimming baked in. */
    Bitmap render(int width, int height) {
        Bitmap out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        RectF all = new RectF(0, 0, width, height);
        canvas.drawBitmap(bitmap, cut(), all, picture);
        canvas.drawRect(all, dimPaint);
        return out;
    }

    private Rect cut() {
        source.set(Math.round(cropX), Math.round(cropY), Math.round(cropX + cropWidth), Math.round(cropY + cropHeight));
        return source;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (bitmap == null) {
            return;
        }
        float width = getWidth();
        float height = width / ASPECT;
        if (height > getHeight()) {
            height = getHeight();
            width = height * ASPECT;
        }
        float left = (getWidth() - width) / 2f;
        float top = (getHeight() - height) / 2f;
        target.set(left, top, left + width, top + height);
        canvas.drawBitmap(bitmap, cut(), target, picture);
        canvas.drawRect(target, dimPaint);
        canvas.drawRect(left, top, left + width * BAR_SHARE, top + height, barPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = lastX = x;
                downY = lastY = y;
                dragging = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!dragging && (Math.abs(x - downX) > slop || Math.abs(y - downY) > slop)) {
                    dragging = true;
                }
                if (dragging && movable && bitmap != null && target.width() > 0) {
                    float scale = cropWidth / target.width();
                    cropX = clamp(cropX - (x - lastX) * scale, bitmap.getWidth() - cropWidth);
                    cropY = clamp(cropY - (y - lastY) * scale, bitmap.getHeight() - cropHeight);
                    invalidate();
                }
                lastX = x;
                lastY = y;
                return true;
            case MotionEvent.ACTION_UP:
                if (!dragging) {
                    performClick();
                }
                return true;
            default:
                return super.onTouchEvent(event);
        }
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private static float clamp(float value, float max) {
        return Math.max(0f, Math.min(max, value));
    }
}
