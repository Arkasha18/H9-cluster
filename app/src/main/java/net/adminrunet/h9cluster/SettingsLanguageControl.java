package net.adminrunet.h9cluster;

/**
 * Placement of the language segments in the top-right corner of the logical
 * 960x540 settings canvas, clear of the support card and the centred header.
 */
public final class SettingsLanguageControl {
    public static final float LABEL_RIGHT = 950.0f;
    public static final float LABEL_BASELINE = 26.0f;
    public static final float TOP = 34.0f;
    public static final float BOTTOM = 70.0f;
    public static final float TEXT_BASELINE = 58.0f;
    public static final int SEGMENT_COUNT = 3;
    private static final float FIRST_LEFT = 620.0f;
    private static final float LAST_RIGHT = 950.0f;
    private static final float GAP = 6.0f;
    private static final float SEGMENT_WIDTH =
            (LAST_RIGHT - FIRST_LEFT - GAP * (SEGMENT_COUNT - 1))
                    / SEGMENT_COUNT;

    /** Same order as the segments: follow system, Russian, English. */
    static final String[] TAGS = {
            AppLanguage.FOLLOW_SYSTEM,
            AppLanguage.RUSSIAN,
            AppLanguage.ENGLISH,
    };

    private SettingsLanguageControl() {
    }

    public static float segmentLeft(int index) {
        return FIRST_LEFT + index * (SEGMENT_WIDTH + GAP);
    }

    public static float segmentRight(int index) {
        return segmentLeft(index) + SEGMENT_WIDTH;
    }

    public static float segmentCenterX(int index) {
        return (segmentLeft(index) + segmentRight(index)) * 0.5f;
    }

    public static float segmentWidth() {
        return SEGMENT_WIDTH;
    }

    /** Segment index under the point, or -1 when the tap misses the row. */
    public static int segmentAt(float x, float y) {
        if (y < TOP || y > BOTTOM) {
            return -1;
        }
        for (int index = 0; index < SEGMENT_COUNT; index++) {
            if (x >= segmentLeft(index) && x <= segmentRight(index)) {
                return index;
            }
        }
        return -1;
    }
}
