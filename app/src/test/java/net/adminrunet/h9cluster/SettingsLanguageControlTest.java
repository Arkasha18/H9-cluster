package net.adminrunet.h9cluster;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class SettingsLanguageControlTest {
    @Test
    public void segmentsFollowSystemRussianEnglishInOrder() {
        assertEquals(SettingsLanguageControl.SEGMENT_COUNT, SettingsLanguageControl.TAGS.length);
        assertEquals(AppLanguage.FOLLOW_SYSTEM, SettingsLanguageControl.TAGS[0]);
        assertEquals(AppLanguage.RUSSIAN, SettingsLanguageControl.TAGS[1]);
        assertEquals(AppLanguage.ENGLISH, SettingsLanguageControl.TAGS[2]);
    }

    @Test
    public void tapsHitTheSegmentUnderThem() {
        float y = (SettingsLanguageControl.TOP + SettingsLanguageControl.BOTTOM) * 0.5f;
        for (int index = 0; index < SettingsLanguageControl.SEGMENT_COUNT; index++) {
            assertEquals(index,
                    SettingsLanguageControl.segmentAt(
                            SettingsLanguageControl.segmentCenterX(index), y));
        }
        assertEquals(-1, SettingsLanguageControl.segmentAt(100.0f, y));
        assertEquals(-1, SettingsLanguageControl.segmentAt(
                SettingsLanguageControl.segmentCenterX(0),
                SettingsLanguageControl.BOTTOM + 20.0f));
    }

    @Test
    public void rowStaysInsideTheCanvasAndClearOfTheHeaderAndSkinCard() {
        assertTrue(SettingsLanguageControl.segmentLeft(0) >= 600.0f);
        assertTrue(SettingsLanguageControl.segmentRight(
                SettingsLanguageControl.SEGMENT_COUNT - 1) <= 960.0f);
        // The skin card starts at y = 160 and the machine code sits near y = 111.
        assertTrue(SettingsLanguageControl.BOTTOM < 100.0f);
        for (int index = 1; index < SettingsLanguageControl.SEGMENT_COUNT; index++) {
            assertTrue(SettingsLanguageControl.segmentLeft(index)
                    > SettingsLanguageControl.segmentRight(index - 1));
        }
    }
}
