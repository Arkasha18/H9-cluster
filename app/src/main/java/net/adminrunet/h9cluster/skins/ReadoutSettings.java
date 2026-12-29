package net.adminrunet.h9cluster.skins;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import net.adminrunet.h9cluster.R;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;

/** Combines a skin's own controls with just the readouts that it can render. */
final class ReadoutSettings implements SkinSettingsProvider {
    private final SkinSettingsProvider appearance;
    private final EnumSet<Readout> items;
    private final int fuelTitle;
    private final int coolantTitle;
    private final EnumSet<Readout> hiddenByDefault;

    private ReadoutSettings(SkinSettingsProvider appearance, EnumSet<Readout> items,
            int fuelTitle, int coolantTitle, Readout... hidden) {
        this.hiddenByDefault = EnumSet.noneOf(Readout.class);
        java.util.Collections.addAll(hiddenByDefault, hidden);
        this.appearance = appearance;
        this.items = items;
        this.fuelTitle = fuelTitle;
        this.coolantTitle = coolantTitle;
    }

    static ReadoutSettings aerodynamics(SkinSettingsProvider appearance) {
        return new ReadoutSettings(appearance, EnumSet.complementOf(EnumSet.of(Readout.GEAR_CARD)),
                R.string.readout_fuel, R.string.readout_coolant);
    }

    // Older layouts group range with fuel and trip with the odometer.
    private static EnumSet<Readout> grouped(Readout... excluded) {
        EnumSet<Readout> hidden = EnumSet.of(Readout.RANGE, Readout.TRIP);
        java.util.Collections.addAll(hidden, excluded);
        return EnumSet.complementOf(hidden);
    }

    static ReadoutSettings graphite() {
        return new ReadoutSettings(null, grouped(Readout.GEAR_CARD),
                R.string.readout_fuel_dial, R.string.readout_coolant,
                Readout.WHEELS, Readout.AVERAGE, Readout.STEERING, Readout.TORQUE, Readout.DAY);
    }

    static ReadoutSettings full() {
        return new ReadoutSettings(null, grouped(Readout.GEAR_CARD, Readout.DAY),
                R.string.readout_fuel_dial, R.string.readout_coolant);
    }

    static ReadoutSettings analogue() {
        return new ReadoutSettings(null,
                grouped(Readout.GEAR_CARD, Readout.DATE, Readout.DAY),
                R.string.readout_fuel_digits, R.string.readout_coolant_digits);
    }

    static ReadoutSettings simple(SkinSettingsProvider palette) {
        return new ReadoutSettings(palette, EnumSet.of(
                Readout.WIFI, Readout.PRESSURE, Readout.STEERING, Readout.FUEL,
                Readout.COOLANT, Readout.ATF, Readout.AVERAGE, Readout.VOLTAGE),
                R.string.readout_fuel, R.string.readout_coolant);
    }

    static ReadoutSettings horizon(SkinSettingsProvider gauges) {
        return new ReadoutSettings(gauges,
                grouped(Readout.DATE, Readout.STEERING, Readout.DAY),
                R.string.readout_fuel_dial, R.string.readout_coolant);
    }

    @Override public SkinSettings getDefaultSettings() {
        return normalize(SkinSettings.empty());
    }

    @Override public SkinSettings normalize(SkinSettings settings) {
        SkinSettings source = settings == null ? SkinSettings.empty() : settings;
        SkinSettings base = appearance == null ? SkinSettings.empty() : appearance.normalize(source);
        SkinSettings.Builder result = base.buildUpon();
        for (Readout item : items) {
            result.putBoolean(item.key, source.getBoolean(item.key, !hiddenByDefault.contains(item)));
        }
        return result.build();
    }

    private int title(Readout item) {
        if (item == Readout.FUEL) return fuelTitle;
        if (item == Readout.COOLANT) return coolantTitle;
        if (item == Readout.ODOMETER && items.contains(Readout.TRIP)) return R.string.readout_odo;
        if (item == Readout.ODOMETER && items.contains(Readout.DAY)) return R.string.readout_odo_trip;
        return item.title;
    }

    @Override public View createEditor(Context context, SkinSettings initial, Listener listener) {
        ScrollView scroll = new ScrollView(context);
        LinearLayout list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(context, 20);
        list.setPadding(padding, 0, padding, dp(context, 8));
        scroll.addView(list);
        Editor editor = new Editor(normalize(initial), listener);
        if (appearance != null) {
            list.addView(appearance.createEditor(context, editor.base, editor::onAppearanceChanged));
        }

        LinearLayout heading = new LinearLayout(context);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(context);
        title.setText(R.string.readout_heading);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextSize(15);
        heading.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        Button showAll = new Button(context, null, android.R.attr.borderlessButtonStyle);
        showAll.setTag(R.string.readout_restore);
        showAll.setText(R.string.readout_restore);
        showAll.setAllCaps(false);
        showAll.setOnClickListener(v -> editor.restore());
        heading.addView(showAll);
        list.addView(heading);

        for (Readout item : items) {
            Switch control = new Switch(context);
            control.setTag(item);
            control.setText(title(item));
            control.setTextSize(16);
            control.setMinHeight(dp(context, 48));
            control.setSwitchPadding(dp(context, 12));
            control.setChecked(editor.base.getBoolean(item.key, true));
            editor.controls.put(item, control);
            list.addView(control, new LinearLayout.LayoutParams(-1, -2));
        }
        for (Switch control : editor.controls.values()) {
            control.setOnCheckedChangeListener((button, checked) -> editor.publish());
        }
        return scroll;
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    /** Dialog-local state. Each change must carry both sets of controls into the preview. */
    private static final class Editor {
        final Map<Readout, Switch> controls = new EnumMap<>(Readout.class);
        private final Listener listener;
        private SkinSettings base;
        private boolean restoring;

        Editor(SkinSettings base, Listener listener) {
            this.base = base;
            this.listener = listener;
        }

        void onAppearanceChanged(SkinSettings settings) {
            base = settings;
            publish();
        }

        void restore() {
            restoring = true;
            for (Switch control : controls.values()) control.setChecked(true);
            restoring = false;
            publish();
        }

        void publish() {
            if (restoring || listener == null) return;
            SkinSettings.Builder result = base.buildUpon();
            for (Map.Entry<Readout, Switch> entry : controls.entrySet()) {
                result.putBoolean(entry.getKey().key, entry.getValue().isChecked());
            }
            listener.onSettingsChanged(result.build());
        }
    }
}
