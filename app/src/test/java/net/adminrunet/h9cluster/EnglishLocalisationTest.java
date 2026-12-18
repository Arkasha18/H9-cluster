package net.adminrunet.h9cluster;

import static org.junit.Assert.assertEquals;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, qualifiers = "en")
public class EnglishLocalisationTest {
    @Test
    public void englishLocaleUsesEnglishStrings() {
        Context context = RuntimeEnvironment.getApplication();

        assertEquals("km/h", context.getString(R.string.unit_kmh));
        assertEquals("Exit app", context.getString(R.string.settings_exit_app));
        assertEquals("Downloading: 40%", context.getString(R.string.update_progress, 40));
    }
}
