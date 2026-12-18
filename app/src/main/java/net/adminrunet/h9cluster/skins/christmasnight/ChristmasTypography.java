package net.adminrunet.h9cluster.skins.christmasnight;

import android.content.res.AssetManager;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;

/** Centres the visible ink at each approved anchor, including when a value changes length. */
final class ChristmasTypography {
    static final int IVORY = 0xFFFFFCF3;
    static final int GOLD = 0xFFF5D490;
    static final int ICE = 0xFFD7EDF6;
    static final int RED = 0xFFFF6355;

    final Typeface display;
    final Typeface data;
    final Typeface label;
    final Typeface gear;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Rect ink = new Rect();

    ChristmasTypography(AssetManager assets, String folder) {
        display = Typeface.createFromAsset(assets, folder + "PFDisplay.ttf");
        data = Typeface.createFromAsset(assets, folder + "PFData.ttf");
        label = Typeface.createFromAsset(assets, folder + "PFLabel.ttf");
        gear = Typeface.createFromAsset(assets, "fonts/Rajdhani-Medium.ttf");
    }

    void text(Canvas c, String value, float x, float baseline, float size,
            float maxWidth, int color, Typeface face) {
        if (value.isEmpty()) return;
        paint.setTypeface(face);
        paint.setColor(color);
        paint.setTextSize(size);
        paint.setTextAlign(Paint.Align.LEFT);
        paint.getTextBounds(value, 0, value.length(), ink);
        if (ink.width() >= maxWidth) {
            paint.setTextSize(size * (maxWidth - 1f) / ink.width());
            paint.getTextBounds(value, 0, value.length(), ink);
        }
        float offset = paint.measureText(value) * .5f - ink.exactCenterX();
        paint.setTextAlign(Paint.Align.CENTER);
        c.drawText(value, x + offset, baseline, paint);
    }

    void caption(Canvas c, String value, float x, float baseline, float size) {
        text(c, value, x, baseline, size, 158, GOLD, label);
    }

    void unit(Canvas c, String value, float x, float baseline, float size) {
        text(c, value, x, baseline, size, 100, ICE, label);
    }

    void number(Canvas c, String value, float x, float baseline, float size, float width) {
        text(c, value, x, baseline, size, width, IVORY, data);
    }
}
