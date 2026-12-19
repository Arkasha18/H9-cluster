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
import android.os.SystemClock;
import android.util.SparseArray;
import android.view.View;

import net.adminrunet.h9cluster.ClusterRenderer;
import net.adminrunet.h9cluster.ClusterState;
import net.adminrunet.h9cluster.R;
import net.adminrunet.h9cluster.TransmissionTemperatureAlert;
import net.adminrunet.h9cluster.skins.DashboardClock;
import net.adminrunet.h9cluster.skins.RpmDisplayMode;
import net.adminrunet.h9cluster.skins.SpeedDisplayMode;
import net.adminrunet.h9cluster.skins.WifiIndicator;

import java.io.IOException;
import java.io.InputStream;
import java.util.function.LongSupplier;

/** Two glass ornaments, live instruments and a calibrated transparent map window. */
public final class ChristmasNightClusterView extends View implements ClusterRenderer {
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
    ChristmasNightClusterView(Context context, SpeedDisplayMode mode, boolean includeBackdrop,
            boolean includeArt, LongSupplier wallClock, LongSupplier elapsed) {
        super(context);
        this.wallClock = wallClock;
        this.elapsed = elapsed;
        type = new ChristmasTypography(context.getAssets(), ASSETS);
        gauges = new ChristmasGauges(type);
        readings = new ChristmasReadings(mode);
        wifi = new WifiIndicator(context);
        backdrop = includeBackdrop ? load(context, "map_black_gradient.png") : null;
        ornaments = includeArt ? load(context, "ornaments.png") : null;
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

    private static Bitmap load(Context context, String filename) {
        try (InputStream stream = context.getAssets().open(ASSETS + filename)) {
            Bitmap bitmap = BitmapFactory.decodeStream(stream);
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
        type.number(c, clock.getDateText(), 772, 53, 26, 164);
        type.text(c, clock.getTimeText(), 1126, 58, 43, 142, IVORY, type.display);
        wifi.draw(c, wifiPaint, 882, 43, now);
        if (gearNumberVisible) type.text(c, readings.gear, 1000, 63, 44, 36, IVORY, type.gear);

        gauges.dial(c, false, readings.indicatedKph);
        gauges.dial(c, true, readings.animatedRpm);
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
        type.caption(c, label(R.string.label_fuel), 478, 196, 16);
        type.text(c, readings.fuel, 465, 242, 48, 88, readings.reserve ? RED : IVORY, type.data);
        type.unit(c, label(R.string.unit_litre), 522, 241, 24);
        gauges.bar(c, 421, readings.fuelFraction, readings.reserve);
        type.caption(c, label(R.string.label_range), 478, 291, 15);
        type.number(c, readings.range, 461, 326, 33, 86);
        type.unit(c, label(R.string.unit_km), 521, 326, 18);

        type.caption(c, label(R.string.label_coolant_temp), 1442, 196, 16);
        type.text(c, readings.coolant, 1428, 242, 48, 90, readings.hotCoolant ? RED : IVORY, type.data);
        type.unit(c, "°C", 1489, 229, 19);
        gauges.bar(c, 1385, readings.coolantFraction, readings.hotCoolant);
        type.caption(c, label(R.string.label_atf_temp), 1442, 291, 15);
        type.text(c, readings.transmission, 1428, 326, 33, 80, oilColor(readings.atfLevel), type.data);
        type.unit(c, "°C", 1483, 318, 17);
        type.caption(c, label(R.string.label_outside), 1442, 424, 15);
        type.number(c, readings.outside, 1427, 462, 36, 106);
        type.unit(c, "°C", 1496, 452, 18);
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
        type.caption(c, label(R.string.label_instant), 153, 518, 15);
        type.number(c, readings.instant, 122, 553, 35, 80);
        type.text(c, label(readings.instantUnitRes), 194, 551, 13, 61, ICE, type.label);
        type.caption(c, label(R.string.label_average), 153, 586, 15);
        type.number(c, readings.average, 122, 621, 35, 80);
        type.text(c, label(R.string.unit_l_per_100km), 194, 619, 13, 61, ICE, type.label);

        type.caption(c, label(R.string.label_wheels), 1411, 524, 15);
        type.unit(c, "bar", 1411, 566, 19);
        type.unit(c, label(R.string.unit_kmh), 1411, 611, 18);
        for (int i = 0; i < CORNERS.length; i++) {
            float x = 1502 + 90 * i;
            type.caption(c, CORNERS[i], x, 524, 17);
            type.number(c, readings.pressures[i], x, 568, 29, 79);
            type.number(c, readings.wheels[i], x, 613, 29, 79);
        }
    }

    private void drawFooter(Canvas c) {
        type.caption(c, label(R.string.label_odo_short_km), 101, 667, 15);
        type.number(c, readings.odo, 101, 704, 33, 158);
        type.caption(c, label(R.string.label_day_short_km), 278, 667, 15);
        type.number(c, readings.day, 278, 704, 33, 158);
        type.caption(c, label(R.string.label_trip_short_km), 454, 667, 15);
        type.number(c, readings.trip, 454, 704, 33, 158);
        type.caption(c, label(R.string.label_battery_short_volts), 1394, 667, 15);
        type.text(c, readings.battery, 1394, 704, 31, 60, readings.lowVoltage ? GOLD : IVORY, type.data);
        type.text(c, label(R.string.label_steering), 1610, 667, 15, 62, GOLD, type.label);
        gauges.steering(c, readings.steeringDegrees);
        type.number(c, readings.steering, 1610, 704, 32, 118);
        type.caption(c, label(R.string.label_torque_dot_nm), 1800, 667, 15);
        type.number(c, readings.torque, 1800, 704, 33, 152);
    }
}
