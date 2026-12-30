package net.adminrunet.h9cluster.skins.granturismo;

import static net.adminrunet.h9cluster.skins.granturismo.GranTurismoArt.*;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.os.SystemClock;
import android.view.View;

import net.adminrunet.h9cluster.ClusterRenderer;
import net.adminrunet.h9cluster.ClusterState;
import net.adminrunet.h9cluster.R;
import net.adminrunet.h9cluster.skins.DashboardClock;
import net.adminrunet.h9cluster.skins.Readout;
import net.adminrunet.h9cluster.skins.SkinRegistry;
import net.adminrunet.h9cluster.skins.SkinSettings;
import net.adminrunet.h9cluster.skins.SpeedDisplayMode;
import net.adminrunet.h9cluster.skins.WifiIndicator;
import net.adminrunet.h9cluster.skins.instruments.DialReadings;
import net.adminrunet.h9cluster.skins.instruments.ReflectionSettings;

import java.util.EnumSet;
import java.util.function.LongSupplier;

/** Transparent 1920 × 720 dashboard. Navigation and manufacturer indicators live outside this view. */
public final class GranTurismoClusterView extends View implements ClusterRenderer {
    private final EnumSet<Readout> visible;
    private final DashboardClock clock = new DashboardClock();
    private final WifiIndicator wifi;
    private final Paint signal = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final DialReadings data;
    private final GranTurismoArt art;
    private final LevelGauge levels;
    private final Paint brush = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path block = new Path();
    private final String wheelUnits;
    private static final int[] TYRE = {R.string.aero_fl, R.string.aero_fr, R.string.aero_rl, R.string.aero_rr};
    private final LongSupplier wall, elapsed;
    private boolean gearVisible = true;

    public GranTurismoClusterView(Context context, SkinSettings settings, SpeedDisplayMode mode) {
        this(context, settings, mode, true, System::currentTimeMillis, SystemClock::elapsedRealtime);
    }

    GranTurismoClusterView(Context context, SkinSettings settings, SpeedDisplayMode mode,
            boolean includeMap, LongSupplier wall, LongSupplier elapsed) {
        super(context);
        this.wall = wall;
        this.elapsed = elapsed;
        SkinSettings normalized = SkinRegistry.normalizeSettings(SkinRegistry.GRAN_TURISMO, settings);
        visible = Readout.visibleIn(normalized);
        art = new GranTurismoArt(context, includeMap, ReflectionSettings.intensity(normalized));
        data = new DialReadings(mode);
        levels = new LevelGauge(art);
        String bar = art.word(R.string.label_graphite_bar), kph = art.word(R.string.unit_kmh);
        wheelUnits = !visible.contains(Readout.PRESSURE) ? kph
                : visible.contains(Readout.WHEELS) ? bar + " / " + kph : bar;
        block.moveTo(0, 0);
        block.lineTo(2, -5);
        block.lineTo(7.8f, -5);
        block.lineTo(5.8f, 0);
        block.close();
        wifi = new WifiIndicator(context);
        setBackgroundColor(Color.TRANSPARENT);
        setLayerType(LAYER_TYPE_HARDWARE, null);
        setContentDescription(context.getString(R.string.label_granturismo_content_description));
    }

    private final Runnable heartbeat = new Runnable() {
        @Override public void run() {
            if (isShown()) invalidate();
            postDelayed(this, 1000L - Math.floorMod(wall.getAsLong(), 1000L));
        }
    };

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        post(heartbeat);
    }

    @Override protected void onDetachedFromWindow() {
        removeCallbacks(heartbeat);
        super.onDetachedFromWindow();
    }

    @Override public void setClusterState(ClusterState state) {
        if (state == null) return;
        data.accept(state, elapsed.getAsLong());
        postInvalidateOnAnimation();
    }

    @Override public void setGearNumberVisible(boolean enabled) {
        gearVisible = enabled;
        invalidate();
    }

    @Override public void setRpmInThousands(boolean enabled) {
        data.rpmMode(enabled);
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        c.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR);
        int save = c.save();
        float scale = Math.min(getWidth() / 1920f, getHeight() / 720f);
        c.translate((getWidth() - scale * 1920) * .5f, (getHeight() - scale * 720) * .5f);
        c.scale(scale, scale);
        long now = elapsed.getAsLong(), wallTime = wall.getAsLong();
        boolean moving = data.tick(now);
        clock.update(wallTime);
        if (art.gradient != null) c.drawBitmap(art.gradient, 0, 0, null);
        c.drawBitmap(art.housing, 0, 0, null);
        art.speed.draw(c, art, data);
        art.rpm.draw(c, art, data);
        levels.draw(c, data, false, visible.contains(Readout.FUEL), visible.contains(Readout.RANGE));
        levels.draw(c, data, true, visible.contains(Readout.COOLANT), false);
        header(c, now);
        distance(c);
        dynamics(c);
        wheels(c);
        c.restoreToCount(save);
        if (moving && isAttachedToWindow() && isShown()) postInvalidateOnAnimation();
    }

    private void field(Canvas c, Readout type, int caption, String value, String unit,
            float x, float width, int color) {
        if (!visible.contains(type)) return;
        art.caption(c, art.word(caption), x, 27, 14.6f, width);
        art.value(c, value, unit, x, 59, 29, 14.4f, width, color);
    }

    private int oilColor() {
        switch (data.oilLevel) {
            case ELEVATED: return 0xffffd76b;
            case HOT: return 0xffff9a38;
            case CRITICAL: return 0xffff564b;
            default: return WHITE;
        }
    }

    private void header(Canvas c, long now) {
        field(c, Readout.INSTANT, R.string.label_instant, data.instant,
                art.word(data.consumptionUnit), 100, 164, WHITE);
        field(c, Readout.AVERAGE, R.string.label_average, data.average,
                art.word(R.string.unit_l_per_100km), 263, 139, WHITE);
        field(c, Readout.OUTSIDE, R.string.label_outside, data.outside, "°C", 1839, 118, WHITE);
        field(c, Readout.VOLTAGE, R.string.label_battery_short, data.volts,
                art.word(R.string.label_graphite_volt), 1714, 85, WHITE);
        field(c, Readout.ATF, R.string.label_graphite_atf, data.oil, "°C", 1596, 90, oilColor());
        if (visible.contains(Readout.CLOCK)) {
            art.text(c, clock.getTimeText(), 747, 58, 42, 133, art.digits, .09f, WHITE);
        }
        if (visible.contains(Readout.DATE)) {
            art.caption(c, clock.getDateText(), 1129, 54, 20, 141);
        }
        if (visible.contains(Readout.WIFI)) wifi.draw(c, signal, 840, 42, now);
        if (gearVisible) art.text(c, data.gear, 1000, 63, 44, 34, art.ratio, 0, WHITE);
    }

    private void distance(Canvas c) {
        String km = art.word(R.string.unit_km);
        if (visible.contains(Readout.DAY)) {
            art.caption(c, art.word(R.string.label_aero_day), 332, 266, 14, 63);
            art.value(c, data.day, km, 431, 269, 23, 14, 134, WHITE);
        }
        if (visible.contains(Readout.TRIP)) {
            art.caption(c, "TRIP", 332, 303, 14, 63);
            art.value(c, data.trip, km, 431, 306, 23, 14, 134, WHITE);
        }
        if (visible.contains(Readout.ODOMETER)) {
            art.caption(c, "ODO", 295, 473, 14, 59);
            art.value(c, data.odo, km, 403.5f, 476, 26, 14, 143, WHITE);
        }
    }

    private void dynamics(Canvas c) {
        if (visible.contains(Readout.TORQUE)) {
            art.caption(c, art.word(R.string.label_torque), 1504, 253, 14.6f, 135);
            art.value(c, data.torque, art.word(R.string.unit_newton_metre), 1504, 281, 28, 14.4f, 140, WHITE);
            float torque = data.state.engineFlywheelTorque;
            float fraction = 15 * clamp(Math.abs(torque) / 500);
            int save = c.save();
            c.translate(1446, 293);
            brush.setStyle(Paint.Style.FILL);
            for (int j = 0; j < 15; j++) {
                brush.setColor(androidx.core.graphics.ColorUtils.blendARGB(
                        0xff272f3d, torque < 0 ? 0xff8199b5 : RUBY, clamp(fraction - j)));
                c.drawPath(block, brush);
                c.translate(7.74f, 0);
            }
            c.restoreToCount(save);
        }
        if (visible.contains(Readout.STEERING)) {
            int save = c.save();
            c.translate(1579, 470);
            c.rotate(data.angle());
            brush.setStyle(Paint.Style.STROKE);
            brush.setColor(Float.isFinite(data.state.steeringAngleDeg) ? RUBY : DIM);
            brush.setStrokeWidth(2.4f);
            c.drawCircle(0, 0, 15, brush);
            c.drawCircle(0, 0, 4.3f, brush);
            for (int j = 0; j < 3; j++) {
                c.drawLine(0, 4, 0, 15, brush);
                c.rotate(120);
            }
            c.restoreToCount(save);
            art.text(c, data.steering, 1653, 479, 24, 93, art.digits, 0, WHITE);
        }
    }

    private void wheels(Canvas c) {
        boolean pressure = visible.contains(Readout.PRESSURE), velocity = visible.contains(Readout.WHEELS);
        if (!pressure && !velocity) return;
        brush.setStyle(Paint.Style.FILL);
        brush.setColor(0xaaff2446);
        c.drawRect(1418, 503, 1718, 504.4f, brush);
        for (int i = 0; i < 4; i++) {
            float x = 1435 + 82 * i;
            art.caption(c, art.word(TYRE[i]), x, 529, 14, 55);
            if (pressure) {
                art.text(c, data.pressures[i], x, 555, 22, 75, art.digits, 0, WHITE);
                brush.setColor(0xff313b4a);
                c.drawRect(x-33, 562, x+33, 565, brush);
                if (DialReadings.valid(data.pressure[i])) {
                    float end = x - 33 + 66 * clamp(data.pressure[i] / 3.5f);
                    brush.setColor(RUBY);
                    c.drawRect(x-33, 562, end, 565, brush);
                    brush.setColor(WHITE);
                    c.drawRect(end-1, 561, end+1, 566, brush);
                }
            }
            if (velocity) art.text(c, data.wheels[i], x, pressure ? 585 : 555,
                    pressure ? 19 : 22, 76, art.data, 0, pressure ? SILVER : WHITE);
        }
        art.caption(c, wheelUnits, 1559, pressure && velocity ? 621 : 596, 15, 155);
    }
}
