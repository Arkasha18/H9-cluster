package net.adminrunet.h9cluster.skins.axial;

import static net.adminrunet.h9cluster.skins.axial.AxialDrive.Axis;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.adminrunet.h9cluster.ClusterState;
import net.adminrunet.h9cluster.GearSelector;

import org.junit.Test;

public class AxialDriveTest {
    private static final float EPS = .0001f;
    private static final float NA = Float.NaN;

    private static ClusterState sample(int rpm, float left, float right, float bar,
            float steering, String selector, float instant) {
        int road = (int) Math.max(0, left);
        return new ClusterState(road, rpm, road > 0 ? 3 : 0, selector, 92, 82f,
                47, 418, 28642.25, 42.8f, 169.1f, bar, 2.38f, 2.43f, 2.4f,
                instant, 14.8f, 14.8f, 13.8f, -8.5f, steering, left, right, 0, NA, 187,
                60_000, 60_000, 60_000, 60_000, 60_000, "SPORT");
    }

    private static ClusterState stopped(float bar, float steering) {
        return sample(0, 0, 0, bar, steering, GearSelector.PARK, 0);
    }

    @Test public void wheelShaftUsesIndividualSensorsEvenWhenEngineIsOff() {
        AxialDrive d = new AxialDrive();
        d.accept(sample(0, 60, 30, 2.4f, 0, GearSelector.DRIVE, 0));
        assertTrue(d.advance(.1f, true));
        assertEquals(.282f, d.phase(Axis.FL), EPS);
        assertEquals(.141f, d.phase(Axis.FR), EPS);
        assertEquals(0, d.phase(Axis.RL), EPS);
        assertEquals(0, d.phase(Axis.RR), EPS);
        assertEquals(.126f, d.phase(Axis.HUB), EPS);
        assertEquals(d.phase(Axis.HUB), d.phase(Axis.THRUST), EPS);
        assertEquals(0, d.phase(Axis.TORQUE), EPS);
        d.accept(sample(4000, 0, 0, 2.4f, 0, GearSelector.PARK, 1));
        d.advance(.1f, true);
        assertEquals(.126f, d.phase(Axis.HUB), EPS);
        assertTrue(d.phase(Axis.TORQUE) > 0);
    }

    @Test public void parkedPressureChangeLoadsOnlyItsShoeAndThrustBearingThenSettles() {
        AxialDrive d = new AxialDrive();
        d.accept(stopped(2.35f, 0));
        assertFalse(d.advance(.1f, true));
        d.accept(stopped(1.85f, 0));
        assertTrue(d.advance(.05f, true));
        assertTrue(d.shoe(0) > 1.85f && d.shoe(0) < 2.35f);
        assertTrue(d.phase(Axis.THRUST) > 0);
        assertTrue(d.phase(Axis.FL) > 0);
        assertEquals(0, d.phase(Axis.FR), EPS);
        assertEquals(0, d.phase(Axis.HUB), EPS);
        for (int i = 0; i < 36; i++) d.advance(.05f, true);
        assertFalse(d.advance(.1f, true));
        assertEquals(1.85f, d.shoe(0), EPS);
        float finalPhase = d.phase(Axis.THRUST);
        d.accept(stopped(NA, 0));
        assertFalse(d.advance(.1f, true));
        assertTrue(Float.isNaN(d.shoe(0)));
        assertEquals(finalPhase, d.phase(Axis.THRUST), EPS);
    }

    @Test public void steeringTurnsBothWaysAndAConstantAngleDoesNotFreewheel() {
        AxialDrive d = new AxialDrive();
        d.accept(stopped(2, 0));
        d.accept(stopped(2, 20));
        for (int i = 0; i < 24; i++) d.advance(.1f, true);
        assertFalse(d.advance(.05f, true));
        assertEquals(.7f, d.phase(Axis.STEERING), EPS);
        d.accept(stopped(2, -10));
        d.advance(.06f, true);
        assertTrue(d.phase(Axis.STEERING) < .7f);
        for (int i = 0; i < 24; i++) d.advance(.1f, true);
        assertEquals(AxialDrive.CYCLE - .35f, d.phase(Axis.STEERING), EPS);
    }

    @Test public void staleOilAndMissingFlowStopOnlyTheirOwnGears() {
        AxialDrive d = new AxialDrive();
        d.accept(sample(2400, 40, 35, 2.35f, 0, GearSelector.DRIVE, 12));
        d.advance(.1f, true);
        float oil = d.phase(Axis.OIL), pump = d.phase(Axis.INSTANT), avg = d.phase(Axis.AVERAGE);
        assertTrue(oil > 0 && pump > 0 && avg > 0);
        d.accept(sample(2400, 40, 35, 2.35f, 0, GearSelector.DRIVE, NA));
        d.advance(.1f, false);
        assertEquals(oil, d.phase(Axis.OIL), EPS);
        assertEquals(pump, d.phase(Axis.INSTANT), EPS);
        assertTrue(d.phase(Axis.AVERAGE) > avg);
    }

    @Test public void clockDoesNotDependOnEngineAndReverseDoesNotReverseTheOdometer() {
        AxialDrive d = new AxialDrive();
        d.clock(16_500);
        assertEquals(.25f, d.phase(Axis.CLOCK), EPS);
        d.accept(sample(1800, 23, 24, 2.4f, 0, GearSelector.REVERSE, 10));
        d.advance(.1f, true);
        assertTrue(d.phase(Axis.HUB) > 7);
        assertTrue(d.phase(Axis.GEAR) > 7);
        assertTrue(d.phase(Axis.ODO) > 0 && d.phase(Axis.ODO) < 1);
    }
}
