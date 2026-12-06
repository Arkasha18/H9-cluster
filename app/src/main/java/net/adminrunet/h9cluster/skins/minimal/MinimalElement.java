package net.adminrunet.h9cluster.skins.minimal;

/** A readout of the Minimal skin that the user can hide in its settings. */
public enum MinimalElement {
    WIFI("show_wifi", "Индикатор Wi-Fi"),
    CONSUMPTION("show_consumption", "Расход топлива"),
    FUEL("show_fuel", "Остаток топлива"),
    COOLANT("show_coolant", "Температура ОЖ"),
    TRANSMISSION("show_transmission", "Температура АКПП"),
    VOLTAGE("show_voltage", "Напряжение");

    /** Stored in the skin settings, so it outlives reordering. */
    public final String key;
    public final String title;

    MinimalElement(String key, String title) {
        this.key = key;
        this.title = title;
    }
}
