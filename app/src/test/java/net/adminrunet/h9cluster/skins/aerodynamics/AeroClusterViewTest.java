package net.adminrunet.h9cluster.skins.aerodynamics;

import static net.adminrunet.h9cluster.skins.SkinRegistry.AERODYNAMICS;
import static org.junit.Assert.*;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;
import android.widget.RadioGroup;

import net.adminrunet.h9cluster.ClusterState;
import net.adminrunet.h9cluster.GearSelector;
import net.adminrunet.h9cluster.R;
import net.adminrunet.h9cluster.skins.instruments.DialReadings;
import net.adminrunet.h9cluster.skins.instruments.ReflectionSettings;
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
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, qualifiers = "ru-rRU")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class AeroClusterViewTest {
    private static final int W = 1920, H = 720;
    private final AtomicLong elapsed = new AtomicLong(60_000);
    private final Context context = RuntimeEnvironment.getApplication();

    private static ClusterState sample(int speed, int rpm) {
        return new ClusterState(speed, rpm, 4, speed == 0 ? GearSelector.PARK : GearSelector.DRIVE,
                91, 78, 46, 412, 32648, 36.6f, 247.9f, 2.34f, 2.39f, 2.37f, 2.41f,
                19.4f, 12.3f, 16f, 14.2f, -6, 2, speed, speed, speed, speed, 276,
                60_000, 60_000, 60_000, 60_000, 60_000, "SPORT");
    }

    private AeroClusterView view(boolean map, SkinSettings options) {
        AeroClusterView view = new AeroClusterView(context, options, SpeedDisplayMode.REAL,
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

    @Test public void settingsAreIndependentAndRestoreKeepsLighting() {
        SkinRegistry.Definition skin = SkinRegistry.getDefinition(AERODYNAMICS);
        SkinSettings defaults = skin.getDefaultSettings();
        assertEquals(19, defaults.asMap().size());
        AtomicReference<SkinSettings> draft = new AtomicReference<>(defaults);
        View editor = skin.createSettingsEditor(context, defaults, draft::set);
        editor.findViewWithTag(Readout.FUEL).performClick();
        editor.findViewWithTag(Readout.TRIP).performClick();
        RadioGroup group = editor.findViewWithTag(ReflectionSettings.LIGHT);
        group.getChildAt(1).performClick();
        assertFalse(draft.get().getBoolean(Readout.FUEL.key, true));
        assertTrue(draft.get().getBoolean(Readout.RANGE.key, false));
        assertTrue(draft.get().getBoolean(Readout.ODOMETER.key, false));
        assertFalse(draft.get().getBoolean(Readout.TRIP.key, true));
        assertEquals(.5f, ReflectionSettings.intensity(draft.get()), 0);
        editor.findViewWithTag(R.string.readout_restore).performClick();
        assertEquals(defaults.buildUpon().putInt(ReflectionSettings.LIGHT, 1).build(), draft.get());
        assertEquals(defaults, skin.normalizeSettings(SkinSettings.builder()
                .putInt(ReflectionSettings.LIGHT, 8).putString("unknown", "bad").build()));
    }

    @Test public void drivingModesUseTheExistingSignalPolicies() {
        for (SpeedDisplayMode mode : SpeedDisplayMode.values()) {
            DialReadings data = new DialReadings(mode);
            data.accept(sample(100, 1250).withFuelTankCapacity(60), 60_000);
            assertEquals(mode.indicatedKph(100), data.road, .001f);
            assertEquals(Integer.toString(Math.round(data.road)), data.speed);
            assertEquals("1250", data.rpm);
            data.rpmMode(true);
            assertEquals("1.2", data.rpm);
            assertEquals(1250, data.engine, 0);
            assertEquals(46 / 80f, data.tank, .001f);
            assertEquals("35", data.fuel);
            assertEquals("12.3", data.average);
            assertEquals("78", data.oil);
            data.tick(75_001);
            assertEquals(DialReadings.DASH, data.oil);
            data.accept(sample(0, 750), 78_000);
            assertEquals("0.7", data.rpm);
            assertEquals("", data.gear);
            assertEquals(R.string.unit_l_per_hour, data.consumptionUnit);
            data.accept(sample(0, 3500), 78_016);
            assertTrue(data.tick(78_050));
            assertTrue(data.engine > 750 && data.engine < 3500);
            assertEquals(0, data.road, 0);
            data.accept(sample(-1, -1), 81_000);
            assertEquals(DialReadings.DASH, data.speed);
            assertEquals(DialReadings.DASH, data.rpm);
            assertTrue(Float.isNaN(data.engine));
            assertTrue(Float.isNaN(data.road));
            assertFalse(data.tick(83_000));
        }
    }

    @Test public void disabledDialsLeaveNoGaugeOrReflection() {
        AeroClusterView hidden = view(false, SkinSettings.builder()
                .putBoolean(Readout.FUEL.key, false)
                .putBoolean(Readout.COOLANT.key, false)
                .putBoolean(Readout.RANGE.key, true).build());
        hidden.setClusterState(sample(0, 800));
        int[] start = pixels(frame(hidden));
        hidden.setClusterState(sample(146, 4400));
        elapsed.addAndGet(1500);
        int[] fast = pixels(frame(hidden));
        assertEquals(0, changed(start, fast, 0, 0, 435, 110));
        assertEquals(0, changed(start, fast, 1485, 0, 1920, 110));
        assertTrue(changed(start, fast, 550, 422, 650, 450) > 20);
    }

    @Test public void foregroundNeverCoversCalibratedMapOrLowerLeftHoles() {
        String prefix = "docs/H9_Cluster_Neutral_Design_Template_1920x720/";
        int[] mask = pixels(read(prefix + "06_lower_left_reserved_mask.png"));
        int[] base = pixels(read(prefix + "04_yandex_map_black_gradient_rgba.png"));
        AeroClusterView bare = view(false, SkinSettings.empty()), full = view(true, SkinSettings.empty());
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

    @Test public void glintsFollowSensorsAndAreOptionalWithoutDisablingPointers() {
        for (int mode : new int[]{0, 2}) {
            AeroClusterView v = view(false, SkinSettings.builder().putInt(ReflectionSettings.LIGHT, mode).build());
            v.setClusterState(sample(0, 900));
            int[] start = pixels(frame(v));
            v.setClusterState(sample(0, 4400));
            elapsed.addAndGet(1200);
            int[] throttle = pixels(frame(v));
            assertEquals(0, changed(start, throttle, 0, 0, 625, 380));
            assertTrue(changed(start, throttle, 1310, 222, 1850, 465) > 2500);
            v.setClusterState(sample(108, 4400));
            elapsed.addAndGet(1200);
            int[] cruise = pixels(frame(v));
            assertTrue(changed(throttle, cruise, 71, 220, 230, 623) > 2500);
            assertEquals(mode > 0, changed(throttle, cruise, 15, 20, 380, 136) > 250);
            assertEquals(mode > 0, changed(throttle, cruise, 1490, 20, 1902, 136) > 250);
            elapsed.addAndGet(500);
            assertEquals(0, changed(cruise, pixels(frame(v)), 0, 100, 1920, 640));
        }
    }

    private static void export(String name, Bitmap frame) throws IOException {
        String location = System.getenv("AERO_FRAMES");
        if (location == null) return;
        File dir = new File(location);
        assertTrue(dir.isDirectory() || dir.mkdirs());
        try (FileOutputStream os = new FileOutputStream(new File(dir, name + ".png"))) {
            assertTrue(frame.compress(Bitmap.CompressFormat.PNG, 100, os));
        }
    }

    @Test public void standaloneViewWaitsForTheFirstVehicleSnapshot() {
        AeroClusterView v = new AeroClusterView(context);
        v.layout(0, 0, W, H);
        v.setClusterState(null);
        Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        List<String> values = new ArrayList<>();
        Canvas canvas = new Canvas(b) {
            @Override public void drawText(String s, float x, float y, Paint p) {
                if (y == 367) values.add(s);
                super.drawText(s, x, y, p);
            }
        };
        try {
            v.draw(canvas);
            assertEquals(java.util.Arrays.asList("—", "—"), values);
            values.clear();
            v.setClusterState(sample(0, 800));
            v.draw(canvas);
            assertEquals(java.util.Arrays.asList("0", "800"), values);
        } finally {
            b.recycle();
        }
    }

    @Test public void nativeGaugesSupportSeparateReadoutsAndGear() throws IOException {
        for (int mask = 0; mask < 4; mask++) {
            boolean pressure = (mask & 1) != 0, wheel = (mask & 2) != 0;
            SkinSettings.Builder options = SkinSettings.builder();
            if (mask == 0) for (Readout item : Readout.values()) options.putBoolean(item.key, false);
            options.putBoolean(Readout.WHEELS.key, wheel).putBoolean(Readout.PRESSURE.key, pressure);
            AeroClusterView v = view(true, options.build());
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
            export("aero-" + mask, b);
            if (mask == 3) {
                new Canvas(b).drawBitmap(read("docs/H9_Cluster_Neutral_Design_Template_1920x720/"
                        + "05_system_fields_overlay.png"), 0, 0, null);
                export("aero-fields", b);
            }
            b.recycle();
        }
    }
}
