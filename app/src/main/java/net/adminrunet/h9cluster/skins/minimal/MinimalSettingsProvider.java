package net.adminrunet.h9cluster.skins.minimal;

import net.adminrunet.h9cluster.skins.SkinSettings;
import net.adminrunet.h9cluster.skins.SkinSettingsProvider;

import android.content.Context;
import android.graphics.Color;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** Settings owned by the Minimal skin: which readouts it draws. */
public final class MinimalSettingsProvider implements SkinSettingsProvider {
    private static final boolean DEFAULT_VISIBLE = true;

    /**
     * Reads the choice out of settings that may be absent, stale or hand
     * edited. Anything not stated stays visible, like a fresh install.
     */
    public static Set<MinimalElement> visibleElements(SkinSettings settings) {
        SkinSettings source = settings == null ? SkinSettings.empty() : settings;
        Set<MinimalElement> visible = EnumSet.noneOf(MinimalElement.class);
        for (MinimalElement element : MinimalElement.values()) {
            if (source.getBoolean(element.key, DEFAULT_VISIBLE)) {
                visible.add(element);
            }
        }
        return visible;
    }

    static SkinSettings settingsFor(Set<MinimalElement> visible) {
        SkinSettings.Builder builder = SkinSettings.builder();
        for (MinimalElement element : MinimalElement.values()) {
            builder.putBoolean(element.key, visible.contains(element));
        }
        return builder.build();
    }

    @Override
    public SkinSettings getDefaultSettings() {
        return settingsFor(EnumSet.allOf(MinimalElement.class));
    }

    @Override
    public SkinSettings normalize(SkinSettings settings) {
        return settingsFor(visibleElements(settings));
    }

    @Override
    public View createEditor(
            Context context,
            SkinSettings initialSettings,
            final Listener listener) {
        Set<MinimalElement> initial = visibleElements(initialSettings);
        LinearLayout list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(context, 20);
        list.setPadding(padding, dp(context, 8), padding, dp(context, 8));

        final Map<MinimalElement, Switch> switches =
                new EnumMap<>(MinimalElement.class);
        CompoundButton.OnCheckedChangeListener onChange =
                (button, checked) -> {
                    if (listener == null) {
                        return;
                    }
                    Set<MinimalElement> visible =
                            EnumSet.noneOf(MinimalElement.class);
                    for (Map.Entry<MinimalElement, Switch> entry
                            : switches.entrySet()) {
                        if (entry.getValue().isChecked()) {
                            visible.add(entry.getKey());
                        }
                    }
                    listener.onSettingsChanged(settingsFor(visible));
                };
        for (MinimalElement element : MinimalElement.values()) {
            Switch control = createSwitch(
                    context,
                    element.title,
                    initial.contains(element));
            switches.put(element, control);
            list.addView(control);
        }
        // Attached only after every switch exists and holds its initial
        // state, so building the editor never reports a change.
        for (Switch control : switches.values()) {
            control.setOnCheckedChangeListener(onChange);
        }

        ScrollView scroll = new ScrollView(context);
        scroll.addView(list);
        return scroll;
    }

    private static Switch createSwitch(
            Context context,
            String text,
            boolean checked) {
        Switch control = new Switch(context);
        control.setText(text);
        control.setTextColor(Color.BLACK);
        control.setTextSize(16.0f);
        control.setChecked(checked);
        control.setPadding(0, dp(context, 10), 0, dp(context, 10));
        return control;
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources()
                .getDisplayMetrics().density);
    }
}
