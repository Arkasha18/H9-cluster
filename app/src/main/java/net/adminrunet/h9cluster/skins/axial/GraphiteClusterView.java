package net.adminrunet.h9cluster.skins.axial;

import static net.adminrunet.h9cluster.skins.axial.GraphiteType.ALERT;
import static net.adminrunet.h9cluster.skins.axial.GraphiteType.PAPER;
import static net.adminrunet.h9cluster.skins.axial.GraphiteType.SECONDARY;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.os.SystemClock;
import android.util.SparseArray;
import android.view.View;

import net.adminrunet.h9cluster.ClusterRenderer;
import net.adminrunet.h9cluster.ClusterState;
import net.adminrunet.h9cluster.R;
import net.adminrunet.h9cluster.skins.DashboardClock;
import net.adminrunet.h9cluster.skins.Readout;
import net.adminrunet.h9cluster.skins.RpmDisplayMode;
import net.adminrunet.h9cluster.skins.SkinRegistry;
import net.adminrunet.h9cluster.skins.SkinSettings;
import net.adminrunet.h9cluster.skins.SpeedDisplayMode;
import net.adminrunet.h9cluster.skins.WifiIndicator;

import java.util.EnumSet;
import java.util.function.LongSupplier;

/** Factory indicators, selector letters and navigation are supplied by the car. */
public final class GraphiteClusterView extends View implements ClusterRenderer {
    private static final String[] CORNERS = {"FL", "FR", "RL", "RR"};
    private final Bitmap gradient, surround;
    private final GraphiteMotion motion = new GraphiteMotion();
    private final AxialInstruments data;
    private final GraphiteType type;
    private final GraphiteGauges gauges;
    private final DashboardClock clock = new DashboardClock();
    private final WifiIndicator wifi;
    private final LongSupplier wallTime, elapsed;
    private final EnumSet<Readout> visible;
    private final SparseArray<String> labels = new SparseArray<>(48);
    private final Paint image = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint rule = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint signal = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean gearNumberVisible = true;

    public GraphiteClusterView(Context context) {
        this(context, SkinSettings.empty(), SpeedDisplayMode.REAL);
    }

    public GraphiteClusterView(Context context, SkinSettings settings, SpeedDisplayMode mode) {
        this(context, settings, mode, true, System::currentTimeMillis, SystemClock::elapsedRealtime);
    }

    GraphiteClusterView(Context context, SkinSettings settings, SpeedDisplayMode mode,
            boolean includeGradient, LongSupplier wallTime, LongSupplier elapsed) {
        super(context);
        visible = Readout.visibleIn(SkinRegistry.normalizeSettings(SkinRegistry.AXIAL_GRAPHITE, settings));
        this.wallTime = wallTime;
        this.elapsed = elapsed;
        AssetManager assets = context.getAssets();
        gradient = includeGradient ? AxialClusterView.load(assets, "map_black_gradient.png", 1920, 720) : null;
        surround = AxialClusterView.load(assets, "graphite/surround.png", 1920, 720);
        type = new GraphiteType(assets);
        gauges = new GraphiteGauges(assets, type);
        wifi = new WifiIndicator(context);
        data = new AxialInstruments(mode, motion);
        setBackgroundColor(Color.TRANSPARENT);
        setLayerType(LAYER_TYPE_HARDWARE, null);
        setContentDescription(context.getString(R.string.label_graphite_content_description));
    }

    private String label(int id) {
        if (id == 0) return "";
        String s = labels.get(id);
        if (s == null) {
            s = getResources().getString(id);
            labels.put(id, s);
        }
        return s;
    }

    @Override public void setClusterState(ClusterState state) {
        if (state == null) return;
        data.accept(state, elapsed.getAsLong());
        postInvalidateOnAnimation();
    }

    @Override public void setRpmInThousands(boolean enabled) {
        data.setRpmMode(RpmDisplayMode.fromThousands(enabled));
        invalidate();
    }

    @Override public void setGearNumberVisible(boolean enabled) {
        gearNumberVisible = enabled;
        invalidate();
    }

    private final Runnable heartbeat = new Runnable() {
        @Override public void run() {
            if (isShown()) invalidate();
            postDelayed(this, 1000L);
        }
    };

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        postDelayed(heartbeat, 1000L);
    }

    @Override protected void onDetachedFromWindow() {
        removeCallbacks(heartbeat);
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        c.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR);
        int save = c.save();
        float scale = Math.min(getWidth() / 1920f, getHeight() / 720f);
        c.translate((getWidth() - 1920 * scale) * .5f, (getHeight() - 720 * scale) * .5f);
        c.scale(scale, scale);
        long now = elapsed.getAsLong();
        boolean moving = data.tick(now);
        if (gradient != null) c.drawBitmap(gradient, 0, 0, image);
        c.drawBitmap(surround, 0, 0, image);
        clock.update(wallTime.getAsLong());
        if (visible.contains(Readout.DATE)) {
            type.text(c, clock.getDateText(), 750, 55, 26, 0xffd7e5ef, type.units, 155);
        }
        if (visible.contains(Readout.CLOCK)) {
            type.text(c, clock.getTimeText(), 1135, 58, 39, PAPER, type.digits, 148);
        }
        if (visible.contains(Readout.WIFI)) wifi.draw(c, signal, 871, 45, now);
        if (gearNumberVisible) type.text(c, data.gear, 1000, 63, 44, PAPER, type.gear, 34);
        gauges.draw(c, false, data.kph, data.speed, label(R.string.unit_kmh),
                motion.road.degrees, data.rpmMode);
        gauges.draw(c, true, data.revs, data.rpm, label(data.rpmMode.unitRes),
                motion.engine.degrees, data.rpmMode);
        boolean oilInHeader = visible.contains(Readout.TORQUE) || visible.contains(Readout.STEERING);
        header(c, oilInHeader);
        consumption(c);
        wheels(c);
        footer(c, oilInHeader);
        c.restoreToCount(save);
        if (moving && isShown() && isAttachedToWindow()) postInvalidateOnAnimation();
    }

    private int oilColor() {
        switch (data.oilAlert) {
            case CRITICAL: return ALERT;
            case HOT: return 0xffff8c38;
            case ELEVATED: return 0xffffd76b;
            default: return PAPER;
        }
    }

    private void line(Canvas c, int x, int y, int endX, int endY, float width, int color) {
        rule.setStrokeWidth(width);
        rule.setColor(color);
        c.drawLine(x, y, endX, endY, rule);
    }

    private void header(Canvas c, boolean oilInHeader) {
        if (visible.contains(Readout.FUEL)) {
            type.label(c, label(R.string.label_fuel), 111, 34, 16, 158);
            type.reading(c, data.fuel, label(R.string.unit_litre), 111, 73, 39, 133,
                    data.reserve ? ALERT : PAPER);
            type.label(c, label(R.string.label_range), 307, 34, 16, 164);
            type.reading(c, data.range, label(R.string.unit_km), 307, 73, 39, 147, PAPER);
            line(c, 204, 24, 204, 76, 1, 0x587592a8);
            line(c, 53, 92, 171, 92, 4, 0xff304252);
            if (Float.isFinite(data.tank)) {
                int end = 53 + Math.round(118 * Math.min(1, Math.max(0, data.tank)));
                line(c, 53, 92, end, 92, 4, data.reserve ? ALERT : 0xffa0e2ff);
                line(c, end, 89, end, 95, 2.4f, PAPER);
            }
        }
        boolean atf = visible.contains(Readout.ATF) && oilInHeader;
        if (visible.contains(Readout.COOLANT)) {
            int x = atf ? 1581 : 1652;
            type.label(c, label(atf ? R.string.label_coolant_short : R.string.label_engine),
                    x, 34, 16, atf ? 107 : 165);
            type.reading(c, data.water, "°C", x, 73, 38, 109, data.hotCoolant ? ALERT : PAPER);
        }
        if (atf) {
            type.label(c, label(R.string.label_graphite_atf), 1700, 34, 16, 102);
            type.reading(c, data.oil, "°C", 1700, 73, 38, 108, oilColor());
        }
        if (visible.contains(Readout.OUTSIDE)) {
            if (atf || visible.contains(Readout.COOLANT)) line(c, 1763, 24, 1763, 76, 1, 0x587592a8);
            type.label(c, label(R.string.label_outside), 1840, 34, 16, 133);
            type.reading(c, data.outside, "°C", 1840, 73, 36, 140, PAPER);
        }
    }

    private void consumption(Canvas c) {
        boolean instant = visible.contains(Readout.INSTANT);
        boolean average = visible.contains(Readout.AVERAGE);
        if (instant) {
            type.label(c, label(average ? R.string.label_instant : R.string.label_consumption),
                    141, average ? 523 : 547, average ? 15 : 17, 134);
            type.reading(c, data.instant, label(data.consumptionUnit), 141,
                    average ? 557 : 589, average ? 33 : 41, average ? 125 : 164, PAPER);
        }
        if (average) {
            type.label(c, label(R.string.label_average), 141, instant ? 590 : 547, 16, 126);
            type.reading(c, data.average, label(R.string.unit_l_per_100km), 141,
                    instant ? 624 : 589, instant ? 33 : 41, 164, PAPER);
        }
    }

    private void wheels(Canvas c) {
        boolean pressure = visible.contains(Readout.PRESSURE);
        boolean speed = visible.contains(Readout.WHEELS);
        if (!pressure && !speed) return;
        if (pressure && speed) {
            type.text(c, label(R.string.label_graphite_bar), 1343, 564, 20, SECONDARY, type.units, 62);
            type.text(c, label(R.string.unit_kmh), 1343, 612, 20, SECONDARY, type.units, 68);
            line(c, 1307, 582, 1832, 582, 1, 0xff263747);
            for (int i = 0; i < 4; i++) {
                int x = 1439 + 111 * i;
                type.label(c, CORNERS[i], x, 528, 15, 70);
                type.text(c, data.pressures[i], x, 564, 33, PAPER, type.digits, 95);
                type.text(c, data.wheels[i], x, 613, 28, SECONDARY, type.digits, 95);
            }
        } else {
            type.label(c, label(pressure ? R.string.label_graphite_pressure : R.string.label_graphite_wheels),
                    1620, 539, 16, 261);
            for (int i = 0; i < 4; i++) {
                int x = 1461 + 106 * i;
                type.text(c, pressure ? data.pressures[i] : data.wheels[i], x, 581, 33,
                        0xffe4edf5, type.digits, 95);
                type.label(c, CORNERS[i], x, 607, 15, 62);
            }
        }
    }

    private void row(Canvas c, int title, String value, String unit, int x, int limit, int color) {
        type.label(c, label(title), x, 669, 15.5f, limit);
        type.reading(c, value, unit, x, 704, 34, limit, color);
    }

    private void footer(Canvas c, boolean oilInHeader) {
        boolean day = visible.contains(Readout.DAY);
        boolean distance = visible.contains(Readout.ODOMETER);
        String km = label(R.string.unit_km);
        if (distance) {
            row(c, R.string.label_graphite_odo, data.odometer, km, 108, 188, PAPER);
            row(c, R.string.label_graphite_trip, data.trip, km, day ? 456 : 325, 159, PAPER);
        }
        if (day) row(c, R.string.label_graphite_day, data.day, km, distance ? 291 : 108, 136, PAPER);
        if (visible.contains(Readout.VOLTAGE)) {
            row(c, R.string.label_battery_short, data.volts, label(R.string.label_graphite_volt),
                    oilInHeader ? 1354 : 1627, 124, data.lowVoltage ? ALERT : PAPER);
        }
        if (visible.contains(Readout.STEERING)) {
            row(c, R.string.label_steering, data.steering, "", 1629, 141, PAPER);
        }
        if (visible.contains(Readout.TORQUE)) {
            row(c, R.string.label_torque, data.torque, label(R.string.label_graphite_nm), 1810, 165, PAPER);
        }
        if (visible.contains(Readout.ATF) && !oilInHeader) {
            row(c, R.string.label_graphite_atf, data.oil, "°C", 1804, 142, oilColor());
        }
    }
}
