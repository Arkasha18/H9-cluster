package net.adminrunet.h9cluster;

import net.adminrunet.h9cluster.skins.SkinRegistry;

import android.app.Activity;
import android.app.ActivityOptions;
import android.content.Context;
import android.content.Intent;
import android.hardware.display.DisplayManager;
import android.util.Log;
import android.view.Display;

/** Starts the cluster activity only on the confirmed instrument display. */
public final class ClusterLauncher {
    private static final String TAG = "GWMClusterLauncher";

    private ClusterLauncher() {
    }

    /** Automatic starts keep whatever visibility the engine stop left behind. */
    public static boolean startOnClusterDisplay(Context context) {
        boolean launched = launchOnClusterDisplay(context, null, false);
        if (!launched && !BuildConfig.DEMO_MODE) {
            ClusterDisplayRecovery.request(context, false);
        }
        return launched;
    }

    /** The settings screen asks for the chosen skin even with the engine off. */
    static boolean applyOnClusterDisplay(Context context) {
        boolean launched = launchOnClusterDisplay(context, null, true);
        if (!launched && !BuildConfig.DEMO_MODE) {
            ClusterDisplayRecovery.request(context, true);
        }
        return launched;
    }

    static boolean previewOnClusterDisplay(
            Context context,
            SkinSettingsSession.Snapshot draft) {
        return launchOnClusterDisplay(context, draft, true);
    }

    /** Recovery retries must not recursively start another recovery session. */
    static boolean retryOnClusterDisplay(Context context, boolean userRequested) {
        return launchOnClusterDisplay(context, null, userRequested);
    }

    static boolean isClusterDisplayAvailable(Context context) {
        DisplayManager displayManager =
                (DisplayManager) context.getSystemService(Context.DISPLAY_SERVICE);
        return displayManager != null && hasClusterDisplay(displayManager);
    }

    private static boolean launchOnClusterDisplay(
            Context context,
            SkinSettingsSession.Snapshot draft,
            boolean userRequested) {
        String skinId = draft == null
                ? SkinPreferences.getSelectedSkin(context)
                : draft.skinId;
        if (!SkinRegistry.hasRenderer(skinId)) {
            DiagnosticLog.info(
                    "cluster_launcher",
                    "stock_cluster_selected",
                    "skin", skinId,
                    "user_requested", String.valueOf(userRequested));
            ClusterDisplayRecovery.cancel();
            ClusterWindowRegistry.closeAll();
            return true;
        }

        boolean clusterDisplayAvailable = isClusterDisplayAvailable(context);
        int currentDisplayId = getCurrentDisplayId(context);
        int targetDisplayId = ClusterDisplayPolicy.resolveTargetDisplay(
                BuildConfig.DEMO_MODE,
                clusterDisplayAvailable,
                currentDisplayId);
        if (targetDisplayId == ClusterDisplayPolicy.NO_DISPLAY) {
            Log.w(TAG, "Display 2 is not ready");
            DiagnosticLog.warn(
                    "cluster_launcher",
                    "target_display_unavailable",
                    "current_display", String.valueOf(currentDisplayId),
                    "cluster_display_available", String.valueOf(clusterDisplayAvailable),
                    "user_requested", String.valueOf(userRequested));
            return false;
        }

        Intent intent = new Intent(context, PreviewActivity.class);
        if (draft == null) {
            intent.putExtra(PreviewActivity.EXTRA_RELOAD_SKIN, true);
        } else {
            intent.putExtra(PreviewActivity.EXTRA_HAS_DRAFT, true);
            intent.putExtra(PreviewActivity.EXTRA_DRAFT_SKIN, draft.skinId);
            intent.putExtra(
                    PreviewActivity.EXTRA_DRAFT_SETTINGS,
                    SkinSettingsTransport.toBundle(draft.settings));
            intent.putExtra(
                    PreviewActivity.EXTRA_DRAFT_SPEED_DISPLAY_MODE,
                    draft.speedDisplayMode.key());
            intent.putExtra(
                    PreviewActivity.EXTRA_DRAFT_FUEL_TANK_CAPACITY,
                    draft.fuelTankCapacityLiters);
            intent.putExtra(
                    PreviewActivity.EXTRA_DRAFT_GEAR_NUMBER_VISIBLE,
                    draft.gearNumberVisible);
            intent.putExtra(PreviewActivity.EXTRA_DRAFT_RPM_THOUSANDS, draft.rpmInThousands);
        }
        intent.putExtra(PreviewActivity.EXTRA_USER_REQUESTED, userRequested);
        intent.putExtra(
                PreviewActivity.EXTRA_SINGLE_DISPLAY_FALLBACK,
                ClusterDisplayPolicy.isSingleDisplayFallback(
                        BuildConfig.DEMO_MODE,
                        targetDisplayId));
        intent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        ActivityOptions options = ActivityOptions.makeBasic();
        options.setLaunchDisplayId(targetDisplayId);
        try {
            context.startActivity(intent, options.toBundle());
            DiagnosticLog.info(
                    "cluster_launcher",
                    "activity_started",
                    "target_display", String.valueOf(targetDisplayId),
                    "skin", skinId,
                    "user_requested", String.valueOf(userRequested));
            return true;
        } catch (RuntimeException error) {
            Log.e(TAG, "Cannot start cluster on Display " + targetDisplayId, error);
            DiagnosticLog.error(
                    "cluster_launcher",
                    "activity_start_failed",
                    "target_display", String.valueOf(targetDisplayId),
                    "error", error.getClass().getSimpleName());
            return false;
        }
    }

    private static boolean hasClusterDisplay(DisplayManager displayManager) {
        for (Display display : displayManager.getDisplays()) {
            if (display.getDisplayId() == ClusterDisplayPolicy.CLUSTER_DISPLAY_ID) {
                return true;
            }
        }
        return false;
    }

    @SuppressWarnings("deprecation")
    private static int getCurrentDisplayId(Context context) {
        if (context instanceof Activity) {
            return ((Activity) context)
                    .getWindowManager()
                    .getDefaultDisplay()
                    .getDisplayId();
        }
        return Display.DEFAULT_DISPLAY;
    }
}
