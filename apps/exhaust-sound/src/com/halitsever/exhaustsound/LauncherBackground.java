package com.halitsever.exhaustsound;

import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.provider.Settings;
import android.view.View;

/**
 * The unit has no wallpaper service: the Chery launcher draws one of its own pictures, chosen in a system setting.
 * This shows the same picture, read from the launcher at runtime, so a change in Settings reaches these screens too.
 */
final class LauncherBackground {
    private static final String LAUNCHER = "com.chery.launcher";
    private static final String SETTING = "com.chery.launcher.wallpaper";
    private static final int FALLBACK = 0xFF10121D;
    /** Share of the picture's width that holds a lit planet edge, drawn to sit under the left bar. */
    private static final float BAR_STRIP = 300f / 1920f;

    private LauncherBackground() {
    }

    static void apply(View view) {
        Context context = view.getContext();
        int choice = Settings.System.getInt(context.getContentResolver(), SETTING, 1);
        try {
            Resources launcher = context.getPackageManager().getResourcesForApplication(LAUNCHER);
            int id = launcher.getIdentifier(choice == 2 ? "bg_2" : "bg_1", "mipmap", LAUNCHER);
            Drawable picture = id != 0 ? launcher.getDrawable(id, null) : null;
            if (picture instanceof BitmapDrawable) {
                view.setBackground(new WithoutBarStrip(((BitmapDrawable) picture).getBitmap()));
                return;
            }
        } catch (PackageManager.NameNotFoundException | Resources.NotFoundException e) {
            // Falls through to the plain colour below.
        }
        view.setBackgroundColor(FALLBACK);
    }

    /** With the left bar hidden the planet edge looks like a bar, so the picture is drawn from just right of it. */
    private static final class WithoutBarStrip extends Drawable {
        private final Bitmap bitmap;
        private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
        private final Rect source = new Rect();

        WithoutBarStrip(Bitmap bitmap) {
            this.bitmap = bitmap;
        }

        @Override
        protected void onBoundsChange(Rect bounds) {
            int left = Math.round(bitmap.getWidth() * BAR_STRIP);
            int width = bitmap.getWidth() - left;
            int height = bitmap.getHeight();
            float aspect = bounds.width() / (float) Math.max(1, bounds.height());
            if (width / (float) height > aspect) {
                int cropped = Math.round(height * aspect);
                source.set(left, 0, left + cropped, height);
            } else {
                int cropped = Math.round(width / aspect);
                int top = (height - cropped) / 2;
                source.set(left, top, left + width, top + cropped);
            }
        }

        @Override
        public void draw(Canvas canvas) {
            canvas.drawBitmap(bitmap, source, getBounds(), paint);
        }

        @Override
        public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter filter) {
            paint.setColorFilter(filter);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.OPAQUE;
        }
    }
}
