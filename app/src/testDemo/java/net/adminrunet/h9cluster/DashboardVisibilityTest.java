package net.adminrunet.h9cluster;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;

import net.adminrunet.h9cluster.skins.Readout;
import net.adminrunet.h9cluster.skins.SkinRegistry;
import net.adminrunet.h9cluster.skins.simple.SimpleSettingsProvider;
import net.adminrunet.h9cluster.skins.SkinSettings;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class DashboardVisibilityTest {
    private final List<String> drawnText = new ArrayList<>();

    private boolean shows(String fragment) {
        for (String value : drawnText) if (value.contains(fragment)) return true;
        return false;
    }

    private static ClusterState sample(long now) {
        return new ClusterState(
                86, 2_400, 6, GearSelector.DRIVE, 92, 78.0f, 43.0f, 421,
                28_642.25, 42.3f, 167.8f, 2.35f, 2.37f, 2.42f, 2.40f,
                12.6f, 14.8f, 15.3f, 13.8f, -12.5f, 14.0f,
                86.0f, 86.0f, 86.0f, 86.0f, 220.0f,
                now, now, now, now, now, "ECO");
    }

    private Bitmap draw(String id, SkinSettings settings) {
        ShadowSystemClock.advanceBy(Duration.ofSeconds(1));
        ClusterState state = sample(SystemClock.elapsedRealtime());
        View view = SkinRegistry.createRenderer(RuntimeEnvironment.getApplication(), id, settings);
        ((ClusterRenderer) view).setClusterState(state);
        view.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY));
        view.layout(0, 0, 1920, 720);
        Bitmap frame = Bitmap.createBitmap(1920, 720, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(frame) {
            @Override public void drawText(String value, float x, float y, Paint paint) {
                drawnText.add(value.replace(',', '.'));
                super.drawText(value, x, y, paint);
            }
        };
        view.draw(canvas);
        drawnText.clear();
        ShadowSystemClock.advanceBy(Duration.ofMillis(1200));
        view.draw(canvas);
        return frame;
    }

    private static void export(String id, Bitmap frame) throws IOException {
        String directory = System.getenv("H9_PREVIEW_DIR");
        if (directory == null) return;
        File file = new File(directory, id + ".png");
        try (FileOutputStream stream = new FileOutputStream(file)) {
            assertTrue(frame.compress(Bitmap.CompressFormat.PNG, 100, stream));
        }
    }

    @Test
    public void horizonClockAndEntireGearCardAreIndependent() {
        Bitmap noClock = draw(SkinRegistry.HORIZON, SkinSettings.builder()
                .putBoolean(Readout.CLOCK.key, false).build());
        assertTrue(shows("GEAR"));
        assertTrue(shows("D6"));
        assertFalse(shows(":"));
        Bitmap noGear = draw(SkinRegistry.HORIZON, SkinSettings.builder()
                .putBoolean(Readout.GEAR_CARD.key, false).build());
        assertFalse(shows("GEAR"));
        assertFalse(shows("D6"));
        assertTrue(shows(":"));
        assertTrue(noClock.getPixel(963, 105) != 0);
        for (int y = 71; y <= 141; y++) {
            for (int x = 915; x <= 1005; x++) assertEquals(0, noGear.getPixel(x, y));
        }
        noClock.recycle();
        noGear.recycle();
    }

    @Test
    public void axialPressureAndSpeedShareTheDrumsButHaveIndependentSwitches() throws IOException {
        SkinSettings.Builder settings = SkinSettings.builder();
        for (int mask = 0; mask < 4; mask++) {
            boolean pressure = (mask & 1) != 0;
            boolean speeds = (mask & 2) != 0;
            settings.putBoolean(Readout.PRESSURE.key, pressure);
            settings.putBoolean(Readout.WHEELS.key, speeds);
            Bitmap frame = draw(SkinRegistry.AXIAL, settings.build());
            try {
                assertEquals(pressure, drawnText.contains("bar"));
                assertEquals(pressure, drawnText.contains("2.37"));
                assertEquals(speeds, drawnText.contains("86.0"));
                assertEquals(pressure || speeds, drawnText.contains("FL"));
                assertTrue(drawnText.contains("2400"));
                export("axial-wheels-" + mask, frame);
            } finally {
                frame.recycle();
            }
        }
    }

    @Test
    @Config(qualifiers = "ru-rRU")
    public void aeroDemoUsesVehicleAlphaAcrossTheWholeMap() throws IOException {
        checkDemoLayers(SkinRegistry.AERODYNAMICS, "aero-demo");
    }

    @Test
    @Config(qualifiers = "ru-rRU")
    public void tourbillonUsesVehicleAlphaAcrossTheWholeMap() throws IOException {
        checkDemoLayers(SkinRegistry.TOURBILLON, "tourbillon-demo");
    }

    @Test
    public void granTurismoUsesVehicleAlphaAcrossTheWholeMap() throws IOException {
        checkDemoLayers(SkinRegistry.GRAN_TURISMO, "granturismo-demo");
    }

    private void checkDemoLayers(String id, String fileName) throws IOException {
        Context context = RuntimeEnvironment.getApplication();
        ShadowSystemClock.advanceBy(Duration.ofSeconds(1));
        ClusterState state = sample(SystemClock.elapsedRealtime());
        View dashboard = SkinRegistry.createRenderer(context, id);
        ((ClusterRenderer) dashboard).setClusterState(state);
        View scene = PreviewSystemIcons.withMap(dashboard, id);
        scene.setBackgroundColor(PreviewAppearance.backgroundColor(true));
        View overlay = PreviewSystemIcons.create(context, id);
        TitaniumDemoSystemView lamps = new TitaniumDemoSystemView(context);
        lamps.setClusterState(state);
        PreviewSystemIcons.update(overlay, state);
        for (View layer : new View[]{scene, overlay, lamps}) {
            layer.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY));
            layer.layout(0, 0, 1920, 720);
        }

        Bitmap map = BitmapFactory.decodeResource(context.getResources(), R.drawable.aero_demo_map);
        Bitmap vehicle = Bitmap.createBitmap(1920, 720, Bitmap.Config.ARGB_8888);
        Bitmap frame = Bitmap.createBitmap(1920, 720, Bitmap.Config.ARGB_8888);
        Bitmap reference = Bitmap.createBitmap(1920, 720, Bitmap.Config.ARGB_8888);
        try {
            assertEquals(1920, map.getWidth());
            assertEquals(720, map.getHeight());
            int[] row = new int[1920];
            for (int y = 0; y < 720; y++) {
                map.getPixels(row, 0, 1920, 0, y, 1920, 1);
                for (int x = 0; x < 1920; x++) {
                    if ((row[x] >>> 24) != 255) throw new AssertionError("Map fade at " + x + "," + y);
                }
            }
            // Reconstruct the car's two layers independently of the Demo hierarchy.
            dashboard.draw(new Canvas(vehicle));
            assertEquals(0, vehicle.getPixel(960, 540));
            Canvas expected = new Canvas(reference);
            expected.drawBitmap(map, 0, 0, null);
            expected.drawBitmap(vehicle, 0, 0, null);
            Canvas actual = new Canvas(frame);
            scene.draw(actual);
            assertTrue("Demo must preserve the original darkness on both sides", reference.sameAs(frame));
            // Compare to the factory lamps alone, including their translucent edges.
            lamps.draw(expected);
            overlay.draw(actual);
            assertTrue("Only the factory indicators may cover the dashboard", reference.sameAs(frame));
            if (SkinRegistry.GRAN_TURISMO.equals(id)) {
                assertEquals(vehicle.getPixel(574, 273), frame.getPixel(574, 273));
                assertEquals(vehicle.getPixel(1346, 326), frame.getPixel(1346, 326));
            } else if (SkinRegistry.TOURBILLON.equals(id)) {
                assertEquals(vehicle.getPixel(1325, 572), frame.getPixel(1325, 572));
                assertEquals(vehicle.getPixel(366, 468), frame.getPixel(366, 468));
            } else {
                assertEquals(vehicle.getPixel(1280, 540), frame.getPixel(1280, 540));
                assertEquals(vehicle.getPixel(600, 461), frame.getPixel(600, 461));
            }
            export(fileName, frame);
        } finally {
            reference.recycle();
            vehicle.recycle();
            frame.recycle();
            map.recycle();
        }
    }

    @Test
    public void defaultLayoutsShowTheExpectedReadouts() throws IOException {
        for (SkinRegistry.Definition skin : SkinRegistry.getDefinitions()) {
            if (!skin.hasRenderer()) continue;
            Bitmap frame = draw(skin.id, SkinSettings.empty());
            export(skin.id, frame);
            assertTrue(skin.id + " voltage", shows("13.8"));
            if (SkinRegistry.AXIAL_GRAPHITE.equals(skin.id)) {
                assertTrue("Instant consumption", drawnText.contains("12.6"));
                assertFalse("Average consumption", shows("14.8"));
            } else {
                assertTrue(skin.id + " consumption", shows("14.8"));
            }
            assertTrue(skin.id + " transmission", shows("78"));
            frame.recycle();
        }
    }

    @Test
    @Config(qualifiers = "ru-rRU")
    public void graphiteKeepsPressureWhenWheelSpeedsAreOffAndSupportsFullLayout() throws IOException {
        String id = SkinRegistry.AXIAL_GRAPHITE;
        SkinSettings.Builder settings = SkinSettings.builder();
        for (boolean full : new boolean[]{false, true}) {
            if (full) {
                for (Readout item : Readout.values()) settings.putBoolean(item.key, true);
            }
            Bitmap frame = draw(id, settings.build());
            try {
                assertTrue(drawnText.contains("2.37"));
                assertTrue(drawnText.contains("12.6"));
                for (String value : new String[]{"86.0", "14.8", "42.3", "220", "+14°"}) {
                    assertEquals(value, full, drawnText.contains(value));
                }
                View overlay = PreviewSystemIcons.create(RuntimeEnvironment.getApplication(), id);
                PreviewSystemIcons.update(overlay, sample(SystemClock.elapsedRealtime()));
                overlay.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY));
                overlay.layout(0, 0, 1920, 720);
                overlay.draw(new Canvas(frame));
                assertEquals(255, frame.getPixel(960, 400) >>> 24);
                export(full ? "graphite-full" : "graphite-default", frame);
            } finally {
                frame.recycle();
            }
        }
    }

    @Test
    public void reducedLayoutsHideOnlyTheSelectedReadouts() throws IOException {
        for (SkinRegistry.Definition skin : SkinRegistry.getDefinitions()) {
            if (!skin.hasRenderer()) continue;
            SkinSettings.Builder reduced = SkinSettings.builder();
            for (Readout item : new Readout[] { Readout.GEAR_CARD, Readout.CLOCK, Readout.ATF,
                    Readout.WHEELS, Readout.STEERING, Readout.TORQUE }) {
                reduced.putBoolean(item.key, false);
            }
            reduced.putBoolean(SimpleSettingsProvider.KEY_SHOW_SCALES, false);
            reduced.putBoolean(Readout.AVERAGE.key, true);
            Bitmap frame = draw(skin.id, reduced.build());
            export(skin.id + "-reduced", frame);
            assertTrue(skin.id + " remaining voltage", shows("13.8"));
            assertTrue(skin.id + " remaining consumption", shows("14.8"));
            assertFalse(skin.id + " hidden transmission", shows("78"));
            frame.recycle();

            for (Readout item : Readout.values()) reduced.putBoolean(item.key, false);
            frame = draw(skin.id, reduced.build());
            export(skin.id + "-minimal", frame);
            assertFalse(skin.id + " hidden voltage", shows("13.8"));
            assertFalse(skin.id + " hidden consumption", shows("14.8"));
            assertFalse(skin.id + " hidden pressure", shows("2.37"));
            if (SkinRegistry.SIMPLE.equals(skin.id)) {
                // Both the static and the moving gauge layers must release the stock dials.
                assertEquals(1, drawnText.size());
                assertEquals("6", drawnText.get(0));
                assertEquals(0, frame.getPixel(320, 180));
                assertEquals(0, frame.getPixel(1600, 180));
            }
            frame.recycle();
        }
    }
}
