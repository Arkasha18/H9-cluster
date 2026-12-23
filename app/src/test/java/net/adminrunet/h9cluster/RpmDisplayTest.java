package net.adminrunet.h9cluster;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;

import net.adminrunet.h9cluster.skins.SkinRegistry;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowSystemClock;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class RpmDisplayTest {
    @Test
    public void everySkinSwitchesDigitsAndUnitsWithoutAnotherSample() throws IOException {
        int checked = 0;
        for (SkinRegistry.Definition skin : SkinRegistry.getDefinitions()) {
            if (!skin.hasRenderer()) continue;
            View view = SkinRegistry.createRenderer(RuntimeEnvironment.getApplication(), skin.id);
            view.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY));
            view.layout(0, 0, 1920, 720);
            ClusterRenderer renderer = (ClusterRenderer) view;
            // 1250 rpm distinguishes truncation (1.2) from both 1.25 and rounding to 1.3.
            ClusterState telemetry = new DemoScenario().snapshot(1800, SystemClock.elapsedRealtime());
            renderer.setClusterState(telemetry);
            render(view, null);
            ShadowSystemClock.advanceBy(Duration.ofSeconds(2));
            List<String> full = render(view, skin.id + "-full");
            renderer.setRpmInThousands(true);
            List<String> compact = render(view, skin.id + "-thousands");
            renderer.setRpmInThousands(false);
            List<String> reset = render(view, null);
            boolean simple = SkinRegistry.SIMPLE.equals(skin.id);
            for (List<String> original : Arrays.asList(full, reset)) {
                assertTrue(skin.id + " " + original, original.contains(simple ? "6000" : "1250"));
                assertTrue(skin.id, original.contains(view.getContext().getString(R.string.unit_rpm)));
                assertFalse(skin.id, hasMultiplier(original));
            }
            assertTrue(skin.id + " " + compact, compact.contains(simple ? "6" : "1.2"));
            assertFalse(skin.id, compact.contains("1.25"));
            assertTrue(skin.id + " " + compact,
                    compact.contains(view.getContext().getString(R.string.unit_rpm_thousands)));
            assertFalse(skin.id, compact.contains(view.getContext().getString(R.string.unit_rpm)));
            assertFalse(skin.id, compact.contains(simple ? "6000" : "1250"));
            if (!SkinRegistry.CLASSIC.equals(skin.id) && !SkinRegistry.SPORT.equals(skin.id)
                    && !SkinRegistry.ION_AURORA.equals(skin.id)) {
                assertTrue(skin.id, full.contains("6000"));
                assertFalse(skin.id, compact.contains("6000"));
                assertTrue(skin.id, compact.contains("6"));
            }
            if (SkinRegistry.ION_AURORA.equals(skin.id)) {
                assertEquals(2, Collections.frequency(full, "1250"));
                assertEquals(2, Collections.frequency(compact, "1.2"));
            }
            assertEquals(1250, telemetry.rpm);
            checked++;
        }
        assertEquals(11, checked);
    }

    private static boolean hasMultiplier(List<String> labels) {
        for (String text : labels) {
            if (text.contains("×1000") || text.contains("x1000") || text.contains("X1000")) {
                return true;
            }
        }
        return false;
    }

    private static List<String> render(View view, String name) throws IOException {
        List<String> labels = new ArrayList<>();
        Bitmap frame = Bitmap.createBitmap(1920, 720, Bitmap.Config.ARGB_8888);
        try {
            view.draw(new Canvas(frame) {
                @Override
                public void drawText(String text, float x, float y, Paint paint) {
                    // ION AURORA draws glow strokes around each of its two readings.
                    if (paint.getAlpha() != 0 && paint.getStyle() != Paint.Style.STROKE) {
                        labels.add(text);
                    }
                    super.drawText(text, x, y, paint);
                }
            });
            // These two old captions are pixels in the artwork, invisible to drawText.
            // At 1250 rpm both needles are clear of the sampled areas.
            if ((SkinRegistry.CLASSIC + "-full").equals(name)) {
                assertNoBakedCaption(frame, 1672, 480, 1789, 496);
            } else if ((SkinRegistry.SPORT + "-full").equals(name)) {
                assertNoBakedCaption(frame, 1348, 199, 1458, 220);
            }
            String directory = System.getenv("H9_RPM_FRAMES");
            if (name != null && directory != null) {
                try (FileOutputStream stream = new FileOutputStream(new File(directory, name + ".png"))) {
                    assertTrue(frame.compress(Bitmap.CompressFormat.PNG, 100, stream));
                }
            }
            return labels;
        } finally {
            frame.recycle();
        }
    }

    private static void assertNoBakedCaption(Bitmap frame, int left, int top, int right, int bottom) {
        for (int y = top; y < bottom; y++) {
            for (int x = left; x < right; x++) {
                int pixel = frame.getPixel(x, y);
                int white = Math.min(Color.red(pixel), Math.min(Color.green(pixel), Color.blue(pixel)));
                assertTrue("Unexpected lettering near " + x + "," + y,
                        white * Color.alpha(pixel) / 255 < 70);
            }
        }
    }
}
