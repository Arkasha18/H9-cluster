package net.adminrunet.h9cluster.skins.tourbillon;

import static net.adminrunet.h9cluster.skins.tourbillon.TourbillonInk.*;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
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
public final class TourbillonClusterView extends View implements ClusterRenderer {
    private final EnumSet<Readout> visible;
    private final DashboardClock clock = new DashboardClock();
    private final WifiIndicator wifi;
    private final Paint signal = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final DialReadings data;
    private final TourbillonInk ink;
    private final TourbillonDials dials;
    private final TourbillonCounters counters;
    private final Bitmap gradient, housing;
    private final LongSupplier wall, elapsed;
    private boolean gearVisible = true;

    public TourbillonClusterView(Context context, SkinSettings settings, SpeedDisplayMode mode) {
        this(context, settings, mode, true, System::currentTimeMillis, SystemClock::elapsedRealtime);
    }

    TourbillonClusterView(Context context, SkinSettings settings, SpeedDisplayMode mode,
            boolean includeMap, LongSupplier wall, LongSupplier elapsed) {
        super(context);
        this.wall = wall;
        this.elapsed = elapsed;
        SkinSettings normalized = SkinRegistry.normalizeSettings(SkinRegistry.TOURBILLON, settings);
        visible = Readout.visibleIn(normalized);
        ink = new TourbillonInk(context, ReflectionSettings.intensity(normalized));
        data = DialReadings.forCounters(mode);
        gradient = includeMap ? ink.bitmap("map_black_gradient") : null;
        housing = ink.bitmap("housing");
        dials = new TourbillonDials(ink, data, visible);
        counters = new TourbillonCounters(ink, data, visible);
        wifi = new WifiIndicator(context);
        setBackgroundColor(Color.TRANSPARENT);
        setLayerType(LAYER_TYPE_HARDWARE, null);
        setContentDescription(context.getString(R.string.label_tourbillon_content_description));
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
        float road = level(data.road / 220), light = (float) Math.sqrt(road);
        if (gradient != null) c.drawBitmap(gradient, 0, 0, null);
        c.drawBitmap(housing, 0, 0, null);
        dials.main(c, false, road);
        dials.main(c, true, road);
        if (visible.contains(Readout.FUEL)) dials.corner(c, false, light);
        if (visible.contains(Readout.COOLANT)) dials.corner(c, true, light);
        if (visible.contains(Readout.CLOCK)) dials.clock(c, clock.getTimeText(), wallTime, light);
        if (visible.contains(Readout.WIFI)) {
            int wifiSave = c.save();
            c.translate(806, 63);
            c.scale(.7f, .7f);
            wifi.draw(c, signal, 0, 0, now);
            c.restoreToCount(wifiSave);
        }
        if (gearVisible) ink.text(c, data.gear, 1000, 63, 44, 34, ink.ratio, PAPER);
        moving |= counters.draw(c, now, light, clock.getDateText());
        dials.wheels(c, light);
        if (visible.contains(Readout.STEERING)) dials.steering(c);
        c.restoreToCount(save);
        if (moving && isAttachedToWindow() && isShown()) postInvalidateOnAnimation();
    }
}
