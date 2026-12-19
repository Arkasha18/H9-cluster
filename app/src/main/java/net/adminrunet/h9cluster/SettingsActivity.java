package net.adminrunet.h9cluster;

import net.adminrunet.h9cluster.skins.SkinSettings;

import net.adminrunet.h9cluster.skins.SpeedDisplayMode;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Window;

import java.util.Map;

/** Main-display settings window. Boot startup never opens this activity. */
public final class SettingsActivity extends Activity {
    private static final String STATE_HAS_DRAFT = "draft_present";
    private static final String STATE_DRAFT_SKIN = "draft_skin";
    private static final String STATE_DRAFT_SETTINGS = "draft_settings";
    private static final String STATE_OTHER_DRAFTS = "other_skin_drafts";
    private static final String STATE_DRAFT_SPEED_MODE = "draft_speed_mode";
    private static final String STATE_DRAFT_FUEL_CAPACITY = "draft_fuel_capacity";
    private static final String STATE_DRAFT_GEAR_VISIBLE = "draft_gear_visible";
    private static final String STATE_DRAFT_RPM_THOUSANDS = "draft_rpm_in_thousands";
    private static final String STATE_UNSAVED_PREVIEW = "unsaved_preview";

    private SkinSettingsSession session;
    private SettingsView settingsView;
    private boolean unsavedPreviewActive;
    private UpdateManager updateManager;
    private LogUploadManager logUploadManager;
    private VehicleIdentityReader identityReader;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(AppLanguage.wrap(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setStatusBarColor(0xFF071014);
        getWindow().setNavigationBarColor(0xFF071014);
        getWindow().getDecorView().setBackgroundColor(Color.BLACK);
        AutostartPreferences.setAutostartSuspended(this, false);
        session = new SkinSettingsSession(
                SkinPreferences.getSelectedSkin(this),
                new SkinSettingsSession.Loader() {
                    @Override
                    public SkinSettings load(String skinId) {
                        return SkinSettingsStore.load(
                                SettingsActivity.this,
                                skinId);
                    }
                });
        session.selectSpeedDisplayMode(
                SkinPreferences.getSpeedDisplayMode(this));
        session.selectFuelTankCapacity(
                SkinPreferences.getFuelTankCapacityLiters(this));
        session.setGearNumberVisible(SkinPreferences.isGearNumberVisible(this));
        session.setRpmInThousands(SkinPreferences.isRpmInThousands(this));
        restoreDraft(savedInstanceState);
        settingsView = new SettingsView(
                this,
                session,
                new SettingsView.Listener() {
                    @Override
                    public void onDraftChanged(
                            SkinSettingsSession.Snapshot draft) {
                        if (ClusterLauncher.previewOnClusterDisplay(
                                SettingsActivity.this,
                                draft)) {
                            unsavedPreviewActive = true;
                        }
                    }

                    @Override
                    public void onSaveRequested(
                            SkinSettingsSession.Snapshot draft) {
                        SkinPreferences.setSelectedSkin(
                                SettingsActivity.this,
                                draft.skinId);
                        SkinPreferences.setSpeedDisplayMode(
                                SettingsActivity.this,
                                draft.speedDisplayMode);
                        SkinPreferences.setFuelTankCapacityLiters(
                                SettingsActivity.this,
                                draft.fuelTankCapacityLiters);
                        SkinPreferences.setGearNumberVisible(
                                SettingsActivity.this,
                                draft.gearNumberVisible);
                        SkinPreferences.setRpmInThousands(
                                SettingsActivity.this,
                                draft.rpmInThousands);
                        for (Map.Entry<String, SkinSettings> entry
                                : session.drafts().entrySet()) {
                            SkinSettingsStore.save(
                                    SettingsActivity.this,
                                    entry.getKey(),
                                    entry.getValue());
                        }
                        unsavedPreviewActive = false;
                        boolean launched =
                                ClusterLauncher.applyOnClusterDisplay(
                                        SettingsActivity.this);
                        settingsView.showSaveResult(launched);
                    }

                    @Override
                    public void onLanguageRequested(String languageTag) {
                        // Stored at once; a running cluster window hears the
                        // change itself, and this screen is rebuilt in the new
                        // language with the unsaved draft carried over.
                        AppLanguage.set(SettingsActivity.this, languageTag);
                        recreate();
                    }

                    @Override
                    public void onCheckForUpdatesRequested() {
                        if (updateManager != null) {
                            updateManager.checkForUpdatesManually();
                        }
                    }

                    @Override
                    public void onSendLogsRequested() {
                        if (logUploadManager != null) {
                            logUploadManager.uploadLastDay();
                        }
                    }

                    @Override
                    public void onExitRequested() {
                        exitApplication();
                    }
                });
        setContentView(settingsView);
        settingsView.setMachineIdentity(MachineIdentity.current(this));

        identityReader = new VehicleIdentityReader(
                this,
                new VehicleIdentityReader.Listener() {
                    @Override
                    public void onIdentity(MachineIdentity.Identity identity) {
                        settingsView.setMachineIdentity(identity);
                    }
                });
        identityReader.start();

        logUploadManager = new LogUploadManager(
                this,
                new LogUploadManager.Listener() {
                    @Override
                    public void onUploadStarted(String machineId) {
                        settingsView.showLogUploadStarted(machineId);
                    }

                    @Override
                    public void onUploadFinished(LogUploadManager.Result result) {
                        settingsView.showLogUploadResult(result);
                    }
                });

        boolean updatesEnabled = !BuildConfig.DEBUG && !BuildConfig.DEMO_MODE;
        updateManager = new UpdateManager(
                this,
                BuildConfig.VERSION_NAME,
                updatesEnabled);
        updateManager.checkForUpdates();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (session == null) {
            return;
        }
        SkinSettingsSession.Snapshot draft = session.snapshot();
        outState.putBoolean(STATE_HAS_DRAFT, true);
        outState.putString(STATE_DRAFT_SKIN, draft.skinId);
        outState.putBundle(
                STATE_DRAFT_SETTINGS,
                SkinSettingsTransport.toBundle(draft.settings));
        Bundle others = new Bundle();
        for (Map.Entry<String, SkinSettings> entry : session.drafts().entrySet()) {
            if (!entry.getKey().equals(draft.skinId)) {
                others.putBundle(entry.getKey(), SkinSettingsTransport.toBundle(entry.getValue()));
            }
        }
        outState.putBundle(STATE_OTHER_DRAFTS, others);
        outState.putString(STATE_DRAFT_SPEED_MODE, draft.speedDisplayMode.key());
        outState.putInt(STATE_DRAFT_FUEL_CAPACITY, draft.fuelTankCapacityLiters);
        outState.putBoolean(STATE_DRAFT_GEAR_VISIBLE, draft.gearNumberVisible);
        outState.putBoolean(STATE_DRAFT_RPM_THOUSANDS, draft.rpmInThousands);
        outState.putBoolean(STATE_UNSAVED_PREVIEW, unsavedPreviewActive);
    }

    /** Brings unsaved edits back after the screen was rebuilt, e.g. by a language change. */
    private void restoreDraft(Bundle state) {
        if (state == null || !state.getBoolean(STATE_HAS_DRAFT, false)) {
            return;
        }
        Bundle others = state.getBundle(STATE_OTHER_DRAFTS);
        if (others != null) {
            for (String id : others.keySet()) {
                session.selectSkin(id);
                session.updateSettings(SkinSettingsTransport.fromBundle(others.getBundle(id)));
            }
        }
        session.selectSkin(state.getString(STATE_DRAFT_SKIN));
        Bundle settings = state.getBundle(STATE_DRAFT_SETTINGS);
        if (settings != null) {
            session.updateSettings(SkinSettingsTransport.fromBundle(settings));
        }
        session.selectSpeedDisplayMode(
                SpeedDisplayMode.fromKey(state.getString(STATE_DRAFT_SPEED_MODE)));
        session.selectFuelTankCapacity(state.getInt(
                STATE_DRAFT_FUEL_CAPACITY,
                SkinPreferences.getFuelTankCapacityLiters(this)));
        session.setGearNumberVisible(state.getBoolean(
                STATE_DRAFT_GEAR_VISIBLE,
                SkinPreferences.isGearNumberVisible(this)));
        session.setRpmInThousands(state.getBoolean(
                STATE_DRAFT_RPM_THOUSANDS,
                SkinPreferences.isRpmInThousands(this)));
        unsavedPreviewActive = state.getBoolean(STATE_UNSAVED_PREVIEW, false);
    }

    @Override
    protected void onResume() {
        super.onResume();
        settingsView.setMachineIdentity(MachineIdentity.current(this));
        if (updateManager != null) {
            updateManager.onResume();
        }
    }

    @Override
    public void onBackPressed() {
        restorePersistedPreview();
        super.onBackPressed();
    }

    @Override
    protected void onStop() {
        if (isFinishing()) {
            restorePersistedPreview();
        }
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        if (updateManager != null) {
            updateManager.destroy();
        }
        if (logUploadManager != null) {
            logUploadManager.destroy();
        }
        if (identityReader != null) {
            identityReader.stop();
        }
        super.onDestroy();
    }

    private void restorePersistedPreview() {
        if (unsavedPreviewActive) {
            unsavedPreviewActive = false;
            ClusterLauncher.applyOnClusterDisplay(this);
        }
    }

    /**
     * Closes the cluster window on Display 2 first, otherwise it would keep
     * reading vehicle data after the settings window is gone. The unsaved
     * preview is dropped so leaving the screen cannot restart the cluster.
     */
    private void exitApplication() {
        DiagnosticLog.info("settings", "exit_application_requested");
        unsavedPreviewActive = false;
        AutostartPreferences.setAutostartSuspended(this, true);
        ClusterDisplayRecovery.cancel();
        ClusterWindowRegistry.closeAll();
        finishAndRemoveTask();
    }
}
