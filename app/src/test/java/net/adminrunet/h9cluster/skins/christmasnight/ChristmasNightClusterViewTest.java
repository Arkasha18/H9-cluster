package net.adminrunet.h9cluster.skins.christmasnight;

import static org.junit.Assert.*;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.View;

import net.adminrunet.h9cluster.ClusterState;
import net.adminrunet.h9cluster.GearSelector;
import net.adminrunet.h9cluster.R;
import net.adminrunet.h9cluster.TransmissionTemperatureAlert;
import net.adminrunet.h9cluster.skins.SkinRegistry;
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
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class ChristmasNightClusterViewTest {
    private static final String TEMPLATE = "docs/H9_Cluster_Neutral_Design_Template_1920x720/";
    private static final int W = 1920, H = 720;
    private static final float NAN = Float.NaN;
    private final AtomicLong elapsed = new AtomicLong(60_000);
    private final AtomicLong wall = new AtomicLong(LocalDateTime.of(2026, 12, 31, 23, 48)
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli());

    private final class Sample {
        int speed = 86, rpm = 2180, gear = 6, coolant = 89, range = 486;
        String selector = "D";
        float atf = 76, fuel = 52, outside = -12.5f, angle = 4, torque = 184, volts = 14.2f;
        float day = 42.8f, trip = 1286.4f, instant = 8.4f, average = 11.6f;
        double odo = 58314;
        long atfAt = elapsed.get();
        float[] tyres = {2.35f, 2.36f, 2.32f, 2.34f};
        float[] wheels = {86, 86.2f, 85.9f, 86.1f};

        ClusterState snapshot() {
            long now = elapsed.get();
            return new ClusterState(speed, rpm, gear, selector, coolant, atf, fuel, range, odo, day,
                    trip, tyres[0], tyres[1], tyres[2], tyres[3], instant, average, 77.7f, volts,
                    outside, angle, wheels[0], wheels[1], wheels[2], wheels[3], torque,
                    now, now, now, now, atfAt, "ECO");
        }
    }

    private Sample fixture(String kind) {
        Sample s = new Sample();
        switch (kind) {
            case "idle":
                s.speed = 0; s.rpm = 800; s.selector = "P"; s.instant = 1.2f;
                s.wheels = new float[4]; s.fuel = 7; s.volts = 11.4f; break;
            case "maximum":
                s.speed = 240; s.rpm = 8000; s.gear = 8; s.coolant = 130; s.atf = 140;
                s.odo = 9999999; s.day = s.trip = 999999.9f; s.fuel = 80; s.range = 9999;
                s.angle = -1080; s.torque = -2000; s.outside = -50; s.average = s.instant = 199.9f;
                s.tyres = new float[]{10, 10, 10, 10}; s.wheels = new float[]{350, 350, 350, 350};
                break;
            case "cold":
                s.coolant = -40; s.atf = -40; s.speed = 188; s.outside = 2.5f;
                s.rpm = 1500; s.selector = "M"; s.angle = 1080; break;
            case "missing":
                s.speed = s.rpm = s.range = -1; s.coolant = -100; s.gear = 0;
                s.selector = ""; s.day = -1; s.odo = Double.NaN; s.trip = Float.POSITIVE_INFINITY;
                s.fuel = s.atf = s.volts = s.torque = s.angle = s.average = s.instant = s.outside = NAN;
                s.tyres = s.wheels = new float[]{NAN, -1, Float.POSITIVE_INFINITY, NAN}; break;
            case "motion": break;
            default: throw new AssertionError(kind);
        }
        return s;
    }

    private ChristmasNightClusterView view(boolean base, boolean art) {
        ChristmasNightClusterView v = new ChristmasNightClusterView(RuntimeEnvironment.getApplication(),
                SpeedDisplayMode.REAL, base, art, wall::get, elapsed::get);
        v.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, W, H);
        return v;
    }

    private static File file(String name) {
        File f = new File(name);
        return f.isFile() ? f : new File("../" + name);
    }

    private static int[] pixels(Bitmap b) {
        int[] values = new int[W * H];
        b.getPixels(values, 0, W, 0, 0, W, H);
        b.recycle();
        return values;
    }

    private static Bitmap draw(View v) {
        Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        b.setDensity(Bitmap.DENSITY_NONE);
        v.draw(new Canvas(b));
        return b;
    }

    private static void write(Bitmap b, String name) throws IOException {
        File f = new File("build/reports/christmasnight", name + ".png");
        Files.createDirectories(f.getParentFile().toPath());
        try (FileOutputStream stream = new FileOutputStream(f)) {
            assertTrue(b.compress(Bitmap.CompressFormat.PNG, 100, stream));
        }
    }

    @Test public void actualAndroidLayersRespectCalibrationAndAllSystemFields() throws Exception {
        File calibration = file(TEMPLATE + "04_yandex_map_black_gradient_rgba.png");
        assertArrayEquals(Files.readAllBytes(calibration.toPath()), Files.readAllBytes(file(
                "app/src/main/assets/dashboard/skins/christmasnight/map_black_gradient.png").toPath()));
        int[] base = pixels(BitmapFactory.decodeFile(calibration.getAbsolutePath()));
        int[] mask = pixels(BitmapFactory.decodeFile(file(
                TEMPLATE + "03_system_icons_forbidden_mask.png").getAbsolutePath()));
        boolean[] protectedArea = new boolean[W * H];
        int count = 0;
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            if (Color.alpha(mask[y * W + x]) == 0) continue;
            if ((x >= 387 && x < 498 && y >= 373 && y < 442)
                    || (x >= 230 && x < 548 && y >= 494 && y < 642)) {
                count++;
                for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) {
                    protectedArea[(y + j) * W + x + i] = true;
                }
            }
        }
        assertEquals(40651, count);
        for (String id : new String[]{"motion", "idle", "maximum", "cold", "missing"}) {
            ClusterState s = fixture(id).snapshot();
            if ("maximum".equals(id)) s = s.withFuelTankCapacity(200);
            ChristmasNightClusterView all = view(true, true);
            ChristmasNightClusterView fg = view(false, true);
            ChristmasNightClusterView instruments = view(false, false);
            all.setClusterState(s);
            fg.setClusterState(s);
            instruments.setClusterState(s);
            Bitmap frame = draw(all), surface = draw(fg), readings = draw(instruments);
            write(frame, id);
            if ("motion".equals(id)) {
                write(surface, "foreground");
                write(readings, "instruments");
            }
            int[] a = pixels(frame), b = pixels(surface), d = pixels(readings);
            for (int i = 0; i < W * H; i++) {
                int x = i % W, y = i / W;
                boolean gear = x >= 982 && x < 1018 && y >= 28 && y < 66;
                if (protectedArea[i] || (x >= 560 && x < 1360 && y >= 80)) {
                    if (Color.alpha(b[i]) != 0 || a[i] != base[i]) fail(id + " overlay at " + x + "," + y);
                }
                if (x >= 672 && x < 1096 && y >= 80 && Color.alpha(a[i]) > 0) fail(id + " map alpha");
                if (!gear && Color.alpha(mask[i]) > 0 && Color.alpha(d[i]) > 0) {
                    fail(id + " indicator at " + x + "," + y);
                }
            }
        }
    }

    private static final class RecordingCanvas extends Canvas {
        final List<String> texts = new ArrayList<>();
        final List<Rect> boxes = new ArrayList<>();
        RecordingCanvas(Bitmap b) { super(b); }

        @SuppressWarnings("deprecation") // Software bitmap canvas includes the two local dial origins.
        @Override public void drawText(String value, float x, float y, Paint paint) {
            Rect r = new Rect();
            paint.getTextBounds(value, 0, value.length(), r);
            r.offset(Math.round(x - paint.measureText(value) / 2), Math.round(y));
            Matrix matrix = new Matrix();
            getMatrix(matrix);
            RectF screen = new RectF(r);
            matrix.mapRect(screen);
            screen.roundOut(r);
            assertTrue(value + " at " + r, r.left >= 0 && r.right <= W && r.top >= 0 && r.bottom <= H);
            for (int i = 0; i < boxes.size(); i++) {
                if (Rect.intersects(r, boxes.get(i))) {
                    fail(value + " at " + r + " intersects " + texts.get(i) + " at " + boxes.get(i));
                }
            }
            texts.add(value);
            boxes.add(r);
            super.drawText(value, x, y, paint);
        }
    }

    @Test
    @Config(qualifiers = "en")
    public void englishThemeShowsTranslatedLabelsAndKeepsValuesInBounds() {
        assertEquals("Christmas Night", RuntimeEnvironment.getApplication().getString(
                SkinRegistry.getDefinition(SkinRegistry.CHRISTMAS_NIGHT).titleRes));
        Bitmap frame = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        for (String id : new String[]{"motion", "idle", "maximum", "missing"}) {
            ChristmasNightClusterView v = view(false, false);
            v.setClusterState(fixture(id).snapshot());
            RecordingCanvas c = new RecordingCanvas(frame);
            v.draw(c);
            for (String text : new String[]{"FUEL", "RANGE", "km/h", "rpm", "COOLANT", "ATF TEMP",
                    "OUTSIDE", "INSTANT", "AVERAGE", "WHEELS", "STEERING", "L/100 km", "TORQUE · N·m"}) {
                assertTrue(text + " in " + c.texts, c.texts.contains(text));
            }
            assertEquals("idle".equals(id), c.texts.contains("L/h"));
            for (String text : c.texts) assertFalse(text, text.matches(".*[А-Яа-яЁё].*"));
        }
        frame.recycle();
    }

    @Test public void actualReadoutsUseVehicleValuesAndSystemClock() {
        assertTrue(SkinRegistry.createRenderer(RuntimeEnvironment.getApplication(),
                SkinRegistry.CHRISTMAS_NIGHT) instanceof ChristmasNightClusterView);
        Bitmap frame = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        for (String id : new String[]{"motion", "maximum", "cold", "missing", "idle"}) {
            ChristmasNightClusterView v = view(false, false);
            ClusterState s = fixture(id).snapshot();
            v.setClusterState("maximum".equals(id) ? s.withFuelTankCapacity(200) : s);
            RecordingCanvas c = new RecordingCanvas(frame);
            v.draw(c);
            if ("motion".equals(id)) {
                for (String value : new String[]{"86", "2180", "6", "52", "486", "89", "76", "-12.5",
                        "8.4", "11.6", "58 314", "42.8", "1 286.4", "14.2", "+4°", "184", "2.35",
                        "2.36", "2.32", "2.34", "86.0", "86.2", "85.9", "86.1", "23:48", "31.12.2026"}) {
                    assertTrue(value + " in " + c.texts, c.texts.contains(value));
                }
            }
            assertFalse(c.texts.contains("77.7"));
            assertFalse(c.texts.contains("D"));
            assertFalse(c.texts.contains("ECO"));
            if ("maximum".equals(id)) assertTrue(c.texts.contains("999 999.9"));
            if ("idle".equals(id)) assertTrue(c.texts.contains("л/ч"));
        }
        frame.recycle();
    }

    @Test public void clockRollsOverWithoutNewTelemetry() {
        ChristmasNightClusterView v = view(false, false);
        Bitmap frame = draw(v);
        wall.addAndGet(12 * 60_000L);
        RecordingCanvas after = new RecordingCanvas(frame);
        v.draw(after);
        assertTrue(after.texts.contains("00:00"));
        assertTrue(after.texts.contains("01.01.2027"));
        frame.recycle();
    }

    @Test public void absentDataNeverBecomesASyntheticZero() {
        ChristmasReadings r = new ChristmasReadings(SpeedDisplayMode.FACTORY_PLUS_5_KPH);
        r.accept(fixture("missing").snapshot(), elapsed.get());
        for (String v : new String[]{r.speed, r.rpm, r.fuel, r.coolant, r.transmission, r.range,
                r.instant, r.average, r.outside, r.battery, r.steering, r.torque, r.odo, r.day, r.trip}) {
            assertEquals("—", v);
        }
        for (String v : r.wheels) assertEquals("—", v);
        for (String v : r.pressures) assertEquals("—", v);
        assertEquals("", r.gear);
        assertTrue(Float.isNaN(r.animatedRpm) && Float.isNaN(r.indicatedKph));
        assertTrue(Float.isNaN(r.fuelFraction) && Float.isNaN(r.coolantFraction));
    }

    @Test public void onlyValidAutomaticGearsAreVisible() {
        ChristmasNightClusterView v = view(false, false);
        Sample s = new Sample();
        for (String selector : new String[]{"D", "M", "P", "R", "N", GearSelector.UNKNOWN}) {
            s.selector = selector;
            for (int ratio = 0; ratio <= 9; ratio++) {
                s.gear = ratio;
                v.setClusterState(s.snapshot());
                Bitmap frame = draw(v);
                boolean visible = false;
                for (int y = 28; y < 66; y++) for (int x = 982; x < 1018; x++) {
                    visible |= Color.alpha(frame.getPixel(x, y)) != 0;
                }
                frame.recycle();
                assertEquals(selector + ratio, "D".equals(selector) && ratio >= 1 && ratio <= 8, visible);
            }
        }
    }

    @Test public void gaugeCalibrationAndSpeedSettingsAgreeWithDigits() {
        for (boolean rpm : new boolean[]{true, false}) {
            int max = rpm ? 8000 : 240;
            for (int i = 0; i <= max; i++) {
                assertEquals(157 + 226.0 * i / max, ChristmasGauges.angle(rpm, i), .00005);
            }
            assertEquals(157f, ChristmasGauges.angle(rpm, -1), 0);
            assertEquals(383f, ChristmasGauges.angle(rpm, max + 1), 0);
        }
        Sample s = new Sample();
        for (SpeedDisplayMode mode : SpeedDisplayMode.values()) {
            ChristmasReadings r = new ChristmasReadings(mode);
            for (int measured : new int[]{0, 1, 2, 8, 20, 88, 188, 220}) {
                s.speed = measured;
                r.accept(s.snapshot(), elapsed.get());
                int expected = Math.round(mode.indicatedKph(measured));
                assertEquals(expected, r.indicatedKph, 0);
                assertEquals(Integer.toString(expected), r.speed);
                assertEquals(measured <= 1 ? R.string.unit_l_per_hour : R.string.unit_l_per_100km,
                        r.instantUnitRes);
            }
        }
    }

    @Test public void atfExpiresWithoutAnotherVehicleUpdateAndClearsAlert() {
        Sample s = new Sample();
        s.atf = 121;
        ChristmasReadings r = new ChristmasReadings(SpeedDisplayMode.REAL);
        r.accept(s.snapshot(), elapsed.get());
        r.advance(s.atfAt + 15000);
        assertEquals("121", r.transmission);
        assertEquals(TransmissionTemperatureAlert.Level.CRITICAL, r.atfLevel);
        r.advance(s.atfAt + 15001);
        assertEquals("—", r.transmission);
        assertEquals(TransmissionTemperatureAlert.Level.NORMAL, r.atfLevel);
        s.atfAt = elapsed.get() + 1;
        r.accept(s.snapshot(), elapsed.get());
        assertEquals("—", r.transmission);
        s.atfAt = 0;
        r.accept(s.snapshot(), elapsed.get());
        assertEquals("—", r.transmission);
    }

    @Test public void rpmPointerMovesWhileDigitsHoldAndSettlesAtStop() {
        ChristmasReadings r = new ChristmasReadings(SpeedDisplayMode.REAL);
        Sample s = new Sample();
        s.rpm = 800;
        r.accept(s.snapshot(), elapsed.get());
        s.rpm = 5800;
        r.accept(s.snapshot(), elapsed.addAndGet(40));
        assertTrue(r.animatedRpm > 800 && r.animatedRpm < 5800);
        assertEquals("800", r.rpm);
        float first = r.animatedRpm;
        r.advance(elapsed.addAndGet(120));
        assertTrue(r.animatedRpm > first);
        assertNotEquals("800", r.rpm);
        assertEquals(0, Integer.parseInt(r.rpm) % 10);
        s.rpm = 0;
        r.accept(s.snapshot(), elapsed.addAndGet(20));
        for (int i = 0; i < 80; i++) r.advance(elapsed.addAndGet(32));
        assertEquals(0f, r.animatedRpm, 0);
        assertEquals("0", r.rpm);
        assertFalse(r.advance(elapsed.get()));
    }
}
