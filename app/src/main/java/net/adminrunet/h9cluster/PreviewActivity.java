package net.adminrunet.h9cluster;

import net.adminrunet.h9cluster.skins.SkinRegistry;
import net.adminrunet.h9cluster.skins.SkinSettings;
import net.adminrunet.h9cluster.skins.SpeedDisplayMode;
import net.adminrunet.h9cluster.trip.DemoSpeedometerHotspot;
import net.adminrunet.h9cluster.trip.TripSessionStore;
import net.adminrunet.h9cluster.trip.TripSummary;
import net.adminrunet.h9cluster.trip.TripSummaryCoordinator;
import net.adminrunet.h9cluster.trip.TripSummaryLayerState;
import net.adminrunet.h9cluster.trip.TripSummaryLayerStore;
import net.adminrunet.h9cluster.trip.TripSummaryView;
import net.adminrunet.h9cluster.trip.TripTelemetry;
import net.adminrunet.h9cluster.trip.TripTelemetryDiagnostics;

import android.app.Activity;
import android.app.ActivityOptions;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.Toast;

/** Full-screen host for the live cluster renderer. */
@SuppressWarnings("deprecation")
public final class PreviewActivity extends Activity
        implements ClusterWindowRegistry.Window {
    public static final String EXTRA_RELOAD_SKIN = "reload_skin";
    public static final String EXTRA_SINGLE_DISPLAY_FALLBACK = "single_display_fallback";
    public static final String EXTRA_USER_REQUESTED = "user_requested";
    public static final String EXTRA_HAS_DRAFT = "has_skin_settings_draft";
    public static final String EXTRA_DRAFT_SKIN = "draft_skin";
    public static final String EXTRA_DRAFT_SETTINGS = "draft_skin_settings";
    public static final String EXTRA_DRAFT_SPEED_DISPLAY_MODE =
            "draft_speed_display_mode";
    public static final String EXTRA_DRAFT_FUEL_TANK_CAPACITY =
            "draft_fuel_tank_capacity_liters";
    public static final String EXTRA_DRAFT_GEAR_NUMBER_VISIBLE =
            "draft_gear_number_visible";
    public static final String EXTRA_DRAFT_RPM_THOUSANDS = "draft_rpm_in_thousands";
    public static final String EXTRA_DEMO_INVALID_CONSUMPTION =
            "demo_invalid_consumption";
    private static final String STATE_USER_REQUEST_CONSUMED =
            "user_requested_consumed";
    private static final String TAG = "H9Cluster";
    private static final String TRIP_TELEMETRY_TAG = "H9TripTelemetry";
    private static final long TRIP_HEARTBEAT_MS = 500L;
    private static final long DIAGNOSTIC_SNAPSHOT_MS = 60_000L;
    private static final int IMMERSIVE_FLAGS =
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    | View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE;

    private ClusterRenderer clusterRenderer;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private View rendererView;
    private View demoSystemIconsView;
    private TripSummaryView tripSummaryView;
    private TripSummaryLayerState tripSummaryLayers;
    private TripSummaryLayerStore tripSummaryLayerStore;
    private FactoryNotificationRootView rootView;
    private SkinSettingsSession.Snapshot activeSnapshot;
    private ClusterDataSource dataSource;
    private TripSummaryCoordinator tripCoordinator;
    private UserRequestedRendererEvent userRequestedRendererEvent;
    private ClusterState lastState = ClusterState.empty();
    private long lastTripTelemetryLogAtMs = -1L;
    private long lastDiagnosticSnapshotAtMs = -1L;
    private boolean clusterWorkStopped;
    private boolean displayMismatchHandled;
    private boolean keepScreenStateInitialized;
    private boolean lastKeepScreenOn;
    private boolean stationarySpeedDisplayFallbackActive;
    private final Runnable tripHeartbeat = new Runnable() {
        @Override
        public void run() {
            if (tripCoordinator == null) {
                return;
            }
            tripCoordinator.onClockTick();
            mainHandler.postDelayed(this, TRIP_HEARTBEAT_MS);
        }
    };

    private String languageAtCreate = AppLanguage.FOLLOW_SYSTEM;
    private final SharedPreferences.OnSharedPreferenceChangeListener languageListener =
            new SharedPreferences.OnSharedPreferenceChangeListener() {
                @Override
                public void onSharedPreferenceChanged(
                        SharedPreferences preferences,
                        String key) {
                    if (!AppLanguage.KEY_LANGUAGE.equals(key) || isFinishing()) {
                        return;
                    }
                    String chosen = AppLanguage.get(PreviewActivity.this);
                    if (chosen.equals(languageAtCreate)) {
                        return;
                    }
                    DiagnosticLog.info(
                            "cluster_activity",
                            "language_changed",
                            "language", chosen);
                    // Rebuild with the new language; the latest intent, and so
                    // the skin or preview draft on screen, is kept.
                    recreate();
                }
            };

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(AppLanguage.wrap(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        languageAtCreate = AppLanguage.get(this);
        AppLanguage.preferences(this)
                .registerOnSharedPreferenceChangeListener(languageListener);
        DiagnosticLog.info(
                "cluster_activity",
                "create",
                "restored", String.valueOf(savedInstanceState != null));
        userRequestedRendererEvent = new UserRequestedRendererEvent(
                savedInstanceState != null
                        && savedInstanceState.getBoolean(
                                STATE_USER_REQUEST_CONSUMED,
                                false));
        if (!ensureCorrectDisplay()) {
            return;
        }
        Log.i(TAG, "Starting build "
                + BuildConfig.VERSION_NAME
                + "-display2-api28");

        SkinSettingsSession.Snapshot requestedSnapshot = resolveSnapshot(getIntent());
        if (!SkinRegistry.hasRenderer(requestedSnapshot.skinId)) {
            Log.i(TAG, "Stock cluster selected, no overlay window is needed");
            finish();
            return;
        }

        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().addFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        getWindow().setDimAmount(0.0f);
        getWindow().setFormat(PreviewAppearance.usesOpaqueWindow(BuildConfig.DEMO_MODE)
                ? PixelFormat.OPAQUE
                : PixelFormat.TRANSLUCENT);
        int backgroundColor = PreviewAppearance.backgroundColor(BuildConfig.DEMO_MODE);
        getWindow().setBackgroundDrawable(new ColorDrawable(backgroundColor));
        getWindow().getDecorView().setBackgroundColor(backgroundColor);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);

        rootView = new FactoryNotificationRootView(this);
        rootView.setBackgroundColor(backgroundColor);
        setContentView(rootView);
        tripSummaryLayerStore = new TripSummaryLayerStore(this);
        tripSummaryLayers = new TripSummaryLayerState(
                tripSummaryLayerStore.isRendererSuppressed());
        clearSuppressionIfUserRequested(getIntent());
        applySnapshot(requestedSnapshot, true);

        tripCoordinator = new TripSummaryCoordinator(
                new TripSessionStore(this),
                new TripSummaryCoordinator.Listener() {
                    @Override
                    public void onEngineStartSignal() {
                        DiagnosticLog.info("cluster_activity", "engine_start_signal");
                        tripSummaryLayers.onSummaryDismissed();
                        removeTripSummary();
                        syncRendererVisibility();
                    }

                    @Override
                    public void onEngineStarted() {
                        DiagnosticLog.info("cluster_activity", "engine_started");
                        tripSummaryLayerStore.setRendererSuppressed(false);
                        tripSummaryLayers.onEngineStarted();
                        syncRendererVisibility();
                    }

                    @Override
                    public void onTripSummary(TripSummary summary) {
                        DiagnosticLog.info("cluster_activity", "trip_summary_callback");
                        showTripSummary(summary);
                    }
                },
                SystemClock::elapsedRealtime);
        boolean invalidDemoConsumption = BuildConfig.DEMO_MODE
                && getIntent().getBooleanExtra(
                        EXTRA_DEMO_INVALID_CONSUMPTION,
                        false);
        dataSource = BuildConfig.DEMO_MODE
                ? new DemoClusterDataSource(this, invalidDemoConsumption)
                : new GwmClusterDataSource(this);
        if (BuildConfig.DEMO_MODE) {
            updateDemoSweep();
            addDemoTouchLayer();
        }
        dataSource.start(new ClusterDataSource.Listener() {
            @Override
            public void onClusterState(ClusterState state) {
                lastState = state;
                updateRendererState();
                PreviewSystemIcons.update(demoSystemIconsView, state);
                logTripTelemetryIfDue(state);
                logDiagnosticSnapshotIfDue(state);
                tripCoordinator.onClusterState(state);
            }

            @Override
            public void onFactoryNotificationVisibilityChanged(boolean visible) {
                DiagnosticLog.info(
                        "gwm_adapter",
                        "factory_notification_visibility",
                        "visible", String.valueOf(visible));
                rootView.setFactoryNotificationVisible(visible);
            }
        });
        mainHandler.postDelayed(tripHeartbeat, TRIP_HEARTBEAT_MS);
        hideSystemUi();
        ClusterWindowRegistry.register(this);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        DiagnosticLog.info(
                "cluster_activity",
                "new_intent",
                "user_requested", String.valueOf(intent != null
                        && intent.getBooleanExtra(EXTRA_USER_REQUESTED, false)));
        setIntent(intent);
        if (!ensureCorrectDisplay()) {
            return;
        }
        SkinSettingsSession.Snapshot snapshot = resolveSnapshot(intent);
        if (!SkinRegistry.hasRenderer(snapshot.skinId)) {
            closeClusterWindow();
            return;
        }
        userRequestedRendererEvent.onNewIntent();
        boolean forceReload = intent != null
                && intent.getBooleanExtra(EXTRA_RELOAD_SKIN, false);
        clearSuppressionIfUserRequested(intent);
        applySnapshot(snapshot, forceReload);
    }

    /**
     * Closes the cluster from the settings screen. The vehicle readers are
     * stopped right away instead of waiting for the system to destroy the
     * activity.
     */
    @Override
    public void closeClusterWindow() {
        DiagnosticLog.info("cluster_activity", "close_requested");
        stopClusterWork();
        finish();
    }

    private void stopClusterWork() {
        if (clusterWorkStopped) {
            return;
        }
        DiagnosticLog.info(
                "cluster_activity",
                "stop_work",
                "trip_active", String.valueOf(
                        tripCoordinator != null && tripCoordinator.isTripActive()));
        clusterWorkStopped = true;
        mainHandler.removeCallbacks(tripHeartbeat);
        if (tripCoordinator != null) {
            tripCoordinator.flush();
        }
        if (dataSource != null) {
            dataSource.stop();
        }
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    /**
     * Applying or previewing a skin from the settings screen is an explicit
     * request to look at it. The request is consumed once so a later
     * recreation cannot override a newer engine-stop suppression.
     */
    private void clearSuppressionIfUserRequested(Intent intent) {
        boolean userRequested = intent != null
                && intent.getBooleanExtra(EXTRA_USER_REQUESTED, false);
        if (!userRequestedRendererEvent.consume(userRequested)) {
            return;
        }
        intent.removeExtra(EXTRA_USER_REQUESTED);
        tripSummaryLayerStore.setRendererSuppressed(false);
        tripSummaryLayers.onUserRequestedRenderer();
        removeTripSummary();
        syncRendererVisibility();
    }

    private SkinSettingsSession.Snapshot resolveSnapshot(Intent intent) {
        boolean hasDraft = intent != null
                && intent.getBooleanExtra(EXTRA_HAS_DRAFT, false);
        if (hasDraft) {
            String draftSkin = intent.getStringExtra(EXTRA_DRAFT_SKIN);
            if (SkinRegistry.isSupported(draftSkin)) {
                SkinSettings draftSettings = SkinSettingsTransport.fromBundle(
                        intent.getBundleExtra(EXTRA_DRAFT_SETTINGS));
                return new SkinSettingsSession.Snapshot(
                        draftSkin,
                        SkinRegistry.normalizeSettings(
                                draftSkin,
                                draftSettings),
                        SpeedDisplayMode.fromKey(
                                intent.getStringExtra(
                                        EXTRA_DRAFT_SPEED_DISPLAY_MODE)),
                        intent.getIntExtra(EXTRA_DRAFT_FUEL_TANK_CAPACITY,
                                SkinPreferences.getFuelTankCapacityLiters(this)),
                        intent.getBooleanExtra(EXTRA_DRAFT_GEAR_NUMBER_VISIBLE,
                                SkinPreferences.isGearNumberVisible(this)),
                        intent.getBooleanExtra(EXTRA_DRAFT_RPM_THOUSANDS,
                                SkinPreferences.isRpmInThousands(this)));
            }
        }
        String persistedSkin = SkinPreferences.getSelectedSkin(this);
        return new SkinSettingsSession.Snapshot(
                persistedSkin,
                SkinSettingsStore.load(this, persistedSkin),
                SkinPreferences.getSpeedDisplayMode(this),
                SkinPreferences.getFuelTankCapacityLiters(this),
                SkinPreferences.isGearNumberVisible(this),
                SkinPreferences.isRpmInThousands(this));
    }

    private void applySnapshot(
            SkinSettingsSession.Snapshot snapshot,
            boolean forceReload) {
        if (!forceReload && snapshot.equals(activeSnapshot)) {
            return;
        }
        View replacement = SkinRegistry.createRenderer(
                this,
                snapshot.skinId,
                snapshot.settings,
                snapshot.speedDisplayMode);
        clusterRenderer = (ClusterRenderer) replacement;
        clusterRenderer.setGearNumberVisible(snapshot.gearNumberVisible);
        clusterRenderer.setRpmInThousands(snapshot.rpmInThousands);
        activeSnapshot = snapshot;
        updateDemoSweep();
        View scene = PreviewSystemIcons.withMap(replacement, snapshot.skinId);
        scene.setBackgroundColor(PreviewAppearance.backgroundColor(BuildConfig.DEMO_MODE));
        if (rendererView != null) {
            rootView.removeView(rendererView);
        }
        rendererView = scene;
        syncRendererVisibility();
        updateRendererState();
        if (demoSystemIconsView != null) rootView.removeView(demoSystemIconsView);
        demoSystemIconsView = PreviewSystemIcons.create(this, snapshot.skinId);
        if (demoSystemIconsView != null) {
            rootView.addView(demoSystemIconsView, Math.min(1, rootView.getChildCount()),
                    new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT));
            PreviewSystemIcons.update(demoSystemIconsView, lastState);
        }
    }

    private void updateDemoSweep() {
        if (BuildConfig.DEMO_MODE && dataSource instanceof DemoClusterDataSource) {
            ((DemoClusterDataSource) dataSource).setLevelSweep(
                    SkinRegistry.GRAN_TURISMO.equals(activeSnapshot.skinId));
        }
    }

    private void updateRendererState() {
        // Keep raw telemetry for future previews and trip accounting. Project
        // only the display state, including before the next bus update.
        long nowMs = SystemClock.elapsedRealtime();
        boolean fallbackActive = StationarySpeedDisplayFallback.isActive(lastState, nowMs);
        ClusterState displayState = lastState.withFuelTankCapacity(
                activeSnapshot.fuelTankCapacityLiters);
        if (fallbackActive) {
            displayState = displayState.withStationaryDisplaySpeed();
        }
        if (stationarySpeedDisplayFallbackActive != fallbackActive) {
            stationarySpeedDisplayFallbackActive = fallbackActive;
            DiagnosticLog.info(
                    "vehicle_speed",
                    "stationary_display_fallback_changed",
                    "active", String.valueOf(fallbackActive),
                    "raw_speed_kph", String.valueOf(lastState.speedKph),
                    "display_speed_kph", String.valueOf(displayState.speedKph),
                    "engine_state", String.valueOf(lastState.engineState),
                    "engine_state_age_ms", age(nowMs, lastState.engineStateUpdatedAtMs),
                    "park_valid", String.valueOf(lastState.parkStateValid),
                    "in_park", String.valueOf(lastState.inPark),
                    "park_state_age_ms", age(nowMs, lastState.parkStateUpdatedAtMs));
        }
        clusterRenderer.setClusterState(displayState);
    }

    private void addDemoTouchLayer() {
        View touchLayer = new View(this);
        touchLayer.setBackgroundColor(Color.TRANSPARENT);
        touchLayer.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, MotionEvent event) {
                if (event.getAction() != MotionEvent.ACTION_UP) {
                    return true;
                }
                view.performClick();
                if (DemoSpeedometerHotspot.contains(
                        event.getX(),
                        event.getY(),
                        view.getWidth(),
                        view.getHeight())) {
                    ((DemoClusterDataSource) dataSource).requestEngineStop();
                } else {
                    returnToSettings();
                }
                return true;
            }
        });
        rootView.addView(
                touchLayer,
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT));
    }

    private void showTripSummary(TripSummary summary) {
        DiagnosticLog.info(
                "trip",
                "summary_shown",
                "distance_km", String.valueOf(summary.distanceKm),
                "distance_valid", String.valueOf(summary.distanceValid),
                "duration_ms", String.valueOf(summary.durationMs),
                "duration_valid", String.valueOf(summary.durationValid),
                "consumption_valid", String.valueOf(summary.consumptionValid));
        removeTripSummary();
        tripSummaryLayerStore.setRendererSuppressed(true);
        tripSummaryLayers.onSummaryShown();
        syncRendererVisibility();
        final TripSummaryView summaryView =
                new TripSummaryView(this, summary);
        tripSummaryView = summaryView;
        summaryView.setOnDismissListener(
                new TripSummaryView.OnDismissListener() {
                    @Override
                    public void onDismiss() {
                        if (tripSummaryView == summaryView) {
                            DiagnosticLog.info("trip", "summary_dismissed");
                            tripSummaryLayers.onSummaryDismissed();
                            removeTripSummary();
                            syncRendererVisibility();
                        }
                    }
                });
        if (BuildConfig.DEMO_MODE) {
            summaryView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    returnToSettings();
                }
            });
        }
        rootView.addView(
                summaryView,
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT));
    }

    private void removeTripSummary() {
        if (tripSummaryView == null) {
            return;
        }
        DiagnosticLog.info("trip", "summary_view_removed");
        rootView.removeView(tripSummaryView);
        tripSummaryView = null;
    }

    private void syncRendererVisibility() {
        boolean keepScreenOn = !clusterWorkStopped && tripSummaryLayers != null
                && (tripSummaryLayers.isRendererVisible() || tripSummaryLayers.isSummaryVisible());
        if (keepScreenOn) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
        if (!keepScreenStateInitialized || lastKeepScreenOn != keepScreenOn) {
            keepScreenStateInitialized = true;
            lastKeepScreenOn = keepScreenOn;
            DiagnosticLog.info(
                    "cluster_window",
                    "keep_screen_on_changed",
                    "enabled", String.valueOf(keepScreenOn),
                    "renderer_visible", String.valueOf(
                            tripSummaryLayers != null
                                    && tripSummaryLayers.isRendererVisible()),
                    "summary_visible", String.valueOf(
                            tripSummaryLayers != null
                                    && tripSummaryLayers.isSummaryVisible()),
                    "work_stopped", String.valueOf(clusterWorkStopped));
        }
        if (rendererView == null) {
            return;
        }
        if (tripSummaryLayers.isRendererVisible()) {
            if (rendererView.getParent() == null) {
                rootView.addView(
                        rendererView,
                        0,
                        new FrameLayout.LayoutParams(
                                FrameLayout.LayoutParams.MATCH_PARENT,
                                FrameLayout.LayoutParams.MATCH_PARENT));
            }
        } else if (rendererView.getParent() == rootView) {
            rootView.removeView(rendererView);
        }
    }

    private void logTripTelemetryIfDue(ClusterState state) {
        long nowMs = SystemClock.elapsedRealtime();
        // Opt-in only, so no build logs vehicle telemetry continuously:
        // adb shell setprop log.tag.H9TripTelemetry DEBUG
        if (!TripTelemetryDiagnostics.shouldLog(
                Log.isLoggable(TRIP_TELEMETRY_TAG, Log.DEBUG),
                lastTripTelemetryLogAtMs,
                nowMs)) {
            return;
        }
        TripTelemetry telemetry = TripTelemetry.from(state, nowMs);
        Log.d(
                TRIP_TELEMETRY_TAG,
                TripTelemetryDiagnostics.format(
                        telemetry,
                        telemetry.journeyOdometerKm,
                        state.rpm,
                        state.rpmUpdatedAtMs));
        lastTripTelemetryLogAtMs = nowMs;
    }

    private void logDiagnosticSnapshotIfDue(ClusterState state) {
        long nowMs = SystemClock.elapsedRealtime();
        if (lastDiagnosticSnapshotAtMs >= 0L
                && nowMs >= lastDiagnosticSnapshotAtMs
                && nowMs - lastDiagnosticSnapshotAtMs < DIAGNOSTIC_SNAPSHOT_MS) {
            return;
        }
        DiagnosticLog.info(
                "cluster_state",
                "snapshot",
                "speed_kph", String.valueOf(state.speedKph),
                "display_speed_kph", String.valueOf(
                        StationarySpeedDisplayFallback.resolveSpeedKph(state, nowMs)),
                "stationary_display_fallback", String.valueOf(
                        StationarySpeedDisplayFallback.isActive(state, nowMs)),
                "rpm", String.valueOf(state.rpm),
                "rpm_age_ms", age(nowMs, state.rpmUpdatedAtMs),
                "gear_selector", state.gearSelector.isEmpty()
                        ? "unknown"
                        : state.gearSelector,
                "gear_selector_age_ms", age(
                        nowMs,
                        state.gearSelectorObservedAtMs),
                "journey_km", String.valueOf(state.dayKm),
                "journey_age_ms", age(nowMs, state.journeyOdometerUpdatedAtMs),
                "journey_consumption", String.valueOf(
                        state.journeyAverageFuelConsumption),
                "journey_consumption_age_ms", age(
                        nowMs,
                        state.journeyAverageFuelConsumptionUpdatedAtMs),
                "transmission_temp_c", String.valueOf(
                        state.transmissionTemperatureC),
                "transmission_temp_age_ms", age(
                        nowMs,
                        state.transmissionTemperatureUpdatedAtMs),
                "trip_active", String.valueOf(
                        tripCoordinator != null && tripCoordinator.isTripActive()));
        lastDiagnosticSnapshotAtMs = nowMs;
    }

    private static String age(long nowMs, long updatedAtMs) {
        return updatedAtMs > 0L && nowMs >= updatedAtMs
                ? String.valueOf(nowMs - updatedAtMs)
                : "unavailable";
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!ensureCorrectDisplay()) {
            return;
        }
        hideSystemUi();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        ensureCorrectDisplay();
    }

    @Override
    protected void onDestroy() {
        DiagnosticLog.info("cluster_activity", "destroy");
        AppLanguage.preferences(this)
                .unregisterOnSharedPreferenceChangeListener(languageListener);
        ClusterWindowRegistry.unregister(this);
        stopClusterWork();
        super.onDestroy();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putBoolean(
                STATE_USER_REQUEST_CONSUMED,
                userRequestedRendererEvent.isConsumed());
        super.onSaveInstanceState(outState);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (shouldReturnToSettingsOnInteraction()) {
            returnToSettings();
            return;
        }
        super.onBackPressed();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemUi();
        }
    }

    private void hideSystemUi() {
        getWindow().getDecorView().setSystemUiVisibility(IMMERSIVE_FLAGS);
    }

    private boolean ensureCorrectDisplay() {
        int actualDisplayId = getWindowManager().getDefaultDisplay().getDisplayId();
        if (ClusterDisplayPolicy.canRenderOnDisplay(
                BuildConfig.DEMO_MODE,
                actualDisplayId)) {
            if (!BuildConfig.DEMO_MODE) {
                ClusterDisplayRecovery.confirmOnClusterDisplay();
            }
            return true;
        }
        if (displayMismatchHandled) {
            return false;
        }
        displayMismatchHandled = true;
        Log.e(TAG, "Rejecting cluster window on Display " + actualDisplayId);
        DiagnosticLog.error(
                "cluster_activity",
                "wrong_display",
                "actual_display", String.valueOf(actualDisplayId));
        String message = ClusterLauncher.isClusterDisplayAvailable(this)
                ? getString(R.string.cluster_moving)
                : getString(R.string.cluster_waiting);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        boolean userRequested = getIntent() != null
                && getIntent().getBooleanExtra(EXTRA_USER_REQUESTED, false);
        ClusterDisplayRecovery.request(getApplicationContext(), userRequested);
        stopClusterWork();
        finishAndRemoveTask();
        return false;
    }

    private boolean shouldReturnToSettingsOnInteraction() {
        return ClusterDisplayPolicy.shouldReturnToSettingsOnInteraction(
                BuildConfig.DEMO_MODE,
                getIntent().getBooleanExtra(EXTRA_SINGLE_DISPLAY_FALLBACK, false));
    }

    @SuppressWarnings("deprecation")
    private void returnToSettings() {
        int currentDisplayId = getWindowManager().getDefaultDisplay().getDisplayId();
        // A demo tap can come from the dashboard or the trip summary. On a
        // second screen, launching singleTask settings here would move them off Display 0.
        if (currentDisplayId == ClusterDisplayPolicy.CLUSTER_DISPLAY_ID
                || !shouldReturnToSettingsOnInteraction()) {
            return;
        }
        Intent settingsIntent = new Intent(this, SettingsActivity.class);
        settingsIntent.addFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        ActivityOptions options = ActivityOptions.makeBasic();
        options.setLaunchDisplayId(currentDisplayId);
        startActivity(settingsIntent, options.toBundle());
        finish();
    }
}
