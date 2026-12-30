package net.adminrunet.h9cluster.skins.tourbillon;

import static net.adminrunet.h9cluster.skins.tourbillon.TourbillonInk.*;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;

import net.adminrunet.h9cluster.skins.instruments.DialReadings;

/** A physical window stays fixed. Only the cylinders whose characters changed turn. */
final class RollingCounter {
    private final TourbillonInk ink;
    private final Paint digits = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Shader rim, face, shade;
    private final float x, y, halfWidth, halfHeight, size;
    private final int travel, hold;
    private String from = "", to = "";
    private long start = -1, lastDraw = -1;
    private int unit, direction;
    private float pitch, offset;
    private boolean calendar;

    RollingCounter(TourbillonInk ink, int x, int y, int width, int height, int travel, int hold) {
        this.ink = ink;
        this.x = x;
        this.y = y;
        this.travel = travel;
        this.hold = hold;
        halfWidth = width * .5f;
        halfHeight = height * .5f;
        size = height == 32 ? 20.4f : 25;
        digits.setTypeface(ink.data);
        digits.setTextAlign(Paint.Align.CENTER);
        digits.setTextSize(size);
        rim = new LinearGradient(-halfWidth, -halfHeight, halfWidth, halfHeight,
                new int[]{0xff5d4330, 0xffd3b68d, 0xff76634e, 0xff4d3829, 0xffbf9663, 0xfff1dabe,
                        0xff5a3823}, null, Shader.TileMode.CLAMP);
        face = new LinearGradient(0, -halfHeight, 0, halfHeight,
                new int[]{0xff030406, 0xff17181a, 0xff444649, 0xff27282a, 0xff101115, 0xff030405},
                null, Shader.TileMode.CLAMP);
        shade = new LinearGradient(0, -halfHeight, 0, halfHeight,
                new int[]{0xdf050609, 0x12030304, 0x09fff8ea, 0x00050505, 0xcc000006},
                new float[]{0f, .23f, .45f, .74f, 1f}, Shader.TileMode.CLAMP);
    }

    /** A unit change, lost sample or long suspension invalidates the previous display immediately. */
    private boolean accept(String value, int units, long now) {
        boolean resumed = lastDraw < 0 || now < lastDraw || now - lastDraw > 2000;
        lastDraw = now;
        if (to.equals(value) && units == unit && !resumed) return false;
        boolean immediate = resumed || units != unit
                || DialReadings.DASH.equals(value) || DialReadings.DASH.equals(to)
                || value.length() != to.length();
        if (!immediate && now - start < hold) return true;
        from = immediate || travel == 0 ? value : to;
        to = value;
        unit = units;
        start = now;
        direction = value.compareTo(from) < 0 ? -1 : 1;
        digits.setLetterSpacing(0);
        digits.setTextScaleX(1);
        int n = Math.max(1, value.length());
        float available = halfWidth * 2 - 9;
        // Keep the decimal point in place as consumption crosses 10.0.
        calendar = value.indexOf('.') != value.lastIndexOf('.');
        int slots = n == 3 && value.charAt(1) == '.' ? 4 : n;
        pitch = available / slots;
        offset = .5f * pitch * (slots - n);
        if (travel > 0 && n > 1) {
            float glyph = digits.measureText("0");
            float scale = Math.min(1, pitch * .84f / glyph);
            digits.setTextScaleX(scale);
            digits.setLetterSpacing((pitch / scale - glyph) / size);
            if (calendar) {
                // The two dots in a calendar take less space than the eight digits.
                digits.setLetterSpacing(digits.getLetterSpacing()
                        + (available - digits.measureText(value) - 3) / ((n - 1) * scale * size));
            }
        } else if (digits.measureText(value) > available) {
            digits.setTextScaleX(available / digits.measureText(value));
        }
        return false;
    }

    private void layer(Canvas canvas, float pad, float radius, Shader gradient) {
        ink.fill(0xffffffff);
        ink.paint.setShader(gradient);
        canvas.drawRoundRect(-halfWidth - pad, -halfHeight - pad, halfWidth + pad, halfHeight + pad,
                radius, radius, ink.paint);
        ink.paint.setShader(null);
    }

    private void cylinder(Canvas c, String text, float phase) {
        float angle = .98f * direction * phase;
        int save = c.save();
        c.translate(0, 1.88f * halfHeight * (float) Math.sin(angle));
        c.scale(1, (float) Math.cos(angle));
        c.drawText(text, 0, size * .35f, digits);
        c.restoreToCount(save);
    }

    boolean draw(Canvas c, String value, int units, long now, float light, int color) {
        boolean waiting = accept(value, units, now);
        float t = from.equals(to) || now < start ? 1 : level((now - start) / (float) travel);
        int save = c.save();
        c.translate(x, y);
        layer(c, 1, 6, rim);
        ink.fill(0xff080807);
        c.drawRoundRect(-halfWidth, -halfHeight, halfWidth, halfHeight, 5, 5, ink.paint);
        layer(c, -1.7f, 3, face);
        c.clipRect(-halfWidth + 1, -halfHeight + 1, halfWidth - 1, halfHeight - 1);
        if (travel > 0) {
            int slots = to.length() + (offset > 0 ? 1 : 0);
            for (int j = 1; j < slots; j++) {
                if (calendar && (to.charAt(j) == '.' || to.charAt(j - 1) == '.')) continue;
                float edge = (j - slots * .5f) * pitch;
                ink.stroke(1.75f, 0xf0030406);
                c.drawLine(edge, 2 - halfHeight, edge, halfHeight - 2, ink.paint);
            }
        }
        int textSave = c.save();
        c.translate(offset, 0);
        digits.setColor(color);
        if (t >= 1) {
            c.drawText(to, 0, size * .35f, digits);
        } else {
            float step = t * t * (3 - 2 * t);
            for (int i = 0; i < to.length(); i++) {
                float left = (i - to.length() * .5f) * pitch;
                int clip = c.save();
                c.clipRect(left, 2 - halfHeight, left + pitch, halfHeight - 2);
                if (from.charAt(i) == to.charAt(i)) {
                    c.drawText(to, 0, size * .35f, digits);
                } else {
                    cylinder(c, from, -step);
                    cylinder(c, to, 1 - step);
                }
                c.restoreToCount(clip);
            }
        }
        c.restoreToCount(textSave);
        layer(c, -1.7f, 3, shade);
        ink.glint(c, (light - .5f) * halfWidth * 1.6f, 3 - halfHeight, 31, 1.9f, .72f);
        c.restoreToCount(save);
        return t < 1 || waiting;
    }
}
