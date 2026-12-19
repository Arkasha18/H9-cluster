package net.adminrunet.h9cluster.skins;

import static net.adminrunet.h9cluster.skins.RpmDisplayMode.FULL;
import static net.adminrunet.h9cluster.skins.RpmDisplayMode.THOUSANDS;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

public final class RpmDisplayModeTest {
    @Test
    public void formatsWithoutChangingSensorPrecisionInFullMode() {
        assertEquals("—", FULL.digits(-1));
        assertEquals("—", THOUSANDS.digits(-1));
        assertEquals("0", FULL.digits(0));
        assertEquals("0.0", THOUSANDS.digits(0));
        assertEquals("0.75", THOUSANDS.digits(750));
        assertEquals("1.0", THOUSANDS.digits(1000));
        assertEquals("1.2", THOUSANDS.digits(1200));
        assertEquals("1235", FULL.digits(1235));
        assertEquals("1.24", THOUSANDS.digits(1235));
        assertEquals("2.0", THOUSANDS.digits(1999));
        assertEquals("8.0", THOUSANDS.digits(8000));
        assertEquals("1000", FULL.scaleLabel(1000));
        assertEquals("1", THOUSANDS.scaleLabel(1000));
    }
}
