package net.adminrunet.h9cluster.skins.simple;

import net.adminrunet.h9cluster.R;
/**
 * Colour the Simple skin's scale is drawn in.
 *
 * <p>A choice states only two colours: the accent that runs along the scale
 * and the leading edge of the progress band. Everything else the band needs
 * is the accent at a different transparency, so deriving those keeps them
 * from drifting apart when the palette is retuned.</p>
 *
 * <p>The white arc, its ticks and the scale numbers are deliberately left
 * out. Readability rests on them, and it should not depend on the choice.</p>
 */
public enum SimpleScaleColor {
    /** Ships with the skin, and reproduces how it looked without settings. */
    RED("red", R.string.scale_color_red, 0xFFFF1C1C, 0xFFFFD54F),
    WHITE("white", R.string.scale_color_white, 0xFFEFF1F1, 0xFFFFFFFF),
    MOON("moon", R.string.scale_color_moon, 0xFFCFE0FF, 0xFFEAF2FF),
    YELLOW("yellow", R.string.scale_color_yellow, 0xFFFFC400, 0xFFFFE68A),
    LIGHT_GREEN("light_green", R.string.scale_color_light_green, 0xFF9CE23A, 0xFFD6F49B),
    GREEN("green", R.string.scale_color_green, 0xFF24C04A, 0xFF8FE6A6),
    CYAN("cyan", R.string.scale_color_cyan, 0xFF2FC4E8, 0xFFA6ECF8),
    BLUE("blue", R.string.scale_color_blue, 0xFF2F6BFF, 0xFF9FBBFF),
    NONE("none", R.string.scale_color_none, 0xFF000000, 0xFFFFFFFF);

    private static final int GLOW_ALPHA = 0xDC;
    private static final int BAND_BODY_ALPHA = 0xAA;
    /** Barely there, so the band fades in rather than starting abruptly. */
    private static final int BAND_START_ALPHA = 0x08;

    /** Stored in the skin settings, so it outlives palette reordering. */
    public final String id;
    public final int titleRes;
    public final int accent;
    public final int leading;

    SimpleScaleColor(String id, int titleRes, int accent, int leading) {
        this.id = id;
        this.titleRes = titleRes;
        this.accent = accent;
        this.leading = leading;
    }

    public static SimpleScaleColor defaultColor() {
        return RED;
    }

    public boolean drawsScales() {
        return this != NONE;
    }

    /**
     * Settings reach the skin from storage and from preview intents, so an
     * unrecognised value has to fall back rather than fail.
     */
    public static SimpleScaleColor byId(String id) {
        if (id != null) {
            for (SimpleScaleColor color : values()) {
                if (color.id.equals(id)) {
                    return color;
                }
            }
        }
        return defaultColor();
    }

    public int glow() {
        return withAlpha(GLOW_ALPHA);
    }

    public int bandBody() {
        return withAlpha(BAND_BODY_ALPHA);
    }

    public int bandStart() {
        return withAlpha(BAND_START_ALPHA);
    }

    /** The bloom is the leading edge spread out, so it shares its colour. */
    public int bloom() {
        return leading;
    }

    private int withAlpha(int alpha) {
        return alpha << 24 | accent & 0x00FFFFFF;
    }
}
