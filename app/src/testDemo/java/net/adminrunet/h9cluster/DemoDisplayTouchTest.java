package net.adminrunet.h9cluster;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

import android.content.Context;
import android.content.Intent;
import android.hardware.display.DisplayManager;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import net.adminrunet.h9cluster.skins.SkinRegistry;
import net.adminrunet.h9cluster.trip.TripSummary;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDisplayManager;
import org.robolectric.util.ReflectionHelpers;
import org.robolectric.util.ReflectionHelpers.ClassParameter;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class DemoDisplayTouchTest {
    private ActivityController<PreviewActivity> controller;

    @After public void destroy() {
        if (controller != null) {
            controller.get().closeClusterWindow();
            controller.pause().stop().destroy();
        }
    }

    private PreviewActivity create(boolean dual, boolean fallback) {
        Context app = RuntimeEnvironment.getApplication();
        SkinPreferences.setSelectedSkin(app, SkinRegistry.CHRISTMAS_NIGHT);
        Intent intent = new Intent(app, PreviewActivity.class)
                .putExtra(PreviewActivity.EXTRA_SINGLE_DISPLAY_FALLBACK, fallback);
        controller = Robolectric.buildActivity(PreviewActivity.class, intent);
        PreviewActivity activity = controller.get();
        if (dual) {
            ShadowDisplayManager.addDisplay("w1920dp-h720dp");
            int id = ShadowDisplayManager.addDisplay("w1920dp-h720dp");
            assertEquals(ClusterDisplayPolicy.CLUSTER_DISPLAY_ID, id);
            DisplayManager manager = (DisplayManager) app.getSystemService(Context.DISPLAY_SERVICE);
            Context cluster = app.createDisplayContext(manager.getDisplay(id));
            ReflectionHelpers.setField(activity, "mWindowManager",
                    cluster.getSystemService(Context.WINDOW_SERVICE));
        }
        controller.create().start().resume().visible();
        assertFalse(activity.isFinishing());
        return activity;
    }

    private static void tap(PreviewActivity activity, int x) {
        ViewGroup root = ReflectionHelpers.getField(activity, "rootView");
        root.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 1920, 720);
        long now = SystemClock.uptimeMillis();
        for (int action : new int[]{MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP}) {
            MotionEvent event = MotionEvent.obtain(now, now, action, x, 350, 0);
            try {
                assertTrue(root.dispatchTouchEvent(event));
            } finally {
                event.recycle();
            }
        }
    }

    private static void assertStayedOnCluster(PreviewActivity activity) {
        assertFalse("Touch must keep the cluster running", activity.isFinishing());
        assertNull("Settings must stay on the main display", shadowOf(activity).getNextStartedActivity());
    }

    @Test public void tappingMapOrDialKeepsSeparateDisplays() {
        PreviewActivity activity = create(true, false);
        tap(activity, 960);
        tap(activity, 1690);
        assertStayedOnCluster(activity);
    }

    @Test public void staleSingleDisplayIntentCannotMoveSettingsToCluster() {
        PreviewActivity activity = create(true, true);
        tap(activity, 960);
        assertStayedOnCluster(activity);
    }

    @Test public void tappingTripSummaryDoesNotMoveSettings() {
        PreviewActivity activity = create(true, false);
        ReflectionHelpers.callInstanceMethod(activity, "showTripSummary",
                ClassParameter.from(TripSummary.class, new TripSummary(1, true, 9, true, 10000, true)));
        View summary = ReflectionHelpers.getField(activity, "tripSummaryView");
        summary.performClick();
        assertStayedOnCluster(activity);
    }

    @Test public void speedometerStillRequestsEngineStop() {
        PreviewActivity activity = create(true, false);
        tap(activity, 235);
        DemoClusterDataSource source = ReflectionHelpers.getField(activity, "dataSource");
        assertTrue((boolean) ReflectionHelpers.getField(source, "engineStopRequested"));
        assertStayedOnCluster(activity);
    }

    @Test public void singleDisplayStillReturnsToSettings() {
        PreviewActivity activity = create(false, true);
        tap(activity, 960);
        assertTrue(activity.isFinishing());
        Intent target = shadowOf(activity).getNextStartedActivity();
        assertNotNull(target);
        assertEquals(SettingsActivity.class.getName(), target.getComponent().getClassName());
    }
}
