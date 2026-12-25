package net.adminrunet.h9cluster.skins;

import net.adminrunet.h9cluster.ClusterState;

/** The digits follow the sensor immediately. Only the gauge is animated. */
public final class CoolantReadout {
    private CoolantReadout() {
    }

    public static String digits(int celsius) {
        return ClusterState.isValidCoolant(celsius) ? Integer.toString(celsius) : "—";
    }

    public static String withUnit(int celsius) {
        return ClusterState.isValidCoolant(celsius) ? celsius + " °C" : "—";
    }

    /** Keep the needle within the printed 40–130 °C scale. */
    public static float scaleFraction(float celsius) {
        if (!ClusterState.isValidCoolant(celsius)) return Float.NaN;
        return Math.max(0f, Math.min(1f, (celsius - 40f) / 90f));
    }

    public static float smooth(float current, int target, float blend) {
        if (!ClusterState.isValidCoolant(target)) return Float.NaN;
        if (!ClusterState.isValidCoolant(current)) return target;
        return current + (target - current) * blend;
    }
}
