package net.adminrunet.h9cluster.skins;

import net.adminrunet.h9cluster.R;

/** Formats the readout only. Gauge positions and animations always use real rpm. */
public enum RpmDisplayMode {
    FULL(R.string.unit_rpm),
    THOUSANDS(R.string.unit_rpm_thousands);

    public final int unitRes;

    RpmDisplayMode(int unitRes) {
        this.unitRes = unitRes;
    }

    public static RpmDisplayMode fromThousands(boolean enabled) {
        return enabled ? THOUSANDS : FULL;
    }

    public String digits(int rpm) {
        if (rpm < 0) {
            return "—";
        }
        if (this == FULL) {
            return Integer.toString(rpm);
        }
        // Keep 750 -> 0.75 and 1200 -> 1.2. Round only the displayed value.
        int hundredths = (int) ((rpm + 5L) / 10);
        int fraction = hundredths % 100;
        return hundredths / 100 + "." + fraction / 10
                + (fraction % 10 == 0 ? "" : Integer.toString(fraction % 10));
    }

    /** A whole thousand on the scale is marked 1, while the readout shows 1.0. */
    public String scaleLabel(int rpm) {
        if (this == THOUSANDS && rpm % 1000 == 0) {
            return Integer.toString(rpm / 1000);
        }
        return digits(rpm);
    }
}
