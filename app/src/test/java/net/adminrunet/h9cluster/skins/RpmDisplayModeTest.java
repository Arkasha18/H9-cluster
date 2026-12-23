package net.adminrunet.h9cluster.skins;

import static net.adminrunet.h9cluster.skins.RpmDisplayMode.FULL;
import static net.adminrunet.h9cluster.skins.RpmDisplayMode.THOUSANDS;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

public final class RpmDisplayModeTest {
    @Test
    public void thousandsTruncateToOneDecimalWithoutRoundingUp() {
        assertEquals("0.0", THOUSANDS.digits(0));
        assertEquals("0.7", THOUSANDS.digits(750));
        assertEquals("1.0", THOUSANDS.digits(1000));
        for (int rpm = 1200; rpm < 1300; rpm++) {
            assertEquals("rpm=" + rpm, "1.2", THOUSANDS.digits(rpm));
        }
        assertEquals("1.3", THOUSANDS.digits(1300));
        assertEquals("1.9", THOUSANDS.digits(1999));
        assertEquals("2.0", THOUSANDS.digits(2000));
        assertEquals("8.0", THOUSANDS.digits(8000));
    }

    @Test
    public void preservesFullPrecisionMissingValuesAndScaleLabels() {
        assertEquals("—", FULL.digits(-1));
        assertEquals("—", THOUSANDS.digits(-1));
        assertEquals("0", FULL.digits(0));
        assertEquals("1000", FULL.digits(1000));
        assertEquals("1230", FULL.digits(1230));
        assertEquals("1235", FULL.digits(1235));
        assertEquals("1000", FULL.scaleLabel(1000));
        assertEquals("1", THOUSANDS.scaleLabel(1000));
    }
}
