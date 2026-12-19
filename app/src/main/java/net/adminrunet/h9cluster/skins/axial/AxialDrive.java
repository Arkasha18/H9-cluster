package net.adminrunet.h9cluster.skins.axial;

import net.adminrunet.h9cluster.ClusterState;
import net.adminrunet.h9cluster.GearSelector;

/**
 * Independent mechanical reductions, in visible tooth pitches per second.
 * The rollers use measured flow or shaft speed. A change of reading also
 * displaces its cam, including when the vehicle is stationary.
 */
final class AxialDrive implements AxialInstruments.Motion {
    float leftPhase, rightPhase;

    @Override public boolean animate(float dt, boolean freshOil, float kph, float revs) {
        boolean moving = advance(dt, freshOil);
        if (kph > 0) {
            leftPhase = (leftPhase + (.16f + .012f * Math.min(kph, 240)) * dt) % 4;
        }
        if (revs > 0) {
            rightPhase = (rightPhase + (.18f + revs * .00047f) * dt) % 4;
        }
        return moving || kph > 0 || revs > 0;
    }

    enum Axis {
        FUEL, RANGE, COOLANT, OIL, AMBIENT, CLOCK, GEAR, INSTANT, AVERAGE,
        ODO, DAY, TRIP, VOLTAGE, STEERING, TORQUE, HUB, FL, FR, RL, RR, THRUST
    }

    static final Axis[] WHEELS = {Axis.FL, Axis.FR, Axis.RL, Axis.RR};
    static final int CYCLE = 8; // Eight teeth pass between two long reflections.
    private final Shaft[] shafts = new Shaft[Axis.values().length];
    private final float[] pressure = new float[4];
    private final float[] velocity = new float[4];
    private final float[] shoes = {Float.NaN, Float.NaN, Float.NaN, Float.NaN};

    AxialDrive() {
        for (int i = 0; i < shafts.length; i++) shafts[i] = new Shaft();
    }

    float phase(Axis axis) {
        return shafts[axis.ordinal()].teeth;
    }

    float shoe(int corner) {
        return shoes[corner];
    }

    void clock(long wallMillis) {
        // Counter-rotating clock pinions. One tooth every two seconds.
        shafts[Axis.CLOCK.ordinal()].teeth = Math.floorMod(wallMillis, 16_000L) / 2000f;
    }

    @Override public void accept(ClusterState s) {
        boolean reverse = GearSelector.REVERSE.equals(s.gearSelector);
        float direction = reverse ? -1 : 1;
        float speed = Math.min(240, Math.max(0, s.speedKph));
        float engine = s.engineState == ClusterState.ENGINE_STATE_STOPPED
                ? 0 : Math.min(8000, Math.max(0, s.rpm)) / 1000f;
        boolean drive = GearSelector.DRIVE.equals(s.gearSelector)
                || GearSelector.MANUAL.equals(s.gearSelector);
        int gear = reverse ? -1 : drive ? s.currentGear : 0;
        set(Axis.GEAR, gear, .93f, gear == 0 ? 0 : engine * direction * 1.7f / Math.abs(gear));

        // At rest the bus reports L/h. Once moving it reports L/100 km.
        boolean hasFlow = s.speedKph >= 0 && known(s.instantFuelConsumption);
        float flow = hasFlow ? s.instantFuelConsumption * (speed <= 1 ? 1f : speed / 100f) : 0;
        set(Axis.INSTANT, hasFlow ? flow : Double.NaN, .055f, (float) Math.sqrt(flow) * 1.18f);
        float average = s.consumptionLitersPer100Km;
        set(Axis.AVERAGE, positive(average), .18f, average * speed * .0025f);
        float fill = s.fuelTankCapacityLiters > 0 ? s.fuelLiters / s.fuelTankCapacityLiters
                : Float.NaN;
        set(Axis.FUEL, positive(fill), 4f, (float) Math.sqrt(flow) * (.36f + .36f * fill));
        set(Axis.RANGE, positive(s.rangeKm), .42f, s.rangeKm > 0 ? speed * .019f : 0);

        boolean coolant = s.coolantC >= -40 && s.coolantC <= 150;
        set(Axis.COOLANT, coolant ? s.coolantC : Double.NaN, .064f,
                engine * (.22f + Math.max(0, s.coolantC) * .006f));
        set(Axis.OIL, s.transmissionTemperatureC, .061f,
                engine * (.19f + Math.max(0, s.transmissionTemperatureC) * .005f));
        set(Axis.AMBIENT, s.outsideTemperatureC, 1.2f,
                speed * (.012f + .00019f * Math.abs(s.outsideTemperatureC)));

        // Each counter has its own carry, so a trip reset never turns the odometer.
        set(Axis.ODO, positive(s.odometerKm), .82f, speed * .013f);
        set(Axis.DAY, positive(s.dayKm), 2f, speed * .021f);
        set(Axis.TRIP, positive(s.tripKm), 2f, speed * .025f);
        set(Axis.VOLTAGE, positive(s.voltage), .65f, engine * s.voltage * .047f);
        // Steering is an absolute linkage. A held angle must not keep turning.
        set(Axis.STEERING, s.steeringAngleDeg, .035f, 0);
        set(Axis.TORQUE, s.engineFlywheelTorque, .009f, engine * s.engineFlywheelTorque * .0058f);

        pressure[0] = s.tyreFrontLeftBar;
        pressure[1] = s.tyreFrontRightBar;
        pressure[2] = s.tyreRearLeftBar;
        pressure[3] = s.tyreRearRightBar;
        velocity[0] = s.wheelFrontLeftKph;
        velocity[1] = s.wheelFrontRightKph;
        velocity[2] = s.wheelRearLeftKph;
        velocity[3] = s.wheelRearRightKph;
        int n = 0;
        float sum = 0;
        for (int i = 0; i < WHEELS.length; i++) {
            float v = velocity[i];
            if (known(v)) {
                sum += Math.min(v, 350);
                n++;
            }
            set(WHEELS[i], known(v) ? 0 : Double.NaN, 0, direction * v * .047f);
            if (!known(pressure[i])) shoes[i] = Float.NaN;
            else if (!Float.isFinite(shoes[i])) shoes[i] = pressure[i];
        }
        // Both outer bearings and the big pinion belong to the same axle.
        // Never infer wheel motion from the engine, including in Park.
        float axle = n == 0 ? Float.NaN : direction * sum / n * .042f;
        set(Axis.HUB, 0, 0, axle);
        set(Axis.THRUST, 0, 0, axle);
    }

    private static boolean known(double n) {
        return n >= 0 && Double.isFinite(n);
    }

    private static double positive(double n) {
        return known(n) ? n : Double.NaN;
    }

    private void set(Axis axis, double value, float ratio, float rate) {
        shafts[axis.ordinal()].set(value, ratio, rate);
    }

    boolean advance(float dt, boolean freshOil) {
        if (!freshOil) shafts[Axis.OIL.ordinal()].disconnect();
        boolean moving = false;
        for (int i = 0; i < shoes.length; i++) {
            if (!Float.isFinite(shoes[i]) || shoes[i] == pressure[i]) continue;
            float delta = pressure[i] - shoes[i];
            float offset = Math.abs(delta) < .0005f ? delta : delta * dt / (.11f + dt);
            shoes[i] += offset;
            // Each pressure shoe loads its own collar and the shared thrust race.
            shafts[WHEELS[i].ordinal()].travel(offset * 1.75f);
            shafts[Axis.THRUST.ordinal()].travel(offset * 1.25f);
            moving |= shoes[i] != pressure[i];
        }
        for (Shaft s : shafts) moving |= s.step(dt);
        return moving;
    }

    private static final class Shaft {
        private float teeth, drive, pending;
        private double previous = Double.NaN;

        void disconnect() {
            previous = Double.NaN;
            drive = pending = 0;
        }

        void set(double value, float ratio, float rate) {
            if (!Double.isFinite(value) || !Float.isFinite(rate)) {
                disconnect();
                return;
            }
            if (Double.isFinite(previous)) {
                pending = Math.max(-2, Math.min(2, pending + (float) (value - previous) * ratio));
            }
            previous = value;
            drive = rate;
        }

        void travel(float offset) {
            teeth = (teeth + offset) % CYCLE;
            if (teeth < 0) teeth += CYCLE;
        }

        boolean step(float dt) {
            if (drive == 0 && pending == 0) return false;
            if (dt == 0) return true;
            float cam = Math.abs(pending) < .001f ? pending : pending * dt / (.13f + dt);
            // Limit the visible tooth frequency to avoid wagon-wheel reversal.
            float limit = dt * 6.2f;
            float step = Math.max(-limit, Math.min(limit, drive * dt + cam));
            travel(step);
            pending -= cam;
            return drive != 0 || pending != 0;
        }
    }
}
