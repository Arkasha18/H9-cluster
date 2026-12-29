package net.adminrunet.h9cluster.skins.tourbillon;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.SparseArray;

import java.io.IOException;
import java.io.InputStream;

/** Drawing tools shared by the dial train and the counters of a single view. */
final class TourbillonInk {
    static final int PAPER = 0xfffcfaf7, IVORY = 0xffeedec9, GOLD = 0xffefb676;
    static final int RUBY = 0xffef553e, CHAMPAGNE = 0xffffe5bf;
    final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    final Typeface data, label, ratio;
    final float light;
    private final Context context;
    private final SparseArray<String> words = new SparseArray<>();
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final RadialGradient halo = new RadialGradient(0, 0, 1,
            new int[]{0xfffff6da, 0x8effe2ae, 0x20ffd797, 0x00ffd797},
            new float[]{0f, .15f, .55f, 1f}, Shader.TileMode.CLAMP);
    private final LinearGradient pearl = new LinearGradient(0, 278, 0, 371,
            new int[]{0xfff7efe5, 0xffffffff, PAPER, 0xffffeacf}, null, Shader.TileMode.CLAMP);

    TourbillonInk(Context context, float light) {
        this.context = context;
        this.light = light;
        AssetManager assets = context.getAssets();
        data = Typeface.createFromAsset(assets, "dashboard/skins/porcelainfluid/PFData.ttf");
        label = Typeface.createFromAsset(assets, "dashboard/skins/porcelainfluid/PFLabel.ttf");
        ratio = Typeface.createFromAsset(assets, "fonts/Rajdhani-Medium.ttf");
        ink.setTextAlign(Paint.Align.CENTER);
    }

    String word(int id) {
        if (id == 0) return "";
        String value = words.get(id);
        if (value == null) {
            value = context.getString(id);
            words.put(id, value);
        }
        return value;
    }

    Bitmap bitmap(String name) {
        try (InputStream source = context.getAssets().open("dashboard/skins/tourbillon/" + name + ".png")) {
            Bitmap b = BitmapFactory.decodeStream(source);
            if (b == null) throw new IOException(name);
            b.setDensity(Bitmap.DENSITY_NONE);
            return b;
        } catch (IOException problem) {
            throw new IllegalStateException("Missing Tourbillon art: " + name, problem);
        }
    }

    void text(Canvas c, String value, float x, float y, float size, float width, Typeface font, int color) {
        if (value.isEmpty()) return;
        ink.setTypeface(font);
        ink.setTextSize(size);
        ink.setTextScaleX(1);
        ink.setColor(color);
        float w = ink.measureText(value);
        if (w > width) ink.setTextScaleX(width / w);
        c.drawText(value, x, y, ink);
    }

    void mark(Canvas canvas, String value, float x, float y, float size, float width,
            int color, boolean underNeedle) {
        if (underNeedle) {
            ink.setStyle(Paint.Style.STROKE);
            ink.setStrokeJoin(Paint.Join.ROUND);
            ink.setStrokeWidth(2.6f);
            text(canvas, value, x, y, size, width, data, 0xec100b09);
            ink.setStyle(Paint.Style.FILL);
        }
        text(canvas, value, x, y, size, width, data, color);
    }

    void primary(Canvas c, String number, int unit, boolean tach) {
        ink.setShader(pearl);
        text(c, number, tach ? 1545 : 376, tach ? 365 : 361, tach ? 76 : 98,
                tach ? 182 : 178, data, PAPER);
        ink.setShader(null);
        text(c, word(unit), tach ? 1543 : 348, tach ? 399 : 398, 19, 154, label, GOLD);
    }

    void stroke(float width, int color) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(width);
        paint.setColor(color);
    }

    void fill(int color) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
    }

    void glint(Canvas c, float x, float y, float rx, float ry, float power) {
        if (light <= 0 || power <= 0) return;
        int save = c.save();
        c.translate(x, y);
        c.scale(rx, ry);
        fill(0xffffffff);
        paint.setShader(halo);
        paint.setAlpha(Math.round(255 * level(power * light)));
        c.drawCircle(0, 0, 1, paint);
        paint.setShader(null);
        paint.setAlpha(255);
        c.restoreToCount(save);
    }

    static float level(float v) {
        return Float.isFinite(v) ? Math.min(1f, Math.max(0f, v)) : 0f;
    }
}
