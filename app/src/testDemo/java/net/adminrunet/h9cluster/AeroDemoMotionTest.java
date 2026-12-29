package net.adminrunet.h9cluster;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.SystemClock;
import android.view.View;

import net.adminrunet.h9cluster.skins.SkinRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowSystemClock;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.util.Locale;

/** Exercise the same 18-second telemetry loop and lamp overlay as the Demo APK. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, qualifiers = "ru-rRU")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class AeroDemoMotionTest {
    private static final int W = 1920, H = 720, FPS = 30;

    private static void layout(View view) {
        view.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        view.layout(0, 0, W, H);
    }

    @Test public void demoKeepsMapAndWheelReadoutsDuringAccelerationAndWarnings() throws IOException {
        Context context = RuntimeEnvironment.getApplication();
        View dashboard = SkinRegistry.createRenderer(context, SkinRegistry.AERODYNAMICS);
        View overlay = PreviewSystemIcons.create(context, SkinRegistry.AERODYNAMICS);
        View scene = PreviewSystemIcons.withMap(dashboard, SkinRegistry.AERODYNAMICS);
        scene.setBackgroundColor(PreviewAppearance.backgroundColor(true));
        layout(scene);
        layout(overlay);
        DemoScenario drive = new DemoScenario();
        Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(b);
        String directory = System.getenv("H9_AERO_ANIMATION");
        if (directory != null) assertTrue(new File(directory).isDirectory());
        long previous = -1;
        try {
            for (int frame = 0; frame < DemoScenario.CYCLE_MS * FPS / 1000; frame++) {
                if (directory == null && frame % 30 != 0) continue;
                long ms = frame * 1000L / FPS;
                ShadowSystemClock.advanceBy(Duration.ofMillis(ms - previous));
                previous = ms;
                if (frame % 3 == 0) {
                    ClusterState state = drive.snapshot(ms, SystemClock.elapsedRealtime());
                    ((ClusterRenderer) dashboard).setClusterState(state);
                    PreviewSystemIcons.update(overlay, state);
                }
                scene.draw(canvas);
                int arrow = b.getPixel(960, 540);
                assertTrue((arrow >>> 24) == 255 && ((arrow >>> 16) & 255) > 210);
                int wheel = b.getPixel(1280, 540);
                assertEquals(255, wheel >>> 24);
                overlay.draw(canvas);
                assertEquals(arrow, b.getPixel(960, 540));
                assertEquals(wheel, b.getPixel(1280, 540));
                if (directory == null) continue;
                File file = new File(directory, String.format(Locale.US, "frame-%04d.png", frame));
                try (FileOutputStream stream = new FileOutputStream(file)) {
                    assertTrue(b.compress(Bitmap.CompressFormat.PNG, 100, stream));
                }
            }
        } finally {
            b.recycle();
        }
    }
}
