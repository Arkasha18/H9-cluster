package net.adminrunet.h9cluster.skins.aerodynamics;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** A projected ribbon. Each section has six (x,y) pairs, from export.cjs. */
final class AeroRail {
    private static final int STRIDE = 12;
    private static final int OUTER = 0, INNER = 2, HEAD = 4, TIP = 6, RIM = 8, LIP = 10;
    private static final int ICE = 0xffeffaff;
    private final String lit, dark;
    private final boolean right;
    private final float[] mesh;
    private final int count;
    private final Path fill = new Path(), glass = new Path(), cursor = new Path();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RadialGradient white = glow(ICE);
    private final RadialGradient colour;
    final float[] labels;

    AeroRail(JSONObject data, String lit, String dark, boolean right) throws JSONException {
        this.lit = lit;
        this.dark = dark;
        this.right = right;
        colour = glow(right ? 0xffff3359 : 0xff58caff);
        mesh = floats(data.getJSONArray("samples"));
        labels = floats(data.getJSONArray("labels"));
        count = mesh.length / STRIDE - 1;
        if (mesh.length % STRIDE != 0 || count <= 0) throw new JSONException(lit);
        contour(glass, 1);
        paint.setStrokeJoin(Paint.Join.ROUND);
    }

    private static RadialGradient glow(int rgb) {
        return new RadialGradient(0, 0, 1, new int[]{rgb, rgb & 0x80ffffff, rgb & 0x00ffffff},
                new float[]{0f, .36f, 1f}, Shader.TileMode.CLAMP);
    }

    private static float[] floats(JSONArray source) throws JSONException {
        float[] out = new float[source.length()];
        for (int j = 0; j < out.length; j++) out[j] = (float) source.getDouble(j);
        return out;
    }

    private float at(float u, int component) {
        float sample = Math.max(0, Math.min(1, u)) * count;
        int i = Math.min((int) sample, count - 1);
        int offset = i * STRIDE + component;
        return mesh[offset] + (sample - i) * (mesh[offset + STRIDE] - mesh[offset]);
    }

    // Interpolate both edges. The last segment may be only partially illuminated.
    private void contour(Path path, float u) {
        path.rewind();
        int end = (int) (u * count);
        path.moveTo(mesh[OUTER], mesh[OUTER + 1]);
        for (int i = 1; i <= end; i++) {
            path.lineTo(mesh[i * STRIDE + OUTER], mesh[i * STRIDE + OUTER + 1]);
        }
        path.lineTo(at(u, OUTER), at(u, OUTER + 1));
        path.lineTo(at(u, INNER), at(u, INNER + 1));
        for (int i = end; i >= 0; i--) {
            path.lineTo(mesh[i * STRIDE + INNER], mesh[i * STRIDE + INNER + 1]);
        }
        path.close();
    }

    private void reflection(Canvas c, float u, int axis, float length, float width,
            RadialGradient shader, float intensity) {
        float x = at(u, axis), y = at(u, axis + 1);
        float dx = at(u + .005f, axis) - x, dy = at(u + .005f, axis + 1) - y;
        if (axis == OUTER) {
            x = (x + at(u, INNER)) * .5f;
            y = (y + at(u, INNER + 1)) * .5f;
        }
        int save = c.save();
        c.translate(x, y);
        c.rotate((float) Math.toDegrees(Math.atan2(dy, dx)));
        c.scale(length, width);
        paint.setShader(shader);
        paint.setStyle(Paint.Style.FILL);
        paint.setAlpha(Math.round(intensity * 255));
        c.drawCircle(0, 0, 1, paint);
        paint.setShader(null);
        paint.setAlpha(255);
        c.restoreToCount(save);
    }

    private void highlights(Canvas c, float road, float engine, float intensity) {
        if (intensity <= 0) return;
        boolean upper = dark != null;
        float input = right ? engine : road;
        float factor = upper ? .19f : .88f;
        float sweep = (float) Math.sqrt(road + (input - road) * factor);
        float primary = upper ? .085f + .835f * sweep : .054f + .892f * sweep;
        float returnLight = upper ? .955f - .85f * primary
                : .954f - .85f * (float) Math.sqrt(.67f * input + .33f * road);
        float amount = intensity * Math.min(1f, .30f + 1.12f * sweep);
        int save = c.save();
        c.clipPath(glass);
        reflection(c, primary, OUTER, upper ? 51 : 69, 31, white, .74f * amount);
        reflection(c, returnLight, OUTER, upper ? 46 : 57, 27, colour, .70f * amount);
        reflection(c, returnLight, OUTER, 18, 25, white, .48f * amount);
        c.restoreToCount(save);
        reflection(c, primary, RIM, 76, 12, white, .84f * amount);
        reflection(c, primary, RIM, 43, 2.4f, white, amount);
        reflection(c, primary, INNER, 47, 5, white, .89f * amount);
        reflection(c, returnLight, LIP, 61, 10, colour, amount);
        reflection(c, returnLight, LIP, 26, 2.2f, white, amount);
    }

    private void pointer(Canvas c, float u) {
        float x = at(u, HEAD), y = at(u, HEAD + 1);
        float dx = at(u, TIP) - x, dy = at(u, TIP + 1) - y;
        float length = (float) Math.hypot(dx, dy);
        int save = c.save();
        c.translate(x, y);
        c.rotate((float) Math.toDegrees(Math.atan2(dy, dx)));
        float h = dark == null ? 8.8f : 6.4f;
        cursor.rewind();
        cursor.moveTo(0, -h);
        cursor.lineTo(length * .34f, -1.55f);
        cursor.lineTo(length - 6, -1.55f);
        cursor.lineTo(length - 6, -5);
        cursor.lineTo(length, 0);
        cursor.lineTo(length - 6, 5);
        cursor.lineTo(length - 6, 1.55f);
        cursor.lineTo(length * .34f, 1.55f);
        cursor.lineTo(0, h);
        cursor.close();
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2.6f);
        paint.setColor(0xff020b16);
        c.drawPath(cursor, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xfff9fcff);
        c.drawPath(cursor, paint);
        paint.setColor(0xff42556d);
        paint.setStrokeWidth(1.3f);
        c.drawLine(1, -h * .6f, length * .30f, -1.95f, paint);
        c.drawLine(1, h * .6f, length * .30f, 1.95f, paint);
        c.restoreToCount(save);
    }

    void draw(Canvas c, AeroArt art, float fraction, float road, float engine, float intensity) {
        if (dark != null) art.part(c, dark);
        if (!Float.isFinite(fraction)) return;
        float u = Math.max(0, Math.min(1, fraction));
        if (u > 0) {
            contour(fill, u);
            int save = c.save();
            c.clipPath(fill);
            art.part(c, lit);
            c.restoreToCount(save);
        }
        int save = c.save();
        c.clipRect(right ? 1260 : 0, 0, right ? 1920 : 660, dark == null ? 645 : 220);
        highlights(c, road, engine, intensity);
        c.restoreToCount(save);
        pointer(c, u);
    }
}
