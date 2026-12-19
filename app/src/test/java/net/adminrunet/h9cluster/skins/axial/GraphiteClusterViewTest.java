package net.adminrunet.h9cluster.skins.axial;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;

import net.adminrunet.h9cluster.ClusterState;
import net.adminrunet.h9cluster.GearSelector;
import net.adminrunet.h9cluster.skins.Readout;
import net.adminrunet.h9cluster.skins.SkinRegistry;
import net.adminrunet.h9cluster.skins.SkinSettings;
import net.adminrunet.h9cluster.skins.SpeedDisplayMode;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicLong;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, qualifiers = "ru-rRU")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class GraphiteClusterViewTest {
    private static final int W = 1920, H = 720;
    private static final String TEMPLATE = "docs/H9_Cluster_Neutral_Design_Template_1920x720/";
    private final AtomicLong elapsed = new AtomicLong(60_000);

    private static ClusterState sample(int speed, int rpm) {
        return new ClusterState(speed, rpm, speed > 0 ? 5 : 0,
                speed > 0 ? GearSelector.DRIVE : GearSelector.PARK,
                93, 50, 45, 314, 10_910, 13.1f, 890.2f,
                2.50f, 2.48f, 2.37f, 2.43f, 1.2f, 14.4f, 15f, 14.7f, -2f, -13,
                speed, speed, speed, speed, 1, 60_000, 60_000, 60_000, 60_000, 60_000, "SNOW");
    }

    private static SkinSettings settings(boolean value) {
        SkinSettings.Builder builder = SkinSettings.builder();
        for (Readout item : Readout.values()) builder.putBoolean(item.key, value);
        return builder.build();
    }

    private GraphiteClusterView view(boolean gradient, SkinSettings settings) {
        GraphiteClusterView v = new GraphiteClusterView(RuntimeEnvironment.getApplication(),
                settings, SpeedDisplayMode.REAL, gradient, () -> 1_798_000_000_000L, elapsed::get);
        v.layout(0, 0, W, H);
        return v;
    }

    private static Bitmap draw(GraphiteClusterView view) {
        Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(b));
        return b;
    }

    private static int[] pixels(Bitmap b) {
        int[] p = new int[W * H];
        b.getPixels(p, 0, W, 0, 0, W, H);
        b.recycle();
        return p;
    }

    private static Bitmap read(String path) {
        File f = new File(path);
        if (!f.isFile()) f = new File("../" + path);
        return BitmapFactory.decodeFile(f.getAbsolutePath());
    }

    private static int changed(int[] a, int[] b, int cx, int inner, int outer) {
        int count = 0;
        for (int y = -outer; y <= outer; y++) for (int x = -outer; x <= outer; x++) {
            int r2 = x * x + y * y;
            int p = (330 + y) * W + cx + x;
            if (r2 >= inner * inner && r2 <= outer * outer && a[p] != b[p]) count++;
        }
        return count;
    }

    @Test public void parkingThrottleAffectsOnlyTheEngineEvenWhenTheDisplayUsesThousands() {
        GraphiteMotion motion = new GraphiteMotion();
        AxialInstruments data = new AxialInstruments(SpeedDisplayMode.REAL, motion);
        data.accept(sample(0, 750), 60_000);
        float start = motion.road.degrees;
        assertEquals(6, motion.engine.rpm, .1f);
        data.accept(sample(0, 3200), 60_020);
        for (long t = 60_040; t <= 61_200; t += 20) data.tick(t);
        assertEquals(40.39f, motion.engine.rpm, .05f);
        assertEquals("3200", data.rpm);
        data.setRpmMode(net.adminrunet.h9cluster.skins.RpmDisplayMode.THOUSANDS);
        assertEquals("3.2", data.rpm);
        data.accept(sample(0, 750), 61_220);
        assertTrue(motion.engine.rpm > 30);
        for (long t = 61_240; t <= 63_200; t += 20) data.tick(t);
        assertEquals(6, motion.engine.rpm, .1f);
        assertEquals(start, motion.road.degrees, 0);
        data.accept(sample(90, 1840), 63_220);
        for (long t = 63_240; t <= 64_500; t += 20) data.tick(t);
        assertEquals(37.65f, motion.road.rpm, .1f);
        assertEquals(20.98f, motion.engine.rpm, .1f);
        data.accept(sample(90, 0), 64_520);
        assertEquals(0, motion.engine.rpm, 0);
        assertTrue(motion.road.rpm > 37);
        data.accept(sample(-1, -1), 64_540);
        assertFalse(data.tick(64_560));
        assertEquals("—", data.speed);
        assertEquals("—", data.rpm);
    }

    @Test public void bladeAnglesDoNotDependOnBusOrFrameFrequency() {
        GraphiteMotion a = new GraphiteMotion(), b = new GraphiteMotion();
        for (int rpm : new int[]{750, 3200, 750, 5200, 1800}) {
            a.accept(sample(90, rpm));
            b.accept(sample(90, rpm));
            for (int i = 0; i < 50; i++) a.animate(.02f, true, 0, 0);
            for (int i = 0; i < 20; i++) b.animate(.05f, true, 0, 0);
            assertEquals(a.road.degrees, b.road.degrees, .005f);
            assertEquals(a.engine.degrees, b.engine.degrees, .005f);
        }
    }

    @Test public void realCanvasHasMovingBladesButStationaryNumerals() {
        GraphiteClusterView v = view(false, SkinSettings.empty());
        v.setClusterState(sample(0, 750));
        int[] a = pixels(draw(v));
        elapsed.addAndGet(90);
        int[] b = pixels(draw(v));
        assertEquals(0, changed(a, b, 233, 0, 157));
        assertTrue(changed(a, b, 1687, 86, 116) > 4000);
        assertEquals(0, changed(a, b, 1687, 0, 79));
        v.setClusterState(sample(0, 3200));
        for (int i = 0; i < 20; i++) {
            elapsed.addAndGet(60);
            v.setClusterState(sample(0, 3200));
        }
        int[] throttle = pixels(draw(v));
        assertEquals(0, changed(a, throttle, 233, 0, 157));
        assertTrue(changed(b, throttle, 1687, 0, 79) > 300);
        v.setClusterState(sample(90, 3200));
        elapsed.addAndGet(70);
        int[] c = pixels(draw(v));
        elapsed.addAndGet(70);
        int[] d = pixels(draw(v));
        for (int x : new int[]{233, 1687}) {
            assertTrue(changed(c, d, x, 86, 116) > 4000);
            assertEquals(0, changed(c, d, x, 0, 79));
        }
    }

    @Test public void nativeForegroundLeavesFactoryIconsAndMapClear() {
        int[] mask = pixels(read(TEMPLATE + "06_lower_left_reserved_mask.png"));
        int[] base = pixels(read(TEMPLATE + "04_yandex_map_black_gradient_rgba.png"));
        SkinSettings all = settings(true);
        GraphiteClusterView bare = view(false, all), full = view(true, all);
        for (int speed : new int[]{-1, 0, 90, 211, 215, 240}) {
            ClusterState s = sample(speed, speed < 0 ? -1 : speed == 0 ? 750 : 8000);
            elapsed.addAndGet(95);
            bare.setClusterState(s);
            full.setClusterState(s);
            int[] fg = pixels(draw(bare)), actual = pixels(draw(full));
            int count = 0;
            for (int p = 0; p < W * H; p++) {
                int x = p % W, y = p / W;
                boolean reserved = Color.red(mask[p]) != 0;
                if (reserved) count++;
                if (reserved || (y >= 80 && x >= 672 && x < 1280)) {
                    if (Color.alpha(fg[p]) != 0 || Color.alpha(actual[p]) != Color.alpha(base[p])) {
                        fail("Overlay intrusion at " + x + "," + y + " speed=" + speed);
                    }
                }
            }
            assertEquals(40651, count);
        }
    }

    @Test public void showAllAndHideAllRetainOnlyTheRequestedMeasurements() {
        SkinSettings defaults = SkinRegistry.getDefinition(SkinRegistry.AXIAL_GRAPHITE).getDefaultSettings();
        GraphiteClusterView bare = view(false, settings(false));
        GraphiteClusterView normal = view(false, defaults);
        GraphiteClusterView all = view(false, settings(true));
        for (GraphiteClusterView v : new GraphiteClusterView[]{bare, normal, all}) {
            v.setClusterState(sample(0, 750));
        }
        int[] minimal = pixels(draw(bare)), usual = pixels(draw(normal)), detailed = pixels(draw(all));
        assertTrue(white(usual, 88, 42, 133, 77) > 80);
        assertEquals(0, white(minimal, 0, 0, 1920, 95));
        assertEquals(0, white(minimal, 0, 496, 1920, 720));
        assertTrue(white(minimal, 160, 280, 306, 380) > 500);
        assertTrue(white(minimal, 1614, 280, 1760, 380) > 500);
        // In single-row mode the FL/FR/RL/RR captions stop at y=607. In
        // detailed mode this band contains the bottom strokes of all four speeds.
        for (int i = 0; i < 4; i++) {
            int x = 1439 + 111 * i;
            assertEquals(0, white(usual, x - 45, 608, x + 45, 620));
            assertTrue(white(detailed, x - 45, 608, x + 45, 620) > 35);
        }
        assertTrue(white(detailed, 1760, 677, 1890, 707) > 35);
    }

    private static int white(int[] pixels, int x, int y, int endX, int endY) {
        int count = 0;
        for (int j = y; j < endY; j++) for (int i = x; i < endX; i++) {
            int pixel = pixels[j * W + i];
            if (Color.alpha(pixel) > 200 && Color.red(pixel) > 156) count++;
        }
        return count;
    }

    @Test public void exportNativeReviewFramesWhenRequested() throws IOException {
        String dir = System.getenv("H9_GRAPHITE_FRAMES");
        if (dir == null) return;
        for (String name : new String[]{"park", "full", "drive", "thousands", "overlay"}) {
            boolean detailed = name.equals("full") || name.equals("overlay");
            boolean road = name.equals("drive") || name.equals("thousands");
            GraphiteClusterView view = view(true, detailed ? settings(true) : SkinSettings.empty());
            view.setClusterState(road ? sample(90, 1840) : sample(0, 750));
            view.setRpmInThousands(name.equals("thousands"));
            Bitmap b = draw(view);
            if (name.equals("overlay")) {
                Bitmap fields = read(TEMPLATE + "05_system_fields_overlay.png");
                new Canvas(b).drawBitmap(fields, 0, 0, null);
                fields.recycle();
            }
            try (FileOutputStream stream = new FileOutputStream(new File(dir, name + ".png"))) {
                assertTrue(b.compress(Bitmap.CompressFormat.PNG, 100, stream));
            }
            b.recycle();
        }
    }
}
