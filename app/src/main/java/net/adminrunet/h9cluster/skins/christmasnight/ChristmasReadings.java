package net.adminrunet.h9cluster.skins.christmasnight;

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

/** UI-thread projection of a vehicle snapshot. No polling, simulated readings or new data sources. */
final class ChristmasReadings {
    static final String DASH = "—";
    private static final long ATF_MAX_AGE_MS = 15_000L;

    private final SpeedDisplayMode speedMode;
    private final DecimalFormat decimal = formatter("0.0");
    private final DecimalFormat signed = formatter("+0.0;-0.0");
    private final DecimalFormat hundredths = formatter("0.00");
    private final DecimalFormat distance = formatter("#,##0.0");
    private final DecimalFormat odometer = formatter("#,##0");
    private final TransmissionTemperatureAlert atf = new TransmissionTemperatureAlert();
    private RpmReadoutStabilizer stabilizer = new RpmReadoutStabilizer();
    private ClusterState source;
    private long lastFrame;
    private int rpmNumber = -1;
    RpmDisplayMode rpmMode = RpmDisplayMode.FULL;
    private String atfText = DASH;

    String speed = DASH, rpm = DASH, gear = "";
    String fuel = DASH, range = DASH, coolant = DASH, transmission = DASH, outside = DASH;
    String instant = DASH, average = DASH;
    int instantUnitRes;
    String odo = DASH, day = DASH, trip = DASH, battery = DASH, steering = DASH, torque = DASH;
    final String[] pressures = {DASH, DASH, DASH, DASH};
    final String[] wheels = {DASH, DASH, DASH, DASH};
    float indicatedKph = Float.NaN, animatedRpm = Float.NaN;
    float fuelFraction = Float.NaN, coolantFraction = Float.NaN;
    boolean reserve, hotCoolant, lowVoltage;
    int steeringDegrees;
    TransmissionTemperatureAlert.Level atfLevel = TransmissionTemperatureAlert.Level.NORMAL;

    ChristmasReadings(SpeedDisplayMode speedMode) {
        this.speedMode = speedMode == null ? SpeedDisplayMode.REAL : speedMode;
    }

    private static DecimalFormat formatter(String pattern) {
        DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance(Locale.US);
        symbols.setGroupingSeparator(' ');
        DecimalFormat format = new DecimalFormat(pattern, symbols);
        format.setRoundingMode(RoundingMode.HALF_UP);
        return format;
    }

    private static boolean valid(double value) {
        return Double.isFinite(value) && value >= 0;
    }

    private static String unsigned(DecimalFormat format, double value) {
        return valid(value) ? format.format(value) : DASH;
    }

    void accept(ClusterState s, long now) {
        source = s;
        indicatedKph = s.speedKph < 0 ? Float.NaN : Math.round(speedMode.indicatedKph(s.speedKph));
        speed = Float.isFinite(indicatedKph) ? Integer.toString((int) indicatedKph) : DASH;
        gear = GearSelector.DRIVE.equals(s.gearSelector) ? GearSelector.ratio(s.currentGear) : "";
        // PreviewActivity has already projected the selected tank capacity into liters.
        fuel = valid(s.fuelLiters) ? Integer.toString(Math.round(s.fuelLiters)) : DASH;
        fuelFraction = valid(s.fuelLiters) && s.fuelTankCapacityLiters > 0
                ? s.fuelLiters / s.fuelTankCapacityLiters : Float.NaN;
        reserve = valid(s.fuelLiters) && s.fuelLiters < 10;
        range = s.rangeKm >= 0 ? Integer.toString(s.rangeKm) : DASH;
        boolean validCoolant = s.coolantC >= -40 && s.coolantC <= 150;
        coolant = validCoolant ? Integer.toString(s.coolantC) : DASH;
        coolantFraction = validCoolant ? (s.coolantC - 40) / 90f : Float.NaN;
        hotCoolant = validCoolant && s.coolantC >= 115;
        atfText = Float.isFinite(s.transmissionTemperatureC)
                ? Integer.toString(Math.round(s.transmissionTemperatureC)) : DASH;
        outside = Float.isFinite(s.outsideTemperatureC) ? signed.format(s.outsideTemperatureC) : DASH;

        instant = s.speedKph < 0 ? DASH : unsigned(decimal, s.instantFuelConsumption);
        instantUnitRes = s.speedKph < 0 ? 0
                : s.speedKph <= 1 ? R.string.unit_l_per_hour : R.string.unit_l_per_100km;
        average = unsigned(decimal, s.consumptionLitersPer100Km);
        odo = unsigned(odometer, s.odometerKm);
        day = unsigned(distance, s.dayKm);
        trip = unsigned(distance, s.tripKm);
        battery = unsigned(decimal, s.voltage);
        lowVoltage = valid(s.voltage) && s.voltage < 12;
        steeringDegrees = Float.isFinite(s.steeringAngleDeg) ? Math.round(s.steeringAngleDeg) : 0;
        steering = Float.isFinite(s.steeringAngleDeg)
                ? (steeringDegrees > 0 ? "+" : "") + steeringDegrees + "°" : DASH;
        torque = Float.isFinite(s.engineFlywheelTorque)
                ? Integer.toString(Math.round(s.engineFlywheelTorque)) : DASH;
        pressures[0] = unsigned(hundredths, s.tyreFrontLeftBar);
        pressures[1] = unsigned(hundredths, s.tyreFrontRightBar);
        pressures[2] = unsigned(hundredths, s.tyreRearLeftBar);
        pressures[3] = unsigned(hundredths, s.tyreRearRightBar);
        wheels[0] = unsigned(decimal, s.wheelFrontLeftKph);
        wheels[1] = unsigned(decimal, s.wheelFrontRightKph);
        wheels[2] = unsigned(decimal, s.wheelRearLeftKph);
        wheels[3] = unsigned(decimal, s.wheelRearRightKph);
        advance(now);
    }

    /** Called even if bus updates pause, so a stale ATF cannot remain on screen. */
    boolean advance(long now) {
        if (source == null) return false;
        long stamp = source.transmissionTemperatureUpdatedAtMs;
        boolean fresh = stamp > 0 && stamp <= now && now - stamp <= ATF_MAX_AGE_MS
                && Float.isFinite(source.transmissionTemperatureC);
        transmission = fresh ? atfText : DASH;
        atfLevel = atf.update(source.transmissionTemperatureC, fresh);

        if (source.rpm < 0) {
            if (rpmNumber >= 0) stabilizer = new RpmReadoutStabilizer();
            animatedRpm = Float.NaN;
            rpmNumber = -1;
            rpm = DASH;
            return false;
        }
        int target = Math.min(8000, source.rpm);
        if (!Float.isFinite(animatedRpm) || now < lastFrame) {
            animatedRpm = target;
        } else {
            long dt = Math.min(100L, now - lastFrame);
            float tau = target < animatedRpm - 350 ? 100f : 140f;
            animatedRpm += (target - animatedRpm) * (1f - (float) Math.exp(-dt / tau));
            if (Math.abs(animatedRpm - target) < 1f) animatedRpm = target;
        }
        lastFrame = now;
        int next = stabilizer.update(animatedRpm, now);
        if (next != rpmNumber) {
            rpmNumber = next;
            rpm = rpmMode.digits(next);
        }
        return animatedRpm != target || stabilizer.needsUpdate(animatedRpm);
    }

    void setRpmMode(RpmDisplayMode mode) {
        rpmMode = mode;
        rpm = mode.digits(rpmNumber);
    }
}
