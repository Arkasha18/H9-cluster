package net.adminrunet.h9cluster.skins.simple;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;

import net.adminrunet.h9cluster.R;
import net.adminrunet.h9cluster.skins.SkinSettings;
import net.adminrunet.h9cluster.skins.SkinSettingsProvider;

/** The switch preserves the chosen colour, including across saved previews. */
public final class SimpleSettingsProvider implements SkinSettingsProvider {
    public static final String KEY_SCALE_COLOR = "scale_color";
    public static final String KEY_SHOW_SCALES = "show_scales";

    public static SimpleScaleColor scaleColor(SkinSettings settings) {
        if (settings == null) return SimpleScaleColor.defaultColor();
        if (!settings.getBoolean(KEY_SHOW_SCALES, true)) return SimpleScaleColor.NONE;
        return SimpleScaleColor.byId(settings.getString(KEY_SCALE_COLOR, null));
    }

    private static SkinSettings settingsFor(SimpleScaleColor color, boolean enabled) {
        return SkinSettings.builder()
                .putString(KEY_SCALE_COLOR, color.id)
                .putBoolean(KEY_SHOW_SCALES, enabled)
                .build();
    }

    @Override public SkinSettings getDefaultSettings() {
        return settingsFor(SimpleScaleColor.defaultColor(), true);
    }

    @Override public SkinSettings normalize(SkinSettings settings) {
        if (settings == null) return getDefaultSettings();
        SimpleScaleColor color = SimpleScaleColor.byId(settings.getString(KEY_SCALE_COLOR, null));
        // Older versions encoded both the switch and the colour in one radio group.
        if (color == SimpleScaleColor.NONE) return settingsFor(SimpleScaleColor.defaultColor(), false);
        return settingsFor(color, settings.getBoolean(KEY_SHOW_SCALES, true));
    }

    @Override public View createEditor(Context context, SkinSettings initial, Listener listener) {
        SkinSettings settings = normalize(initial);
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        Switch scales = new Switch(context);
        scales.setTag(KEY_SHOW_SCALES);
        scales.setText(R.string.readout_scales);
        scales.setTextSize(16);
        scales.setMinHeight(Math.round(48 * context.getResources().getDisplayMetrics().density));
        scales.setChecked(settings.getBoolean(KEY_SHOW_SCALES, true));
        layout.addView(scales);

        Spinner palette = new Spinner(context);
        palette.setTag(KEY_SCALE_COLOR);
        palette.setContentDescription(context.getString(R.string.readout_color));
        ArrayAdapter<SimpleScaleColor> choices = new ArrayAdapter<SimpleScaleColor>(
                context, android.R.layout.simple_spinner_item) {
            private View swatch(View row, int position) {
                TextView text = (TextView) row;
                SimpleScaleColor color = getItem(position);
                text.setText(color.titleRes);
                GradientDrawable dot = new GradientDrawable();
                dot.setShape(GradientDrawable.OVAL);
                dot.setColor(color.accent);
                int size = Math.round(20 * context.getResources().getDisplayMetrics().density);
                dot.setSize(size, size);
                text.setCompoundDrawablePadding(size / 2);
                text.setCompoundDrawablesRelativeWithIntrinsicBounds(dot, null, null, null);
                return text;
            }

            @Override public View getView(int position, View recycled, ViewGroup parent) {
                return swatch(super.getView(position, recycled, parent), position);
            }

            @Override public View getDropDownView(int position, View recycled, ViewGroup parent) {
                return swatch(super.getDropDownView(position, recycled, parent), position);
            }
        };
        choices.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        for (SimpleScaleColor color : SimpleScaleColor.values()) {
            if (color.drawsScales()) choices.add(color);
        }
        palette.setAdapter(choices);
        SimpleScaleColor selected = SimpleScaleColor.byId(settings.getString(KEY_SCALE_COLOR, null));
        palette.setSelection(choices.getPosition(selected), false);
        palette.setVisibility(scales.isChecked() ? View.VISIBLE : View.GONE);
        layout.addView(palette);
        scales.setOnCheckedChangeListener((button, checked) -> {
            palette.setVisibility(checked ? View.VISIBLE : View.GONE);
            listener.onSettingsChanged(settingsFor((SimpleScaleColor) palette.getSelectedItem(), checked));
        });
        palette.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            private SimpleScaleColor last = selected;

            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                SimpleScaleColor color = choices.getItem(position);
                if (color == last) return;
                last = color;
                listener.onSettingsChanged(settingsFor(color, scales.isChecked()));
            }

            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });
        return layout;
    }
}
