package net.adminrunet.h9cluster.skins;

import net.adminrunet.h9cluster.R;

import java.util.EnumSet;

/** A complete visual element, including its captions, units and moving parts. */
public enum Readout {
    CLOCK("show_clock", R.string.readout_clock),
    DATE("show_date", R.string.readout_date),
    GEAR_CARD("show_gear_card", R.string.readout_gear_card),
    WIFI("show_wifi", R.string.readout_wifi),
    PRESSURE("show_pressure", R.string.readout_pressure),
    WHEELS("show_wheels", R.string.readout_wheels),
    STEERING("show_steering", R.string.readout_steering),
    TORQUE("show_torque", R.string.readout_torque),
    FUEL("show_fuel", R.string.readout_fuel),
    COOLANT("show_coolant", R.string.readout_coolant),
    ATF("show_transmission", R.string.readout_transmission),
    OUTSIDE("show_outside", R.string.readout_outside),
    INSTANT("show_instant", R.string.readout_instant),
    AVERAGE("show_consumption", R.string.readout_consumption),
    VOLTAGE("show_voltage", R.string.readout_voltage),
    ODOMETER("show_odometer", R.string.readout_odometer),
    DAY("show_day", R.string.readout_day),
    RANGE("show_range", R.string.readout_range),
    TRIP("show_trip", R.string.readout_trip);

    public final String key;
    final int title;

    Readout(String key, int title) {
        this.key = key;
        this.title = title;
    }

    /** Resolve flags once when creating a renderer, never on a frame tick. */
    public static EnumSet<Readout> visibleIn(SkinSettings settings) {
        EnumSet<Readout> visible = EnumSet.allOf(Readout.class);
        if (settings != null) {
            for (Readout item : values()) {
                if (!settings.getBoolean(item.key, true)) visible.remove(item);
            }
        }
        return visible;
    }
}
