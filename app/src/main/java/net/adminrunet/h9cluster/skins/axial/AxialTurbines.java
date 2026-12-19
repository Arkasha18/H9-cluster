package net.adminrunet.h9cluster.skins.axial;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;

import net.adminrunet.h9cluster.skins.RpmDisplayMode;

/** The cap, blade ring and guide vanes all share the same centre and uniform scale. */
final class AxialTurbines {
    static final int Y = 337;
    static final float START = 139.09091f;
    static final float SWEEP = 360f * 24f / 33f;
    private static final String[] KM = {"0", "40", "80", "120", "160", "200", "240"};
    private final AxialType type;
    private final Bitmap[] fans = new Bitmap[2], shafts = new Bitmap[2];
    private final Bitmap lit;
    private final Paint image = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect src = new Rect(), dst = new Rect();
    private final RectF sweep = new RectF();
    private final Path sector = new Path(), needle = new Path();
    private final Shader flare = new RadialGradient(91, 0, 25,
            new int[]{0xcfff8425, 0x85ff520f, 0x00ff4207}, null, Shader.TileMode.CLAMP);
    private final Shader bevel = new LinearGradient(0, -7, 0, 7,
            new int[]{0xff8a2012, 0xffff7126, 0xfffff7bf, 0xffff892d, 0xffa52512},
            new float[]{0f, .20f, .49f, .8f, 1}, Shader.TileMode.CLAMP);
    private final float[][] tickX = new float[2][], tickY = new float[2][];

    AxialTurbines(AssetManager assets, AxialType typography) {
        type = typography;
        lit = AxialClusterView.load(assets, "vanes.png", 560, 280);
        for (int s = 0; s < 2; s++) {
            fans[s] = AxialClusterView.load(assets, "fan" + s + ".png", 1032, 688);
            shafts[s] = AxialClusterView.load(assets, "shaft" + s + ".png", 1200, 864);
            int steps = s == 0 ? 6 : 8;
            tickX[s] = new float[steps + 1];
            tickY[s] = new float[steps + 1];
            for (int i = 0; i <= steps; i++) {
                double theta = Math.toRadians(START + SWEEP * i / steps);
                tickX[s][i] = center(s) + 113f * (float) Math.cos(theta);
                tickY[s][i] = Y + 113f * (float) Math.sin(theta) + (s == 0 ? 6.5f : 7.5f);
            }
        }
        needle.moveTo(61, -6.5f);
        needle.lineTo(70, -7);
        needle.lineTo(98, -3.2f);
        needle.lineTo(103, 0);
        needle.lineTo(98, 3.2f);
        needle.lineTo(70, 7);
        needle.lineTo(61, 6.5f);
        needle.quadTo(63, 0, 61, -6.5f);
        needle.close();
    }

    private static int center(int side) {
        return side == 0 ? 238 : 1682;
    }

    private void bladeFrame(Canvas canvas, Bitmap sheet, int x, int y, float phase) {
        int n = (int) (phase * 24f) % 24;
        int w = sheet.getWidth() / 6, h = sheet.getHeight() / 4;
        src.set(n % 6 * w, n / 6 * h, (n % 6 + 1) * w, (n / 6 + 1) * h);
        dst.set(x, y, x + w, y + h);
        canvas.drawBitmap(sheet, src, dst, image);
    }

    void draw(Canvas c, int side, float value, String digits, String units, float phase,
            RpmDisplayMode rpmMode) {
        int x = center(side);
        boolean tach = side == 1;
        bladeFrame(c, shafts[side], tach ? 1480 : 240, 124, phase * .5f);
        bladeFrame(c, fans[side], x - 86, Y - 86, phase * 1.5f);
        if (Float.isFinite(value)) {
            float angle = SWEEP * Math.max(0, Math.min(1, value / (tach ? 8000f : 240f)));
            int saved = c.save();
            sweep.set(x - 139, Y - 139, x + 139, Y + 139);
            sector.rewind();
            sector.moveTo(x, Y);
            sector.arcTo(sweep, START - 4f, angle + 7f);
            sector.close();
            c.clipPath(sector);
            src.set(side * 280, 0, side * 280 + 280, 280);
            dst.set(x - 140, Y - 140, x + 140, Y + 140);
            c.drawBitmap(lit, src, dst, image);
            c.restoreToCount(saved);
            drawHand(c, x, START + angle);
        }
        boolean full = tach && rpmMode == RpmDisplayMode.FULL;
        for (int i = 0; i < tickX[side].length; i++) {
            int color = tach && i >= 6 ? 0xffff946e : AxialType.PAPER;
            String mark = tach ? rpmMode.scaleLabel(i * 1000) : KM[i];
            float size = tach ? (full ? 11 : 14.5f) : 13;
            float width = tach ? (full ? 23 : 14) : (i >= 5 ? 21 : 24);
            type.text(c, mark, tickX[side][i], tickY[side][i] - (full ? 2 : 0),
                    size, width, color, true);
        }
        type.value(c, digits, x, tach ? 350 : 353, tach ? 34 : 40, tach ? 97 : 100);
        type.label(c, units, x, 368, 12, tach ? 86 : 72);
        if (!tach) {
            paint.setStyle(Paint.Style.FILL);
            for (int k = 0; k < 3; k++) {
                paint.setColor(k == 0 ? 0xfff5f8ff : k == 1 ? 0xffeb793a : 0xffff4c19);
                paint.setStrokeWidth(5);
                c.drawLine(x - 10 + k * 7, 307, x - 6 + k * 7, 300, paint);
            }
        }
    }

    private void drawHand(Canvas c, int x, float angle) {
        int saved = c.save();
        c.translate(x, Y);
        c.rotate(angle);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xffffffff);
        paint.setShader(flare);
        c.drawCircle(91, 0, 25, paint);
        paint.setShader(null);
        paint.setColor(0xa61e0802);
        c.translate(0, 2);
        c.drawPath(needle, paint);
        c.translate(0, -2);
        paint.setColor(0xffffffff);
        paint.setShader(bevel);
        c.drawPath(needle, paint);
        paint.setShader(null);
        paint.setColor(0xfffff3c6);
        paint.setStrokeWidth(1.7f);
        c.drawLine(65, 0, 101, 0, paint);
        c.restoreToCount(saved);
    }
}
