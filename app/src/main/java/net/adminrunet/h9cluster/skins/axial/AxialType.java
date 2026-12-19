package net.adminrunet.h9cluster.skins.axial;

import android.content.res.AssetManager;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;

/** Dimensions in the design refer to the visible caps, not to the font's em box. */
final class AxialType {
    static final int PAPER = 0xfff8fbff;
    static final int STEEL = 0xffdce9f1;
    static final int COPPER = 0xffffa063;
    static final int ALERT = 0xffff572c;
    private final Typeface digits, labels, gear;
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Rect bounds = new Rect();
    private final float digitsScale, labelsScale;

    AxialType(AssetManager assets) {
        digits = Typeface.createFromAsset(assets, AxialClusterView.ART + "PFDisplay.ttf");
        labels = Typeface.createFromAsset(assets, AxialClusterView.ART + "PFLabel.ttf");
        gear = Typeface.createFromAsset(assets, "fonts/Rajdhani-Medium.ttf");
        ink.setTextAlign(Paint.Align.CENTER);
        digitsScale = scale(digits);
        labelsScale = scale(labels);
    }

    private float scale(Typeface type) {
        ink.setTypeface(type);
        ink.setTextSize(100);
        ink.getTextBounds("0", 0, 1, bounds);
        return 100f / bounds.height();
    }

    void value(Canvas c, String text, float x, float y, float height, float limit) {
        text(c, text, x, y, height, limit, PAPER, true);
    }

    void label(Canvas c, String text, float x, float y, float height, float limit) {
        text(c, text, x, y, height, limit, STEEL, false);
    }

    void unit(Canvas c, String text, float x, float y, float height, float limit) {
        text(c, text, x, y, height, limit, COPPER, false);
    }

    void text(Canvas c, String text, float x, float y, float height, float limit, int color, boolean number) {
        if (text.isEmpty()) return;
        ink.setColor(color);
        ink.setTypeface(number ? digits : labels);
        ink.setTextSize(height * (number ? digitsScale : labelsScale));
        ink.setTextScaleX(1);
        float width = ink.measureText(text);
        if (width > limit) ink.setTextScaleX(limit / width);
        c.drawText(text, x, y, ink);
    }

    void gear(Canvas c, String text) {
        if (text.isEmpty()) return;
        ink.setTypeface(gear);
        ink.setTextScaleX(1);
        ink.setTextSize(44);
        ink.setColor(PAPER);
        c.drawText(text, 1000, 63, ink);
    }
}
