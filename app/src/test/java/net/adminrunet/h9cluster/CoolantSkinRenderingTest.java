package net.adminrunet.h9cluster;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PointF;
import android.view.View;

import net.adminrunet.h9cluster.skins.CoolantReadout;
import net.adminrunet.h9cluster.skins.SkinRegistry;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowSystemClock;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, qualifiers = "ru-rRU")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class CoolantSkinRenderingTest {
    @Test public void allSkinsDrawColdAndHotReadingsAndRecoverFromMissingData() {
        Bitmap frame = Bitmap.createBitmap(1920, 720, Bitmap.Config.ARGB_8888);
        try {
            RecordingCanvas canvas = new RecordingCanvas(frame);
            int checked = 0;
            for (SkinRegistry.Definition skin : SkinRegistry.getDefinitions()) {
                if (!skin.hasRenderer()) continue;
                View view = SkinRegistry.createRenderer(RuntimeEnvironment.getApplication(), skin.id);
                view.layout(0, 0, 1920, 720);
                canvas.draw(view, ClusterState.empty());
                canvas.draw(view, sample(-37));
                boolean unit = SkinRegistry.SIMPLE.equals(skin.id)
                        || SkinRegistry.ION_AURORA.equals(skin.id)
                        || SkinRegistry.SCULPTED_TITANIUM.equals(skin.id);
                String suffix = unit ? " °C" : "";
                int index = canvas.labels.indexOf("-37" + suffix);
                assertTrue(skin.id + " missing cold reading " + canvas.labels, index >= 0);
                PointF position = canvas.positions.get(index);
                for (int celsius : new int[] {0, 39, 137, ClusterState.COOLANT_UNKNOWN, -12}) {
                    canvas.draw(view, sample(celsius));
                    String expected = celsius == ClusterState.COOLANT_UNKNOWN ? "—" : celsius + suffix;
                    assertTrue(skin.id + " expected " + expected + " in " + canvas.labels,
                            canvas.containsAt(expected, position));
                }
                checked++;
            }
            assertEquals(11, checked);
        } finally {
            frame.recycle();
        }
    }

    @Test public void gaugeStaysOnItsScaleAndNeverAnimatesFromAnErrorCode() {
        assertTrue(Float.isNaN(CoolantReadout.scaleFraction(ClusterState.COOLANT_UNKNOWN)));
        assertEquals(0f, CoolantReadout.scaleFraction(-37), 0f);
        assertEquals(.5f, CoolantReadout.scaleFraction(85), 0f);
        assertEquals(1f, CoolantReadout.scaleFraction(137), 0f);
        float missing = CoolantReadout.smooth(86f, ClusterState.COOLANT_UNKNOWN, .1f);
        assertTrue(Float.isNaN(missing));
        assertEquals(-17f, CoolantReadout.smooth(missing, -17, .1f), 0f);
    }

    private static ClusterState sample(int celsius) {
        return new ClusterState(0, 850, 0, GearSelector.PARK, celsius, 17f, 47f, 421,
                28642, 42.3f, 167.8f, 2.35f, 2.37f, 2.42f, 2.40f,
                1.2f, 14.8f, 15.3f, 13.8f, -16f, 0f, 0f, 0f, 0f, 0f, 31f,
                0L, 0L, 0L, 0L, 0L, "ECO");
    }

    private static final class RecordingCanvas extends Canvas {
        final List<String> labels = new ArrayList<>();
        final List<PointF> positions = new ArrayList<>();

        RecordingCanvas(Bitmap bitmap) {
            super(bitmap);
        }

        void draw(View view, ClusterState state) {
            ((ClusterRenderer) view).setClusterState(state);
            ShadowSystemClock.advanceBy(Duration.ofMillis(1200));
            labels.clear();
            positions.clear();
            view.draw(this);
        }

        @Override public void drawText(String text, float x, float y, Paint paint) {
            if (paint.getAlpha() > 0) {
                labels.add(text);
                positions.add(new PointF(x, y));
            }
            super.drawText(text, x, y, paint);
        }

        boolean containsAt(String text, PointF expected) {
            for (int i = 0; i < labels.size(); i++) {
                PointF at = positions.get(i);
                // Graphite recenters the dash when it hides the unit.
                if (labels.get(i).equals(text) && Math.abs(at.x - expected.x) < 30f
                        && Math.abs(at.y - expected.y) < 3f) return true;
            }
            return false;
        }
    }
}
