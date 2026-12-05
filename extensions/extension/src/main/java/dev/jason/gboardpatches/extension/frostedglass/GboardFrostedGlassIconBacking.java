package dev.jason.gboardpatches.extension.frostedglass;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.view.View;
import android.widget.ImageView;

import java.lang.ref.WeakReference;

/**
 * A round backing behind one toolbar icon, drawn under the slot's own background so ripples and
 * highlights stay on top. It takes the mic circle's shade so the toolbar matches; without one,
 * its shade is the opposite of the icon's.
 */
final class GboardFrostedGlassIconBacking extends LayerDrawable {
    private static final int BACKING_ALPHA = 140;
    private static final float DIAMETER_DP = 34f;

    private final Circle circle;
    private final Drawable original;
    private final WeakReference<View> host;

    private GboardFrostedGlassIconBacking(Circle circle, Drawable original, View host) {
        super(original == null ? new Drawable[]{circle} : new Drawable[]{circle, original});
        this.circle = circle;
        this.original = original;
        this.host = new WeakReference<>(host);
    }

    static GboardFrostedGlassIconBacking install(View host, ImageView icon) {
        Drawable original = host.getBackground();
        // Detach first: replacing a background clears its callback, which the layer needs.
        host.setBackground(null);
        GboardFrostedGlassIconBacking backing = new GboardFrostedGlassIconBacking(
                new Circle(icon, DIAMETER_DP * host.getResources().getDisplayMetrics().density),
                original, host);
        host.setBackground(backing);
        return backing;
    }

    Drawable original() {
        return original;
    }

    /** False once stock replaced the slot background or moved the icon elsewhere. */
    boolean isInstalled() {
        View view = host.get();
        ImageView icon = circle.icon.get();
        return view != null && icon != null && icon.getParent() == view
                && view.getBackground() == this;
    }

    void remove() {
        View view = host.get();
        if (view != null && view.getBackground() == this) view.setBackground(original);
    }

    /** Redraws only when the icon appeared, moved or changed its image. */
    void refresh(int micShade) {
        if (circle.update(micShade)) circle.invalidateSelf();
    }

    private static final class Circle extends Drawable {
        final WeakReference<ImageView> icon;
        private final float diameter;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private WeakReference<Drawable> sampled = new WeakReference<>(null);
        private int color = Color.TRANSPARENT;
        private int contrast = Color.TRANSPARENT;
        private float centerX;
        private float centerY;
        private float radius;

        Circle(ImageView icon, float diameter) {
            this.icon = new WeakReference<>(icon);
            this.diameter = diameter;
        }

        boolean update(int micShade) {
            ImageView view = icon.get();
            float x = 0, y = 0, r = 0;
            int shade = color;
            if (view != null && view.getVisibility() == View.VISIBLE
                    && view.getDrawable() != null && view.getWidth() > 0 && view.getHeight() > 0
                    && view.getParent() instanceof View parent) {
                if (Color.alpha(micShade) != 0) {
                    shade = micShade;
                } else {
                    if (sampled.get() != view.getDrawable()) {
                        contrast = backingColor(view);
                        sampled = new WeakReference<>(view.getDrawable());
                    }
                    shade = contrast;
                }
                x = view.getLeft() + view.getWidth() / 2f;
                y = view.getTop() + view.getHeight() / 2f;
                r = Math.min(diameter, Math.min(parent.getWidth(), parent.getHeight())) / 2f;
            }
            if (x == centerX && y == centerY && r == radius && shade == color) return false;
            centerX = x;
            centerY = y;
            radius = r;
            color = shade;
            return true;
        }

        private static int backingColor(ImageView view) {
            Bitmap bitmap = Bitmap.createBitmap(view.getWidth(), view.getHeight(),
                    Bitmap.Config.ARGB_8888);
            try {
                view.draw(new Canvas(bitmap));
                int[] pixels = new int[bitmap.getWidth() * bitmap.getHeight()];
                bitmap.getPixels(pixels, 0, bitmap.getWidth(), 0, 0,
                        bitmap.getWidth(), bitmap.getHeight());
                float luminance = 0;
                int count = 0;
                for (int pixel : pixels) {
                    if (Color.alpha(pixel) < 128) continue;
                    luminance += Color.luminance(pixel);
                    count++;
                }
                if (count == 0) return Color.TRANSPARENT;
                int base = luminance / count >= 0.35f ? Color.BLACK : Color.WHITE;
                return (base & 0x00ffffff) | (BACKING_ALPHA << 24);
            } finally {
                bitmap.recycle();
            }
        }

        @Override public void draw(Canvas canvas) {
            if (radius <= 0 || Color.alpha(color) == 0) return;
            paint.setColor(color);
            canvas.drawCircle(centerX, centerY, radius, paint);
        }

        // Owned by Frosted Glass: theme alpha and tint changes must not reach the backing.
        @Override public void setAlpha(int alpha) {
        }

        @Override public void setColorFilter(android.graphics.ColorFilter filter) {
        }

        @Override public void setTintList(android.content.res.ColorStateList tint) {
        }

        @Override public int getOpacity() {
            return android.graphics.PixelFormat.TRANSLUCENT;
        }
    }
}
