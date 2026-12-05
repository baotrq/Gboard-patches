package dev.jason.gboardpatches.extension.frostedglass;

import static org.junit.Assert.*;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.ConscryptMode;
import org.robolectric.annotation.GraphicsMode;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, manifest = Config.NONE)
@ConscryptMode(ConscryptMode.Mode.OFF)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class GboardFrostedGlassIconBackingTest {
    @Test public void lightIconGetsDarkBackingAndRestores() throws Exception {
        assertBacking(Color.WHITE, Color.BLACK);
    }

    @Test public void darkIconGetsLightBacking() throws Exception {
        assertBacking(Color.BLACK, Color.WHITE);
    }

    private static void assertBacking(int iconColor, int expected) throws Exception {
        try (GboardFrostedGlassKeyOpacityTest.Fixture f =
                new GboardFrostedGlassKeyOpacityTest.Fixture()) {
            Drawable stock = new ColorDrawable(Color.TRANSPARENT);
            FrameLayout slot = slot(f, stock);
            ImageView icon = icon(f, slot, iconColor);

            f.keys(77);
            f.apply();
            f.apply();
            assertTrue(slot.getBackground() instanceof GboardFrostedGlassIconBacking);
            assertSame(slot.getBackground(), stock.getCallback());
            int pixel = render(slot.getBackground()).getPixel(50, 50);
            assertEquals(140, Color.alpha(pixel));
            assertEquals(expected & 0xffffff, pixel & 0xffffff);

            icon.setVisibility(View.GONE);
            f.apply();
            assertEquals(0, Color.alpha(render(slot.getBackground()).getPixel(50, 50)));

            f.restore();
            assertSame(stock, slot.getBackground());
        }
    }

    @Test public void backingMatchesTheMicCircleAndFollowsKeyTransparency() throws Exception {
        try (GboardFrostedGlassKeyOpacityTest.Fixture f =
                new GboardFrostedGlassKeyOpacityTest.Fixture()) {
            GradientDrawable oval = new GradientDrawable();
            oval.setShape(GradientDrawable.OVAL);
            oval.setColor(Color.BLUE);
            FrameLayout mic = slot(f, oval);
            mic.setTag(".background-icon.for-mic");
            FrameLayout slot = slot(f, null);
            icon(f, slot, Color.WHITE);
            f.root.layout(0, 0, 200, 200);
            mic.layout(0, 0, 100, 100);
            slot.layout(100, 0, 200, 100);
            f.window.setContentView(f.root);
            f.root.layout(0, 0, 200, 200);
            mic.layout(0, 0, 100, 100);
            slot.layout(100, 0, 200, 100);
            slot.getChildAt(0).layout(30, 30, 70, 70);

            for (int alpha : new int[]{77, 120}) {
                f.keys(alpha);
                f.apply();
                int pixel = render(slot.getBackground()).getPixel(50, 50);
                assertEquals(alpha, Color.alpha(pixel), 2); // premultiplied rounding
                assertEquals(Color.BLUE & 0xffffff, pixel & 0xffffff);
            }
        }
    }

    @Test public void surfacesAreNeverWrapped() throws Exception {
        try (GboardFrostedGlassKeyOpacityTest.Fixture f =
                new GboardFrostedGlassKeyOpacityTest.Fixture()) {
            Drawable surface = f.root.getBackground();
            f.image(".icon.for-access-point-icon.non-linear-scale", Color.WHITE);
            f.apply();
            assertSame(surface, f.root.getBackground());
        }
    }

    private static FrameLayout slot(GboardFrostedGlassKeyOpacityTest.Fixture f, Drawable stock) {
        FrameLayout slot = new FrameLayout(f.activity.get());
        slot.setBackground(stock);
        f.root.addView(slot);
        slot.layout(0, 0, 100, 100);
        return slot;
    }

    private static ImageView icon(GboardFrostedGlassKeyOpacityTest.Fixture f,
            FrameLayout slot, int color) {
        ImageView icon = new ImageView(f.activity.get());
        icon.setTag(".icon.for-access-point-icon.non-linear-scale");
        icon.setImageDrawable(new ColorDrawable(color));
        slot.addView(icon);
        icon.layout(30, 30, 70, 70);
        return icon;
    }

    private static Bitmap render(Drawable drawable) {
        Bitmap bitmap = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888);
        drawable.setBounds(0, 0, 100, 100);
        drawable.draw(new Canvas(bitmap));
        return bitmap;
    }
}
