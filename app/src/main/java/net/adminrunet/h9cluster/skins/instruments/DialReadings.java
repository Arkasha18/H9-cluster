package net.adminrunet.h9cluster.skins.instruments;

import net.adminrunet.h9cluster.ClusterState;
import net.adminrunet.h9cluster.GearSelector;
import net.adminrunet.h9cluster.R;
import net.adminrunet.h9cluster.RpmReadoutStabilizer;
import net.adminrunet.h9cluster.TransmissionTemperatureAlert;
import net.adminrunet.h9cluster.skins.CoolantReadout;
import net.adminrunet.h9cluster.skins.RpmDisplayMode;
import net.adminrunet.h9cluster.skins.SpeedDisplayMode;

import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** UI-thread projection of the existing read-only vehicle snapshot. */
public final class DialReadings {
    public static final String DASH = "—";
    private final SpeedDisplayMode speedMode;
    private final TransmissionTemperatureAlert alert = new TransmissionTemperatureAlert();
    private final DecimalFormat one = decimal("0.0");
    private final DecimalFormat two = decimal("0.00");
    private final DecimalFormat signed = decimal("+0.0;-0.0");
    private final DecimalFormat total = decimal("#,##0");
    private final DecimalFormat partial = decimal("#,##0.0");
    private RpmReadoutStabilizer stabilizer = new RpmReadoutStabilizer();
    private long lastTime = -1;
    private int lastRpm = -1;
    private String freshOil = DASH;
    private float speedTarget, revTarget, fuelTarget, heatTarget;
    private float degrees = Float.NaN;
    public final float[] pressure = new float[4], velocity = new float[4];
    public final String[] pressures = new String[4], wheels = new String[4];
    public String speed, rpm = DASH, fuel, range, coolant, outside, oil, gear;
    public String odo, day, trip, instant, average, volts, steering, torque;
    public int consumptionUnit;
    public float road = Float.NaN, engine = Float.NaN, tank = Float.NaN, heat = Float.NaN;
    public ClusterState state;
    public RpmDisplayMode format = RpmDisplayMode.FULL;
    public TransmissionTemperatureAlert.Level oilLevel;

    public DialReadings(SpeedDisplayMode mode) {
        speedMode = mode == null ? SpeedDisplayMode.REAL : mode;
        // No reading is available before the first real snapshot.
        state = ClusterState.empty();
        speed = fuel = range = coolant = outside = oil = DASH;
        odo = day = trip = instant = average = volts = steering = torque = DASH;
        speedTarget = revTarget = fuelTarget = heatTarget = Float.NaN;
        gear = "";
        for (int i = 0; i < 4; i++) setWheel(i, Float.NaN, Float.NaN);
    }

    /** A mechanical register has no extra drum for a thousands separator. */
    public static DialReadings forCounters(SpeedDisplayMode mode) {
        DialReadings result = new DialReadings(mode);
        result.total.setGroupingUsed(false);
        result.partial.setGroupingUsed(false);
        return result;
    }

    private static DecimalFormat decimal(String pattern) {
        DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance(Locale.US);
        symbols.setGroupingSeparator(' ');
        DecimalFormat fmt = new DecimalFormat(pattern, symbols);
        fmt.setRoundingMode(RoundingMode.HALF_UP);
        return fmt;
    }

    public static boolean valid(double value) {
        return Double.isFinite(value) && value >= 0;
    }

    private static String text(DecimalFormat fmt, double value) {
        return valid(value) ? fmt.format(value) : DASH;
    }

    private void setWheel(int i, float bar, float kph) {
        pressure[i] = bar;
        velocity[i] = kph;
        pressures[i] = text(two, bar);
        wheels[i] = text(one, kph);
    }

    public void accept(ClusterState s, long now) {
        state = s;
        speedTarget = s.speedKph < 0 ? Float.NaN : speedMode.indicatedKph(s.speedKph);
        speed = valid(speedTarget) ? Integer.toString(Math.round(speedTarget)) : DASH;
        revTarget = s.rpm < 0 ? Float.NaN : Math.min(s.rpm, 8000);
        gear = GearSelector.DRIVE.equals(s.gearSelector) ? GearSelector.ratio(s.currentGear) : "";
        // The application projects litres onto the configured capacity before delivery.
        fuel = valid(s.fuelLiters) ? Integer.toString(Math.round(s.fuelLiters)) : DASH;
        fuelTarget = valid(s.fuelLiters) && s.fuelTankCapacityLiters > 0
                ? s.fuelLiters / s.fuelTankCapacityLiters : Float.NaN;
        range = s.rangeKm < 0 ? DASH : Integer.toString(s.rangeKm);
        coolant = CoolantReadout.digits(s.coolantC);
        heatTarget = CoolantReadout.scaleFraction(s.coolantC);
        outside = Float.isFinite(s.outsideTemperatureC) ? signed.format(s.outsideTemperatureC) : DASH;
        freshOil = Float.isFinite(s.transmissionTemperatureC)
                ? Integer.toString(Math.round(s.transmissionTemperatureC)) : DASH;
        // A speed correction must never change the consumption unit at idle.
        instant = s.speedKph < 0 ? DASH : text(one, s.instantFuelConsumption);
        consumptionUnit = s.speedKph < 0 ? 0
                : s.speedKph <= 1 ? R.string.unit_l_per_hour : R.string.unit_l_per_100km;
        average = text(one, s.consumptionLitersPer100Km);
        odo = text(total, s.odometerKm);
        day = text(partial, s.dayKm);
        trip = text(partial, s.tripKm);
        volts = text(one, s.voltage);
        int angle = Math.round(s.steeringAngleDeg);
        steering = Float.isFinite(s.steeringAngleDeg) ? (angle > 0 ? "+" : "") + angle + "°" : DASH;
        torque = Float.isFinite(s.engineFlywheelTorque)
                ? Integer.toString(Math.round(s.engineFlywheelTorque)) : DASH;
        setWheel(0, s.tyreFrontLeftBar, s.wheelFrontLeftKph);
        setWheel(1, s.tyreFrontRightBar, s.wheelFrontRightKph);
        setWheel(2, s.tyreRearLeftBar, s.wheelRearLeftKph);
        setWheel(3, s.tyreRearRightBar, s.wheelRearRightKph);
        tick(now);
    }

    public void rpmMode(boolean thousands) {
        format = RpmDisplayMode.fromThousands(thousands);
        rpm = format.digits(lastRpm);
    }

    public float angle() {
        return Float.isFinite(degrees) ? degrees : 0;
    }

    private static float follow(float current, float target, long dt, float tau, float epsilon) {
        if (!Float.isFinite(target) || !Float.isFinite(current) || dt > 1000) return target;
        float difference = (current - target) * (float) Math.exp(-dt / tau);
        return Math.abs(difference) <= epsilon ? target : target + difference;
    }

    private static boolean moving(float current, float target) {
        return Float.isFinite(target) && current != target;
    }

    /** Return false when settled. No free-running animation or simulated sensors. */
    public boolean tick(long now) {
        long dt = lastTime < 0 || now < lastTime ? 1001 : now - lastTime;
        lastTime = now;
        long stamp = state.transmissionTemperatureUpdatedAtMs;
        boolean oilValid = stamp > 0 && now >= stamp && now - stamp <= 15_000
                && Float.isFinite(state.transmissionTemperatureC);
        oil = oilValid ? freshOil : DASH;
        oilLevel = alert.update(state.transmissionTemperatureC, oilValid);
        road = follow(road, speedTarget, dt, 70, .04f);
        engine = follow(engine, revTarget, dt, revTarget < engine - 350 ? 95 : 125, .5f);
        tank = follow(tank, fuelTarget, dt, 210, .0005f);
        heat = follow(heat, heatTarget, dt, 190, .0005f);
        degrees = follow(degrees, state.steeringAngleDeg, dt, 70, .1f);
        boolean pending = false;
        if (Float.isFinite(engine)) {
            int updated = stabilizer.update(engine, now);
            if (lastRpm != updated) {
                lastRpm = updated;
                rpm = format.digits(updated);
            }
            pending = stabilizer.needsUpdate(engine);
        } else if (lastRpm >= 0) {
            stabilizer = new RpmReadoutStabilizer();
            lastRpm = -1;
            rpm = DASH;
        }
        return pending || moving(road, speedTarget) || moving(engine, revTarget)
                || moving(tank, fuelTarget) || moving(heat, heatTarget)
                || moving(degrees, state.steeringAngleDeg);
    }
}
