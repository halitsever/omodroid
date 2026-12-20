package dev.omodroid.overlay;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;

/** Draws an app icon as a Chery launcher tile: a 140 px rounded square with a 31 px corner inside a 160 px cell. */
final class Tiles {
    private static final float CELL = 160;
    private static final float INSET = 10;
    private static final float CORNER = 31;

    private Tiles() {
    }

    static Drawable tile(Resources res, Drawable icon) {
        int size = Math.round(CELL * res.getDisplayMetrics().density);
        float scale = size / CELL;
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        RectF box = new RectF(INSET * scale, INSET * scale, size - INSET * scale, size - INSET * scale);
        Path clip = new Path();
        clip.addRoundRect(box, CORNER * scale, CORNER * scale, Path.Direction.CW);
        canvas.clipPath(clip);
        if (icon instanceof AdaptiveIconDrawable) {
            // Adaptive layers are 108 dp with the inner 72 dp visible, so they are drawn 1.5 times the box.
            AdaptiveIconDrawable adaptive = (AdaptiveIconDrawable) icon;
            float full = box.width() * 1.5f;
            int left = Math.round(box.centerX() - full / 2);
            int top = Math.round(box.centerY() - full / 2);
            int edge = Math.round(full);
            for (Drawable layer : new Drawable[] {adaptive.getBackground(), adaptive.getForeground()}) {
                if (layer != null) {
                    layer.setBounds(left, top, left + edge, top + edge);
                    layer.draw(canvas);
                }
            }
        } else {
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setShader(new LinearGradient(0, box.top, 0, box.bottom, 0xFF4D76BA, 0xFF7D8AA4, Shader.TileMode.CLAMP));
            canvas.drawRect(box, paint);
            int pad = Math.round(box.width() * 0.16f);
            icon.setBounds(Math.round(box.left) + pad, Math.round(box.top) + pad, Math.round(box.right) - pad, Math.round(box.bottom) - pad);
            icon.draw(canvas);
        }
        return new BitmapDrawable(res, bitmap);
    }
}
