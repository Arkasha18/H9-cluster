package net.adminrunet.h9cluster.skins.instruments;

import android.content.Context;
import android.graphics.Typeface;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import net.adminrunet.h9cluster.R;
import net.adminrunet.h9cluster.skins.SkinSettings;
import net.adminrunet.h9cluster.skins.SkinSettingsProvider;

/** Optical effects are independent of gauge travel and readout visibility. */
public final class ReflectionSettings implements SkinSettingsProvider {
    public static final String LIGHT = "reflections";
    private static final int[] LABELS = {R.string.aero_off, R.string.aero_soft, R.string.aero_bright};

    private static int level(SkinSettings settings) {
        int value = settings == null ? 2 : settings.getInt(LIGHT, 2);
        return value >= 0 && value < LABELS.length ? value : 2;
    }

    public static float intensity(SkinSettings settings) {
        return level(settings) * .5f;
    }

    @Override public SkinSettings getDefaultSettings() {
        return normalize(null);
    }

    @Override public SkinSettings normalize(SkinSettings settings) {
        return SkinSettings.builder().putInt(LIGHT, level(settings)).build();
    }

    @Override public View createEditor(Context context, SkinSettings settings, Listener listener) {
        LinearLayout panel = new LinearLayout(context);
        panel.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(context);
        title.setText(R.string.aero_reflections);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextSize(15);
        panel.addView(title);
        RadioGroup group = new RadioGroup(context);
        group.setOrientation(RadioGroup.HORIZONTAL);
        group.setTag(LIGHT);
        for (int i = 0; i < LABELS.length; i++) {
            RadioButton button = new RadioButton(context);
            button.setId(View.generateViewId());
            button.setText(LABELS[i]);
            button.setTag(LABELS[i]);
            group.addView(button, new RadioGroup.LayoutParams(0, -2, 1f));
            if (level(settings) == i) group.check(button.getId());
        }
        group.setOnCheckedChangeListener((g, id) -> {
            int index = g.indexOfChild(g.findViewById(id));
            if (index >= 0 && listener != null) {
                listener.onSettingsChanged(SkinSettings.builder().putInt(LIGHT, index).build());
            }
        });
        panel.addView(group);
        return panel;
    }
}
