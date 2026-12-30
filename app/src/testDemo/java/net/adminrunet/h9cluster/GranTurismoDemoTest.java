package net.adminrunet.h9cluster;

import static org.junit.Assert.*;

import org.junit.Test;

public final class GranTurismoDemoTest {
    @Test public void sweepIsOptInAndLeavesTheDrivingTraceAlone() {
        DemoScenario base = new DemoScenario(), test = new DemoScenario();
        test.setLevelSweep(true);
        int min = 130, max = 40;
        float last = 80;
        for (long t = 0; t <= DemoScenario.CYCLE_MS; t += 50) {
            ClusterState expected = base.snapshot(t, t + 20_000);
            ClusterState s = test.snapshot(t, t + 20_000);
            assertEquals(expected.rpm, s.rpm);
            assertEquals(expected.speedKph, s.speedKph);
            assertEquals(Math.round(s.fuelLiters * 8.95f), s.rangeKm);
            assertTrue(Math.abs(s.fuelLiters - last) <= .71f);
            min = Math.min(min, s.coolantC);
            max = Math.max(max, s.coolantC);
            last = s.fuelLiters;
        }
        assertEquals(40, min);
        assertEquals(130, max);
        assertEquals(80, last, 0f);
        assertEquals(0, test.snapshot(9000, 20_000).fuelLiters, 0f);
        test.setLevelSweep(false);
        assertEquals(47, test.snapshot(9000, 20_000).fuelLiters, 0f);
        assertEquals(92, test.snapshot(9000, 20_000).coolantC);
    }
}
