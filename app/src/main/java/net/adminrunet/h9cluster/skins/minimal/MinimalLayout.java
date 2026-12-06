package net.adminrunet.h9cluster.skins.minimal;

import java.util.Locale;

/**
 * Geometry and formatting of the Minimal skin.
 *
 * <p>The positions and thresholds repeat those of Simple on purpose, so the
 * two skins look the same at the screen edges. They are copied rather than
 * shared: each skin owns its code, and retuning Simple must not move these.</p>
 */
final class MinimalLayout {
    static final long TRANSMISSION_TEMPERATURE_STALE_AFTER_MS = 15_000L;
    static final int COLOR_NORMAL = 0xFFF5F5F3;
    static final int COLOR_WARNING = 0xFFFFD54F;
    static final int COLOR_CRITICAL = 0xFFFF4D4D;

    static final float GEAR_NUMBER_X = 1000.0f;
    static final float GEAR_NUMBER_BASELINE = 63.0f;
    static final float GEAR_TEXT_SIZE = 44.0f;
    static final int GEAR_COLOR = 0xFFF7F7F5;

    static final float WIFI_X = 1850.0f;
    static final float WIFI_Y = 42.0f;

    static final float VALUE_TEXT_SIZE = 22.0f;
    static final float VOLTAGE_TEXT_SIZE = 24.0f;
    static final float TRANSMISSION_LABEL_TEXT_SIZE = 9.0f;

    static final float FACTORY_SCALE_BASELINE = 690.0f;
    static final float CONSUMPTION_X = 24.0f;
    static final float CONSUMPTION_BASELINE = FACTORY_SCALE_BASELINE;
    static final float FUEL_LITERS_X = 168.0f;
    static final float FUEL_LITERS_BASELINE = 668.0f;
    static final float COOLANT_X = 1645.0f;
    static final float COOLANT_BASELINE = 665.0f;
    static final float TRANSMISSION_X = 1735.0f;
    static final float TRANSMISSION_BASELINE = 665.0f;
    static final float TRANSMISSION_LABEL_X = 1730.0f;
    static final float TRANSMISSION_LABEL_Y = TRANSMISSION_BASELINE;
    static final float VOLTAGE_X = 1896.0f;
    static final float VOLTAGE_BASELINE = FACTORY_SCALE_BASELINE;

    private MinimalLayout() {
    }

    static String formatConsumption(float litersPer100Km) {
        return isPositiveFinite(litersPer100Km)
                ? String.format(Locale.US, "%.1f L", litersPer100Km)
                : "";
    }

    static String formatFuel(float liters) {
        return Float.isFinite(liters) && liters >= 0.0f
                ? Math.round(liters) + " L"
                : "";
    }

    static String formatCoolant(int temperatureC) {
        return temperatureC >= 40 && temperatureC <= 130
                ? temperatureC + " °C"
                : "";
    }

    static String formatVoltage(float voltage) {
        return isPositiveFinite(voltage)
                ? String.format(Locale.US, "%.1f V", voltage)
                : "";
    }

    static String formatTransmissionTemperature(
            float temperatureC,
            long updatedAtMs,
            long nowMs) {
        boolean fresh = Float.isFinite(temperatureC)
                && updatedAtMs > 0L
                && nowMs >= updatedAtMs
                && nowMs - updatedAtMs
                <= TRANSMISSION_TEMPERATURE_STALE_AFTER_MS;
        return fresh ? Math.round(temperatureC) + " °C" : "";
    }

    static int consumptionColor(float litersPer100Km) {
        return isPositiveFinite(litersPer100Km)
                && litersPer100Km > 20.0f
                ? COLOR_WARNING
                : COLOR_NORMAL;
    }

    static int temperatureColor(float temperatureC) {
        if (Float.isFinite(temperatureC) && temperatureC > 120.0f) {
            return COLOR_CRITICAL;
        }
        return Float.isFinite(temperatureC) && temperatureC > 110.0f
                ? COLOR_WARNING
                : COLOR_NORMAL;
    }

    static int voltageColor(float voltage) {
        return isPositiveFinite(voltage) && voltage < 12.0f
                ? COLOR_WARNING
                : COLOR_NORMAL;
    }

    static int fuelColor(float liters) {
        if (Float.isFinite(liters) && liters >= 0.0f && liters < 2.0f) {
            return COLOR_CRITICAL;
        }
        return Float.isFinite(liters) && liters >= 0.0f && liters < 8.0f
                ? COLOR_WARNING
                : COLOR_NORMAL;
    }

    private static boolean isPositiveFinite(float value) {
        return Float.isFinite(value) && value > 0.0f;
    }
}
