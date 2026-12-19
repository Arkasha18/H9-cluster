package net.adminrunet.h9cluster.skins.axial;

import static net.adminrunet.h9cluster.skins.axial.AxialType.ALERT;
import static net.adminrunet.h9cluster.skins.axial.AxialType.COPPER;
import static net.adminrunet.h9cluster.skins.axial.AxialType.PAPER;
import static net.adminrunet.h9cluster.skins.axial.AxialType.STEEL;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.os.SystemClock;
import android.util.SparseArray;
import android.view.View;

import net.adminrunet.h9cluster.ClusterRenderer;
import net.adminrunet.h9cluster.ClusterState;
import net.adminrunet.h9cluster.R;
import net.adminrunet.h9cluster.skins.DashboardClock;
import net.adminrunet.h9cluster.skins.Readout;
import net.adminrunet.h9cluster.skins.RpmDisplayMode;
import net.adminrunet.h9cluster.skins.SkinSettings;
import net.adminrunet.h9cluster.skins.SpeedDisplayMode;
import net.adminrunet.h9cluster.skins.WifiIndicator;

import java.io.IOException;
import java.io.InputStream;
import java.util.EnumSet;
import java.util.function.LongSupplier;

/** 1920 x 720. The real map and factory layer remain outside this renderer. */
public final class AxialClusterView extends View implements ClusterRenderer {
    static final String ART = "dashboard/skins/axial/";
    private static final String[] CORNERS = {"FL", "FR", "RL", "RR"};
    private final Paint image = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint metal = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint signal = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final SparseArray<String> labels = new SparseArray<>(32);
    private final Bitmap backdrop, housing;
    private final AxialType type;
    private final AxialTurbines turbines;
    private final AxialMechanics mechanics;
    private final AxialDrive drive = new AxialDrive();
    private final AxialInstruments data;
    private final EnumSet<Readout> visible;
    private final DashboardClock clock = new DashboardClock();
    private final WifiIndicator wifi;
    private final LongSupplier wallTime, elapsed;
    private boolean gearNumberVisible = true;

    public AxialClusterView(Context context) {
        this(context, SpeedDisplayMode.REAL);
    }

    public AxialClusterView(Context context, SpeedDisplayMode mode) {
        this(context, SkinSettings.empty(), mode);
    }

    public AxialClusterView(Context context, SkinSettings settings, SpeedDisplayMode mode) {
        this(context, mode, true, System::currentTimeMillis, SystemClock::elapsedRealtime, settings);
    }

    AxialClusterView(Context context, SpeedDisplayMode mode, boolean includeMapGradient,
            LongSupplier wallTime, LongSupplier elapsed) {
        this(context, mode, includeMapGradient, wallTime, elapsed, SkinSettings.empty());
    }

    AxialClusterView(Context context, SpeedDisplayMode mode, boolean includeMapGradient,
            LongSupplier wallTime, LongSupplier elapsed, SkinSettings settings) {
        super(context);
        visible = Readout.visibleIn(settings);
        this.wallTime = wallTime;
        this.elapsed = elapsed;
        AssetManager assets = context.getAssets();
        backdrop = includeMapGradient ? load(assets, "map_black_gradient.png", 1920, 720) : null;
        housing = load(assets, "housing.png", 1920, 720);
        prepareHousing(assets);
        type = new AxialType(assets);
        turbines = new AxialTurbines(assets, type);
        mechanics = new AxialMechanics(assets, visible);
        wifi = new WifiIndicator(context);
        data = new AxialInstruments(mode, drive);
        setBackgroundColor(Color.TRANSPARENT);
        setLayerType(LAYER_TYPE_HARDWARE, null);
        setContentDescription(context.getString(R.string.label_axial_content_description));
    }

    static Bitmap load(AssetManager assets, String name, int w, int h) {
        try (InputStream stream = assets.open(ART + name)) {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inMutable = "housing.png".equals(name);
            Bitmap bitmap = BitmapFactory.decodeStream(stream, null, options);
            if (bitmap == null || bitmap.getWidth() != w || bitmap.getHeight() != h) {
                throw new IllegalStateException("Incorrect Axial artwork " + name);
            }
            bitmap.setDensity(Bitmap.DENSITY_NONE);
            return bitmap;
        } catch (IOException e) {
            throw new IllegalStateException("Missing Axial artwork " + name, e);
        }
    }

    /** Expose the frame behind unused drums once, without masking the map on every frame. */
    private void prepareHousing(AssetManager assets) {
        boolean noWheels = !visible.contains(Readout.PRESSURE) && !visible.contains(Readout.WHEELS);
        boolean noDrive = !visible.contains(Readout.VOLTAGE) && !visible.contains(Readout.STEERING)
                && !visible.contains(Readout.TORQUE);
        if (!noWheels && !noDrive && visible.contains(Readout.INSTANT)
                && visible.contains(Readout.AVERAGE) && visible.contains(Readout.ODOMETER)) return;

        Bitmap supports = load(assets, "supports.png", 1120, 240);
        Canvas canvas = new Canvas(housing);
        Paint replace = new Paint();
        replace.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC));
        if (!visible.contains(Readout.INSTANT)) expose(canvas, supports, replace, 0, 480, 563);
        if (!visible.contains(Readout.AVERAGE)) expose(canvas, supports, replace, 0, 563, 643);
        if (!visible.contains(Readout.ODOMETER)) expose(canvas, supports, replace, 0, 643, 720);
        if (noWheels) expose(canvas, supports, replace, 1360, 480, 643);
        if (noDrive) expose(canvas, supports, replace, 1360, 643, 720);
        supports.recycle();
    }

    private static void expose(Canvas canvas, Bitmap supports, Paint paint, int x, int top, int bottom) {
        int save = canvas.save();
        canvas.clipRect(x, top, x + 560, bottom);
        canvas.drawBitmap(supports, x == 0 ? 0 : 800, 480, paint);
        canvas.restoreToCount(save);
    }

    private String label(int id) {
        if (id == 0) return AxialInstruments.DASH;
        String s = labels.get(id);
        if (s == null) {
            s = getResources().getString(id);
            labels.put(id, s);
        }
        return s;
    }

    @Override
    public void setRpmInThousands(boolean enabled) {
        data.setRpmMode(RpmDisplayMode.fromThousands(enabled));
        invalidate();
    }

    @Override public void setGearNumberVisible(boolean visible) {
        gearNumberVisible = visible;
        invalidate();
    }

    @Override public void setClusterState(ClusterState state) {
        if (state == null) return;
        data.accept(state, elapsed.getAsLong());
        postInvalidateOnAnimation();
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
        c.translate((getWidth() - 1920 * scale) / 2f, (getHeight() - 720 * scale) / 2f);
        c.scale(scale, scale);
        if (backdrop != null) c.drawBitmap(backdrop, 0, 0, image);
        c.drawBitmap(housing, 0, 0, image);
        long now = elapsed.getAsLong();
        boolean moving = data.tick(now);
        long wall = wallTime.getAsLong();
        clock.update(wall);
        drive.clock(wall);
        mechanics.draw(c, drive);
        if (visible.contains(Readout.DATE)) type.value(c, clock.getDateText(), 760, 51, 21, 166);
        if (visible.contains(Readout.CLOCK)) type.value(c, clock.getTimeText(), 1144, 56, 31, 139);
        if (visible.contains(Readout.WIFI)) wifi.draw(c, signal, 871, 41, now);
        if (gearNumberVisible) type.gear(c, data.gear);
        turbines.draw(c, 0, data.kph, data.speed, label(R.string.unit_kmh), drive.leftPhase, data.rpmMode);
        turbines.draw(c, 1, data.revs, data.rpm, label(data.rpmMode.unitRes), drive.rightPhase, data.rpmMode);
        drawHeader(c);
        drawConsumption(c);
        drawWheels(c);
        drawSills(c);
        c.restoreToCount(save);
        if (moving && isShown() && isAttachedToWindow()) postInvalidateOnAnimation();
    }

    private void drawHeader(Canvas c) {
        if (visible.contains(Readout.FUEL)) {
            type.label(c, label(R.string.label_fuel), 89, 26, 12, 118);
            type.text(c, data.fuel, 78, 63, 29, 75, data.reserve ? ALERT : PAPER, true);
            type.unit(c, label(R.string.unit_litre), 134, 60, 14, 21);
            bar(c, 45, 93, 18, data.tank, data.reserve);
            type.label(c, label(R.string.label_range), 258, 26, 12, 139);
            type.value(c, data.range, 243, 63, 28, 99);
            type.unit(c, label(R.string.unit_km), 315, 60, 13, 30);
        }
        if (visible.contains(Readout.COOLANT)) {
            type.label(c, label(R.string.label_coolant_short), 1636, 26, 11.5f, 76);
            type.text(c, data.water, 1623, 62, 26, 60, data.hotCoolant ? ALERT : PAPER, true);
            type.unit(c, "°C", 1663, 45, 11, 16);
            bar(c, 1598, 61, 13, data.cooling, data.hotCoolant);
        }
        if (visible.contains(Readout.ATF)) drawOil(c);
        if (visible.contains(Readout.OUTSIDE)) {
            type.label(c, label(R.string.label_outside), 1858, 26, 11.5f, 87);
            type.value(c, data.outside, 1851, 62, 25, 78);
            type.unit(c, "°C", 1901, 45, 11, 16);
        }
    }

    private void drawOil(Canvas c) {
        type.label(c, label(R.string.label_atf_temp), 1741, 26, 11.5f, 87);
        int oilColor;
        switch (data.oilAlert) {
            case CRITICAL: oilColor = ALERT; break;
            case HOT: oilColor = 0xffff8c38; break;
            case ELEVATED: oilColor = 0xffffd76b; break;
            default: oilColor = PAPER;
        }
        type.text(c, data.oil, 1733, 62, 26, 65, oilColor, true);
        type.unit(c, "°C", 1776, 45, 11, 16);
    }

    private void bar(Canvas c, float left, float width, int count, float fraction, boolean alert) {
        float step = width / count;
        metal.setStrokeWidth(step - 1.25f);
        for (int i = 0; i < count; i++) {
            float x = left + (i + .5f) * step;
            boolean active = i < fraction * count;
            metal.setColor(active ? (alert ? ALERT : 0xffff8542) : 0xff46515d);
            c.drawLine(x - .8f, 71, x + .8f, 76, metal);
            metal.setColor(active ? 0xffffcc83 : 0xff8a9197);
            c.drawLine(x - .8f, 71, x - .5f, 72.2f, metal);
        }
    }

    private void drawConsumption(Canvas c) {
        if (visible.contains(Readout.INSTANT)) {
            type.label(c, label(R.string.label_instant), 143, 517, 11, 110);
            type.value(c, data.instant, 117, 548, 22, 65);
            type.unit(c, label(data.consumptionUnit), 176, 546, 10.5f, 48);
        }
        if (visible.contains(Readout.AVERAGE)) {
            type.label(c, label(R.string.label_average), 143, 589, 11, 110);
            type.value(c, data.average, 117, 620, 22, 65);
            type.unit(c, label(R.string.unit_l_per_100km), 176, 618, 10.5f, 48);
        }
    }

    private void drawWheels(Canvas c) {
        boolean pressure = visible.contains(Readout.PRESSURE);
        boolean speed = visible.contains(Readout.WHEELS);
        if (!pressure && !speed) return;
        type.label(c, label(R.string.label_wheels), 1415, 524, 11, 45);
        if (pressure) type.unit(c, "bar", 1416, 561, 15, 44);
        if (speed) type.unit(c, label(R.string.unit_kmh), 1416, pressure ? 605 : 561, 13, 44);
        for (int i = 0; i < 4; i++) {
            int x = 1497 + i * 91;
            type.label(c, CORNERS[i], x, 524, 13, 50);
            if (pressure) type.value(c, data.pressures[i], x, 562, 21, 67);
            if (speed) type.text(c, data.wheels[i], x, pressure ? 603 : 562,
                    pressure ? 18 : 21, 67, pressure ? STEEL : PAPER, true);
        }
    }

    private void drawSills(Canvas c) {
        if (visible.contains(Readout.ODOMETER)) {
            counter(c, 88, R.string.label_odo_short_km, data.odometer);
            counter(c, 256, R.string.label_day_short_km, data.day);
            counter(c, 432, R.string.label_trip_short_km, data.trip);
        }
        if (visible.contains(Readout.VOLTAGE)) {
            type.label(c, label(R.string.label_battery_short_volts), 1403, 668, 10, 39);
            type.text(c, data.volts, 1403, 702, 22, 42, data.lowVoltage ? ALERT : PAPER, true);
        }
        if (visible.contains(Readout.STEERING)) drawSteering(c);
        if (visible.contains(Readout.TORQUE)) drawTorque(c);
    }

    private void drawSteering(Canvas c) {
        type.label(c, label(R.string.label_steering), 1610, 670, 10.5f, 67);
        if (data.angle != 0) {
            int save = c.save();
            c.translate(1647, 665);
            if (data.angle < 0) c.scale(-1, 1);
            metal.setStyle(Paint.Style.STROKE);
            metal.setStrokeWidth(2);
            metal.setColor(COPPER);
            c.drawArc(-7, -6, 7, 8, 165, 214, false, metal);
            c.drawLine(1, 1, 6, 4, metal);
            c.drawLine(6, 4, 9, -1, metal);
            metal.setStyle(Paint.Style.FILL);
            c.restoreToCount(save);
        }
        type.value(c, data.steering, 1620, 702, 23, 112);
    }

    private void drawTorque(Canvas c) {
        type.label(c, label(R.string.label_torque_slash_nm), 1802, 670, 10.5f, 127);
        type.value(c, data.torque, 1802, 702, 24, 126);
        metal.setStrokeWidth(1.1f);
        for (int i = 0; i < 11; i++) {
            float x = 1883 + i * 1.7f;
            metal.setColor(data.torqueLevel * 11 > i ? COPPER : 0xff534437);
            c.drawLine(x, 664 + i, x, 685 + 2 * i, metal);
        }
    }

    private void counter(Canvas c, int x, int title, String value) {
        type.label(c, label(title), x, 670, 10.5f, 135);
        int n = value.length();
        float step = Math.min(20f, 139f / n);
        for (int i = 0; i <= n; i++) {
            float at = x + (i - .5f * n) * step;
            metal.setColor(0xff59616b);
            metal.setStrokeWidth(.9f);
            c.drawLine(at - 2, 677, at, 709, metal);
        }
        for (int i = 0; i < n; i++) {
            char ch = value.charAt(i);
            if (ch != ' ') type.value(c, SYMBOLS[symbol(ch)], x + (i + .5f - .5f * n) * step,
                    702, 23, step * .88f);
        }
    }

    private static final String[] SYMBOLS = {"0", "1", "2", "3", "4", "5", "6", "7", "8", "9", ".", "—"};

    private static int symbol(char c) {
        if (c >= '0' && c <= '9') return c - '0';
        return c == '.' ? 10 : 11;
    }
}
