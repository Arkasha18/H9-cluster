package net.adminrunet.h9cluster.skins.axial;

import android.content.res.AssetManager;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;

/** Design coordinates are em sizes and baselines on the H9's 1920 x 720 display. */
final class GraphiteType {
    static final int PAPER = 0xfff5fbff;
    static final int SECONDARY = 0xffb7c8d8;
    static final int ALERT = 0xffff8b76;
    final Typeface digits, labels, units, gear;
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);

    GraphiteType(AssetManager assets) {
        digits = Typeface.createFromAsset(assets, AxialClusterView.ART + "PFDisplay.ttf");
        labels = Typeface.createFromAsset(assets, AxialClusterView.ART + "PFLabel.ttf");
        units = Typeface.createFromAsset(assets, "dashboard/skins/apexsport/NotoSans.ttf");
        gear = Typeface.createFromAsset(assets, "fonts/Rajdhani-Medium.ttf");
        ink.setTextAlign(Paint.Align.CENTER);
    }

    private float setup(String value, Typeface face, float size, int color, float limit) {
        ink.setTypeface(face);
        ink.setTextScaleX(1);
        ink.setTextSize(size);
        ink.setColor(color);
        float width = ink.measureText(value);
        if (width > limit) ink.setTextScaleX(limit / width);
        return Math.min(width, limit);
    }

    void text(Canvas c, String value, float x, float y, float size, int color, Typeface face, float limit) {
        if (value.isEmpty()) return;
        setup(value, face, size, color, limit);
        c.drawText(value, x, y, ink);
    }

    void label(Canvas c, String value, float x, float y, float size, float limit) {
        ink.setLetterSpacing(.045f);
        text(c, value, x, y, size, SECONDARY, labels, limit);
        ink.setLetterSpacing(0);
    }

    void reading(Canvas c, String value, String unit, float x, float y, float size, float limit, int color) {
        if (AxialInstruments.DASH.equals(value) || unit.isEmpty()) {
            text(c, value, x, y, size, color, digits, limit);
            return;
        }
        float unitSize = Math.min(21, Math.round(size * .57f));
        float w = setup(unit, units, unitSize, SECONDARY, limit * .49f);
        float d = setup(value, digits, size, color, limit - w - 7);
        c.drawText(value, x - (w + 7) * .5f, y, ink);
        text(c, unit, x + (d + 7) * .5f, y, unitSize, SECONDARY, units, w);
    }
}
