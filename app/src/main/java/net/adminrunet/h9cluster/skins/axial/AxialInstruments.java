package net.adminrunet.h9cluster.skins.axial;

import net.adminrunet.h9cluster.ClusterState;
import net.adminrunet.h9cluster.GearSelector;
import net.adminrunet.h9cluster.R;
import net.adminrunet.h9cluster.RpmReadoutStabilizer;
import net.adminrunet.h9cluster.TransmissionTemperatureAlert;
import net.adminrunet.h9cluster.skins.RpmDisplayMode;
import net.adminrunet.h9cluster.skins.SpeedDisplayMode;

import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** UI thread only. Vehicle values arrive exclusively through the existing renderer contract. */
final class AxialInstruments {
    static final String DASH = "—";
    private final SpeedDisplayMode speedMode;
    private final DecimalFormat one = decimal("0.0");
    private final DecimalFormat two = decimal("0.00");
    private final DecimalFormat outsideFormat = decimal("+0.0;-0.0");
    private final DecimalFormat km = decimal("#,##0.0");
    private final DecimalFormat total = decimal("#,##0");
    private final TransmissionTemperatureAlert alert = new TransmissionTemperatureAlert();
    private RpmReadoutStabilizer stabilizer = new RpmReadoutStabilizer();
    private ClusterState source;
    private long lastTime = -1;
    private int displayedRpm = -1;
    RpmDisplayMode rpmMode = RpmDisplayMode.FULL;
    private String oilWhenFresh = DASH;
    final AxialDrive drive = new AxialDrive();

    String speed = DASH, rpm = DASH, gear = "", fuel = DASH, range = DASH;
    String water = DASH, oil = DASH, outside = DASH, instant = DASH, average = DASH;
    String odometer = DASH, day = DASH, trip = DASH, volts = DASH, steering = DASH, torque = DASH;
    int consumptionUnit;
    final String[] pressures = {DASH, DASH, DASH, DASH};
    final String[] wheels = {DASH, DASH, DASH, DASH};
    float kph = Float.NaN, revs = Float.NaN, tank = Float.NaN, cooling = Float.NaN;
    float leftPhase, rightPhase, torqueLevel;
    boolean reserve, lowVoltage, hotCoolant;
    int angle;
    TransmissionTemperatureAlert.Level oilAlert = TransmissionTemperatureAlert.Level.NORMAL;

    AxialInstruments(SpeedDisplayMode mode) {
        speedMode = mode == null ? SpeedDisplayMode.REAL : mode;
    }

    private static DecimalFormat decimal(String pattern) {
        DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance(Locale.US);
        symbols.setGroupingSeparator(' ');
        DecimalFormat result = new DecimalFormat(pattern, symbols);
        result.setRoundingMode(RoundingMode.HALF_UP);
        return result;
    }

    private static boolean valid(double n) {
        return Double.isFinite(n) && n >= 0;
    }

    private static String value(DecimalFormat fmt, double n) {
        return valid(n) ? fmt.format(n) : DASH;
    }

    private void wheel(int i, float pressure, float velocity) {
        pressures[i] = value(two, pressure);
        wheels[i] = value(one, velocity);
    }

    void accept(ClusterState s, long now) {
        source = s;
        kph = s.speedKph < 0 ? Float.NaN : Math.round(speedMode.indicatedKph(s.speedKph));
        speed = valid(kph) ? Integer.toString((int) kph) : DASH;
        gear = GearSelector.DRIVE.equals(s.gearSelector) ? GearSelector.ratio(s.currentGear) : "";
        // Fuel capacity projection happens upstream in PreviewActivity.
        fuel = valid(s.fuelLiters) ? Integer.toString(Math.round(s.fuelLiters)) : DASH;
        tank = valid(s.fuelLiters) && s.fuelTankCapacityLiters > 0
                ? s.fuelLiters / s.fuelTankCapacityLiters : Float.NaN;
        reserve = valid(s.fuelLiters) && s.fuelLiters < 10;
        range = s.rangeKm >= 0 ? Integer.toString(s.rangeKm) : DASH;
        boolean known = s.coolantC >= -40 && s.coolantC <= 150;
        water = known ? Integer.toString(s.coolantC) : DASH;
        cooling = known ? (s.coolantC - 40) / 90f : Float.NaN;
        hotCoolant = known && s.coolantC >= 115;
        oilWhenFresh = Float.isFinite(s.transmissionTemperatureC)
                ? Integer.toString(Math.round(s.transmissionTemperatureC)) : DASH;
        outside = Float.isFinite(s.outsideTemperatureC) ? outsideFormat.format(s.outsideTemperatureC) : DASH;
        instant = s.speedKph < 0 ? DASH : value(one, s.instantFuelConsumption);
        consumptionUnit = s.speedKph < 0 ? 0
                : s.speedKph <= 1 ? R.string.unit_l_per_hour : R.string.unit_l_per_100km;
        average = value(one, s.consumptionLitersPer100Km);
        odometer = value(total, s.odometerKm);
        day = value(km, s.dayKm);
        trip = value(km, s.tripKm);
        volts = value(one, s.voltage);
        lowVoltage = valid(s.voltage) && s.voltage < 12;
        angle = Float.isFinite(s.steeringAngleDeg) ? Math.round(s.steeringAngleDeg) : 0;
        steering = Float.isFinite(s.steeringAngleDeg) ? (angle > 0 ? "+" : "") + angle + "°" : DASH;
        boolean hasTorque = Float.isFinite(s.engineFlywheelTorque);
        torque = hasTorque ? Integer.toString(Math.round(s.engineFlywheelTorque)) : DASH;
        torqueLevel = hasTorque ? Math.min(1, Math.abs(s.engineFlywheelTorque) / 500f) : 0;
        wheel(0, s.tyreFrontLeftBar, s.wheelFrontLeftKph);
        wheel(1, s.tyreFrontRightBar, s.wheelFrontRightKph);
        wheel(2, s.tyreRearLeftBar, s.wheelRearLeftKph);
        wheel(3, s.tyreRearRightBar, s.wheelRearRightKph);
        drive.accept(s);
        tick(now);
    }

    // Only the frequency of the decorative blade pattern is reduced to avoid strobing.
    // The needles and the numbers retain the original vehicle units.
    boolean tick(long now) {
        if (source == null) return false;
        long age = now - source.transmissionTemperatureUpdatedAtMs;
        boolean fresh = source.transmissionTemperatureUpdatedAtMs > 0 && age >= 0
                && age <= 15_000 && Float.isFinite(source.transmissionTemperatureC);
        oil = fresh ? oilWhenFresh : DASH;
        oilAlert = alert.update(source.transmissionTemperatureC, fresh);

        float dt = lastTime < 0 || lastTime > now ? 0f : Math.min(100L, now - lastTime) * .001f;
        lastTime = now;
        boolean moving = drive.advance(dt, fresh);
        if (kph > 0) {
            leftPhase = (leftPhase + (.16f + .012f * Math.min(kph, 240)) * dt) % 4;
            moving = true;
        }
        if (source.rpm < 0) {
            if (displayedRpm >= 0) stabilizer = new RpmReadoutStabilizer();
            revs = Float.NaN;
            displayedRpm = -1;
            rpm = DASH;
            return moving;
        }
        int target = Math.min(8000, source.rpm);
        if (!Float.isFinite(revs)) revs = target;
        float tau = target < revs - 350 ? .10f : .14f;
        revs += (target - revs) * (1f - (float) Math.exp(-dt / tau));
        if (Math.abs(revs - target) < 1f) revs = target;
        int next = stabilizer.update(revs, now);
        if (next != displayedRpm) {
            displayedRpm = next;
            rpm = rpmMode.digits(next);
        }
        if (revs > 0) {
            rightPhase = (rightPhase + (.18f + revs * .00047f) * dt) % 4;
            moving = true;
        }
        return moving || revs != target || stabilizer.needsUpdate(revs);
    }

    void setRpmMode(RpmDisplayMode mode) {
        rpmMode = mode;
        rpm = mode.digits(displayedRpm);
    }
}
