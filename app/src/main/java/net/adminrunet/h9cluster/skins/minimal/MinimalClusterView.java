package net.adminrunet.h9cluster.skins.minimal;

import net.adminrunet.h9cluster.ClusterRenderer;
import net.adminrunet.h9cluster.ClusterState;
import net.adminrunet.h9cluster.GearSelector;
import net.adminrunet.h9cluster.skins.WifiIndicator;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.View;

import java.util.EnumSet;
import java.util.Set;

/**
 * Simple without its instruments: no speed or RPM scales, no tyre pressures
 * and no steering pictogram. Only the automatic gear numeral, the Wi-Fi mark
 * and the edge readouts beside the factory scales are drawn, so the factory
 * panel stays visible everywhere else.
 */
public final class MinimalClusterView extends View
        implements ClusterRenderer {
    private static final float LOGICAL_WIDTH = 1920.0f;
    private static final float LOGICAL_HEIGHT = 720.0f;
    /** Refreshes the ATF staleness and the Wi-Fi mark without telemetry. */
    private static final long IDLE_REDRAW_MS = 1000L;

    private final Paint textPaint = new Paint(
            Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint wifiPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final WifiIndicator wifiIndicator;
    private final Typeface dataTypeface;
    private final Typeface gaugeTypeface;
    /** Chosen in the skin settings; a new choice arrives as a new view. */
    private final Set<MinimalElement> visible;

    private boolean gearNumberVisible = true;
    private ClusterState state = ClusterState.empty();

    public MinimalClusterView(Context context) {
        this(context, EnumSet.allOf(MinimalElement.class));
    }

    public MinimalClusterView(
            Context context,
            Set<MinimalElement> visibleElements) {
        super(context);
        visible = EnumSet.noneOf(MinimalElement.class);
        visible.addAll(visibleElements == null
                ? EnumSet.allOf(MinimalElement.class)
                : visibleElements);
        wifiIndicator = new WifiIndicator(context);
        setLayerType(View.LAYER_TYPE_HARDWARE, null);
        setBackgroundColor(Color.TRANSPARENT);
        dataTypeface = Typeface.createFromAsset(
                context.getAssets(),
                "fonts/Inter-Regular.ttf");
        gaugeTypeface = Typeface.create("sans-serif", Typeface.BOLD);
    }

    @Override
    public void setGearNumberVisible(boolean visible) {
        gearNumberVisible = visible;
        invalidate();
    }

    @Override
    public void setClusterState(ClusterState newState) {
        if (newState == null) {
            return;
        }
        state = newState;
        postInvalidateOnAnimation();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        long frameAtMs = SystemClock.elapsedRealtime();
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR);

        int save = canvas.save();
        applyLogicalTransform(canvas, getWidth(), getHeight());
        ClusterState current = state;
        drawCurrentGear(canvas, current);
        if (visible.contains(MinimalElement.WIFI)) {
            wifiIndicator.draw(
                    canvas,
                    wifiPaint,
                    MinimalLayout.WIFI_X,
                    MinimalLayout.WIFI_Y,
                    frameAtMs);
        }
        drawBottomValues(canvas, current, frameAtMs);
        canvas.restoreToCount(save);

        postInvalidateDelayed(IDLE_REDRAW_MS);
    }

    private static void applyLogicalTransform(
            Canvas canvas,
            int width,
            int height) {
        float scale = Math.min(
                width / LOGICAL_WIDTH,
                height / LOGICAL_HEIGHT);
        canvas.translate(
                (width - LOGICAL_WIDTH * scale) * 0.5f,
                (height - LOGICAL_HEIGHT * scale) * 0.5f);
        canvas.scale(scale, scale);
    }

    private void drawCurrentGear(Canvas canvas, ClusterState current) {
        // Controlled only by the shared gear-number setting.
        if (!gearNumberVisible) {
            return;
        }
        configureText(
                gaugeTypeface,
                MinimalLayout.GEAR_TEXT_SIZE,
                Paint.Align.CENTER,
                MinimalLayout.GEAR_COLOR);
        canvas.drawText(
                currentGearLabel(current.gearSelector, current.currentGear),
                MinimalLayout.GEAR_NUMBER_X,
                MinimalLayout.GEAR_NUMBER_BASELINE,
                textPaint);
    }

    /** Only D ratios; the factory panel shows the selector and M ratios. */
    static String currentGearLabel(String selector, int gear) {
        return GearSelector.DRIVE.equals(selector)
                ? GearSelector.ratio(gear)
                : "";
    }

    private void drawBottomValues(
            Canvas canvas,
            ClusterState current,
            long frameAtMs) {
        drawValue(
                canvas,
                MinimalElement.CONSUMPTION,
                MinimalLayout.formatConsumption(
                        current.consumptionLitersPer100Km),
                MinimalLayout.consumptionColor(
                        current.consumptionLitersPer100Km),
                Paint.Align.LEFT,
                MinimalLayout.VALUE_TEXT_SIZE,
                MinimalLayout.CONSUMPTION_X,
                MinimalLayout.CONSUMPTION_BASELINE);
        drawValue(
                canvas,
                MinimalElement.FUEL,
                MinimalLayout.formatFuel(current.fuelLiters),
                MinimalLayout.fuelColor(current.fuelLiters),
                Paint.Align.RIGHT,
                MinimalLayout.VALUE_TEXT_SIZE,
                MinimalLayout.FUEL_LITERS_X,
                MinimalLayout.FUEL_LITERS_BASELINE);
        drawValue(
                canvas,
                MinimalElement.COOLANT,
                MinimalLayout.formatCoolant(current.coolantC),
                MinimalLayout.temperatureColor(current.coolantC),
                Paint.Align.RIGHT,
                MinimalLayout.VALUE_TEXT_SIZE,
                MinimalLayout.COOLANT_X,
                MinimalLayout.COOLANT_BASELINE);

        int transmissionColor = MinimalLayout.temperatureColor(
                current.transmissionTemperatureC);
        String transmission = MinimalLayout.formatTransmissionTemperature(
                current.transmissionTemperatureC,
                current.transmissionTemperatureUpdatedAtMs,
                frameAtMs);
        drawValue(
                canvas,
                MinimalElement.TRANSMISSION,
                transmission,
                transmissionColor,
                Paint.Align.LEFT,
                MinimalLayout.VALUE_TEXT_SIZE,
                MinimalLayout.TRANSMISSION_X,
                MinimalLayout.TRANSMISSION_BASELINE);
        if (visible.contains(MinimalElement.TRANSMISSION)
                && !transmission.isEmpty()) {
            configureText(
                    dataTypeface,
                    MinimalLayout.TRANSMISSION_LABEL_TEXT_SIZE,
                    Paint.Align.RIGHT,
                    transmissionColor);
            canvas.drawText(
                    "АКПП",
                    MinimalLayout.TRANSMISSION_LABEL_X,
                    MinimalLayout.TRANSMISSION_LABEL_Y,
                    textPaint);
        }

        drawValue(
                canvas,
                MinimalElement.VOLTAGE,
                MinimalLayout.formatVoltage(current.voltage),
                MinimalLayout.voltageColor(current.voltage),
                Paint.Align.RIGHT,
                MinimalLayout.VOLTAGE_TEXT_SIZE,
                MinimalLayout.VOLTAGE_X,
                MinimalLayout.VOLTAGE_BASELINE);
    }

    private void drawValue(
            Canvas canvas,
            MinimalElement element,
            String text,
            int color,
            Paint.Align align,
            float size,
            float x,
            float baseline) {
        if (!visible.contains(element)) {
            return;
        }
        configureText(gaugeTypeface, size, align, color);
        canvas.drawText(text, x, baseline, textPaint);
    }

    private void configureText(
            Typeface typeface,
            float size,
            Paint.Align align,
            int color) {
        textPaint.setTypeface(typeface);
        textPaint.setTextSize(size);
        textPaint.setTextAlign(align);
        textPaint.setColor(color);
        textPaint.setFakeBoldText(true);
        textPaint.setTextSkewX(0.0f);
        textPaint.setTextScaleX(1.0f);
        textPaint.setStyle(Paint.Style.FILL);
    }
}
