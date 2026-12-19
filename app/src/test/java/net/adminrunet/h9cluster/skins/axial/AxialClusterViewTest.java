package net.adminrunet.h9cluster.skins.axial;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;

import net.adminrunet.h9cluster.ClusterState;
import net.adminrunet.h9cluster.GearSelector;
import net.adminrunet.h9cluster.R;
import net.adminrunet.h9cluster.skins.Readout;
import net.adminrunet.h9cluster.skins.SkinSettings;
import net.adminrunet.h9cluster.skins.SpeedDisplayMode;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.util.concurrent.atomic.AtomicLong;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class AxialClusterViewTest {
    private static final int W = 1920, H = 720;
    private final AtomicLong elapsed = new AtomicLong(60_000);

    private ClusterState sample(int speed, int rpm) {
        return new ClusterState(speed, rpm, 6, GearSelector.DRIVE, 92, 81f, 47, 418,
                28_642.25, 42.8f, 169.1f, 2.35f, 2.38f, 2.43f, 2.40f,
                1.2f, 14.8f, 77.7f, 13.8f, -12.5f, 42f,
                speed, speed, speed, speed, 214, 60_000, 60_000, 60_000, 60_000, 60_000, "SPORT");
    }

    private AxialClusterView view(boolean backdrop) {
        AxialClusterView view = new AxialClusterView(RuntimeEnvironment.getApplication(),
                SpeedDisplayMode.REAL, backdrop, () -> 1_798_000_000_000L, elapsed::get);
        view.layout(0, 0, W, H);
        return view;
    }

    private static int[] pixels(Bitmap b) {
        int[] p = new int[W * H];
        b.getPixels(p, 0, W, 0, 0, W, H);
        b.recycle();
        return p;
    }

    private static int[] template(String name) {
        String path = "docs/H9_Cluster_Neutral_Design_Template_1920x720/" + name;
        File f = new File(path);
        if (!f.isFile()) f = new File("../" + path);
        return pixels(BitmapFactory.decodeFile(f.getAbsolutePath()));
    }

    private static int[] draw(AxialClusterView v) {
        Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        return pixels(b);
    }

    @Test public void actualRendererPreservesMapAndReservedFactoryRegions() {
        int[] mask = template("06_lower_left_reserved_mask.png");
        int[] base = template("04_yandex_map_black_gradient_rgba.png");
        AxialClusterView bare = view(false), full = view(true);
        ClusterState[] states = {sample(-1, -1), sample(0, 790), sample(108, 2960), sample(240, 8000)};
        for (ClusterState s : states) {
            bare.setClusterState(s);
            full.setClusterState(s);
            elapsed.addAndGet(42);
            int[] fg = draw(bare), composite = draw(full);
            int count = 0;
            for (int i = 0; i < W * H; i++) {
                int x = i % W, y = i / W;
                boolean reserved = Color.red(mask[i]) > 0;
                if (reserved) count++;
                if (!reserved && !(y >= 80 && x >= 560 && x < 1360)) continue;
                if (Color.alpha(fg[i]) != 0 || Color.alpha(composite[i]) != Color.alpha(base[i])) {
                    fail("Geometry at " + x + "," + y);
                }
            }
            assertEquals(40651, count);
        }
    }

    @Test public void frontRotorsMoveIndependentlyAndDoNotMoveTheirHubs() {
        AxialClusterView v = view(false);
        v.setClusterState(sample(0, 810));
        int[] initial = draw(v);
        elapsed.addAndGet(95);
        int[] idle = draw(v);
        assertEquals(0, changed(initial, idle, 238, 66, 77));
        assertTrue(changed(initial, idle, 1682, 66, 77) > 400);
        v.setClusterState(sample(102, 3100));
        int[] moving = draw(v);
        elapsed.addAndGet(72);
        int[] next = draw(v);
        assertTrue(changed(moving, next, 238, 66, 77) > 400);
        // Reflected copper highlights change on the dark hub. Every white
        // digit pixel must remain fixed when the speed is held constant.
        int ink = 0;
        for (int y = 309; y < 356; y++) for (int x = 188; x < 288; x++) {
            int p = y * W + x;
            boolean white = Color.blue(moving[p]) > 160;
            if (white) ink++;
            assertEquals(white, Color.blue(next[p]) > 160);
        }
        assertTrue(ink > 250);
    }

    private static int changed(int[] a, int[] b, int cx, int start, int end) {
        int diff = 0;
        for (int y = -end; y <= end; y++) for (int x = -end; x <= end; x++) {
            int r2 = x * x + y * y, i = (337 + y) * W + cx + x;
            if (r2 >= start * start && r2 <= end * end && a[i] != b[i]) diff++;
        }
        return diff;
    }

    private static int changes(int[] a, int[] b, int x, int y, int w, int h) {
        int diff = 0;
        for (int j = y; j < y + h; j++) for (int i = x; i < x + w; i++) {
            int p = j * W + i;
            if (Math.abs(Color.green(a[p]) - Color.green(b[p])) > 14) diff++;
        }
        return diff;
    }

    @Test public void wheelPinionAndOppositeBearingShareTheRoadNotTheEngine() {
        AxialClusterView v = view(false);
        v.setClusterState(sample(0, 2800));
        int[] parked = draw(v);
        elapsed.addAndGet(90);
        int[] idle = draw(v);
        assertEquals(0, changes(parked, idle, 1361, 493, 558, 146));
        v.setClusterState(sample(86, 2800));
        int[] rolling = draw(v);
        elapsed.addAndGet(90);
        int[] next = draw(v);
        assertTrue(changes(rolling, next, 1363, 493, 33, 146) > 160);
        assertTrue(changes(rolling, next, 1840, 501, 44, 128) > 1100);
        for (int i = 0; i < 4; i++) {
            int x = 1497 + i * 91;
            assertTrue(changes(rolling, next, x - 35, 571, 70, 12) > 75);
            assertTrue(changes(rolling, next, x - 35, 615, 70, 20) > 60);
        }
    }

    @Test public void hiddenReadoutsStopTheirOwnDrumsButKeepTheTurbinesMoving() {
        SkinSettings.Builder settings = SkinSettings.builder();
        for (Readout item : Readout.values()) settings.putBoolean(item.key, false);
        AxialClusterView v = new AxialClusterView(RuntimeEnvironment.getApplication(),
                SpeedDisplayMode.REAL, false, () -> 1_798_000_000_000L, elapsed::get, settings.build());
        v.layout(0, 0, W, H);
        v.setClusterState(sample(92, 2500));
        int[] first = draw(v);
        elapsed.addAndGet(98);
        int[] next = draw(v);
        assertEquals(0, changes(first, next, 0, 0, 620, 92));
        assertEquals(0, changes(first, next, 1290, 0, 630, 92));
        assertEquals(0, changes(first, next, 0, 493, 554, 227));
        assertEquals(0, changes(first, next, 1360, 493, 560, 227));
        assertTrue(changes(first, next, 110, 211, 256, 256) > 100);
        assertTrue(changes(first, next, 1554, 211, 256, 256) > 100);
    }

    @Test public void drumAtlasAnimatesEveryBankAndKeepsTheDigitsFixed() {
        AxialClusterView v = view(false);
        v.setClusterState(sample(92, 2500));
        int[] a = draw(v);
        elapsed.addAndGet(98);
        int[] b = draw(v);
        int[][] windows = {{160, 1, 24, 90}, {345, 3, 39, 84}, {400, 18, 213, 30},
                {890, 1, 16, 75}, {1542, 1, 42, 87}, {1665, 2, 21, 86}, {1780, 3, 20, 86},
                {35, 495, 40, 62}, {25, 571, 50, 66}, {210, 568, 40, 68}, {0, 647, 20, 70},
                {160, 650, 27, 65}, {337, 650, 22, 65}, {516, 650, 38, 65},
                {1366, 650, 17, 64}, {1688, 650, 15, 65}, {1902, 650, 18, 66}};
        for (int[] rect : windows) {
            assertTrue("Static assembly at " + rect[0] + "," + rect[1],
                    changes(a, b, rect[0], rect[1], rect[2], rect[3]) > 25);
        }
        // Full-intensity white glyphs are always painted above the moving reflection.
        int ink = 0;
        for (int y = 538; y < 564; y++) for (int x = 1465; x < 1529; x++) {
            int p = y * W + x;
            if (a[p] != AxialType.PAPER) continue;
            assertEquals(a[p], b[p]);
            ink++;
        }
        assertTrue(ink > 120);
    }

    @Test public void speedModeConsumptionAndStaleOrMissingReadingsAreIndependent() {
        AxialInstruments values = new AxialInstruments(SpeedDisplayMode.FACTORY_PLUS_5_KPH, new AxialDrive());
        values.accept(sample(1, 810), 60_000);
        assertEquals(R.string.unit_l_per_hour, values.consumptionUnit);
        values.accept(sample(100, 2900), 60_100);
        assertEquals("105", values.speed);
        assertEquals("14.8", values.average);
        assertEquals("6", values.gear);
        assertEquals(R.string.unit_l_per_100km, values.consumptionUnit);
        values.tick(75_000);
        assertEquals("81", values.oil);
        values.tick(75_001);
        assertEquals("—", values.oil);
        values.accept(sample(-1, -1), 76_000);
        assertEquals("—", values.speed);
        assertEquals("—", values.rpm);
        values.accept(ClusterState.empty(), 76_100);
        assertEquals("0", values.speed);
        assertEquals("0", values.rpm);
        assertEquals("", values.gear);
    }
}
