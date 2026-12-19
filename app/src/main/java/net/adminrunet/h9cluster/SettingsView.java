package net.adminrunet.h9cluster;

import net.adminrunet.h9cluster.skins.SkinRegistry;
import net.adminrunet.h9cluster.skins.SkinSettings;
import net.adminrunet.h9cluster.skins.SkinSettingsProvider;
import net.adminrunet.h9cluster.skins.RpmDisplayMode;
import net.adminrunet.h9cluster.skins.SpeedDisplayMode;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.text.InputType;
import android.view.MotionEvent;
import android.view.View;
import android.widget.EditText;

import java.util.Locale;

/** Touch settings surface kept dependency-free for the Android 9 head unit. */
@SuppressLint("ViewConstructor")
public final class SettingsView extends View {
    private static final float LOGICAL_WIDTH = 960.0f;
    private static final float LOGICAL_HEIGHT = 540.0f;
    private static final int COLOR_BACKGROUND = 0xFF071014;
    private static final int COLOR_CARD_SELECTED = 0xFF17343A;
    private static final int COLOR_TEXT = 0xFFF2F5F7;
    private static final int COLOR_MUTED = 0xFF98A7AE;
    private static final int COLOR_ACCENT = 0xFF31D7C5;
    private static final int COLOR_DANGER = 0xFFE2574C;
    private static final float SUPPORT_CARD_LEFT = 10.0f;
    private static final float SUPPORT_CARD_TOP = 8.0f;
    private static final float SUPPORT_CARD_RIGHT = 179.0f;
    private static final float SUPPORT_CARD_BOTTOM = 158.0f;
    private static final float SUPPORT_QR_LEFT = 39.0f;
    private static final float SUPPORT_QR_TOP = 11.0f;
    private static final float SUPPORT_QR_MODULE_SIZE = 3.0f;
    private static final SkinRegistry.Definition[] SKINS =
            SkinRegistry.getDefinitions();
    private static final SpeedDisplayMode[] SPEED_MODES = {
            SpeedDisplayMode.REAL,
            SpeedDisplayMode.FACTORY_PLUS_4_5_PERCENT,
            SpeedDisplayMode.FACTORY_PLUS_5_KPH,
    };
    private static final int[] SPEED_MODE_TITLES = {
            R.string.speed_mode_actual,
            R.string.speed_mode_factory_percent,
            R.string.speed_mode_factory_kmh,
    };
    private static final float CONFIGURE_LEFT = 590.0f;
    private static final float CONFIGURE_RIGHT = 850.0f;
    private static final float CONFIGURE_TOP = 318.0f;
    private static final float CONFIGURE_BOTTOM = 360.0f;
    private static final float SAVE_LEFT = 350.0f;
    private static final float SAVE_RIGHT = 850.0f;
    private static final float SAVE_TOP = 368.0f;
    private static final float SAVE_BOTTOM = 416.0f;
    private static final float STATUS_BASELINE = 440.0f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final SkinSettingsSession session;
    private final Listener listener;
    private String status = "";
    private MachineIdentity.Identity machineIdentity;
    private float contentScale = 1.0f;
    private float contentOffsetX;
    private float contentOffsetY;

    interface Listener {
        void onDraftChanged(SkinSettingsSession.Snapshot draft);

        void onSaveRequested(SkinSettingsSession.Snapshot draft);

        /** The driver picked an app language; it is applied and stored at once. */
        void onLanguageRequested(String languageTag);

        void onCheckForUpdatesRequested();

        void onSendLogsRequested();

        void onExitRequested();
    }

    SettingsView(
            Context context,
            SkinSettingsSession session,
            Listener listener) {
        super(context);
        this.session = session;
        this.listener = listener;
        machineIdentity = MachineIdentity.current(context);
        setBackgroundColor(COLOR_BACKGROUND);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.drawColor(COLOR_BACKGROUND);
        contentScale = Math.min(
                getWidth() / LOGICAL_WIDTH,
                getHeight() / LOGICAL_HEIGHT);
        contentOffsetX = (getWidth() - LOGICAL_WIDTH * contentScale) * 0.5f;
        contentOffsetY = (getHeight() - LOGICAL_HEIGHT * contentScale) * 0.5f;

        int save = canvas.save();
        canvas.translate(contentOffsetX, contentOffsetY);
        canvas.scale(contentScale, contentScale);

        drawSupportProjectQr(canvas);
        drawCenteredText(canvas, "H9 Cluster", 480.0f, 54.0f, 34.0f, COLOR_TEXT, true);
        drawCenteredText(
                canvas,
                getContext().getString(R.string.settings_developer),
                480.0f,
                84.0f,
                18.0f,
                COLOR_ACCENT,
                false);
        drawCenteredText(
                canvas,
                getContext().getString(
                        machineIdentity.isVinBased()
                                ? R.string.settings_machine_code
                                : R.string.settings_install_code,
                        machineIdentity.code),
                480.0f,
                111.0f,
                17.0f,
                machineIdentity.isVinBased() ? COLOR_ACCENT : COLOR_TEXT,
                true);
        drawCenteredText(
                canvas,
                BuildConfig.DEMO_MODE
                        ? getContext().getString(R.string.settings_choose_theme_demo)
                        : getContext().getString(R.string.settings_choose_theme_hint),
                480.0f,
                137.0f,
                14.0f,
                COLOR_MUTED,
                false);

        drawLanguageControl(canvas);
        drawSkinSelector(canvas);
        drawSpeedControl(canvas);
        drawFuelControl(canvas);
        drawReadoutControls(canvas);

        boolean configurable = selectedDefinition().hasSettings();
        if (configurable) {
            drawConfigureButton(canvas);
        }

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(COLOR_ACCENT);
        canvas.drawRoundRect(
                SAVE_LEFT,
                SAVE_TOP,
                SAVE_RIGHT,
                SAVE_BOTTOM,
                14.0f,
                14.0f,
                paint);
        drawCenteredText(
                canvas,
                saveButtonTitle(),
                (SAVE_LEFT + SAVE_RIGHT) * 0.5f,
                SAVE_TOP + 36.0f,
                19.0f,
                Color.BLACK,
                true);

        drawCenteredText(
                canvas,
                status.length() == 0
                        ? BuildConfig.DEMO_MODE
                                ? getContext().getString(R.string.settings_demo_data_only)
                                : getContext().getString(R.string.settings_autostart_hint)
                        : status,
                480.0f,
                STATUS_BASELINE,
                16.0f,
                status.length() == 0 ? COLOR_MUTED : COLOR_ACCENT,
                false);

        drawExitButton(canvas);
        if (logsEnabled()) {
            drawLogButton(canvas);
        }
        if (updatesEnabled()) {
            drawUpdateButton(canvas);
        }

        canvas.restoreToCount(save);
    }

    private void drawSupportProjectQr(Canvas canvas) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(COLOR_CARD_SELECTED);
        canvas.drawRoundRect(
                SUPPORT_CARD_LEFT,
                SUPPORT_CARD_TOP,
                SUPPORT_CARD_RIGHT,
                SUPPORT_CARD_BOTTOM,
                12.0f,
                12.0f,
                paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.5f);
        paint.setColor(COLOR_ACCENT);
        canvas.drawRoundRect(
                SUPPORT_CARD_LEFT,
                SUPPORT_CARD_TOP,
                SUPPORT_CARD_RIGHT,
                SUPPORT_CARD_BOTTOM,
                12.0f,
                12.0f,
                paint);

        boolean antiAlias = paint.isAntiAlias();
        paint.setAntiAlias(false);
        paint.setStyle(Paint.Style.FILL);
        float qrSize = SupportProjectQr.MODULE_COUNT * SUPPORT_QR_MODULE_SIZE;
        paint.setColor(Color.WHITE);
        canvas.drawRect(
                SUPPORT_QR_LEFT,
                SUPPORT_QR_TOP,
                SUPPORT_QR_LEFT + qrSize,
                SUPPORT_QR_TOP + qrSize,
                paint);
        paint.setColor(Color.BLACK);
        for (int row = 0; row < SupportProjectQr.MODULE_COUNT; row++) {
            for (int column = 0; column < SupportProjectQr.MODULE_COUNT; column++) {
                if (!SupportProjectQr.isDarkModule(row, column)) {
                    continue;
                }
                float left = SUPPORT_QR_LEFT + column * SUPPORT_QR_MODULE_SIZE;
                float top = SUPPORT_QR_TOP + row * SUPPORT_QR_MODULE_SIZE;
                canvas.drawRect(
                        left,
                        top,
                        left + SUPPORT_QR_MODULE_SIZE,
                        top + SUPPORT_QR_MODULE_SIZE,
                        paint);
            }
        }
        paint.setAntiAlias(antiAlias);

        drawCenteredText(
                canvas,
                getContext().getString(R.string.settings_support_project),
                (SUPPORT_CARD_LEFT + SUPPORT_CARD_RIGHT) * 0.5f,
                149.0f,
                13.0f,
                COLOR_TEXT,
                true);
    }

    private String saveButtonTitle() {
        if (!selectedDefinition().hasRenderer()) {
            return getContext().getString(R.string.settings_save_stock);
        }
        return BuildConfig.DEMO_MODE
                ? getContext().getString(R.string.settings_save_demo)
                : getContext().getString(R.string.settings_save_cluster);
    }

    private void drawExitButton(Canvas canvas) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2.0f);
        paint.setColor(COLOR_DANGER);
        canvas.drawRoundRect(
                SettingsExitButton.LEFT,
                SettingsExitButton.TOP,
                SettingsExitButton.RIGHT,
                SettingsExitButton.BOTTOM,
                12.0f,
                12.0f,
                paint);
        drawCenteredText(
                canvas,
                getContext().getString(R.string.settings_exit_app),
                480.0f,
                SettingsExitButton.TOP + 29.0f,
                17.0f,
                COLOR_DANGER,
                true);
    }

    private void drawUpdateButton(Canvas canvas) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2.0f);
        paint.setColor(COLOR_ACCENT);
        canvas.drawRoundRect(
                SettingsUpdateButton.LEFT,
                SettingsUpdateButton.TOP,
                SettingsUpdateButton.RIGHT,
                SettingsUpdateButton.BOTTOM,
                12.0f,
                12.0f,
                paint);
        drawCenteredText(
                canvas,
                getContext().getString(R.string.settings_check_update),
                (SettingsUpdateButton.LEFT + SettingsUpdateButton.RIGHT) * 0.5f,
                SettingsUpdateButton.TOP + 29.0f,
                16.0f,
                COLOR_ACCENT,
                true);
    }

    private void drawLogButton(Canvas canvas) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2.0f);
        paint.setColor(COLOR_ACCENT);
        canvas.drawRoundRect(
                SettingsLogButton.LEFT,
                SettingsLogButton.TOP,
                SettingsLogButton.RIGHT,
                SettingsLogButton.BOTTOM,
                12.0f,
                12.0f,
                paint);
        drawCenteredText(
                canvas,
                getContext().getString(R.string.settings_send_logs),
                (SettingsLogButton.LEFT + SettingsLogButton.RIGHT) * 0.5f,
                SettingsLogButton.TOP + 29.0f,
                16.0f,
                COLOR_ACCENT,
                true);
    }

    private void drawConfigureButton(Canvas canvas) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(COLOR_CARD_SELECTED);
        canvas.drawRoundRect(
                CONFIGURE_LEFT,
                CONFIGURE_TOP,
                CONFIGURE_RIGHT,
                CONFIGURE_BOTTOM,
                12.0f,
                12.0f,
                paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2.0f);
        paint.setColor(COLOR_ACCENT);
        canvas.drawRoundRect(
                CONFIGURE_LEFT,
                CONFIGURE_TOP,
                CONFIGURE_RIGHT,
                CONFIGURE_BOTTOM,
                12.0f,
                12.0f,
                paint);
        drawCenteredText(
                canvas,
                getContext().getString(R.string.settings_theme_settings),
                (CONFIGURE_LEFT + CONFIGURE_RIGHT) * 0.5f,
                CONFIGURE_TOP + 31.0f,
                17.0f,
                COLOR_TEXT,
                true);
    }

    private void drawSkinSelector(Canvas canvas) {
        SkinRegistry.Definition option = selectedDefinition();
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(COLOR_CARD_SELECTED);
        canvas.drawRoundRect(110.0f, 160.0f, 850.0f, 252.0f, 16.0f, 16.0f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2.0f);
        paint.setColor(COLOR_ACCENT);
        canvas.drawRoundRect(110.0f, 160.0f, 850.0f, 252.0f, 16.0f, 16.0f, paint);

        drawLeftText(canvas, getContext().getString(R.string.settings_cluster_theme), 140.0f, 184.0f, 15.0f, COLOR_MUTED, false);
        drawLeftText(canvas, getContext().getString(option.titleRes), 140.0f, 212.0f, 21.0f, COLOR_TEXT, true);
        drawLeftText(
                canvas,
                getContext().getString(option.descriptionRes),
                140.0f,
                236.0f,
                15.0f,
                COLOR_MUTED,
                false);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2.0f);
        paint.setColor(COLOR_ACCENT);
        canvas.drawLine(794.0f, 198.0f, 808.0f, 212.0f, paint);
        canvas.drawLine(808.0f, 212.0f, 822.0f, 198.0f, paint);
    }

    private void drawLanguageControl(Canvas canvas) {
        drawRightText(
                canvas,
                getContext().getString(R.string.settings_language),
                SettingsLanguageControl.LABEL_RIGHT,
                SettingsLanguageControl.LABEL_BASELINE,
                13.0f,
                COLOR_MUTED,
                false);
        String current = AppLanguage.get(getContext());
        int[] titles = {
                R.string.language_follow_system,
                R.string.language_russian,
                R.string.language_english,
        };
        for (int index = 0; index < SettingsLanguageControl.SEGMENT_COUNT; index++) {
            boolean selected = SettingsLanguageControl.TAGS[index].equals(current);
            float left = SettingsLanguageControl.segmentLeft(index);
            float right = SettingsLanguageControl.segmentRight(index);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(selected ? COLOR_ACCENT : COLOR_CARD_SELECTED);
            canvas.drawRoundRect(
                    left,
                    SettingsLanguageControl.TOP,
                    right,
                    SettingsLanguageControl.BOTTOM,
                    10.0f,
                    10.0f,
                    paint);
            String title = getContext().getString(titles[index]);
            // "Follow system" is the longest label: shrink it instead of clipping it.
            float size = 14.0f;
            configureText(size, Color.BLACK, Paint.Align.CENTER, selected);
            float available = SettingsLanguageControl.segmentWidth() - 12.0f;
            float width = paint.measureText(title);
            if (width > available) {
                size = size * available / width;
            }
            drawCenteredText(
                    canvas,
                    title,
                    SettingsLanguageControl.segmentCenterX(index),
                    SettingsLanguageControl.TEXT_BASELINE,
                    size,
                    selected ? Color.BLACK : COLOR_TEXT,
                    selected);
        }
    }

    private void drawSpeedControl(Canvas canvas) {
        drawLeftText(
                canvas,
                getContext().getString(R.string.settings_speedometer),
                SettingsSpeedControl.LABEL_X,
                SettingsSpeedControl.LABEL_BASELINE,
                15.0f,
                COLOR_MUTED,
                false);

        SpeedDisplayMode current = session.snapshot().speedDisplayMode;
        for (int index = 0;
                index < SettingsSpeedControl.SEGMENT_COUNT;
                index++) {
            boolean selected = SPEED_MODES[index] == current;
            float left = SettingsSpeedControl.segmentLeft(index);
            float right = SettingsSpeedControl.segmentRight(index);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(selected ? COLOR_ACCENT : COLOR_CARD_SELECTED);
            canvas.drawRoundRect(
                    left,
                    SettingsSpeedControl.TOP,
                    right,
                    SettingsSpeedControl.BOTTOM,
                    12.0f,
                    12.0f,
                    paint);
            if (!selected) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(2.0f);
                paint.setColor(COLOR_CARD_SELECTED);
                canvas.drawRoundRect(
                        left,
                        SettingsSpeedControl.TOP,
                        right,
                        SettingsSpeedControl.BOTTOM,
                        12.0f,
                        12.0f,
                        paint);
            }
            drawCenteredText(
                    canvas,
                    getContext().getString(SPEED_MODE_TITLES[index]),
                    SettingsSpeedControl.segmentCenterX(index),
                    SettingsSpeedControl.TEXT_BASELINE,
                    15.0f,
                    selected ? Color.BLACK : COLOR_TEXT,
                    selected);
        }
    }

    private void drawFuelControl(Canvas canvas) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(COLOR_ACCENT);
        canvas.drawRoundRect(
                SettingsFuelControl.LEFT, SettingsFuelControl.TOP,
                SettingsFuelControl.RIGHT, SettingsFuelControl.BOTTOM,
                12.0f, 12.0f, paint);
        drawCenteredText(canvas, getContext().getString(R.string.settings_tank_size),
                SettingsFuelControl.centerX(), 334.0f, 13.0f, Color.BLACK, false);
        drawCenteredText(
                canvas,
                getContext().getString(R.string.settings_tank_change,
                        session.snapshot().fuelTankCapacityLiters),
                SettingsFuelControl.centerX(),
                SettingsFuelControl.TEXT_BASELINE,
                15.0f,
                Color.BLACK,
                true);
    }

    private String rpmExample(boolean enabled) {
        RpmDisplayMode mode = RpmDisplayMode.fromThousands(enabled);
        return mode.digits(1200) + " " + getContext().getString(mode.unitRes);
    }

    private void drawReadoutControls(Canvas canvas) {
        SkinSettingsSession.Snapshot draft = session.snapshot();
        drawCheckbox(canvas, SettingsFuelControl.TOP, SettingsFuelControl.BOTTOM,
                draft.rpmInThousands, getContext().getString(R.string.settings_rpm_thousands),
                rpmExample(draft.rpmInThousands));
        drawCheckbox(canvas, SettingsGearControl.TOP, SettingsGearControl.BOTTOM,
                draft.gearNumberVisible, getContext().getString(R.string.settings_gear_number),
                getContext().getString(R.string.settings_gear_in_theme));
    }

    private void drawCheckbox(Canvas canvas, float top, float bottom, boolean checked,
            String title, String subtitle) {
        float center = (top + bottom) * 0.5f;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(COLOR_CARD_SELECTED);
        canvas.drawRoundRect(SettingsGearControl.LEFT, top, SettingsGearControl.RIGHT, bottom,
                12.0f, 12.0f, paint);
        paint.setStyle(checked ? Paint.Style.FILL : Paint.Style.STROKE);
        paint.setStrokeWidth(2.0f);
        paint.setColor(checked ? COLOR_ACCENT : COLOR_MUTED);
        canvas.drawRoundRect(123, center - 12, 147, center + 12, 4, 4, paint);
        if (checked) {
            paint.setColor(Color.BLACK);
            paint.setStrokeWidth(2.5f);
            canvas.drawLine(128, center, 133, center + 5, paint);
            canvas.drawLine(133, center + 5, 142, center - 6, paint);
        }
        drawLeftText(canvas, title, 158, center - 3, 15, COLOR_TEXT, true);
        drawLeftText(canvas, subtitle, 158, center + 15, 13, COLOR_MUTED, false);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() != MotionEvent.ACTION_UP) {
            return true;
        }
        performClick();
        float x = (event.getX() - contentOffsetX) / contentScale;
        float y = (event.getY() - contentOffsetY) / contentScale;
        if (x >= 110.0f && x <= 850.0f && y >= 160.0f && y <= 252.0f) {
            showSkinPicker();
            return true;
        }
        int languageSegment = SettingsLanguageControl.segmentAt(x, y);
        if (languageSegment >= 0) {
            String tag = SettingsLanguageControl.TAGS[languageSegment];
            if (!tag.equals(AppLanguage.get(getContext()))) {
                listener.onLanguageRequested(tag);
            }
            return true;
        }
        int speedSegment = SettingsSpeedControl.segmentAt(x, y);
        if (speedSegment >= 0) {
            selectSpeedDisplayMode(SPEED_MODES[speedSegment]);
            return true;
        }
        if (x >= SettingsGearControl.LEFT && x <= SettingsGearControl.RIGHT
                && y >= SettingsFuelControl.TOP && y <= SettingsFuelControl.BOTTOM) {
            boolean enabled = !session.snapshot().rpmInThousands;
            session.setRpmInThousands(enabled);
            status = rpmExample(enabled);
            listener.onDraftChanged(session.snapshot());
            invalidate();
            return true;
        }
        if (SettingsFuelControl.contains(x, y)) {
            showFuelTankCapacityEditor();
            return true;
        }
        boolean configurable = selectedDefinition().hasSettings();
        if (configurable
                && x >= CONFIGURE_LEFT
                && x <= CONFIGURE_RIGHT
                && y >= CONFIGURE_TOP
                && y <= CONFIGURE_BOTTOM) {
            showSettingsEditor();
            return true;
        }
        if (SettingsGearControl.contains(x, y)) {
            boolean visible = !session.snapshot().gearNumberVisible;
            session.setGearNumberVisible(visible);
            status = getContext().getString(visible
                    ? R.string.settings_gear_on
                    : R.string.settings_gear_off);
            listener.onDraftChanged(session.snapshot());
            invalidate();
            return true;
        }
        if (x >= SAVE_LEFT
                && x <= SAVE_RIGHT
                && y >= SAVE_TOP
                && y <= SAVE_BOTTOM) {
            listener.onSaveRequested(session.snapshot());
            return true;
        }
        if (SettingsExitButton.contains(x, y)) {
            confirmExit();
            return true;
        }
        if (logsEnabled() && SettingsLogButton.contains(x, y)) {
            listener.onSendLogsRequested();
            return true;
        }
        if (updatesEnabled() && SettingsUpdateButton.contains(x, y)) {
            listener.onCheckForUpdatesRequested();
            return true;
        }
        return true;
    }

    private static boolean updatesEnabled() {
        return !BuildConfig.DEBUG && !BuildConfig.DEMO_MODE;
    }

    private static boolean logsEnabled() {
        return !BuildConfig.DEBUG && !BuildConfig.DEMO_MODE;
    }

    private void confirmExit() {
        new AlertDialog.Builder(getContext())
                .setTitle(getContext().getString(R.string.exit_dialog_title))
                .setMessage(
                        getContext().getString(R.string.exit_dialog_message))
                .setPositiveButton(
                        getContext().getString(R.string.action_exit),
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                dialog.dismiss();
                                listener.onExitRequested();
                            }
                        })
                .setNegativeButton(getContext().getString(R.string.action_cancel), null)
                .show();
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    private void showFuelTankCapacityEditor() {
        final EditText input = new EditText(getContext());
        input.setId(SettingsFuelControl.INPUT_ID);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setText(String.format(
                Locale.US,
                "%d",
                session.snapshot().fuelTankCapacityLiters));
        input.selectAll();
        new AlertDialog.Builder(getContext())
                .setTitle(getContext().getString(R.string.tank_dialog_title))
                .setMessage(
                        getContext().getString(R.string.tank_dialog_message,
                                FuelTankCapacity.MIN_LITERS,
                                FuelTankCapacity.MAX_LITERS))
                .setView(input)
                .setNegativeButton(getContext().getString(R.string.action_cancel), null)
                .setPositiveButton(
                        getContext().getString(R.string.action_apply),
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                applyFuelTankCapacityText(input.getText().toString());
                            }
                        })
                .show();
    }

    boolean applyFuelTankCapacityText(String value) {
        int capacity = FuelTankCapacity.parse(value);
        if (capacity < 0) {
            status = getContext().getString(R.string.tank_invalid,
                    FuelTankCapacity.MIN_LITERS, FuelTankCapacity.MAX_LITERS);
            invalidate();
            return false;
        }
        if (capacity != session.snapshot().fuelTankCapacityLiters) {
            session.selectFuelTankCapacity(capacity);
            status = getContext().getString(R.string.tank_preview, capacity);
            listener.onDraftChanged(session.snapshot());
            invalidate();
        }
        return true;
    }

    private void showSkinPicker() {
        new AlertDialog.Builder(getContext())
                .setTitle(getContext().getString(R.string.theme_picker_title))
                .setSingleChoiceItems(
                        createSkinTitles(),
                        getSelectedSkinIndex(),
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                session.selectSkin(SKINS[which].id);
                                status = getContext().getString(R.string.preview_theme_changed);
                                dialog.dismiss();
                                listener.onDraftChanged(session.snapshot());
                                invalidate();
                            }
                        })
                .setNegativeButton(getContext().getString(R.string.action_cancel), null)
                .show();
    }

    private void selectSpeedDisplayMode(SpeedDisplayMode mode) {
        if (mode == session.snapshot().speedDisplayMode) {
            return;
        }
        session.selectSpeedDisplayMode(mode);
        status = getContext().getString(R.string.preview_speed_changed);
        listener.onDraftChanged(session.snapshot());
        invalidate();
    }

    private int getSelectedSkinIndex() {
        for (int index = 0; index < SKINS.length; index++) {
            if (SKINS[index].id.equals(session.snapshot().skinId)) {
                return index;
            }
        }
        return 0;
    }

    private SkinRegistry.Definition selectedDefinition() {
        return SkinRegistry.getDefinition(session.snapshot().skinId);
    }

    private void showSettingsEditor() {
        SkinRegistry.Definition definition = selectedDefinition();
        if (!definition.hasSettings()) {
            return;
        }
        SkinSettingsSession.Snapshot snapshot = session.snapshot();
        View editor = definition.createSettingsEditor(
                getContext(),
                snapshot.settings,
                new SkinSettingsProvider.Listener() {
                    @Override
                    public void onSettingsChanged(SkinSettings settings) {
                        session.updateSettings(settings);
                        status = getContext().getString(R.string.preview_settings_changed);
                        listener.onDraftChanged(session.snapshot());
                        invalidate();
                    }
                });
        new AlertDialog.Builder(getContext())
                .setTitle(getContext().getString(R.string.theme_settings_title,
                        getContext().getString(definition.titleRes)))
                .setView(editor)
                .setPositiveButton(getContext().getString(R.string.action_done), null)
                .show();
    }

    void showSaveResult(boolean launched) {
        if (!selectedDefinition().hasRenderer()) {
            status = getContext().getString(R.string.saved_stock);
            invalidate();
            return;
        }
        status = launched
                ? BuildConfig.DEMO_MODE
                        ? getContext().getString(R.string.saved_launched_demo)
                        : getContext().getString(R.string.saved_launched)
                : BuildConfig.DEMO_MODE
                        ? getContext().getString(R.string.saved_demo_failed)
                        : getContext().getString(R.string.saved_waiting);
        invalidate();
    }

    void setMachineIdentity(MachineIdentity.Identity identity) {
        if (identity == null) {
            return;
        }
        machineIdentity = identity;
        invalidate();
    }

    void showLogUploadStarted(String machineId) {
        status = getContext().getString(R.string.logs_sending, machineId);
        invalidate();
    }

    void showLogUploadResult(LogUploadManager.Result result) {
        status = result.success
                ? getContext().getString(R.string.logs_sent, result.machineId)
                : getContext().getString(R.string.logs_failed, result.message, result.machineId);
        invalidate();
    }

    private CharSequence[] createSkinTitles() {
        CharSequence[] titles = new CharSequence[SKINS.length];
        for (int index = 0; index < SKINS.length; index++) {
            titles[index] = getContext().getString(SKINS[index].titleRes);
        }
        return titles;
    }

    private void drawCenteredText(
            Canvas canvas,
            String text,
            float centerX,
            float baseline,
            float size,
            int color,
            boolean bold) {
        configureText(size, color, Paint.Align.CENTER, bold);
        canvas.drawText(text, centerX, baseline, paint);
    }

    private void drawLeftText(
            Canvas canvas,
            String text,
            float left,
            float baseline,
            float size,
            int color,
            boolean bold) {
        configureText(size, color, Paint.Align.LEFT, bold);
        canvas.drawText(text, left, baseline, paint);
    }

    private void drawRightText(
            Canvas canvas,
            String text,
            float right,
            float baseline,
            float size,
            int color,
            boolean bold) {
        configureText(size, color, Paint.Align.RIGHT, bold);
        canvas.drawText(text, right, baseline, paint);
    }

    private void configureText(float size, int color, Paint.Align align, boolean bold) {
        paint.setStyle(Paint.Style.FILL);
        paint.setTextSize(size);
        paint.setColor(color);
        paint.setTextAlign(align);
        paint.setFakeBoldText(bold);
    }
}
