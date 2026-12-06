package net.adminrunet.h9cluster.skins.minimal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;

import net.adminrunet.h9cluster.ClusterState;
import net.adminrunet.h9cluster.GearSelector;

import java.time.Duration;
import java.util.EnumSet;
import java.util.Set;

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
public final class MinimalClusterViewTest {
    @Test
    public void ratioIsShownOnlyInDrive() {
        assertEquals("3", MinimalClusterView.currentGearLabel(GearSelector.DRIVE, 3));
        for (String selector : new String[] {GearSelector.PARK, GearSelector.REVERSE,
                GearSelector.NEUTRAL, GearSelector.MANUAL, GearSelector.UNKNOWN, null}) {
            assertEquals("", MinimalClusterView.currentGearLabel(selector, 3));
        }
    }

    @Test
    public void drawsNoScalesTyresOrSteeringButKeepsEdgeReadouts() {
        Bitmap frame = render(EnumSet.allOf(MinimalElement.class));
        try {

            assertEquals("top-left corner stays free for the factory panel",
                    0, opaquePixelCount(frame, 0, 0, 260, 110));
            assertEquals("no speedometer", 0, opaquePixelCount(frame, 0, 120, 600, 640));
            assertEquals("no tachometer", 0, opaquePixelCount(frame, 1320, 120, 1920, 640));
            assertTrue("bottom-left readouts stay",
                    opaquePixelCount(frame, 0, 640, 260, 720) > 100);
            assertTrue("bottom-right readouts stay",
                    opaquePixelCount(frame, 1560, 640, 1920, 720) > 100);
            assertTrue("Wi-Fi stays in the top-right corner",
                    opaquePixelCount(frame, 1800, 0, 1920, 90) > 40);
        } finally {
            frame.recycle();
        }
    }

    @Test
    public void everyElementCanBeHiddenOnItsOwn() {
        Bitmap all = render(EnumSet.allOf(MinimalElement.class));
        try {
            for (MinimalElement element : MinimalElement.values()) {
                Set<MinimalElement> visible = EnumSet.allOf(MinimalElement.class);
                visible.remove(element);
                Bitmap without = render(visible);
                try {
                    int[] box = box(element);
                    assertTrue(element + " is drawn when enabled",
                            opaquePixelCount(all, box[0], box[1], box[2], box[3]) > 20);
                    assertEquals(element + " disappears when disabled",
                            0, opaquePixelCount(without, box[0], box[1], box[2], box[3]));
                } finally {
                    without.recycle();
                }
            }
        } finally {
            all.recycle();
        }
    }

    @Test
    public void nothingEnabledLeavesOnlyTheGearNumber() {
        Bitmap frame = render(EnumSet.noneOf(MinimalElement.class));
        try {
            int gear = opaquePixelCount(frame, 982, 28, 1018, 66);
            assertTrue("gear number follows only the shared setting", gear > 20);
            assertEquals(gear, opaquePixelCount(frame, 0, 0, 1920, 720));
        } finally {
            frame.recycle();
        }
    }

    @Test
    public void settingsDefaultToEverythingAndSurviveARoundTrip() {
        MinimalSettingsProvider provider = new MinimalSettingsProvider();
        assertEquals(EnumSet.allOf(MinimalElement.class),
                MinimalSettingsProvider.visibleElements(provider.getDefaultSettings()));
        assertEquals(EnumSet.allOf(MinimalElement.class),
                MinimalSettingsProvider.visibleElements(null));

        Set<MinimalElement> chosen = EnumSet.of(MinimalElement.FUEL, MinimalElement.VOLTAGE);
        assertEquals(chosen, MinimalSettingsProvider.visibleElements(
                provider.normalize(MinimalSettingsProvider.settingsFor(chosen))));
    }

    /** Screen area of each readout, without its neighbours. */
    private static int[] box(MinimalElement element) {
        switch (element) {
            case WIFI: return new int[] {1800, 0, 1920, 90};
            case CONSUMPTION: return new int[] {20, 672, 110, 700};
            case FUEL: return new int[] {100, 648, 172, 674};
            case COOLANT: return new int[] {1570, 644, 1650, 672};
            case TRANSMISSION: return new int[] {1700, 644, 1800, 672};
            case VOLTAGE: return new int[] {1830, 668, 1900, 700};
            default: throw new AssertionError(element);
        }
    }

    private static Bitmap render(Set<MinimalElement> visible) {
        ShadowSystemClock.advanceBy(Duration.ofSeconds(1));
        Context context = RuntimeEnvironment.getApplication();
        MinimalClusterView view = new MinimalClusterView(context, visible);
        view.measure(
                View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY));
        view.layout(0, 0, 1920, 720);
        // Full telemetry, including tyre pressures and a steering angle,
        // which this skin must never draw. ATF is fresh as of now.
        long now = android.os.SystemClock.elapsedRealtime();
        view.setClusterState(new ClusterState(
                86, 2_400, 8, GearSelector.DRIVE, 92, 78.0f, 40.0f, 421,
                28_642.25, 42.3f, 167.8f, 2.35f, 2.37f, 2.42f, 2.40f,
                12.6f, 14.8f, 15.3f, 13.8f, -12.5f, 0.0f,
                86.0f, 86.0f, 86.0f, 86.0f, 220.0f,
                now, now, now, now, now, "ECO"));
        Bitmap frame = Bitmap.createBitmap(1920, 720, Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(frame));
        return frame;
    }

    private static int opaquePixelCount(
            Bitmap frame, int left, int top, int right, int bottom) {
        int count = 0;
        for (int y = top; y < bottom; y++) {
            for (int x = left; x < right; x++) {
                if (Color.alpha(frame.getPixel(x, y)) != 0) {
                    count++;
                }
            }
        }
        return count;
    }
}
