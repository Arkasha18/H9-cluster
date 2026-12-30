package net.adminrunet.h9cluster.skins.aerodynamics;

import static net.adminrunet.h9cluster.skins.aerodynamics.AeroType.*;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.os.SystemClock;
import android.view.View;

import net.adminrunet.h9cluster.ClusterRenderer;
import net.adminrunet.h9cluster.ClusterState;
import net.adminrunet.h9cluster.R;
import net.adminrunet.h9cluster.skins.instruments.DialReadings;
import net.adminrunet.h9cluster.skins.instruments.ReflectionSettings;
import net.adminrunet.h9cluster.skins.DashboardClock;
import net.adminrunet.h9cluster.skins.Readout;
import net.adminrunet.h9cluster.skins.SkinRegistry;
import net.adminrunet.h9cluster.skins.SkinSettings;
import net.adminrunet.h9cluster.skins.SpeedDisplayMode;
import net.adminrunet.h9cluster.skins.WifiIndicator;

import java.util.EnumSet;
import java.util.function.LongSupplier;

/** Native transparent cluster. The vehicle owns the map, selector, drive mode and lamps. */
public final class AeroClusterView extends View implements ClusterRenderer {
    private final AeroArt art;
    private final DialReadings data;
    private final AeroType type;
    private final AeroPods pods;
    private final EnumSet<Readout> visible;
    private final float intensity;
    private final DashboardClock clock = new DashboardClock();
    private final Paint signal = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final WifiIndicator wifi;
    private final LongSupplier wall, elapsed;
    private boolean gearVisible = true;

    public AeroClusterView(Context context) {
        this(context, SkinSettings.empty(), SpeedDisplayMode.REAL);
    }

    public AeroClusterView(Context context, SkinSettings settings, SpeedDisplayMode mode) {
        this(context, settings, mode, true, System::currentTimeMillis, SystemClock::elapsedRealtime);
    }

    AeroClusterView(Context context, SkinSettings settings, SpeedDisplayMode mode, boolean includeMap,
            LongSupplier wall, LongSupplier elapsed) {
        super(context);
        this.wall = wall;
        this.elapsed = elapsed;
        SkinSettings normalized = SkinRegistry.normalizeSettings(SkinRegistry.AERODYNAMICS, settings);
        visible = Readout.visibleIn(normalized);
        intensity = ReflectionSettings.intensity(normalized);
        art = new AeroArt(context.getAssets(), includeMap);
        type = new AeroType(context);
        data = new DialReadings(mode);
        pods = new AeroPods(art, data, type, visible, intensity);
        wifi = new WifiIndicator(context);
        setBackgroundColor(Color.TRANSPARENT);
        setLayerType(LAYER_TYPE_HARDWARE, null);
        setContentDescription(context.getString(R.string.label_aero_content_description));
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

    private void header(Canvas c, long now) {
        if (gearVisible) type.text(c, data.gear, 1000, 63, 44, 34, type.ratio, WHITE);
        if (visible.contains(Readout.ODOMETER)) {
            art.part(c, "odo");
            pods.shine(c, 789, 10, 147);
            type.text(c, "ODO", 715, 44, 14, 51, type.label, SILVER);
            type.value(c, data.odo, type.word(R.string.unit_km), 818, 47, 29, 15, 137, WHITE);
        }
        boolean time = visible.contains(Readout.CLOCK), connection = visible.contains(Readout.WIFI);
        if (time || connection) {
            art.part(c, "time");
            pods.shine(c, 1134, 10, 75);
            if (time) type.text(c, clock.getTimeText(), connection ? 1112 : 1134, 51, 36, 106,
                    type.data, WHITE);
            if (connection) wifi.draw(c, signal, time ? 1182 : 1134, 43, now);
        }
    }

    private void upper(Canvas c, float road, float engine) {
        if (visible.contains(Readout.FUEL)) {
            art.fuel.draw(c, art, data.tank, road, engine, intensity);
            type.value(c, data.fuel, type.word(R.string.unit_litre), 136, 62, 52, 21, 112,
                    data.state.fuelLiters < 10 ? ALERT : WHITE);
            type.text(c, type.word(R.string.label_fuel), 245, 36, 16, 100, type.label, BLUE);
            type.text(c, "E", 20, 143, 16.5f, 31, type.digits, SILVER);
            type.text(c, "F", 464, 31, 17, 40, type.digits, SILVER);
        }
        if (visible.contains(Readout.COOLANT)) {
            art.heat.draw(c, art, data.heat, road, engine, intensity);
            type.value(c, data.coolant, "°C", 1784, 62, 52, 21, 112,
                    data.state.coolantC >= 115 ? ALERT : WHITE);
            type.text(c, type.word(R.string.label_coolant_temp), 1675, 36, 16, 100, type.label, RED);
            type.text(c, "40", 1900, 143, 16.5f, 31, type.digits, SILVER);
            type.text(c, "130", 1456, 31, 17, 40, type.digits, 0xffff8b98);
        }
    }

    private static float level(float value) {
        return Float.isFinite(value) ? Math.min(1, Math.max(0, value)) : 0;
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
        float road = level(data.road / 220), engine = level(data.engine / 8000);
        art.base(c);
        art.speed.draw(c, art, data.road / 220, road, engine, intensity);
        art.rpm.draw(c, art, data.engine / 8000, road, engine, intensity);
        type.main(c, art.speed, data, false);
        type.main(c, art.rpm, data, true);
        upper(c, road, engine);
        clock.update(wall.getAsLong());
        pods.draw(c, road, clock.getDateText());
        header(c, now);
        c.restoreToCount(save);
        if (moving && isShown() && isAttachedToWindow()) postInvalidateOnAnimation();
    }
}
