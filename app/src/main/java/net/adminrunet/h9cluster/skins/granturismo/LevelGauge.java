package net.adminrunet.h9cluster.skins.granturismo;

import static net.adminrunet.h9cluster.skins.granturismo.GranTurismoArt.*;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

import androidx.core.graphics.ColorUtils;
import androidx.core.graphics.PathParser;

import net.adminrunet.h9cluster.R;
import net.adminrunet.h9cluster.skins.instruments.DialReadings;

/** The fill boundary, arrow and illumination all follow one continuous sensor fraction. */
final class LevelGauge {
    private static final float[] FUEL = {0, 9.5f, 16, 32, 48, 68, 80};
    private static final int[] GOLD = {0xffff2038, 0xffff3426, 0xffff8c19, 0xffffbd40,
            0xffffce70, 0xff49e2bd, 0xff18d8ac};
    private static final float[] HEAT = {40, 65, 81, 94, 105, 115, 130};
    private static final int[] ICE = {0xff248fff, 0xff4ecaff, 0xffb8e9ff, 0xffeaf6ff,
            0xffffb539, 0xffff4426, 0xffff1737};
    private final Path pump = PathParser.createPathFromPathData(
            "M-10 10H4 M-8 9V-8Q-8 -10 -6 -10H1Q3 -10 3 -8V9 M-7 -2H3 M3 0Q6 -1 6 3V6Q6 9 9 8Q11 8 11 5V-4L7 -8");
    private final Path thermometer = PathParser.createPathFromPathData(
            "M-3 1V-9Q-3 -12 0 -12Q3 -12 3 -9V1M3 -7H8M3 -3H7M-12 6Q-9 3 -5 6T3 6T11 6M-12 11Q-9 8 -5 11T3 11T11 11");
    private final Path tube = new Path();
    private final Path arrow = PathParser.createPathFromPathData("M-17 -6.4L6 0L-17 6.4Z");
    private final Path inlay = PathParser.createPathFromPathData("M-15 -3.4L2 0L-15 3.4Z");
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final GranTurismoArt art;

    LevelGauge(GranTurismoArt art) {
        this.art = art;
        p.setStrokeJoin(Paint.Join.ROUND);
        tube.moveTo(x(0), y(0));
        for (int i = 1; i <= 99; i++) tube.lineTo(x(i / 99f), y(i / 99f));
    }

    static float x(float q) { return 591 + 20 * (float) Math.sin(Math.PI * q); }
    static float y(float q) { return 424 - 198 * q; }

    static int color(boolean coolant, float q) {
        if (!Float.isFinite(q)) return DIM;
        // A tank configured for a different volume keeps the same geometry and colour at half full.
        float value = coolant ? 40 + 90 * clamp(q) : 80 * clamp(q);
        float[] keys = coolant ? HEAT : FUEL;
        int[] colors = coolant ? ICE : GOLD;
        for (int j = 1; j < keys.length; j++) {
            if (value <= keys[j]) {
                float u = (value - keys[j-1]) / (keys[j] - keys[j-1]);
                return ColorUtils.blendARGB(colors[j-1], colors[j], u * u * (3 - 2 * u));
            }
        }
        return colors[colors.length-1];
    }

    private void strip(Canvas canvas, float shift, float width, int shade) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        p.setColor(shade);
        canvas.translate(shift, 0);
        canvas.drawPath(tube, p);
        canvas.translate(-shift, 0);
    }

    private void glass(Canvas canvas, int tint) {
        strip(canvas, 0, 17, ColorUtils.blendARGB(tint, 0xff030512, .78f));
        strip(canvas, -.3f, 14.6f, ColorUtils.blendARGB(tint, 0xff030512, .41f));
        strip(canvas, .65f, 11.8f, tint);
        strip(canvas, .5f, 7, ColorUtils.blendARGB(tint, WHITE, .13f));
        strip(canvas, -2.4f, 2.1f, ColorUtils.blendARGB(tint, WHITE, .5f));
        strip(canvas, 6.3f, .87f, ColorUtils.blendARGB(tint, WHITE, .21f));
    }

    private void drawNeedle(Canvas canvas, float q, int tint) {
        float edge = y(q);
        if (q > 0) {
            int save = canvas.save();
            canvas.clipRect(570, edge, 630, 424);
            glass(canvas, tint);
            canvas.restoreToCount(save);
        }
        int save = canvas.save();
        canvas.translate(x(q), edge);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2.6f);
        p.setColor(0xff050a12);
        canvas.drawPath(arrow, p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(WHITE);
        canvas.drawPath(arrow, p);
        p.setColor(tint);
        canvas.drawPath(inlay, p);
        canvas.restoreToCount(save);
    }

    void draw(Canvas c, DialReadings data, boolean right, boolean enabled, boolean range) {
        if (!enabled && !range) return;
        float level = right ? data.heat : data.tank;
        int tint = color(right, level);
        int save = c.save();
        if (right) {
            c.translate(1920, 0);
            c.scale(-1, 1);
        }
        c.drawBitmap(art.vessel, 502, 172, null);
        if (enabled) {
            strip(c, 0, 21, 0xff02030a);
            glass(c, 0xff222c3a);
            if (Float.isFinite(level)) drawNeedle(c, clamp(level), tint);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(0x8096aec9);
            p.setStrokeWidth(1);
            c.drawLine(536, 337, 581, 337, p);
        }
        c.restoreToCount(save);
        if (enabled) {
            save = c.save();
            c.translate(right ? 1361 : 559, 273);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(tint);
            p.setStrokeWidth(2);
            c.drawPath(right ? thermometer : pump, p);
            p.setStyle(Paint.Style.FILL);
            if (right) c.drawCircle(0, 2, 4, p);
            else c.drawRect(-5, -7, 0, -4, p);
            c.restoreToCount(save);
            art.text(c, right ? "130" : "F", right ? 1338 : 582, 214, 15, 42,
                    art.label, 0, right ? 0xffff7868 : SILVER);
            art.caption(c, right ? "40" : "E", right ? 1354 : 566, 445, 15, 36);
            art.value(c, right ? data.coolant : data.fuel, right ? "°C" : art.word(R.string.unit_litre),
                    right ? 1364 : 556, 326, 29, 13.5f, 67, ColorUtils.blendARGB(tint, WHITE, .31f));
            if (right) art.caption(c, art.word(R.string.label_coolant_short), 1364, 364, 15, 53);
        }
        if (range) {
            art.caption(c, art.word(R.string.label_aero_range), enabled ? 551 : 570,
                    enabled ? 357 : 306, 13, 65);
            art.value(c, data.range, art.word(R.string.unit_km), enabled ? 551 : 570,
                    enabled ? 386 : 345, enabled ? 22 : 28, 13, enabled ? 64 : 87, WHITE);
        }
    }
}
