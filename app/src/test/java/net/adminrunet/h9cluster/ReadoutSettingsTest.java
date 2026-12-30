package net.adminrunet.h9cluster;

import static org.junit.Assert.*;

import android.content.Context;
import android.view.View;
import android.widget.Switch;

import net.adminrunet.h9cluster.skins.Readout;
import net.adminrunet.h9cluster.skins.SkinRegistry;
import net.adminrunet.h9cluster.skins.SkinSettings;
import net.adminrunet.h9cluster.skins.horizon.HorizonSettingsProvider;
import net.adminrunet.h9cluster.skins.simple.SimpleScaleColor;
import net.adminrunet.h9cluster.skins.simple.SimpleSettingsProvider;

import java.util.concurrent.atomic.AtomicReference;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public final class ReadoutSettingsTest {
    @Test
    public void axialUsesTheFullEditorAndRestoresEverySupportedReadout() {
        SkinRegistry.Definition skin = SkinRegistry.getDefinition(SkinRegistry.AXIAL);
        SkinSettings defaults = skin.getDefaultSettings();
        AtomicReference<SkinSettings> preview = new AtomicReference<>(defaults);
        View editor = skin.createSettingsEditor(RuntimeEnvironment.getApplication(),
                defaults, preview::set);
        for (Readout item : Readout.values()) {
            if (item == Readout.GEAR_CARD || item == Readout.DAY
                    || item == Readout.RANGE || item == Readout.TRIP) {
                assertFalse(defaults.contains(item.key));
                continue;
            }
            assertTrue(item.key, defaults.getBoolean(item.key, false));
            editor.findViewWithTag(item).performClick();
            assertFalse(item.key, preview.get().getBoolean(item.key, true));
        }
        editor.findViewWithTag(R.string.readout_restore).performClick();
        assertEquals(defaults, preview.get());
    }

    @Test
    public void graphiteHasIndependentPresetsAndRestoresEverySecondaryInstrument() {
        Context context = RuntimeEnvironment.getApplication();
        SkinRegistry.Definition skin = SkinRegistry.getDefinition(SkinRegistry.AXIAL_GRAPHITE);
        SkinSettings defaults = skin.getDefaultSettings();
        assertEquals(16, defaults.asMap().size());
        AtomicReference<SkinSettings> preview = new AtomicReference<>(defaults);
        View editor = skin.createSettingsEditor(context, defaults, preview::set);
        editor.findViewWithTag(R.string.readout_restore).performClick();
        for (Readout item : Readout.values()) {
            if (item == Readout.GEAR_CARD || item == Readout.TRIP || item == Readout.RANGE) {
                assertFalse(preview.get().contains(item.key));
            } else {
                assertTrue(item.key, preview.get().getBoolean(item.key, false));
            }
        }
        editor.findViewWithTag(Readout.PRESSURE).performClick();
        SkinSettingsStore.save(context, skin.id, preview.get());
        assertEquals(preview.get(), SkinSettingsStore.load(context, skin.id));
        assertTrue(SkinSettingsStore.load(context, SkinRegistry.AXIAL).getBoolean(Readout.PRESSURE.key, false));
        assertFalse(SkinSettingsStore.load(context, SkinRegistry.AXIAL).contains(Readout.DAY.key));
    }

    @Test
    public void editorAndPreviewRoundTripEachSupportedSettingIndependently() {
        Context context = RuntimeEnvironment.getApplication();
        for (SkinRegistry.Definition skin : SkinRegistry.getDefinitions()) {
            assertEquals(skin.id, skin.hasRenderer(), skin.hasSettings());
            if (!skin.hasSettings()) continue;
            SkinSettings defaults = skin.getDefaultSettings();
            AtomicReference<SkinSettings> preview = new AtomicReference<>(defaults);
            View editor = skin.createSettingsEditor(context, defaults, preview::set);
            for (Readout item : Readout.values()) {
                Switch control = editor.findViewWithTag(item);
                String id = skin.id + "/" + item.key;
                assertEquals(id, defaults.contains(item.key), control != null);
                if (control == null) continue;
                boolean shown = !SkinRegistry.AXIAL_GRAPHITE.equals(skin.id)
                        || (item != Readout.WHEELS && item != Readout.AVERAGE
                        && item != Readout.STEERING && item != Readout.TORQUE && item != Readout.DAY);
                assertEquals(id, shown, control.isChecked());
                control.performClick();
                SkinSettings transported = SkinSettingsTransport.fromBundle(
                        SkinSettingsTransport.toBundle(preview.get()));
                assertEquals(id, defaults.buildUpon().putBoolean(item.key, !shown).build(),
                        skin.normalizeSettings(transported));
                control.performClick();
                assertEquals(id, defaults, preview.get());
            }
        }
    }

    @Test
    public void horizonVisibilitySurvivesSwapAndDoesNotLeakIntoOtherSkins() {
        Context context = RuntimeEnvironment.getApplication();
        SkinRegistry.Definition horizon = SkinRegistry.getDefinition(SkinRegistry.HORIZON);
        AtomicReference<SkinSettings> draft = new AtomicReference<>(horizon.getDefaultSettings());
        View editor = horizon.createSettingsEditor(context, draft.get(), draft::set);
        editor.findViewWithTag(Readout.CLOCK).performClick();
        editor.findViewWithTag(HorizonSettingsProvider.SWAP_PRIMARY_GAUGES).performClick();
        editor.findViewWithTag(Readout.GEAR_CARD).performClick();
        assertTrue(SkinSettingsStore.load(context, horizon.id).getBoolean(Readout.CLOCK.key, false));
        SkinSettingsStore.save(context, horizon.id, draft.get());
        SkinSettings saved = SkinSettingsStore.load(context, horizon.id);
        assertFalse(saved.getBoolean(Readout.CLOCK.key, true));
        assertFalse(saved.getBoolean(Readout.GEAR_CARD.key, true));
        assertTrue(HorizonSettingsProvider.shouldSwapPrimaryGauges(saved));
        assertTrue(SkinSettingsStore.load(context, SkinRegistry.CLASSIC)
                .getBoolean(Readout.CLOCK.key, false));
        assertFalse(SkinSettingsStore.load(context, SkinRegistry.CLASSIC)
                .contains(Readout.GEAR_CARD.key));

        editor.findViewWithTag(R.string.readout_restore).performClick();
        assertEquals(horizon.getDefaultSettings().buildUpon()
                .putBoolean(HorizonSettingsProvider.SWAP_PRIMARY_GAUGES, true).build(), draft.get());
        assertEquals(saved, SkinSettingsStore.load(context, horizon.id));
    }

    @Test
    public void aeroStoresIndependentFuelRangeAndMileageSettings() {
        Context context = RuntimeEnvironment.getApplication();
        SkinRegistry.Definition skin = SkinRegistry.getDefinition(SkinRegistry.AERODYNAMICS);
        AtomicReference<SkinSettings> preview = new AtomicReference<>(skin.getDefaultSettings());
        View editor = skin.createSettingsEditor(context, preview.get(), preview::set);
        editor.findViewWithTag(Readout.FUEL).performClick();
        editor.findViewWithTag(Readout.TRIP).performClick();
        editor.findViewWithTag(R.string.aero_soft).performClick();
        SkinSettingsStore.save(context, skin.id, preview.get());
        assertEquals(preview.get(), SkinSettingsStore.load(context, skin.id));
        assertFalse(SkinSettingsStore.load(context, SkinRegistry.SPORT).contains(Readout.TRIP.key));
        assertTrue(SkinSettingsStore.load(context, SkinRegistry.SPORT).getBoolean(Readout.FUEL.key, false));
    }

    @Test public void granTurismoSavesFuelAndRangeIndependentlyOfEarlierThemes() {
        Context context = RuntimeEnvironment.getApplication();
        SkinRegistry.Definition gt = SkinRegistry.getDefinition(SkinRegistry.GRAN_TURISMO);
        SkinSettings aero = SkinSettingsStore.load(context, SkinRegistry.AERODYNAMICS);
        SkinSettings tour = SkinSettingsStore.load(context, SkinRegistry.TOURBILLON);
        AtomicReference<SkinSettings> draft = new AtomicReference<>(gt.getDefaultSettings());
        View editor = gt.createSettingsEditor(context, draft.get(), draft::set);
        assertEquals(19, draft.get().asMap().size());
        editor.findViewWithTag(Readout.FUEL).performClick();
        editor.findViewWithTag(R.string.aero_off).performClick();
        SkinSettingsStore.save(context, gt.id, draft.get());
        SkinSettings saved = SkinSettingsStore.load(context, gt.id);
        assertEquals(draft.get(), saved);
        assertFalse(saved.getBoolean(Readout.FUEL.key, true));
        assertTrue(saved.getBoolean(Readout.RANGE.key, false));
        assertEquals(0, saved.getInt("reflections", -1));
        assertEquals(tour, SkinSettingsStore.load(context, SkinRegistry.TOURBILLON));
        assertEquals(aero, SkinSettingsStore.load(context, SkinRegistry.AERODYNAMICS));
    }

    @Test public void tourbillonSharesTheControlsButDoesNotOverwriteAerodynamics() {
        Context context = RuntimeEnvironment.getApplication();
        SkinRegistry.Definition tour = SkinRegistry.getDefinition(SkinRegistry.TOURBILLON);
        SkinSettings defaults = tour.getDefaultSettings();
        assertEquals(19, defaults.asMap().size());
        assertEquals(defaults, SkinRegistry.getDefinition(SkinRegistry.AERODYNAMICS).getDefaultSettings());
        AtomicReference<SkinSettings> draft = new AtomicReference<>(defaults);
        View editor = tour.createSettingsEditor(context, defaults, draft::set);
        for (Readout item : Readout.values()) {
            if (item == Readout.GEAR_CARD) continue;
            editor.findViewWithTag(item).performClick();
            assertFalse(item.key, draft.get().getBoolean(item.key, true));
        }
        editor.findViewWithTag(R.string.aero_soft).performClick();
        SkinSettingsStore.save(context, tour.id, draft.get());
        assertEquals(draft.get(), SkinSettingsStore.load(context, tour.id));
        assertEquals(defaults, SkinSettingsStore.load(context, SkinRegistry.AERODYNAMICS));
        editor.findViewWithTag(R.string.readout_restore).performClick();
        assertEquals(defaults.buildUpon().putInt("reflections", 1).build(), draft.get());
    }

    @Test
    public void simpleKeepsItsColourAndMigratesLegacyHiddenScales() {
        Context context = RuntimeEnvironment.getApplication();
        SkinRegistry.Definition simple = SkinRegistry.getDefinition(SkinRegistry.SIMPLE);
        SkinSettings legacy = SkinSettings.builder()
                .putString(SimpleSettingsProvider.KEY_SCALE_COLOR, "none").build();
        assertEquals(SimpleScaleColor.NONE, SimpleSettingsProvider.scaleColor(simple.normalizeSettings(legacy)));
        SkinSettings blue = simple.normalizeSettings(legacy.buildUpon()
                .putString(SimpleSettingsProvider.KEY_SCALE_COLOR, "blue").build());
        AtomicReference<SkinSettings> draft = new AtomicReference<>(blue);
        View editor = simple.createSettingsEditor(context, blue, draft::set);
        editor.findViewWithTag(Readout.FUEL).performClick();
        editor.findViewWithTag(SimpleSettingsProvider.KEY_SHOW_SCALES).performClick();
        SkinSettingsStore.save(context, simple.id, draft.get());
        SkinSettings saved = SkinSettingsStore.load(context, simple.id);
        assertEquals(SimpleScaleColor.NONE, SimpleSettingsProvider.scaleColor(saved));
        assertEquals("blue", saved.getString(SimpleSettingsProvider.KEY_SCALE_COLOR, null));
        assertFalse(saved.getBoolean(Readout.FUEL.key, true));
        View reopened = simple.createSettingsEditor(context, saved, draft::set);
        reopened.findViewWithTag(SimpleSettingsProvider.KEY_SHOW_SCALES).performClick();
        assertEquals(SimpleScaleColor.BLUE, SimpleSettingsProvider.scaleColor(draft.get()));
        assertFalse(draft.get().getBoolean(Readout.FUEL.key, true));
    }
}
