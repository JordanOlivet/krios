package io.lakio.krios.core.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TickRateTest {

    @Test
    void aTicksAmountsAddUp() {
        TickRate rate = new TickRate();
        assertEquals(0, rate.perTick(10), "nothing received yet");
        rate.add(10, 30);
        rate.add(10, 12);
        assertEquals(42, rate.perTick(10));
    }

    @Test
    void theTickBeforeStillCountsUntilThisOneReceives() {
        TickRate rate = new TickRate();
        rate.add(10, 30);
        assertEquals(30, rate.perTick(11), "read before this tick's energy came");
        rate.add(11, 8);
        assertEquals(8, rate.perTick(11), "a new tick starts its own sum");
    }

    @Test
    void aWholeTickWithNothingReadsZero() {
        TickRate rate = new TickRate();
        rate.add(10, 30);
        assertEquals(0, rate.perTick(12));
    }
}
