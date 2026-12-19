package net.adminrunet.h9cluster.skins.christmasnight;

import static net.adminrunet.h9cluster.skins.christmasnight.ChristmasTypography.GOLD;
import static net.adminrunet.h9cluster.skins.christmasnight.ChristmasTypography.IVORY;
import static net.adminrunet.h9cluster.skins.christmasnight.ChristmasTypography.RED;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;

import net.adminrunet.h9cluster.skins.RpmDisplayMode;

/** Scale geometry in the 1920 × 720 coordinate system, independent of the ornaments. */
final class ChristmasGauges {
    private static final float START = 157f, SWEEP = 226f, RADIUS = 129.7f;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final ChristmasTypography type;
    private final Path pointer = kite(115, 130, 133, 6.5f);
    private final Path tip = kite(116, 130, 132, 5);
    private final Path arrow = new Path();
    private final LinearGradient warm = new LinearGradient(-126.5f, 126.5f, 126.5f, -126.5f,
            new int[]{0xFFD88734, 0xFFFFD16B, 0xFFFFF7CC, 0xFFFFC459}, null, Shader.TileMode.CLAMP);
    private final LinearGradient level = new LinearGradient(0, 0, 114, 0,
            new int[]{0xFF2CB399, 0xFF93FFE2, 0xFFDEF7E5}, null, Shader.TileMode.CLAMP);
    private final RadialGradient halo = new RadialGradient(127.5f, 0, 6,
            new int[]{0xCCFFAC2E, 0x31FFAC2E, 0x00FFAC2E}, null, Shader.TileMode.CLAMP);

    private static final class Mark {
        final int value;
        final float x1, y1, x2, y2, width, labelX, labelY;
        final String label;
        final boolean red;

        Mark(boolean rpm, int value) {
            this.value = value;
            double radians = Math.toRadians(angle(rpm, value));
            float dx = (float) Math.cos(radians), dy = (float) Math.sin(radians);
            int step = rpm ? 1000 : 40;
            boolean major = value % step == 0;
            boolean middle = value % (step / 2) == 0;
            red = rpm && value >= 6000;
            float inner = 126.5f - (major ? 12 : middle ? 9 : 6);
            x1 = dx * 124.5f;
            y1 = dy * 124.5f;
            x2 = dx * inner;
            y2 = dy * inner;
            width = major ? 2.45f : middle ? 1.65f : 1.04f;
            label = major ? Integer.toString(value) : null;
            labelX = dx * (rpm ? 104 : 100);
            labelY = dy * (rpm ? 104 : 100) + (rpm ? 6 : 5.25f);
        }
    }

    private static final Mark[] SPEED = marks(false);
    private static final Mark[] RPM = marks(true);

    private static Mark[] marks(boolean rpm) {
        int step = rpm ? 200 : 5;
        Mark[] marks = new Mark[(rpm ? 8000 : 240) / step + 1];
        for (int i = 0; i < marks.length; i++) marks[i] = new Mark(rpm, i * step);
        return marks;
    }

    ChristmasGauges(ChristmasTypography type) {
        this.type = type;
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        arrow.moveTo(2, 3);
        arrow.lineTo(6, 8);
        arrow.lineTo(10, 2);
        arrow.lineTo(6, 3.5f);
        arrow.close();
    }

    private static Path kite(float left, float mid, float right, float height) {
        Path p = new Path();
        p.moveTo(left, 0);
        p.lineTo(mid, -height);
        p.lineTo(right, 0);
        p.lineTo(mid, height);
        p.close();
        return p;
    }

    static float angle(boolean rpm, float value) {
        return START + SWEEP * clamp(value / (rpm ? 8000f : 240f));
    }

    private static float clamp(float value) {
        return Math.max(0, Math.min(1, value));
    }

    private void stroke(int color, float width) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(color);
        paint.setStrokeWidth(width);
    }

    private void arc(Canvas c, float radius, float start, float sweep, int color, float width) {
        stroke(color, width);
        c.drawArc(-radius, -radius, radius, radius, start, sweep, false, paint);
    }

    void dial(Canvas c, boolean rpm, float value, RpmDisplayMode mode) {
        int save = c.save();
        c.translate(rpm ? 1685 : 235, 342);
        arc(c, RADIUS, START, SWEEP, 0xFF0B1824, 7);
        arc(c, RADIUS, START, SWEEP, 0xFF516676, 3.3f);
        if (rpm) arc(c, RADIUS, angle(true, 6000), SWEEP / 4, 0xFFB33535, 3.5f);
        float end = angle(rpm, value);
        if (end > START) {
            arc(c, RADIUS, START, end - START, 0x39EB9027, 8);
            paint.setShader(warm);
            arc(c, RADIUS, START, end - START, 0xFFFFFFFF, 4);
            paint.setShader(null);
            arc(c, RADIUS - .8f, START, end - START, 0xFFFFF8CD, 1);
        }
        for (Mark mark : rpm ? RPM : SPEED) {
            int color = mark.red ? RED : mark.label != null ? 0xFFFFF5CD
                    : mark.value <= value ? 0xFFFED67C : 0xFFB0C7D4;
            stroke(color, mark.width);
            c.drawLine(mark.x1, mark.y1, mark.x2, mark.y2, paint);
            if (mark.label != null) {
                boolean full = rpm && mode == RpmDisplayMode.FULL;
                float radiusScale = full ? .935f : 1f;
                type.text(c, rpm ? mode.scaleLabel(mark.value) : mark.label,
                        mark.labelX * radiusScale, mark.labelY * radiusScale,
                        full ? 13 : rpm ? 18 : 14.5f, 32, mark.red ? RED : IVORY, type.data);
            }
        }
        if (Float.isFinite(value)) {
            c.rotate(end);
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(halo);
            c.drawCircle(127.5f, 0, 6, paint);
            paint.setShader(null);
            paint.setColor(0xFFFFDC7F);
            c.drawPath(pointer, paint);
            stroke(0xFF5B290E, .9f);
            c.drawPath(pointer, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFFFFFCE9);
            c.drawPath(tip, paint);
        }
        c.restoreToCount(save);
    }

    void bar(Canvas c, float left, float fraction, boolean warning) {
        int save = c.save();
        c.translate(left, 259);
        stroke(0xFF021317, 9);
        c.drawLine(0, 0, 114, 0, paint);
        stroke(0xFF395259, 5);
        c.drawLine(0, 0, 114, 0, paint);
        if (Float.isFinite(fraction)) {
            float end = clamp(fraction) * 114;
            if (end > 0) {
                paint.setColor(warning ? RED : 0xFFFFFFFF);
                if (!warning) paint.setShader(level);
                c.drawLine(0, 0, end, 0, paint);
                paint.setShader(null);
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(warning ? RED : 0xFFFFF5CC);
            c.drawCircle(end, 0, 4.35f, paint);
            stroke(0xFF143C42, 1);
            c.drawCircle(end, 0, 4.35f, paint);
        }
        c.restoreToCount(save);
    }

    void steering(Canvas c, int degrees) {
        if (degrees == 0) return;
        int save = c.save();
        c.translate(1651, 661);
        if (degrees < 0) c.scale(-1, 1);
        arc(c, 7, 152, 238, GOLD, 1.7f);
        paint.setStyle(Paint.Style.FILL);
        c.drawPath(arrow, paint);
        c.restoreToCount(save);
    }
}
