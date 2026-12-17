package net.adminrunet.h9cluster;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import android.content.Context;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** The in-app language setting: stored choice, and the resources it selects. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, qualifiers = "ar")
public final class AppLanguageTest {
    private Context context;

    @Before
    public void clearPreferences() {
        context = RuntimeEnvironment.getApplication();
        context.getSharedPreferences(SkinPreferences.PREFERENCES_NAME, Context.MODE_PRIVATE)
                .edit().clear().commit();
    }

    @Test
    public void unknownValuesMeanFollowSystem() {
        assertEquals(AppLanguage.FOLLOW_SYSTEM, AppLanguage.normalize(null));
        assertEquals(AppLanguage.FOLLOW_SYSTEM, AppLanguage.normalize(""));
        assertEquals(AppLanguage.FOLLOW_SYSTEM, AppLanguage.normalize("ar"));
        assertEquals(AppLanguage.RUSSIAN, AppLanguage.normalize("ru"));
        assertEquals(AppLanguage.ENGLISH, AppLanguage.normalize("en"));
    }

    @Test
    public void newInstallationsFollowTheSystem() {
        assertEquals(AppLanguage.FOLLOW_SYSTEM, AppLanguage.get(context));
    }

    @Test
    public void theChoiceIsStored() {
        AppLanguage.set(context, AppLanguage.ENGLISH);
        assertEquals(AppLanguage.ENGLISH, AppLanguage.get(context));
        AppLanguage.set(context, AppLanguage.RUSSIAN);
        assertEquals(AppLanguage.RUSSIAN, AppLanguage.get(context));
        AppLanguage.set(context, "not-a-language");
        assertEquals(AppLanguage.FOLLOW_SYSTEM, AppLanguage.get(context));
    }

    @Test
    public void followSystemLeavesTheContextUntouched() {
        assertSame(context, AppLanguage.wrap(context));
    }

    @Test
    public void arabicHeadUnitFallsBackToRussianUntilEnglishIsChosen() {
        assertEquals("км/ч", AppLanguage.wrap(context).getString(R.string.unit_kmh));
        AppLanguage.set(context, AppLanguage.ENGLISH);
        assertEquals("km/h", AppLanguage.wrap(context).getString(R.string.unit_kmh));
    }

    @Test
    @Config(qualifiers = "en")
    public void russianCanBeChosenOnAnEnglishHeadUnit() {
        assertEquals("km/h", AppLanguage.wrap(context).getString(R.string.unit_kmh));
        AppLanguage.set(context, AppLanguage.RUSSIAN);
        assertEquals("км/ч", AppLanguage.wrap(context).getString(R.string.unit_kmh));
    }
}
