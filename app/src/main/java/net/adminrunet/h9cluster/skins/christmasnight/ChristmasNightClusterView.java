package net.adminrunet.h9cluster.skins.christmasnight;

import static net.adminrunet.h9cluster.skins.christmasnight.ChristmasTypography.GOLD;
import static net.adminrunet.h9cluster.skins.christmasnight.ChristmasTypography.ICE;
import static net.adminrunet.h9cluster.skins.christmasnight.ChristmasTypography.IVORY;
import static net.adminrunet.h9cluster.skins.christmasnight.ChristmasTypography.RED;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.os.SystemClock;
import android.util.SparseArray;
import android.view.View;

import net.adminrunet.h9cluster.ClusterRenderer;
import net.adminrunet.h9cluster.ClusterState;
import net.adminrunet.h9cluster.R;
import net.adminrunet.h9cluster.TransmissionTemperatureAlert;
import net.adminrunet.h9cluster.skins.DashboardClock;
import net.adminrunet.h9cluster.skins.Readout;
import net.adminrunet.h9cluster.skins.RpmDisplayMode;
import net.adminrunet.h9cluster.skins.SkinSettings;
import net.adminrunet.h9cluster.skins.SpeedDisplayMode;
import net.adminrunet.h9cluster.skins.WifiIndicator;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.function.LongSupplier;

/** Two glass ornaments, live instruments and a calibrated transparent map window. */
public final class ChristmasNightClusterView extends View implements ClusterRenderer {
    private final EnumSet<Readout> visible;
    private static final String ASSETS = "dashboard/skins/christmasnight/";
    private static final String[] CORNERS = {"FL", "FR", "RL", "RR"};

    // A language switch recreates the activity and the view. Cache only for this view.
    private final SparseArray<String> labels = new SparseArray<>(24);
    private final Bitmap backdrop;
    private final Bitmap ornaments;
    private final Paint imagePaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint wifiPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final ChristmasTypography type;
    private final ChristmasGauges gauges;
    private final ChristmasReadings readings;
    private final DashboardClock clock = new DashboardClock();
    private final WifiIndicator wifi;
    private final LongSupplier wallClock;
    private final LongSupplier elapsed;
    private boolean gearNumberVisible = true;

    public ChristmasNightClusterView(Context context) {
        this(context, SpeedDisplayMode.REAL);
    }

    public ChristmasNightClusterView(Context context, SpeedDisplayMode mode) {
        this(context, mode, true, true, System::currentTimeMillis, SystemClock::elapsedRealtime);
    }

    // Clocks and layer selection let the native tests isolate actual alpha and moving geometry.
    public ChristmasNightClusterView(Context context, SkinSettings settings, SpeedDisplayMode mode) {
        this(context, mode, true, true, System::currentTimeMillis, SystemClock::elapsedRealtime, settings);
    }

    ChristmasNightClusterView(Context context, SpeedDisplayMode mode, boolean includeBackdrop,
            boolean includeArt, LongSupplier wallClock, LongSupplier elapsed) {
        this(context, mode, includeBackdrop, includeArt, wallClock, elapsed, SkinSettings.empty());
    }

    private ChristmasNightClusterView(Context context, SpeedDisplayMode mode, boolean includeBackdrop,
            boolean includeArt, LongSupplier wallClock, LongSupplier elapsed,
            SkinSettings settings) {
        super(context);
        visible = Readout.visibleIn(settings);
        this.wallClock = wallClock;
        this.elapsed = elapsed;
        type = new ChristmasTypography(context.getAssets(), ASSETS);
        gauges = new ChristmasGauges(type);
        readings = new ChristmasReadings(mode);
        wifi = new WifiIndicator(context);
        backdrop = includeBackdrop ? load(context, "map_black_gradient.png") : null;
        ornaments = includeArt ? prepareOrnaments(context) : null;
        setBackgroundColor(Color.TRANSPARENT);
        setLayerType(LAYER_TYPE_HARDWARE, null);
        setContentDescription(context.getString(R.string.label_christmas_content_description));
    }

    private String label(int id) {
        if (id == 0) return ChristmasReadings.DASH;
        String text = labels.get(id);
        if (text == null) {
            text = getResources().getString(id);
            labels.put(id, text);
        }
        return text;
    }

    private Bitmap prepareOrnaments(Context context) {
        Bitmap art = load(context, "ornaments.png");
        // Replace optional decorations once, keeping the underlying sky and its alpha.
        List<Rect> clear = new ArrayList<>();
        if (!visible.contains(Readout.FUEL)) clear.add(new Rect(376, 0, 557, 372));
        if (!visible.contains(Readout.COOLANT) && !visible.contains(Readout.ATF)) {
            clear.add(new Rect(1363, 0, 1544, 372));
        }
        if (!visible.contains(Readout.OUTSIDE)) clear.add(new Rect(1365, 372, 1520, 413));
        if (!visible.contains(Readout.INSTANT) || !visible.contains(Readout.AVERAGE)) {
            clear.add(new Rect(88, 560, 218, 570));
        }
        if (!visible.contains(Readout.PRESSURE) || !visible.contains(Readout.WHEELS)) {
            clear.add(new Rect(1361, 510, 1826, 631));
        }
        if (!visible.contains(Readout.ODOMETER)) clear.add(new Rect(0, 642, 557, 716));
        if (!visible.contains(Readout.VOLTAGE) || !visible.contains(Readout.STEERING)) {
            clear.add(new Rect(1531, 654, 1545, 716));
        }
        if (!visible.contains(Readout.STEERING) || !visible.contains(Readout.TORQUE)) {
            clear.add(new Rect(1684, 654, 1698, 716));
        }
        if (clear.isEmpty()) return art;
        Bitmap sky = load(context, "readout_background.png");
        Canvas layer = new Canvas(art);
        Paint replace = new Paint();
        replace.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC));
        for (Rect region : clear) layer.drawBitmap(sky, region, region, replace);
        sky.recycle();
        return art;
    }

    private static Bitmap load(Context context, String filename) {
        try (InputStream stream = context.getAssets().open(ASSETS + filename)) {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inMutable = "ornaments.png".equals(filename);
            Bitmap bitmap = BitmapFactory.decodeStream(stream, null, options);
            if (bitmap == null || bitmap.getWidth() != 1920 || bitmap.getHeight() != 720) {
                throw new IllegalStateException("Invalid Christmas Night asset " + filename);
            }
            bitmap.setDensity(Bitmap.DENSITY_NONE);
            return bitmap;
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load Christmas Night asset " + filename, e);
        }
    }

    @Override
    public void setRpmInThousands(boolean enabled) {
        readings.setRpmMode(RpmDisplayMode.fromThousands(enabled));
        invalidate();
    }

    @Override public void setGearNumberVisible(boolean visible) {
        gearNumberVisible = visible;
        invalidate();
    }

    @Override public void setClusterState(ClusterState state) {
        if (state == null) return;
        readings.accept(state, elapsed.getAsLong());
        postInvalidateOnAnimation();
    }

    // One heartbeat per attached view, independent of the vehicle update frequency.
    private final Runnable refresh = new Runnable() {
        @Override public void run() {
            if (isShown()) invalidate();
            postDelayed(this, 1000L);
        }
    };

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        postDelayed(refresh, 1000L);
    }

    @Override protected void onDetachedFromWindow() {
        removeCallbacks(refresh);
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        c.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR);
        int save = c.save();
        float scale = Math.min(getWidth() / 1920f, getHeight() / 720f);
        c.translate((getWidth() - 1920 * scale) / 2f, (getHeight() - 720 * scale) / 2f);
        c.scale(scale, scale);
        if (backdrop != null) c.drawBitmap(backdrop, 0, 0, imagePaint);
        if (ornaments != null) c.drawBitmap(ornaments, 0, 0, imagePaint);

        long now = elapsed.getAsLong();
        boolean moving = readings.advance(now);
        clock.update(wallClock.getAsLong());
        if (visible.contains(Readout.DATE)) type.number(c, clock.getDateText(), 772, 53, 26, 164);
        if (visible.contains(Readout.CLOCK)) type.text(c, clock.getTimeText(), 1126, 58, 43, 142, IVORY, type.display);
        if (visible.contains(Readout.WIFI)) wifi.draw(c, wifiPaint, 882, 43, now);
        if (gearNumberVisible) type.text(c, readings.gear, 1000, 63, 44, 36, IVORY, type.gear);

        gauges.dial(c, false, readings.indicatedKph, readings.rpmMode);
        gauges.dial(c, true, readings.animatedRpm, readings.rpmMode);
        type.text(c, readings.speed, 235, 353, 103, 153, IVORY, type.display);
        type.unit(c, label(R.string.unit_kmh), 235, 380, 21);
        type.text(c, readings.rpm, 1685, 349, 75, 155, IVORY, type.display);
        type.text(c, label(readings.rpmMode.unitRes), 1685, 378, 20, 144,
                ChristmasTypography.ICE, type.label);

        drawPendants(c);
        drawConsumptionAndWheels(c);
        drawFooter(c);
        c.restoreToCount(save);
        if (moving && isShown()) postInvalidateOnAnimation();
    }

    private void drawPendants(Canvas c) {
        if (visible.contains(Readout.FUEL)) {
            type.caption(c, label(R.string.label_fuel), 478, 196, 16);
            type.text(c, readings.fuel, 465, 242, 48, 88, readings.reserve ? RED : IVORY, type.data);
            type.unit(c, label(R.string.unit_litre), 522, 241, 24);
            gauges.bar(c, 421, readings.fuelFraction, readings.reserve);
            type.caption(c, label(R.string.label_range), 478, 291, 15);
            type.number(c, readings.range, 461, 326, 33, 86);
            type.unit(c, label(R.string.unit_km), 521, 326, 18);
        }

        int save = c.save();
        boolean coolant = visible.contains(Readout.COOLANT);
        boolean transmission = visible.contains(Readout.ATF);
        if (coolant != transmission) c.translate(0, coolant ? 35 : -46);
        if (coolant) {
            type.caption(c, label(R.string.label_coolant_temp), 1442, 196, 16);
            type.text(c, readings.coolant, 1428, 242, 48, 90, readings.hotCoolant ? RED : IVORY, type.data);
            type.unit(c, "°C", 1489, 229, 19);
            gauges.bar(c, 1385, readings.coolantFraction, readings.hotCoolant);
        }
        if (transmission) {
            type.caption(c, label(R.string.label_atf_temp), 1442, 291, 15);
            type.text(c, readings.transmission, 1428, 326, 33, 80, oilColor(readings.atfLevel), type.data);
            type.unit(c, "°C", 1483, 318, 17);
        }
        c.restoreToCount(save);
        if (visible.contains(Readout.OUTSIDE)) {
            type.caption(c, label(R.string.label_outside), 1442, 424, 15);
            type.number(c, readings.outside, 1427, 462, 36, 106);
            type.unit(c, "°C", 1496, 452, 18);
        }
    }

    private static int oilColor(TransmissionTemperatureAlert.Level level) {
        switch (level) {
            case CRITICAL: return RED;
            case HOT: return 0xFFFF8A3D;
            case ELEVATED: return 0xFFFFD54F;
            default: return IVORY;
        }
    }

    private void drawConsumptionAndWheels(Canvas c) {
        if (visible.contains(Readout.INSTANT)) {
            type.caption(c, label(R.string.label_instant), 153, 518, 15);
            type.number(c, readings.instant, 122, 553, 35, 80);
            type.text(c, label(readings.instantUnitRes), 194, 551, 13, 61, ICE, type.label);
        }
        if (visible.contains(Readout.AVERAGE)) {
            type.caption(c, label(R.string.label_average), 153, 586, 15);
            type.number(c, readings.average, 122, 621, 35, 80);
            type.text(c, label(R.string.unit_l_per_100km), 194, 619, 13, 61, ICE, type.label);
        }

        boolean pressure = visible.contains(Readout.PRESSURE);
        boolean wheels = visible.contains(Readout.WHEELS);
        if (pressure || wheels) {
            int save = c.save();
            if (pressure != wheels) c.translate(0, 20);
            int wheelY = pressure ? 613 : 568;
            type.caption(c, label(R.string.label_wheels), 1411, 524, 15);
            if (pressure) type.unit(c, "bar", 1411, 566, 19);
            if (wheels) type.unit(c, label(R.string.unit_kmh), 1411, wheelY - 2, 18);
            for (int i = 0; i < CORNERS.length; i++) {
                float x = 1502 + 90 * i;
                type.caption(c, CORNERS[i], x, 524, 17);
                if (pressure) type.number(c, readings.pressures[i], x, 568, 29, 79);
                if (wheels) type.number(c, readings.wheels[i], x, wheelY, 29, 79);
            }
            c.restoreToCount(save);
        }
    }

    private void drawFooter(Canvas c) {
        if (visible.contains(Readout.ODOMETER)) {
            type.caption(c, label(R.string.label_odo_short_km), 101, 667, 15);
            type.number(c, readings.odo, 101, 704, 33, 158);
            type.caption(c, label(R.string.label_day_short_km), 278, 667, 15);
            type.number(c, readings.day, 278, 704, 33, 158);
            type.caption(c, label(R.string.label_trip_short_km), 454, 667, 15);
            type.number(c, readings.trip, 454, 704, 33, 158);
        }
        if (visible.contains(Readout.VOLTAGE)) {
            type.caption(c, label(R.string.label_battery_short_volts), 1394, 667, 15);
            type.text(c, readings.battery, 1394, 704, 31, 60, readings.lowVoltage ? GOLD : IVORY, type.data);
        }
        if (visible.contains(Readout.STEERING)) {
            type.text(c, label(R.string.label_steering), 1610, 667, 15, 62, GOLD, type.label);
            gauges.steering(c, readings.steeringDegrees);
            type.number(c, readings.steering, 1610, 704, 32, 118);
        }
        if (visible.contains(Readout.TORQUE)) {
            type.caption(c, label(R.string.label_torque_dot_nm), 1800, 667, 15);
            type.number(c, readings.torque, 1800, 704, 33, 152);
        }
    }
}
