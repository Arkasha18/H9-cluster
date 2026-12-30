package net.adminrunet.h9cluster.skins.aerodynamics;

import static net.adminrunet.h9cluster.skins.aerodynamics.AeroType.*;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;

import net.adminrunet.h9cluster.ClusterState;
import net.adminrunet.h9cluster.R;
import net.adminrunet.h9cluster.skins.instruments.DialReadings;
import net.adminrunet.h9cluster.skins.Readout;

import java.util.EnumSet;

/** Auxiliary instruments with independent visibility and shared wheel housings. */
final class AeroPods {
    private static final int[] POSITION =
            {R.string.aero_fl, R.string.aero_fr, R.string.aero_rl, R.string.aero_rr};
    private final AeroArt art;
    private final DialReadings data;
    private final AeroType type;
    private final EnumSet<Readout> visible;
    private final float intensity;
    private final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path gauge = new Path();
    private final RadialGradient spot = new RadialGradient(0, 0, 1, 0xb4e6f4ff,
            0x00b5d9fb, Shader.TileMode.CLAMP);
    private final String wheelUnit;
    private float light;

    AeroPods(AeroArt art, DialReadings data, AeroType type, EnumSet<Readout> visible, float intensity) {
        this.art = art;
        this.data = data;
        this.type = type;
        this.visible = visible;
        this.intensity = intensity;
        String bar = type.word(R.string.label_graphite_bar), kph = type.word(R.string.unit_kmh);
        wheelUnit = visible.contains(Readout.PRESSURE)
                ? (visible.contains(Readout.WHEELS) ? bar + "   /   " + kph : bar) : kph;
    }

    private static float unit(float f) {
        return Math.max(0, Math.min(1, f));
    }

    void shine(Canvas c, float x, float y, float width) {
        if (intensity <= 0) return;
        int save = c.save();
        c.translate(x + (light - .5f) * width, y);
        c.scale(28, 6);
        pen.setStyle(Paint.Style.FILL);
        pen.setShader(spot);
        pen.setAlpha(Math.round(intensity * 150));
        c.drawCircle(0, 0, 1, pen);
        pen.setShader(null);
        pen.setAlpha(255);
        c.restoreToCount(save);
    }

    private void stroke(int color, float width) {
        pen.setStyle(Paint.Style.STROKE);
        pen.setColor(color);
        pen.setStrokeWidth(width);
    }

    private void divider(Canvas c, float x, float y) {
        stroke(0xff06080e, 5);
        c.drawLine(x + 4, y - 17, x - 4, y + 17, pen);
        stroke(0xff667b95, 1);
        c.drawLine(x + 5, y - 17, x - 3, y + 17, pen);
    }

    private int oilColor() {
        switch (data.oilLevel) {
            case ELEVATED: return 0xffffd76b;
            case HOT: return 0xffff9a38;
            case CRITICAL: return 0xffff564b;
            default: return WHITE;
        }
    }

    private void meter(Canvas c, String tile, String value, String suffix, int title, float level,
            int x, int y, float w, float h, float size, int color, int numberColor) {
        art.part(c, tile);
        float top = y - h / 2;
        shine(c, x, top + 8, w - 68);
        type.text(c, type.word(title), x, top + 22, 14, w - 29, type.label,
                color == RED ? 0xffffc4cf : 0xffc7eaff);
        type.value(c, value, suffix, x - 1, top + h * .605f, size,
                title == R.string.label_instant || title == R.string.label_average ? 12.8f : 15.5f, w - 22, numberColor);
        if (DialReadings.DASH.equals(value) || !Float.isFinite(level)) return;
        float v = unit(level), span = w * .76f, left = x - span / 2, bottom = y + h / 2 - 14;
        gauge.rewind();
        gauge.moveTo(left, bottom);
        float xx = left, yy = bottom;
        for (int j = 1; j <= 16; j++) {
            float t = v * j / 16;
            xx = left + span * t;
            yy = bottom - 6 * (float) Math.sin(t * Math.PI);
            gauge.lineTo(xx, yy);
        }
        stroke(color, 4.6f);
        c.drawPath(gauge, pen);
        stroke(WHITE, 2.5f);
        c.drawLine(xx, yy - 3.5f, xx, yy + 3.5f, pen);
    }

    private void dial(Canvas c, int x, int y, float start, float level, int color) {
        float r = 46.5f;
        stroke(0xff02040a, 7.5f);
        c.drawArc(x - r, y - r, x + r, y + r, start, 160, false, pen);
        stroke(0xff263548, 4.5f);
        c.drawArc(x - r, y - r, x + r, y + r, start, 160, false, pen);
        for (int j = 0; j <= 8; j++) {
            double a = Math.toRadians(start + j * 20);
            float dx = (float) Math.cos(a), dy = (float) Math.sin(a);
            float from = j % 2 == 0 ? 40 : 42;
            stroke(SILVER, 1);
            c.drawLine(x + from * dx, y + from * dy, x + 44 * dx, y + 44 * dy, pen);
        }
        if (!DialReadings.valid(level)) return;
        float sweep = 160 * unit(level);
        stroke(color, 3.5f);
        c.drawArc(x - r, y - r, x + r, y + r, start, sweep, false, pen);
        double angle = Math.toRadians(start + sweep);
        pen.setStyle(Paint.Style.FILL);
        pen.setColor(WHITE);
        c.drawCircle(x + r * (float) Math.cos(angle), y + r * (float) Math.sin(angle), 2.6f, pen);
    }

    private void wheels(Canvas c) {
        boolean bar = visible.contains(Readout.PRESSURE), kph = visible.contains(Readout.WHEELS);
        if (!bar && !kph) return;
        boolean dual = bar && kph;
        for (int i = 0; i < 4; i++) {
            int x = 1280 + 119 * i, y = 540 + 11 * i;
            int save = c.save();
            c.translate(119 * i, 11 * i);
            art.part(c, "wheel");
            c.restoreToCount(save);
            if (intensity > 0) {
                stroke((Math.round(204 * intensity) << 24) | 0xc6e5ff, 1.6f);
                c.drawArc(x - 51, y - 51, x + 51, y + 51, 188 + 106 * light, 23, false, pen);
            }
            type.text(c, type.word(POSITION[i]), x, y - (dual ? 19 : 11), 14, 55, type.label, BLUE);
            if (bar) {
                dial(c, x, y, 190, data.pressure[i] / 3.5f, BLUE);
                type.text(c, data.pressures[i], x, y + (dual ? 4 : 19), dual ? 25 : 30,
                        73, type.digits, WHITE);
            }
            if (dual) {
                stroke(0xff657386, 1);
                c.drawLine(x - 34, y + 10, x + 34, y + 10, pen);
            }
            if (kph) {
                dial(c, x, y, 10, data.velocity[i] / 220, RED);
                type.text(c, data.wheels[i], x, y + (dual ? 30 : 19), dual ? 20 : 29,
                        dual ? 64 : 77, type.data, dual ? SILVER : WHITE);
            }
        }
        type.text(c, wheelUnit, 1428, 633, 15, 180, type.label, SILVER);
    }

    private void footerMeter(Canvas c, int x, int title, String value, String suffix,
            float level, int numberColor) {
        type.text(c, type.word(title), x - 44, 685, 13, 57, type.label, 0xffbee7ff);
        type.value(c, value, suffix, x + 30, 690, 25, 13, 81, numberColor);
        stroke(0xff324051, 6);
        c.drawLine(x - 62, 699, x + 62, 699, pen);
        stroke(0xff020710, 4.5f);
        c.drawLine(x - 62, 699, x + 62, 699, pen);
        if (DialReadings.DASH.equals(value) || !Float.isFinite(level)) return;
        float stop = x - 62 + 124 * unit(level);
        stroke(BLUE, 3.4f);
        c.drawLine(x - 62, 699, stop, 699, pen);
        stroke(WHITE, 2.3f);
        c.drawLine(stop, 696, stop, 702, pen);
    }

    private void distance(Canvas c, String date) {
        boolean day = visible.contains(Readout.DAY), trip = visible.contains(Readout.TRIP);
        boolean calendar = visible.contains(Readout.DATE);
        int count = (day ? 1 : 0) + (trip ? 1 : 0) + (calendar ? 1 : 0);
        if (count == 0) return;
        art.part(c, "distance");
        shine(c, 310, 656, 513);
        float step = 618f / count, x = step * .5f;
        for (int i = 1; i < count; i++) divider(c, i * step, 681);
        if (day) {
            type.text(c, type.word(R.string.label_aero_day), x - 59, 690, 14, 49, type.label, SILVER);
            type.value(c, data.day, type.word(R.string.unit_km), x + 27, 691, 25, 14, 110, WHITE);
            x += step;
        }
        if (trip) {
            type.text(c, "TRIP", x - 66, 690, 14, 41, type.label, SILVER);
            type.value(c, data.trip, type.word(R.string.unit_km), x + 23, 691, 26, 14, 125, WHITE);
            x += step;
        }
        if (calendar) type.text(c, date, x, 690, 21, 152, type.label, SILVER);
    }

    void draw(Canvas c, float road, String date) {
        light = .07f + .80f * (float) Math.sqrt(road);
        ClusterState s = data.state;
        if (visible.contains(Readout.INSTANT)) meter(c, "instant", data.instant,
                type.word(data.consumptionUnit), R.string.label_instant, s.instantFuelConsumption / 32,
                290, 438, 174, 94, 30, BLUE, WHITE);
        if (visible.contains(Readout.AVERAGE)) meter(c, "average", data.average,
                type.word(R.string.unit_l_per_100km), R.string.label_average, s.consumptionLitersPer100Km / 32,
                469, 494, 134, 91, 27, RED, WHITE);
        if (visible.contains(Readout.RANGE)) meter(c, "range", data.range,
                type.word(R.string.unit_km), R.string.label_aero_range, s.rangeKm / 720f,
                600, 461, 119, 88, 27, BLUE, WHITE);
        if (visible.contains(Readout.ATF)) meter(c, "atf", data.oil, "°C",
                R.string.label_graphite_atf, (s.transmissionTemperatureC - 20) / 110,
                1335, 434, 145, 88, 29, BLUE, oilColor());
        if (visible.contains(Readout.TORQUE)) meter(c, "torque", data.torque,
                type.word(R.string.label_graphite_nm), R.string.label_torque, s.engineFlywheelTorque / 500,
                1592, 450, 180, 90, 31, RED, WHITE);
        wheels(c);
        distance(c, date);
        if (visible.contains(Readout.VOLTAGE)) {
            art.part(c, "volts");
            shine(c, 1317, 659, 92);
            footerMeter(c, 1319, R.string.label_battery_short, data.volts,
                    type.word(R.string.label_graphite_volt), (s.voltage - 9) / 7,
                    s.voltage < 12 ? ALERT : WHITE);
        }
        boolean turn = visible.contains(Readout.STEERING), outside = visible.contains(Readout.OUTSIDE);
        if (!turn && !outside) return;
        art.part(c, "environment");
        shine(c, 1725, 658, 288);
        if (turn && outside) divider(c, 1725, 683);
        if (turn) {
            int save = c.save();
            c.translate(outside ? 0 : 97, 0);
            int rot = c.save();
            c.rotate(data.angle(), 1584, 682);
            art.part(c, "steering");
            c.restoreToCount(rot);
            type.text(c, data.steering, 1666, 692, 27, 87, type.data, WHITE);
            c.restoreToCount(save);
        }
        if (outside) footerMeter(c, turn ? 1816 : 1725, R.string.label_outside,
                data.outside, "°C", (s.outsideTemperatureC + 40) / 90, WHITE);
    }
}
