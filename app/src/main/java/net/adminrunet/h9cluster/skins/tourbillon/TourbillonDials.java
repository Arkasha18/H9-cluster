package net.adminrunet.h9cluster.skins.tourbillon;

import static net.adminrunet.h9cluster.skins.tourbillon.TourbillonInk.*;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.graphics.SweepGradient;

import net.adminrunet.h9cluster.R;
import net.adminrunet.h9cluster.skins.Readout;
import net.adminrunet.h9cluster.skins.RpmDisplayMode;
import net.adminrunet.h9cluster.skins.instruments.DialReadings;

import java.util.EnumSet;

/** The right-hand dial is mirrored, with the same small pitch correction as the machined rim. */
final class TourbillonDials {
    private static final String[] SPEED =
            {"0", "20", "40", "60", "80", "100", "120", "140", "160", "180", "200", "220"};
    private static final int[] WHEELS =
            {R.string.aero_fl, R.string.aero_fr, R.string.aero_rl, R.string.aero_rr};
    private final TourbillonInk ink;
    private final Paint p;
    private final DialReadings data;
    private final EnumSet<Readout> visible;
    private final Bitmap needle, fuel, heat, wheel, clock;
    private final Path pointer = new Path(), inset = new Path();
    private final Shader sheen = new SweepGradient(0, 0,
            new int[]{0x00ffe5bf, 0x52ffd397, 0xfffff6e1, 0x62ffdda0, 0x00ffe5bf},
            new float[]{.43f, .472f, .50f, .528f, .57f});
    private final Shader enamel = new LinearGradient(-196, 84, 143, -117,
            new int[]{0xff7c100e, 0xffff3824, 0xfff78b6f, 0xffdd120d}, null, Shader.TileMode.CLAMP);
    private final Shader gas = new LinearGradient(-51, 31, 53, -30,
            new int[]{0xff8c592e, GOLD, 0xffffdda6}, null, Shader.TileMode.CLAMP);
    private final Shader hot = new LinearGradient(-51, 31, 53, -30,
            new int[]{0xffa32812, RUBY, 0xffff9181}, null, Shader.TileMode.CLAMP);
    private final String wheelUnit;

    TourbillonDials(TourbillonInk ink, DialReadings data, EnumSet<Readout> visible) {
        this.ink = ink;
        this.data = data;
        this.visible = visible;
        p = ink.paint;
        needle = ink.bitmap("needle");
        fuel = ink.bitmap("tank");
        heat = ink.bitmap("coolant");
        clock = ink.bitmap("watch");
        wheel = ink.bitmap("wheel");
        String bar = ink.word(R.string.label_graphite_bar), kph = ink.word(R.string.unit_kmh);
        wheelUnit = visible.contains(Readout.PRESSURE)
                ? (visible.contains(Readout.WHEELS) ? bar + "  /  " + kph : bar) : kph;
        pointer.moveTo(59, 0);
        pointer.lineTo(40, -4.4f);
        pointer.lineTo(44, 0);
        pointer.lineTo(40, 4.4f);
        pointer.close();
        inset.moveTo(59, 0);
        inset.lineTo(44, 0);
        inset.lineTo(40, 4.4f);
        inset.close();
    }

    private static float angle(boolean tach, float t) {
        return (tach ? 147 : 148) + 200 * (tach ? t + .025f * t * (1 - t) : t);
    }

    private void band(Canvas c, float r, float start, float sweep, float width, int color) {
        ink.stroke(width, color);
        c.drawArc(-r, -r, r, r, start, sweep, false, p);
    }

    private void shine(Canvas c, float a, float origin, float radius, float width, float strength) {
        int save = c.save();
        c.rotate(a - 180);
        p.setShader(sheen);
        band(c, radius, origin - a + 180, 200, width,
                (Math.round(255 * strength * ink.light) << 24) | 0xffffff);
        p.setShader(null);
        c.restoreToCount(save);
    }

    // Bright edges on individual relief cuts. The cuts stay fixed when the light travels.
    private void flutes(Canvas c, boolean tach, float pos, float gain) {
        int middle = Math.round(pos * 152);
        for (int j = Math.max(-2, middle - 17); j <= Math.min(154, middle + 17); j++) {
            float distance = (j / 152f - pos) / .042f;
            float strength = ink.light * gain * (float) Math.exp(-.5 * distance * distance);
            if (strength < .01f) continue;
            int save = c.save();
            c.rotate(angle(tach, j / 152f));
            ink.stroke(2.6f, Math.round(strength * 175) << 24 | 0xffe3a4);
            c.drawLine(218, 0, 235, -.35f, p);
            ink.stroke(.9f, Math.round(strength * 248) << 24 | 0xfff8df);
            c.drawLine(218, -1.2f, 235, -1.5f, p);
            c.restoreToCount(save);
        }
    }

    private void reflections(Canvas c, boolean tach, float t, float road) {
        float u = .088f + .825f * (float) Math.sqrt(tach ? .86f * t + .14f * road : road);
        float other = .944f - .82f * u;
        float a = angle(tach, u), b = angle(tach, other), start = angle(tach, 0);
        float white = .52f + .45f * (float) Math.sqrt(road);
        shine(c, a, start, 248.6f, 7.7f, white);
        shine(c, b, start, 211, 4.9f, .68f);
        shine(c, b, start, 127.6f, 3, white);
        shine(c, a, start, 115.4f, 1.5f, white * .84f);
        flutes(c, tach, u, white);
        flutes(c, tach, other, .51f);
        int save = c.save();
        c.rotate(a);
        ink.glint(c, 247, 0, 10, 54, white);
        ink.glint(c, 247, 0, 23, 23, .42f);
        ink.glint(c, 159, 0, 44, 54, .15f);
        c.rotate(b - a);
        ink.glint(c, 213, 0, 7, 37, .64f);
        c.restoreToCount(save);
    }

    void main(Canvas c, boolean tach, float road) {
        float input = tach ? data.engine / 8000 : data.road / 220;
        float t = level(input), start = angle(tach, 0), a = angle(tach, t);
        float cx = tach ? 1546 : 374;
        int save = c.save();
        c.translate(cx, 363);
        if (tach) c.scale(-1, 1);
        if (t > 0) {
            p.setShader(enamel);
            band(c, 196.5f, start, a - start, 3, PAPER);
            p.setShader(null);
            band(c, 196.8f, start, a - start, .84f, 0xffffe0b7);
        }
        if (ink.light > 0) reflections(c, tach, t, road);
        if (Float.isFinite(input)) {
            c.rotate(a);
            ink.glint(c, 161, 0, 20, 39, .19f);
            c.translate(104, 0);
            c.scale(1f / 3f, 1f / 3f);
            ink.fill(PAPER);
            c.drawBitmap(needle, -18, -42, p);
            ink.glint(c, 48 + 165 * (.5f + .5f * (float) Math.cos(Math.toRadians(a))), -5, 54, 9, .94f);
        }
        c.restoreToCount(save);
        boolean full = tach && data.format == RpmDisplayMode.FULL;
        int n = tach ? 8 : 11;
        for (int j = 0; j <= n; j++) {
            double rad = Math.toRadians(angle(tach, j / (float) n));
            float radius = full && j != 0 ? (j == 4 || j == 5 ? 150 : 155) : 157;
            float x = cx + (tach ? -radius : radius) * (float) Math.cos(rad);
            float size = full ? 17 : tach ? 23 : 18;
            float y = 363 + radius * (float) Math.sin(rad) + .34f * size;
            ink.mark(c, tach ? data.format.scaleLabel(j * 1000) : SPEED[j], x, y,
                    size, full ? 39 : 40, tach && j >= 6 ? 0xffff6c56 : 0xfff5f8fb,
                    Float.isFinite(input) && Math.abs(t - j / (float) n) < .048f);
        }
        ink.primary(c, tach ? data.rpm : data.speed, tach ? data.format.unitRes : R.string.unit_kmh, tach);
    }

    private void bezel(Canvas c, Bitmap face, float cx, float cy, float r, float angle) {
        c.drawBitmap(face, cx - face.getWidth() / 2f, cy - face.getHeight() / 2f, null);
        if (ink.light == 0) return;
        int save = c.save();
        c.translate(cx, cy);
        c.rotate(angle);
        for (int i = 0; i < 2; i++) {
            band(c, r, -12, 24, .82f, Math.round(ink.light * 255) << 24 | 0xfff0d3);
            ink.glint(c, r, 0, 5, .43f * r, .83f);
            c.rotate(180);
        }
        c.restoreToCount(save);
    }

    void corner(Canvas c, boolean right, float light) {
        float x = right ? 1847 : 73, fraction = right ? data.heat : data.tank;
        int color = right ? RUBY : GOLD;
        bezel(c, right ? heat : fuel, x, 75, 63, (right ? 1 : -1) * (-146 + 128 * light));
        if (Float.isFinite(fraction)) {
            int save = c.save();
            c.translate(x, 75);
            float sweep = 270 * level(fraction);
            p.setShader(right ? hot : gas);
            band(c, 54, 135, sweep, 4.2f, PAPER);
            p.setShader(null);
            band(c, 55.5f, 135, sweep, .8f, 0xc6fcfaf7);
            c.rotate(135 + sweep);
            ink.stroke(2.6f, 0xff050405);
            c.drawPath(pointer, p);
            ink.fill(PAPER);
            c.drawPath(pointer, p);
            ink.stroke(1.1f, color);
            c.drawPath(pointer, p);
            ink.fill(color);
            c.drawPath(inset, p);
            ink.glint(c, 54, 0, 9, 11, .64f);
            c.restoreToCount(save);
        }
        boolean warn = right ? data.state.coolantC >= 115 : data.state.fuelLiters < 10;
        ink.text(c, ink.word(right ? R.string.tourbillon_coolant : R.string.tourbillon_tank),
                x, 66, 13, 74, ink.label, IVORY);
        ink.text(c, right ? data.coolant : data.fuel, x - 8, 92, 29, 62, ink.data,
                warn && Float.isFinite(fraction) ? (right ? 0xffff9766 : 0xffffb450) : PAPER);
        ink.text(c, right ? "°C" : ink.word(R.string.unit_litre), x + (right ? 29 : 19), 92, 13, 19, ink.label, IVORY);
    }

    void wheels(Canvas c, float light) {
        boolean pressure = visible.contains(Readout.PRESSURE), speed = visible.contains(Readout.WHEELS);
        if (!pressure && !speed) return;
        boolean dual = pressure && speed;
        for (int j = 0; j < 4; j++) {
            float x = 1325 + j * 123;
            bezel(c, wheel, x, 572, 47.6f, -159 + 151 * light + 11 * j);
            float value = pressure ? data.pressure[j] / 3.5f : data.velocity[j] / 220;
            if (DialReadings.valid(value)) {
                int save = c.save();
                c.translate(x, 572);
                float sweep = 285 * level(value);
                band(c, 42.7f, 127, sweep, 3.2f, GOLD);
                band(c, 43.8f, 127, sweep, .78f, CHAMPAGNE);
                c.rotate(127 + sweep);
                ink.fill(PAPER);
                c.drawCircle(43, 0, 1.75f, p);
                c.restoreToCount(save);
            }
            ink.text(c, ink.word(WHEELS[j]), x, dual ? 557 : 563, 13, 37, ink.label, CHAMPAGNE);
            if (pressure) ink.text(c, data.pressures[j], x, dual ? 578 : 592, dual ? 24 : 26, 76,
                    ink.data, PAPER);
            if (speed) ink.text(c, data.wheels[j], x, dual ? 597 : 592, dual ? 17.5f : 25, 76,
                    ink.data, dual ? IVORY : PAPER);
        }
        ink.text(c, wheelUnit, 1507, 632, 14, 124, ink.label, IVORY);
    }

    void steering(Canvas c) {
        int save = c.save();
        c.translate(1791, 556);
        c.rotate(data.angle());
        ink.fill(0xff09090d);
        c.drawCircle(0, 0, 19, p);
        ink.stroke(2.5f, GOLD);
        c.drawCircle(0, 0, 19, p);
        ink.stroke(2.4f, CHAMPAGNE);
        for (int i = 0; i < 3; i++) {
            c.drawLine(0, 0, 0, 18, p);
            c.rotate(120);
        }
        ink.fill(0xff101116);
        c.drawCircle(0, 0, 5.6f, p);
        ink.stroke(1.7f, GOLD);
        c.drawCircle(0, 0, 5.6f, p);
        c.restoreToCount(save);
        ink.text(c, data.steering, 1792, 603, 23, 70, ink.data, PAPER);
    }

    private void hand(Canvas c, float angle, float length, float width, int color) {
        int save = c.save();
        c.rotate(angle);
        ink.stroke(width, color);
        c.drawLine(0, 5, 0, -length, p);
        c.restoreToCount(save);
    }

    void clock(Canvas c, String time, long wallMs, float light) {
        bezel(c, clock, 744, 39, 34.5f, -138 + 86 * light);
        int save = c.save();
        c.translate(744, 39);
        int hour = (time.charAt(0) - '0') * 10 + time.charAt(1) - '0';
        int minute = (time.charAt(3) - '0') * 10 + time.charAt(4) - '0';
        long second = Math.floorMod(wallMs / 1000, 60L);
        hand(c, hour * 30 + minute * .5f, 16, 3.2f, CHAMPAGNE);
        hand(c, minute * 6 + second * .1f, 23, 2.1f, PAPER);
        hand(c, second * 6, 26, 1.2f, 0xffff4325);
        ink.fill(CHAMPAGNE);
        c.drawCircle(0, 0, 2.8f, p);
        ink.fill(0xffc81912);
        c.drawCircle(0, 0, 1.5f, p);
        c.restoreToCount(save);
        ink.text(c, time, 842, 47, 28, 138, ink.data, PAPER);
    }
}
