package net.adminrunet.h9cluster.skins.tourbillon;

import static net.adminrunet.h9cluster.skins.tourbillon.TourbillonInk.*;

import android.graphics.Canvas;

import net.adminrunet.h9cluster.R;
import net.adminrunet.h9cluster.skins.Readout;
import net.adminrunet.h9cluster.skins.instruments.DialReadings;

import java.util.EnumSet;

/** A separate window and caption per setting. No lettering or measurements in the artwork. */
final class TourbillonCounters {
    private final TourbillonInk ink;
    private final DialReadings data;
    private final EnumSet<Readout> visible;
    private final RollingCounter date, range, oil, odo, day, trip, average, instant, torque;
    private final String dayCaption, tripCaption;

    TourbillonCounters(TourbillonInk ink, DialReadings data, EnumSet<Readout> visible) {
        this.ink = ink;
        this.data = data;
        this.visible = visible;
        date = new RollingCounter(ink, 1132, 40, 154, 32, 220, 0);
        range = new RollingCounter(ink, 225, 51, 96, 36, 210, 250);
        oil = new RollingCounter(ink, 1666, 51, 75, 36, 210, 250);
        odo = new RollingCounter(ink, 366, 468, 179, 36, 185, 200);
        day = new RollingCounter(ink, 200, 684, 118, 36, 185, 200);
        trip = new RollingCounter(ink, 488, 684, 149, 36, 185, 200);
        average = new RollingCounter(ink, 1349, 684, 116, 36, 160, 500);
        instant = new RollingCounter(ink, 1767, 684, 116, 36, 116, 500);
        torque = new RollingCounter(ink, 1544, 468, 93, 36, 0, 125);
        String km = "  /  " + ink.word(R.string.unit_km);
        dayCaption = ink.word(R.string.label_aero_day) + km;
        tripCaption = ink.word(R.string.label_graphite_trip) + km;
    }

    private int oilColor() {
        switch (data.oilLevel) {
            case ELEVATED: return 0xffffd76b;
            case HOT: return 0xffff9a38;
            case CRITICAL: return 0xffff564b;
            default: return PAPER;
        }
    }

    private void left(Canvas c, float y, int title, String value, String unit) {
        ink.text(c, ink.word(title), 131, y - 24, 14, 104, ink.label, IVORY);
        ink.text(c, value, 119, y + 8, 28, 85, ink.data, PAPER);
        ink.text(c, unit, 176, y + 8, 15, 26, ink.label, IVORY);
        ink.stroke(1, 0x89c18f58);
        c.drawLine(93, y + 16, 169, y + 16, ink.paint);
    }

    private void consumption(Canvas c, int x, int title, int units) {
        ink.text(c, ink.word(title), x, 680, 14, x == 1233 ? 94 : 125, ink.label, IVORY);
        ink.text(c, ink.word(units), x, 698, 13.7f, 83, ink.label, 0xffd4ae82);
    }

    boolean draw(Canvas c, long now, float light, String today) {
        boolean moving = false;
        if (visible.contains(Readout.RANGE)) {
            ink.text(c, ink.word(R.string.label_range), 239, 25, 14.75f, 138, ink.label, IVORY);
            moving |= range.draw(c, data.range, 0, now, light, PAPER);
            ink.text(c, ink.word(R.string.unit_km), 291, 58, 16, 34, ink.label, IVORY);
        }
        if (visible.contains(Readout.ATF)) {
            ink.text(c, ink.word(R.string.label_graphite_atf), 1680, 25, 14.75f, 138, ink.label, IVORY);
            int color = oilColor();
            moving |= oil.draw(c, data.oil, color, now, 1 - light, color);
            ink.text(c, "°C", 1722, 58, 16, 34, ink.label, IVORY);
        }
        if (visible.contains(Readout.DATE)) moving |= date.draw(c, today, 0, now, 1 - light, PAPER);
        if (visible.contains(Readout.ODOMETER)) {
            moving |= odo.draw(c, data.odo, 0, now, light, PAPER);
            ink.text(c, ink.word(R.string.unit_km), 473, 477, 16, 36, ink.label, IVORY);
        }
        if (visible.contains(Readout.OUTSIDE)) left(c, 542, R.string.label_outside, data.outside, "°C");
        if (visible.contains(Readout.VOLTAGE)) {
            left(c, 613, R.string.label_battery_short, data.volts, ink.word(R.string.label_graphite_volt));
        }
        if (visible.contains(Readout.DAY)) {
            ink.text(c, dayCaption, 81, 686, 15, 111, ink.label, IVORY);
            moving |= day.draw(c, data.day, 0, now, light, PAPER);
        }
        if (visible.contains(Readout.TRIP)) {
            // Leave the secondary Android display's Back control clear at x=376.
            ink.text(c, tripCaption, 318, 686, 14, 98, ink.label, IVORY);
            moving |= trip.draw(c, data.trip, 0, now, light, PAPER);
        }
        if (visible.contains(Readout.AVERAGE)) {
            consumption(c, 1233, R.string.label_average, R.string.unit_l_per_100km);
            moving |= average.draw(c, data.average, 0, now, light, PAPER);
        }
        if (visible.contains(Readout.INSTANT)) {
            consumption(c, 1633, R.string.label_instant, data.consumptionUnit);
            moving |= instant.draw(c, data.instant, data.consumptionUnit, now, light, PAPER);
        }
        if (visible.contains(Readout.TORQUE)) {
            ink.text(c, ink.word(R.string.label_torque), 1449, 473, 14.3f, 72, ink.label, IVORY);
            moving |= torque.draw(c, data.torque, 0, now, light, PAPER);
            ink.text(c, ink.word(R.string.label_graphite_nm), 1618, 474, 16, 43, ink.label, IVORY);
            float nm = data.state.engineFlywheelTorque;
            if (Float.isFinite(nm)) {
                ink.stroke(1.35f, 0x55856644);
                c.drawLine(1503, 483, 1585, 483, ink.paint);
                ink.stroke(1.6f, nm >= 0 ? 0xfffbaf5c : 0xffff6341);
                c.drawLine(1503, 483, 1503 + 82 * level(Math.abs(nm) / 450), 483, ink.paint);
            }
        }
        return moving;
    }
}
