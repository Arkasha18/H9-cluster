package net.adminrunet.h9cluster.skins.tourbillon;

import static org.junit.Assert.*;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;

import net.adminrunet.h9cluster.ClusterState;
import net.adminrunet.h9cluster.GearSelector;
import net.adminrunet.h9cluster.R;
import net.adminrunet.h9cluster.skins.instruments.ReflectionSettings;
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
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, qualifiers = "ru-rRU")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class TourbillonClusterViewTest {
    private static final int W = 1920, H = 720;
    private final AtomicLong elapsed = new AtomicLong(60_000);
    private final Context context = RuntimeEnvironment.getApplication();

    private static ClusterState sample(int speed, int rpm) {
        return new ClusterState(speed, rpm, 4, speed == 0 ? GearSelector.PARK : GearSelector.DRIVE,
                91, 78, 46, 412, 32648, 36.6f, 247.9f, 2.34f, 2.39f, 2.37f, 2.41f,
                19.4f, 12.3f, 16f, 14.2f, -6, 2, speed, speed, speed, speed, 276,
                60_000, 60_000, 60_000, 60_000, 60_000, "SPORT");
    }

    private TourbillonClusterView view(boolean map, SkinSettings options) {
        TourbillonClusterView view = new TourbillonClusterView(context, options, SpeedDisplayMode.REAL,
                map, () -> 1_798_562_880_000L, elapsed::get);
        view.layout(0, 0, W, H);
        return view;
    }

    private static Bitmap read(String path) {
        File file = new File(path);
        if (!file.isFile()) file = new File("../" + path);
        Bitmap bitmap = BitmapFactory.decodeFile(file.getAbsolutePath());
        assertNotNull(path, bitmap);
        return bitmap;
    }

    private static int[] pixels(Bitmap b) {
        int[] pixels = new int[W * H];
        b.getPixels(pixels, 0, W, 0, 0, W, H);
        b.recycle();
        return pixels;
    }

    private static Bitmap frame(View v) {
        Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        return b;
    }

    private static int changed(int[] a, int[] b, int l, int t, int r, int bottom) {
        int result = 0;
        for (int y = t; y < bottom; y++) {
            for (int x = l; x < r; x++) if (a[y * W + x] != b[y * W + x]) result++;
        }
        return result;
    }

    @Test public void foregroundNeverCoversCalibratedMapOrLowerLeftHoles() {
        String prefix = "docs/H9_Cluster_Neutral_Design_Template_1920x720/";
        int[] mask = pixels(read(prefix + "06_lower_left_reserved_mask.png"));
        int[] base = pixels(read(prefix + "04_yandex_map_black_gradient_rgba.png"));
        TourbillonClusterView bare = view(false, SkinSettings.empty()), full = view(true, SkinSettings.empty());
        for (int speed : new int[]{-1, 0, 50, 107, 174, 220}) {
            ClusterState s = sample(speed, speed < 0 ? -1 : Math.round(speed * 8000f / 220));
            bare.setClusterState(s);
            full.setClusterState(s);
            elapsed.addAndGet(1200);
            int[] fg = pixels(frame(bare)), actual = pixels(frame(full));
            int count = 0;
            for (int i = 0; i < mask.length; i++) {
                int x = i % W, y = i / W;
                boolean reserved = Color.red(mask[i]) != 0;
                if (reserved) count++;
                if (reserved || (x >= 672 && x < 1160 && y >= 80)) {
                    if (Color.alpha(fg[i]) != 0 || actual[i] != base[i]) {
                        fail("Foreground at " + x + ", " + y + " for speed " + speed);
                    }
                }
            }
            assertEquals(40651, count);
        }
    }

    private static void export(String name, Bitmap frame) throws IOException {
        String location = System.getenv("TOURBILLON_FRAMES");
        if (location == null) return;
        File dir = new File(location);
        assertTrue(dir.isDirectory() || dir.mkdirs());
        try (FileOutputStream os = new FileOutputStream(new File(dir, name + ".png"))) {
            assertTrue(frame.compress(Bitmap.CompressFormat.PNG, 100, os));
        }
    }

    @Test public void nativeGaugesSupportSeparateReadoutsAndGear() throws IOException {
        for (int mask = 0; mask < 4; mask++) {
            boolean pressure = (mask & 1) != 0, wheel = (mask & 2) != 0;
            SkinSettings.Builder options = SkinSettings.builder();
            if (mask == 0) for (Readout item : Readout.values()) options.putBoolean(item.key, false);
            options.putBoolean(Readout.WHEELS.key, wheel).putBoolean(Readout.PRESSURE.key, pressure);
            TourbillonClusterView v = view(true, options.build());
            v.setClusterState(sample(108, 4160));
            v.setRpmInThousands(mask == 1);
            v.setGearNumberVisible(mask != 0);
            Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
            List<String> labels = new ArrayList<>();
            v.draw(new Canvas(b) {
                @Override public void drawText(String s, float x, float y, Paint p) {
                    if (x == 1000 && y == 63) labels.add("gear:" + s);
                    labels.add(s);
                    super.drawText(s, x, y, p);
                }
            });
            assertEquals(pressure, labels.contains("2.39"));
            assertEquals(wheel, labels.contains("108.0"));
            assertEquals(mask != 0, labels.contains("gear:4"));
            assertTrue(labels.contains("108"));
            assertTrue(labels.contains(mask == 1 ? "4.1" : "4160"));
            assertEquals(mask > 0, labels.contains("412"));
            assertEquals(mask > 0, labels.contains("19.4"));
            assertEquals(mask > 0, labels.contains("91"));
            export("tourbillon-" + mask, b);
            if (mask == 3) {
                new Canvas(b).drawBitmap(read("docs/H9_Cluster_Neutral_Design_Template_1920x720/"
                        + "05_system_fields_overlay.png"), 0, 0, null);
                export("tourbillon-fields", b);
            }
            b.recycle();
        }
    }

    @Test public void tripCaptionClearsTheEmulatorsBackButton() {
        SkinSettings settings = SkinSettings.builder().putBoolean(Readout.TRIP.key, false).build();
        TourbillonClusterView full = view(false, SkinSettings.empty()), reduced = view(false, settings);
        full.setClusterState(sample(108, 4160));
        reduced.setClusterState(sample(108, 4160));
        int[] a = pixels(frame(full)), b = pixels(frame(reduced));
        assertTrue(changed(a, b, 268, 660, 370, 710) > 50);
        assertEquals(0, changed(a, b, 374, 660, 404, 710));
        assertTrue(changed(a, b, 410, 660, 565, 710) > 200);
    }

    @Test public void everySwitchIndependentlyAddsItsInstrument() {
        SkinSettings.Builder blank = SkinSettings.builder();
        for (Readout item : Readout.values()) blank.putBoolean(item.key, false);
        TourbillonClusterView off = view(false, blank.build());
        off.setClusterState(sample(108, 4160));
        int[] base = pixels(frame(off));
        int n = 0;
        for (Readout item : Readout.values()) {
            if (item == Readout.GEAR_CARD) continue;
            TourbillonClusterView on = view(false, blank.build().buildUpon().putBoolean(item.key, true).build());
            on.setClusterState(sample(108, 4160));
            int[] next = pixels(frame(on));
            assertTrue(item.name(), changed(base, next, 0, 0, W, H) > 50);
            n++;
        }
        assertEquals(18, n);
    }

    @Test public void reflectionsCanStopWithoutStoppingTheNeedles() {
        for (int mode = 0; mode <= 2; mode++) {
            TourbillonClusterView v = view(false,
                    SkinSettings.builder().putInt(ReflectionSettings.LIGHT, mode).build());
            v.setClusterState(sample(0, 810));
            int[] before = pixels(frame(v));
            v.setClusterState(sample(140, 4100));
            elapsed.addAndGet(1200);
            int[] after = pixels(frame(v));
            assertTrue(changed(before, after, 110, 186, 272, 490) > 500);
            assertTrue(changed(before, after, 1400, 150, 1780, 490) > 1000);
            assertEquals(mode > 0, changed(before, after, 5, 8, 141, 143) > 50);
            assertEquals(mode > 0, changed(before, after, 1779, 8, 1915, 143) > 50);
        }
    }

    private static int[] counter(RollingCounter window, String value, long t, int unit) {
        Bitmap b = Bitmap.createBitmap(160, 60, Bitmap.Config.ARGB_8888);
        window.draw(new Canvas(b), value, unit, t, 0, TourbillonInk.PAPER);
        int[] pixels = new int[160 * 60];
        b.getPixels(pixels, 0, 160, 0, 0, 160, 60);
        b.recycle();
        return pixels;
    }

    @Test public void rareChangesRollOnlyTheAffectedDrumButUnitChangesAndMissingDataSnap() {
        TourbillonInk ink = new TourbillonInk(context, 0);
        RollingCounter drum = new RollingCounter(ink, 80, 30, 96, 36, 200, 250);
        int[] before = counter(drum, "412", 0, 1);
        for (int t = 1000; t < 20_000; t += 1000) counter(drum, "412", t, 1);
        assertArrayEquals(before, counter(drum, "411", 20_000, 1));
        int[] middle = counter(drum, "411", 20_100, 1);
        int[] after = counter(drum, "411", 20_200, 1);
        assertFalse(java.util.Arrays.equals(before, middle));
        assertFalse(java.util.Arrays.equals(after, middle));
        for (int i = 0; i < before.length; i++) {
            if (i % 160 < 93) assertEquals(before[i], middle[i]);
        }
        assertArrayEquals(before, counter(drum, "412", 20_210, 2));
        int[] missing = counter(drum, "—", 20_220, 2);
        assertArrayEquals(missing, counter(drum, "—", 20_450, 2));
        assertArrayEquals(before, counter(drum, "412", 20_460, 2));
        assertArrayEquals(after, counter(drum, "411", 25_000, 2));
    }
}
