package net.adminrunet.h9cluster.skins.axial;

import net.adminrunet.h9cluster.ClusterState;

/** Full turns of the two rotors, independent of digit rounding, unit mode and selector. */
final class GraphiteMotion implements AxialInstruments.Motion {
    final Rotor road = new Rotor(14.32f);
    final Rotor engine = new Rotor(2.29f);

    @Override public void accept(ClusterState state) {
        // Use the physical signals. In particular P must not inhibit an engine blip.
        road.target(state.speedKph > 0
                ? 79 * -Math.expm1(-state.speedKph / 139.0) : 0);
        engine.target(state.rpm > 0
                ? 79 * -Math.expm1(-.0789 * Math.pow(state.rpm / 750.0, 1.52)) : 0);
    }

    @Override public boolean animate(float dt, boolean freshOil, float kph, float revs) {
        road.step(dt);
        engine.step(dt);
        return road.goal > 0 || engine.goal > 0;
    }

    static final class Rotor {
        float degrees, rpm;
        private float goal;
        private boolean initialized;

        Rotor(float degrees) {
            this.degrees = degrees;
        }

        void target(double velocity) {
            goal = (float) velocity;
            if (!initialized || goal == 0) rpm = goal;
            initialized = true;
        }

        void step(float dt) {
            if (dt <= 0 || goal == 0) return;
            // Integrate the exponential response exactly, even when the bus and the
            // display tick at different rates. One display rpm is six degrees/s.
            float tau = rpm < goal ? .132f : .28f;
            float change = (goal - rpm) * (float) -Math.expm1(-dt / tau);
            degrees = (degrees + 6f * (goal * dt - tau * change)) % 360f;
            rpm += change;
        }
    }
}
