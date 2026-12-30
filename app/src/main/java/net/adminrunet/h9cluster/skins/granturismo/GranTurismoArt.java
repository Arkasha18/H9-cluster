package net.adminrunet.h9cluster.skins.granturismo;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.SparseArray;

import net.adminrunet.h9cluster.skins.instruments.DialReadings;

import org.json.JSONArray;
import org.json.JSONException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Text-free surfaces. Position labels in design pixels after restoring the mirrored right dial. */
final class GranTurismoArt {
    static final int WHITE = 0xfff8f9fb, SILVER = 0xffd1ddea, RUBY = 0xffff2446;
    static final int DIM = 0xff818fa3;
    private static final String DIR = "dashboard/skins/granturismo/";
    private final Context context;
    private final SparseArray<String> strings = new SparseArray<>();
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    final Typeface digits, data, label, ratio;
    final Bitmap gradient, housing, vessel;
    final GranTurismoRail speed, rpm;
    final float reflections;

    GranTurismoArt(Context context, boolean includeMap, float reflections) {
        this.context = context;
        this.reflections = reflections;
        AssetManager assets = context.getAssets();
        String root = "dashboard/skins/porcelainfluid/";
        digits = Typeface.createFromAsset(assets, root + "PFDisplay.ttf");
        data = Typeface.createFromAsset(assets, root + "PFData.ttf");
        label = Typeface.createFromAsset(assets, root + "PFLabel.ttf");
        ratio = Typeface.createFromAsset(assets, "fonts/Rajdhani-Medium.ttf");
        ink.setTextAlign(Paint.Align.CENTER);
        try (InputStream source = assets.open(DIR + "tracks.json")) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            int count;
            while ((count = source.read(chunk)) > 0) bytes.write(chunk, 0, count);
            JSONArray rails = new JSONArray(new String(bytes.toByteArray(), StandardCharsets.UTF_8));
            speed = new GranTurismoRail(rails.getJSONArray(0), false);
            rpm = new GranTurismoRail(rails.getJSONArray(1), true);
            gradient = includeMap ? image(assets, "map_black_gradient") : null;
            housing = image(assets, "housing");
            vessel = image(assets, "vessel");
        } catch (IOException | JSONException ex) {
            throw new IllegalStateException("Gran Turismo materials", ex);
        }
    }

    private static Bitmap image(AssetManager assets, String name) throws IOException {
        try (InputStream in = assets.open(DIR + name + ".png")) {
            Bitmap b = BitmapFactory.decodeStream(in);
            if (b == null) throw new IOException(name);
            b.setDensity(Bitmap.DENSITY_NONE);
            return b;
        }
    }

    String word(int id) {
        if (id == 0) return "";
        String text = strings.get(id);
        if (text == null) {
            text = context.getString(id);
            strings.put(id, text);
        }
        return text;
    }

    static float clamp(float value) {
        return Float.isFinite(value) ? Math.max(0f, Math.min(1f, value)) : 0;
    }

    private float fit(String str, Typeface font, float size, float limit, float skew, int color) {
        ink.setTypeface(font);
        ink.setTextScaleX(1);
        ink.setTextSize(size);
        ink.setTextSkewX(-skew);
        ink.setColor(color);
        float width = ink.measureText(str);
        float available = limit - size * skew * .75f;
        if (width > available) ink.setTextScaleX(available / width);
        return Math.min(width, available);
    }

    void text(Canvas c, String str, float x, float y, float size, float limit,
            Typeface font, float skew, int color) {
        if (str.isEmpty()) return;
        fit(str, font, size, limit, skew, color);
        c.drawText(str, x - .35f * size * skew, y, ink);
    }

    void caption(Canvas c, String str, float x, float y, float size, float limit) {
        text(c, str, x, y, size, limit, label, 0, SILVER);
    }

    void value(Canvas c, String str, String unit, float x, float y, float size,
            float unitSize, float limit, int color) {
        if (DialReadings.DASH.equals(str) || unit.isEmpty()) {
            text(c, str, x, y, size, limit, digits, 0, color);
            return;
        }
        float tail = fit(unit, label, unitSize, limit * .44f, 0, SILVER);
        float width = fit(str, digits, size, limit - tail - 5, .065f, color);
        c.drawText(str, x - (tail + 5) * .5f - .02275f * size, y, ink);
        caption(c, unit, x + (width + 5) * .5f, y, unitSize, tail);
    }
}
