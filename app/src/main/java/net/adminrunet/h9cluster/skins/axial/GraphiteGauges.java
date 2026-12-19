package net.adminrunet.h9cluster.skins.axial;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;

import net.adminrunet.h9cluster.skins.RpmDisplayMode;

/** Continuous rotation, stationary key light and fixed type on both circular hubs. */
final class GraphiteGauges {
    private static final String[] SPEED = {"0", "40", "80", "120", "160", "200", "240"};
    private static final int COLD = 0xff81d2fa;
    private static final int CELL = 276;
    private static final float STEP = 360f / 16;
    private static final float START = 137, SWEEP = 266;
    private final Bitmap blades, faces, pointer;
    private final GraphiteType type;
    private final Paint image = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect src = new Rect();
    private final RectF dst = new RectF();
    private final RectF ring = new RectF(-139, -139, 139, 139);

    GraphiteGauges(AssetManager assets, GraphiteType type) {
        this.type = type;
        blades = AxialClusterView.load(assets, "graphite/blades.png", 1104, 1104);
        faces = AxialClusterView.load(assets, "graphite/faces.png", 640, 320);
        pointer = AxialClusterView.load(assets, "graphite/pointer.png", 80, 40);
        line.setStyle(Paint.Style.STROKE);
    }

    private void pose(Canvas c, int number, float delta, int alpha) {
        int col = (number & 3) * CELL;
        int row = ((number & 15) / 4) * CELL;
        src.set(col, row, col + CELL, row + CELL);
        dst.set(-138, -138, 138, 138);
        int save = c.save();
        c.rotate(delta);
        image.setAlpha(alpha);
        c.drawBitmap(blades, src, dst, image);
        c.restoreToCount(save);
    }

    void draw(Canvas c, boolean engine, float signal, String number, String unit,
            float degrees, RpmDisplayMode mode) {
        boolean compact = engine && mode == RpmDisplayMode.THOUSANDS;
        int save = c.save();
        c.translate(engine ? 1687 : 233, 330);
        int index = (int) (degrees / STEP);
        float delta = degrees - index * STEP;
        // The texture samples contain one identifiable blade. Register both to the
        // physical angle before blending, including the 15 -> 0 lighting transition.
        pose(c, index, delta, 255);
        if (delta > 0) pose(c, index + 1, delta - STEP, Math.round(255 * delta / STEP));
        image.setAlpha(255);
        int x = engine ? 320 : 0;
        src.set(x, 0, x + 320, 320);
        dst.set(-160, -160, 160, 160);
        c.drawBitmap(faces, src, dst, image);

        int n = engine ? 8 : 6;
        float radius = engine && !compact ? 116 : 118;
        float size = engine && !compact ? 14.4f : 17.2f;
        for (int i = 0; i <= n; i++) {
            double a = Math.toRadians(START + SWEEP * i / n);
            String mark = engine ? mode.scaleLabel(i * 1000) : SPEED[i];
            type.text(c, mark, radius * (float) Math.cos(a),
                    radius * (float) Math.sin(a) + size * .355f, size,
                    engine && i > 6 ? 0xffec9a90 : 0xffc0d0e0, type.labels, engine ? 37 : 33);
        }
        if (Float.isFinite(signal)) needle(c, Math.min(1, signal / (engine ? 8000 : 240)),
                engine && signal > 6000);
        float px = engine ? (number.length() <= 3 ? 72 : 59) : (number.length() <= 2 ? 102 : 81);
        type.text(c, number, 0, engine ? 17 : 23, px, GraphiteType.PAPER, type.digits, 145);
        type.text(c, unit, 0, engine ? 49 : 51, compact ? 16 : 21, 0xffb5cedf, type.units, 123);
        c.restoreToCount(save);
    }

    private void needle(Canvas c, float value, boolean alarm) {
        float sweep = value * SWEEP;
        if (sweep > 0) {
            line.setColor(alarm ? GraphiteType.ALERT : COLD);
            line.setStrokeWidth(8);
            line.setAlpha(39);
            c.drawArc(ring, START, sweep, false, line);
            line.setStrokeWidth(3.8f);
            line.setAlpha(188);
            c.drawArc(ring, START, sweep, false, line);
        }
        int save = c.save();
        c.rotate(START + sweep);
        int x = alarm ? 40 : 0;
        src.set(x, 0, x + 34, 40);
        dst.set(122, -20, 156, 20);
        c.drawBitmap(pointer, src, dst, image);
        c.restoreToCount(save);
    }
}
