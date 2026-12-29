package net.adminrunet.h9cluster.skins.granturismo;

import static net.adminrunet.h9cluster.skins.granturismo.GranTurismoArt.*;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;

import net.adminrunet.h9cluster.R;
import net.adminrunet.h9cluster.skins.RpmDisplayMode;
import net.adminrunet.h9cluster.skins.instruments.DialReadings;

import org.json.JSONArray;
import org.json.JSONException;

/** One sample contains the glass centre, its normal and the projected chrome edge. */
final class GranTurismoRail {
    private static final int STRIDE = 6;
    private static final String[] KPH =
            {"0", "20", "40", "60", "80", "100", "120", "140", "160", "180", "200", "220"};
    private final float[] rail;
    private final int count;
    private final boolean right;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path ribbon = new Path(), needle = new Path(), inlay = new Path();
    private final LinearGradient red = new LinearGradient(0, 684, 0, 143,
            new int[]{0xffb30520, RUBY, 0xffe71032, 0xffff5167, 0xffff1338}, null, Shader.TileMode.CLAMP);
    private final RadialGradient glint = glow(0xfff4fbff);
    private final RadialGradient ruby = glow(RUBY);

    GranTurismoRail(JSONArray samples, boolean right) throws JSONException {
        this.right = right;
        if (samples.length() < 2 * STRIDE || samples.length() % STRIDE != 0) {
            throw new JSONException("Gran Turismo rail length");
        }
        rail = new float[samples.length()];
        for (int j = 0; j < rail.length; j++) rail[j] = (float) samples.getDouble(j);
        count = rail.length / STRIDE - 1;
        paint.setStrokeJoin(Paint.Join.ROUND);
        needle.moveTo(0, -7);
        needle.lineTo(33, 0);
        needle.lineTo(0, 7);
        needle.close();
        inlay.moveTo(2, -4);
        inlay.lineTo(30, 0);
        inlay.lineTo(2, 4);
        inlay.close();
    }

    private static RadialGradient glow(int rgb) {
        return new RadialGradient(0, 0, 1, new int[]{rgb, rgb & 0x65ffffff, rgb & 0x00ffffff},
                new float[]{0, .42f, 1}, Shader.TileMode.CLAMP);
    }

    private float at(float u, int component) {
        float n = clamp(u) * count;
        int i = Math.min((int) n, count - 1), j = STRIDE * i + component;
        return rail[j] + (n - i) * (rail[j + STRIDE] - rail[j]);
    }

    private void band(Canvas c, float q, float offset, float width, int color, Shader shader) {
        ribbon.rewind();
        ribbon.moveTo(rail[0] + offset * rail[2], rail[1] + offset * rail[3]);
        for (int i = STRIDE, end = (int) (q * count) * STRIDE; i <= end; i += STRIDE) {
            ribbon.lineTo(rail[i] + offset * rail[i+2], rail[i+1] + offset * rail[i+3]);
        }
        ribbon.lineTo(at(q, 0) + offset * at(q, 2), at(q, 1) + offset * at(q, 3));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(width);
        paint.setColor(color);
        paint.setShader(shader);
        c.drawPath(ribbon, paint);
        paint.setShader(null);
    }

    private void reflect(Canvas c, float q, boolean chrome, float length, float depth,
            Shader shader, float power) {
        if (power <= 0) return;
        int save = c.save();
        int pos = chrome ? 4 : 0;
        c.translate(at(q, pos), at(q, pos+1));
        c.rotate((float) Math.toDegrees(Math.atan2(at(q, 3), at(q, 2))));
        c.scale(depth, length);
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(shader);
        paint.setAlpha(Math.round(255 * clamp(power)));
        c.drawCircle(0, 0, 1, paint);
        paint.setShader(null);
        paint.setAlpha(255);
        c.restoreToCount(save);
    }

    private void cursor(Canvas c, float q) {
        int save = c.save();
        float nx = at(q, 2), ny = at(q, 3);
        c.translate(at(q, 0) - 27 * nx, at(q, 1) - 27 * ny);
        c.rotate((float) Math.toDegrees(Math.atan2(ny, nx)));
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(0xff2c0b15);
        paint.setStrokeWidth(2.5f);
        c.drawPath(needle, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(WHITE);
        c.drawPath(needle, paint);
        paint.setColor(RUBY);
        c.drawPath(inlay, paint);
        paint.setStrokeWidth(1);
        paint.setColor(0xffffbdb9);
        c.drawLine(2, -2, 29, 0, paint);
        c.restoreToCount(save);
    }

    void draw(Canvas c, GranTurismoArt art, DialReadings data) {
        float fraction = right ? data.engine / 8000 : data.road / 220;
        if (Float.isFinite(fraction)) {
            int save = c.save();
            if (right) {
                c.translate(1920, 0);
                c.scale(-1, 1);
            } else {
                c.clipOutRect(225, 494, 667, 644);
            }
            c.clipRect(0, 80, 666, 720);
            float u = clamp(fraction);
            if (u > 0) {
                band(c, u, -1.7f, 12.5f, 0xffae0622, null);
                band(c, u, -3.1f, 8.6f, WHITE, red);
                band(c, u, -6.3f, 1.25f, 0xffffdbda, null);
                band(c, u, 4.2f, 1, 0xffff757c, null);
            }
            float v = clamp(data.road / 220);
            float a = .084f + .84f * (float) Math.sqrt(right ? .79f * u + .21f * v : v);
            float b = .951f - .86f * a, intensity = art.reflections;
            reflect(c, a, true, 91, 9, glint, intensity);
            reflect(c, a, true, 47, 2, glint, intensity);
            reflect(c, b, true, 74, 8, glint, .62f * intensity);
            reflect(c, u, false, 38, 15, ruby, .82f * intensity);
            if (u > .018f) reflect(c, u - .018f, false, 32, 4.3f, glint, intensity);
            cursor(c, u);
            c.restoreToCount(save);
        }
        boolean full = right && data.format == RpmDisplayMode.FULL;
        int divisions = right ? 8 : 11;
        for (int j = 0; j <= divisions; j++) {
            float u = (float) j / divisions;
            float x = at(u, 0) + 20 * at(u, 2) + (u < .245f ? 2 : 0);
            float y = at(u, 1) + 20 * at(u, 3) + (u < .245f ? 6 : 0);
            float size = full ? 17 : u < .245f ? 18 : right ? 23 : 20.5f;
            if (right) x = 1920 - x;
            if (full && j >= 2 && j <= 5) x -= 9;
            art.text(c, right ? data.format.scaleLabel(j * 1000) : KPH[j], x, y + .34f * size,
                    size, full ? 44 : 40, art.digits, .15f, right && j >= 6 ? 0xffff6c56 : WHITE);
        }
        String number = right ? data.rpm : data.speed;
        art.text(c, number, right ? 1581 : 286, right ? 394 : 406, right ? 91 : 120,
                right ? 201 : 190, art.digits, right ? .13f : .15f, WHITE);
        art.caption(c, art.word(right ? data.format.unitRes : R.string.unit_kmh),
                right ? 1600 : 282, right ? 427 : 431, right && !full ? 16 : 19, right ? 165 : 102);
    }
}
