package net.adminrunet.h9cluster;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.os.Bundle;

import net.adminrunet.h9cluster.skins.Readout;
import net.adminrunet.h9cluster.skins.SkinRegistry;

import java.lang.reflect.Field;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;

/** Changing language rebuilds the settings screen; unsaved edits must survive that. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public final class SettingsLanguageDraftTest {
    @Before
    public void prepare() {
        Context context = RuntimeEnvironment.getApplication();
        context.getSharedPreferences(SkinPreferences.PREFERENCES_NAME, Context.MODE_PRIVATE)
                .edit().clear().commit();
        SkinPreferences.setSelectedSkin(context, SkinRegistry.HORIZON);
    }

    @Test
    public void unsavedEditsComeBackAfterTheScreenIsRebuilt() throws Exception {
        ActivityController<SettingsActivity> first =
                Robolectric.buildActivity(SettingsActivity.class).setup();
        Bundle state = new Bundle();
        try {
            SkinSettingsSession session = session(first.get());
            session.setGearNumberVisible(false);
            session.setRpmInThousands(true);
            session.selectFuelTankCapacity(65);
            session.updateSettings(session.snapshot().settings.buildUpon()
                    .putBoolean(Readout.GEAR_CARD.key, false).build());
            session.selectSkin(SkinRegistry.SIMPLE);
            session.updateSettings(session.snapshot().settings.buildUpon()
                    .putBoolean(Readout.PRESSURE.key, false).build());
            first.saveInstanceState(state);
        } finally {
            first.pause().stop().destroy();
        }

        ActivityController<SettingsActivity> second =
                Robolectric.buildActivity(SettingsActivity.class).create(state);
        try {
            SkinSettingsSession.Snapshot draft = session(second.get()).snapshot();
            assertFalse(draft.gearNumberVisible);
            assertTrue(draft.rpmInThousands);
            assertEquals(65, draft.fuelTankCapacityLiters);
            assertEquals(SkinRegistry.SIMPLE, draft.skinId);
            assertFalse(draft.settings.getBoolean(Readout.PRESSURE.key, true));
            session(second.get()).selectSkin(SkinRegistry.HORIZON);
            assertFalse(session(second.get()).snapshot().settings.getBoolean(Readout.GEAR_CARD.key, true));
            assertTrue(SkinSettingsStore.load(second.get(), SkinRegistry.HORIZON)
                    .getBoolean(Readout.GEAR_CARD.key, false));
            Context context = RuntimeEnvironment.getApplication();
            assertFalse(SkinPreferences.isRpmInThousands(context));
            assertTrue("Nothing was saved to preferences",
                    SkinPreferences.isGearNumberVisible(context));
        } finally {
            second.destroy();
        }
    }

    private static SkinSettingsSession session(SettingsActivity activity) throws Exception {
        Field field = SettingsActivity.class.getDeclaredField("session");
        field.setAccessible(true);
        return (SkinSettingsSession) field.get(activity);
    }
}
