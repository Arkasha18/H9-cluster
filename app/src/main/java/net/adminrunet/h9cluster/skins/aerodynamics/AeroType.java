package net.adminrunet.h9cluster.skins.aerodynamics;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.SparseArray;

import net.adminrunet.h9cluster.R;
import net.adminrunet.h9cluster.skins.instruments.DialReadings;
import net.adminrunet.h9cluster.skins.RpmDisplayMode;

/** Dynamic text anchored on the original 1920 x 720 baselines. */
final class AeroType {
    static final int WHITE = 0xfff8f9fb, SILVER = 0xffd1ddea, ALERT = 0xffff845f;
    static final int BLUE = 0xff70d0ff, RED = 0xffff425d;
    private static final String[] MARKS =
            {"0", "20", "40", "60", "80", "100", "120", "140", "160", "180", "200", "220"};
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final SparseArray<String> words = new SparseArray<>();
    private final Context context;
    final Typeface digits, data, label, ratio;

    AeroType(Context context) {
        this.context = context;
        AssetManager assets = context.getAssets();
        String base = "dashboard/skins/porcelainfluid/";
        digits = Typeface.createFromAsset(assets, base + "PFDisplay.ttf");
        data = Typeface.createFromAsset(assets, base + "PFData.ttf");
        label = Typeface.createFromAsset(assets, base + "PFLabel.ttf");
        ratio = Typeface.createFromAsset(assets, "fonts/Rajdhani-Medium.ttf");
        ink.setTextAlign(Paint.Align.CENTER);
    }

    String word(int res) {
        if (res == 0) return "";
        String result = words.get(res);
        if (result == null) {
            result = context.getString(res);
            words.put(res, result);
        }
        return result;
    }

    private float fit(String value, Typeface font, float size, float width, int color, float skew) {
        ink.setTypeface(font);
        ink.setTextScaleX(1);
        ink.setTextSkewX(-skew);
        ink.setTextSize(size);
        ink.setColor(color);
        float actual = ink.measureText(value);
        if (actual > width) ink.setTextScaleX(width / actual);
        return Math.min(actual, width);
    }

    void text(Canvas c, String value, float x, float baseline, float size, float width,
            Typeface font, int color) {
        if (value.isEmpty()) return;
        fit(value, font, size, width, color, 0);
        c.drawText(value, x, baseline, ink);
    }

    void value(Canvas c, String number, String unit, float x, float y, float size,
            float unitSize, float limit, int color) {
        Typeface font = size >= 42 ? digits : data;
        if (DialReadings.DASH.equals(number) || unit.isEmpty()) {
            text(c, number, x, y, size, limit, font, WHITE);
            return;
        }
        float suffix = fit(unit, label, unitSize, limit * .49f, SILVER, 0);
        float span = fit(number, font, size, limit - suffix - 5, color, .055f);
        c.drawText(number, x - (suffix + 5) * .5f - size * .018f, y, ink);
        text(c, unit, x + (span + 5) * .5f, y, unitSize, suffix, label, SILVER);
    }

    void main(Canvas c, AeroRail rail, DialReadings readings, boolean tach) {
        boolean full = tach && readings.format == RpmDisplayMode.FULL;
        float size = tach ? (full ? 18 : 23) : 20.5f;
        for (int i = 0; i < rail.labels.length / 2; i++) {
            String value = tach ? readings.format.scaleLabel(i * 1000) : MARKS[i];
            float x = rail.labels[2 * i], y = rail.labels[2 * i + 1];
            if (full && i > 0) x -= i <= 3 ? 9 : i == 4 ? 6 : 0;
            text(c, value, x, y + .34f * size, size, full ? 42 : 40, digits,
                    tach && i >= 6 ? 0xffff725d : WHITE);
        }
        String number = tach ? readings.rpm : readings.speed;
        size = tach ? 105 : 132;
        fit(number, data, size, (tach ? 250 : 231) - size * .115f, WHITE, .17f);
        c.drawText(number, (tach ? 1504 : 435) - .0595f * size, 367, ink);
        text(c, word(tach ? readings.format.unitRes : R.string.unit_kmh),
                tach ? 1481 : 539, tach ? 392 : 400, tach && !full ? 16 : 19,
                tach ? 154 : 80, label, RED);
    }
}
