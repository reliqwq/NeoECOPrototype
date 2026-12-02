package cn.dancingsnow.neoecoprototype.items;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The self-growing cell's hover text prints elapsed time in s/m/h/d, stepped at Minecraft's 20 ticks per
 * second. A wrong divisor here is silent - the tooltip still looks fine, it just lies about how long a cell
 * has been counting - so pin the boundaries rather than the implementation.
 */
final class TickFormatContractTest {

    @Test
    void tickFormatStepsAtTheMinecraftClockRate() {
        assertEquals("0s", SimplifySingularityCellItem.formatTicks(0L));
        assertEquals("19s", SimplifySingularityCellItem.formatTicks(394L));
        assertEquals("59s", SimplifySingularityCellItem.formatTicks(1199L));
        assertEquals("1m 0s", SimplifySingularityCellItem.formatTicks(1200L));
        assertEquals("2m 30s", SimplifySingularityCellItem.formatTicks(3000L));
        assertEquals("59m 59s", SimplifySingularityCellItem.formatTicks(71999L));
        assertEquals("1h 0m", SimplifySingularityCellItem.formatTicks(72000L));
        assertEquals("23h 59m", SimplifySingularityCellItem.formatTicks(1727999L));
        assertEquals("1d 0h", SimplifySingularityCellItem.formatTicks(1728000L));
    }
}
