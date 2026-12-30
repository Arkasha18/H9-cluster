package net.adminrunet.h9cluster.skins.granturismo;

import static net.adminrunet.h9cluster.skins.granturismo.GranTurismoArt.*;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;

import net.adminrunet.h9cluster.R;
import net.adminrunet.h9cluster.skins.RpmDisplayMode;
import net.adminrunet.h9cluster.skins.instruments.DialReadings;

import org.json.JSONArray;
import org.json.JSONException;

/** One section contains the glass centre, its normal and both projected edges of the chrome. */
final class GranTurismoRail {
    private static final int STRIDE = 8;
    private static final int STEPS = 56;
    private static final Bitmap CHROME = reflectionProfile(true);
    private static final Bitmap GLASS = reflectionProfile(false);
    private static final String[] KPH =
            {"0", "20", "40", "60", "80", "100", "120", "140", "160", "180", "200", "220"};
    private final float[] rail;
    private final int count;
    private final boolean right;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path ribbon = new Path(), needle = new Path(), inlay = new Path();
    private final LinearGradient red = new LinearGradient(0, 684, 0, 143,
            new int[]{0xffb30520, RUBY, 0xffe71032, 0xffff5167, 0xffff1338}, null, Shader.TileMode.CLAMP);
    private final Paint light = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final float[] surface = new float[(STEPS + 1) * 4];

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

    private static double gaussian(double t) {
        return Math.exp(-.5 * t * t);
    }

    // The width of the polished face is mapped across x. Along y a wide reflection
    // and a sharper glint illuminate the machined ridges at different intensities.
    private static Bitmap reflectionProfile(boolean chrome) {
        int width = 32, height = 192;
        int[] pixels = new int[width * height];
        for (int row = 0; row < height; row++) {
            double t = (double) row / (height - 1);
            double wide = gaussian((t - (chrome ? .5 : .79)) / (chrome ? .156 : .24));
            double core = gaussian((t - (chrome ? .52 : .76)) / (chrome ? .072 : .105));
            for (int col = 0; col < width; col++) {
                double x = (double) col / (width - 1);
                double bevel = gaussian((x - .21) / .06);
                double face = gaussian((x - .49) / .33);
                double reflection = chrome
                        ? (.39 * wide + .39 * core) * face + .42 * wide * bevel
                        : (.35 * wide + .51 * core) * gaussian((x - .41) / .24);
                double fade = Math.min(1, Math.min(x, 1 - x) * 10) * Math.min(1, t * 15);
                if (chrome) fade *= Math.min(1, (1 - t) * 15);
                int alpha = (int) Math.round(255 * Math.min(1, reflection * fade));
                pixels[row * width + col] = (alpha << 24) | (chrome ? 0xeff9ff : 0xffe0cf);
            }
        }
        Bitmap result = Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888);
        result.setDensity(Bitmap.DENSITY_NONE);
        return result;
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

    // Deform the reflection along the two rails. Both sides of every triangle
    // belong to the actual surface, including at the tight lower bend.
    private void reflect(Canvas c, float start, float end, boolean chrome, float power) {
        if (power <= 0 || end <= 0) return;
        for (int i = 0; i <= STEPS; i++) {
            float u = start + (end - start) * i / STEPS;
            int j = i * 4;
            if (chrome) {
                surface[j] = at(u, 4);
                surface[j+1] = at(u, 5);
                surface[j+2] = at(u, 6);
                surface[j+3] = at(u, 7);
            } else {
                // Stay inside the lit glass, between the two bevels. The last
                // section stops exactly at the current reading under the needle.
                float x = at(u, 0), y = at(u, 1), nx = at(u, 2), ny = at(u, 3);
                surface[j] = x - 6 * nx;
                surface[j+1] = y - 6 * ny;
                surface[j+2] = x + 3.6f * nx;
                surface[j+3] = y + 3.6f * ny;
            }
        }
        light.setAlpha(Math.round(255 * clamp(power)));
        c.drawBitmapMesh(chrome ? CHROME : GLASS, 1, STEPS, surface, 0, null, 0, light);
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
            reflect(c, a - .078f, a + .078f, true, intensity);
            reflect(c, b - .063f, b + .063f, true, .58f * intensity);
            reflect(c, u - .067f, u, false, intensity);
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
