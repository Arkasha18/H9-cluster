package net.adminrunet.h9cluster.skins.granturismo;

import static org.junit.Assert.*;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

import net.adminrunet.h9cluster.ClusterState;
import net.adminrunet.h9cluster.GearSelector;
import net.adminrunet.h9cluster.R;
import net.adminrunet.h9cluster.skins.instruments.ReflectionSettings;
import net.adminrunet.h9cluster.skins.Readout;
import net.adminrunet.h9cluster.skins.SkinSettings;
import net.adminrunet.h9cluster.skins.SpeedDisplayMode;

import org.json.JSONArray;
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
public final class GranTurismoClusterViewTest {
    private static final int W = 1920, H = 720;
    private final AtomicLong elapsed = new AtomicLong(60_000);
    private final Context context = RuntimeEnvironment.getApplication();

    private static ClusterState sample(int speed, int rpm) {
        return sample(speed, rpm, 46, 91);
    }

    private static ClusterState sample(int speed, int rpm, float fuel, int temp) {
        return new ClusterState(speed, rpm, 4, speed == 0 ? GearSelector.PARK : GearSelector.DRIVE,
                temp, 78, fuel, 412, 32648, 36.6f, 247.9f, 2.34f, 2.39f, 2.37f, 2.41f,
                19.4f, 12.3f, 16f, 14.2f, -6, 2, speed, speed, speed, speed, 276,
                60_000, 60_000, 60_000, 60_000, 60_000, "SPORT");
    }

    private GranTurismoClusterView view(boolean map, SkinSettings options) {
        GranTurismoClusterView view = new GranTurismoClusterView(context, options, SpeedDisplayMode.REAL,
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

    @Test public void clockAndDateShareOneContinuousBackground() {
        SkinSettings.Builder settings = SkinSettings.builder();
        for (Readout item : new Readout[]{Readout.CLOCK, Readout.DATE, Readout.WIFI}) {
            settings.putBoolean(item.key, false);
        }
        GranTurismoClusterView panel = view(true, settings.build());
        panel.setGearNumberVisible(false);
        panel.setClusterState(sample(0, 950, 74, 35));
        int[] screen = pixels(frame(panel));
        // The space between the dials must not retain brighter plates behind hidden readouts.
        for (int y = 0; y < 80; y++) {
            int bridge = screen[y * W + W / 2];
            assertEquals(255, Color.alpha(bridge));
            for (int x = 675; x < W - 675; x++) {
                if (screen[y * W + x] != bridge) fail("Header seam at " + x + ", " + y);
            }
        }
    }

    @Test public void foregroundNeverCoversCalibratedMapOrLowerLeftHoles() {
        String prefix = "docs/H9_Cluster_Neutral_Design_Template_1920x720/";
        int[] mask = pixels(read(prefix + "06_lower_left_reserved_mask.png"));
        int[] base = pixels(read(prefix + "04_yandex_map_black_gradient_rgba.png"));
        GranTurismoClusterView bare = view(false, SkinSettings.empty()), full = view(true, SkinSettings.empty());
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
        String location = System.getenv("GRANTURISMO_FRAMES");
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
            GranTurismoClusterView v = view(true, options.build());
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
            export("granturismo-" + mask, b);
            if (mask == 3) {
                new Canvas(b).drawBitmap(read("docs/H9_Cluster_Neutral_Design_Template_1920x720/"
                        + "05_system_fields_overlay.png"), 0, 0, null);
                export("granturismo-fields", b);
            }
            b.recycle();
        }
    }

    @Test public void everySwitchIndependentlyAddsItsInstrument() {
        SkinSettings.Builder blank = SkinSettings.builder();
        for (Readout item : Readout.values()) blank.putBoolean(item.key, false);
        GranTurismoClusterView off = view(false, blank.build());
        off.setClusterState(sample(108, 4160));
        int[] base = pixels(frame(off));
        int n = 0;
        for (Readout item : Readout.values()) {
            if (item == Readout.GEAR_CARD) continue;
            GranTurismoClusterView on = view(false, blank.build().buildUpon().putBoolean(item.key, true).build());
            on.setClusterState(sample(108, 4160));
            int[] next = pixels(frame(on));
            assertTrue(item.name(), changed(base, next, 0, 0, W, H) > 50);
            n++;
        }
        assertEquals(18, n);
    }

    @Test public void movementOfMainDialsNeverLightsASpuriousLevelMarker() {
        for (int mode = 0; mode < 3; mode++) {
            GranTurismoClusterView v = view(false,
                    SkinSettings.builder().putInt(ReflectionSettings.LIGHT, mode).build());
            v.setClusterState(sample(0, 810));
            int[] before = pixels(frame(v));
            v.setClusterState(sample(145, 5220));
            elapsed.addAndGet(1200);
            int[] after = pixels(frame(v));
            assertTrue(changed(before, after, 100, 295, 410, 488) > 500);
            assertTrue(changed(before, after, 1400, 295, 1810, 488) > 500);
            assertEquals(0, changed(before, after, 524, 221, 624, 429));
            assertEquals(0, changed(before, after, W-624, 221, W-524, 429));
        }
    }

    @Test public void arrowsAndContinuousLightPipesFollowTheirOwnReadings() {
        GranTurismoClusterView v = view(false, SkinSettings.empty());
        for (int j : new int[]{0, 2, 5, 8, 10, 7, 3, 0}) {
            v.setClusterState(sample(60, 3200, 8 * j, 130 - 9 * j));
            elapsed.addAndGet(1200);
            Bitmap image = frame(v);
            for (boolean right : new boolean[]{false, true}) {
                float q = (right ? 10-j : j) / 10f;
                int x = Math.round(LevelGauge.x(q)), y = Math.round(LevelGauge.y(q));
                int expected = LevelGauge.color(right, q);
                // The coloured centre of the triangular needle is outside the glass.
                int center = image.getPixel(right ? W-1-(x-12) : x-12, y);
                assertTrue("needle " + j + " " + right, colorDistance(expected, center) < 45);
                for (int row = 227; row < 423; row++) {
                    if (Math.abs(y - row) < 7) continue;
                    int px = Math.round(LevelGauge.x((424f - row) / 198f)) + 2;
                    int light = image.getPixel(right ? W-1-px : px, row);
                    int peak = Math.max(Color.red(light), Math.max(Color.green(light), Color.blue(light)));
                    assertEquals("strip row " + row + " at " + j, row > y, peak > 145);
                }
            }
            image.recycle();
        }
        assertNotEquals(LevelGauge.color(false, .1f), LevelGauge.color(false, .7f));
        assertNotEquals(LevelGauge.color(true, .1f), LevelGauge.color(true, .9f));
    }

    private int[] reflectionMask() throws Exception {
        // Build a reference from the complete, stationary metal and glass outlines.
        // It is deliberately independent of highlight positions and lengths.
        JSONArray tracks;
        try (java.io.InputStream in = context.getAssets().open("dashboard/skins/granturismo/tracks.json");
             java.util.Scanner input = new java.util.Scanner(in, "UTF-8")) {
            tracks = new JSONArray(input.useDelimiter("\\A").next());
        }
        Bitmap mask = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(mask);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        for (int side = 0; side < 2; side++) {
            JSONArray rail = tracks.getJSONArray(side);
            for (boolean chrome : new boolean[]{true, false}) {
                Path strip = new Path();
                for (int edge = 0; edge < 2; edge++) {
                    for (int i = 0; i < rail.length(); i += 8) {
                        int k = edge == 0 ? i : rail.length() - 8 - i;
                        float offset = edge == 0 ? -8 : 4.6f;
                        float x = (float) (chrome ? rail.getDouble(k + 4 + 2 * edge)
                                : rail.getDouble(k) + offset * rail.getDouble(k + 2));
                        float y = (float) (chrome ? rail.getDouble(k + 5 + 2 * edge)
                                : rail.getDouble(k + 1) + offset * rail.getDouble(k + 3));
                        if (side == 1) x = W - x;
                        if (i == 0 && edge == 0) strip.moveTo(x, y);
                        else strip.lineTo(x, y);
                    }
                }
                strip.close();
                paint.setColor(chrome ? Color.WHITE : Color.RED);
                c.drawPath(strip, paint);
            }
        }
        return pixels(mask);
    }

    @Test public void movingLightStaysInsideBothBevelsThroughTheLowerBend() throws Exception {
        int[] mask = reflectionMask();
        GranTurismoClusterView off = view(false,
                SkinSettings.builder().putInt(ReflectionSettings.LIGHT, 0).build());
        GranTurismoClusterView bright = view(false,
                SkinSettings.builder().putInt(ReflectionSettings.LIGHT, 2).build());
        for (int speed : new int[]{0, 5, 9, 12, 15, 18, 20, 24, 32, 60, 85, 108, 133, 176, 220}) {
            ClusterState state = sample(speed, Math.round(speed * 8000f / 220));
            off.setClusterState(state);
            bright.setClusterState(state);
            elapsed.addAndGet(1200);
            int[] dark = pixels(frame(off));
            Bitmap result = frame(bright);
            if (speed == 15 || speed == 20) export("granturismo-bend-" + speed, result);
            int[] lit = pixels(result);
            int left = 0, right = 0, glass = 0;
            for (int i = 0; i < mask.length; i++) {
                if (lit[i] == dark[i]) continue;
                if (mask[i] == 0) fail("Light off rail at " + i % W + "," + i / W + " at " + speed);
                if (Color.green(mask[i]) == 0) glass++;
                else if (i % W < W / 2) left++;
                else right++;
            }
            assertTrue("Missing highlights at " + speed, left > 100 && right > 100);
            if (speed == 0) assertEquals(0, glass);
            if (speed >= 15) assertTrue("Missing glass at " + speed, glass > 15);
            if (speed == 15) assertTrue(changed(dark, lit, 60, 557, 170, 700) > 350);
        }
    }

    private static int colorDistance(int a, int b) {
        return Math.abs(Color.red(a) - Color.red(b)) + Math.abs(Color.green(a) - Color.green(b))
                + Math.abs(Color.blue(a) - Color.blue(b));
    }
}
