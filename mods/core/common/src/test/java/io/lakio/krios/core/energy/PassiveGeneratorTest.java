package io.lakio.krios.core.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

class PassiveGeneratorTest {

    private static final int RATE = 4;
    private static final int CAPACITY = 100;

    @Test
    void theReserveStartsEmptyAndFillsWithTheGameTime() {
        PassiveGenerator generator = new PassiveGenerator(RATE, CAPACITY);
        assertEquals(0, generator.stored(1000), "nothing before its first read");
        assertEquals(40, generator.stored(1010));
    }

    @Test
    void theReserveStopsAtItsCapacity() {
        PassiveGenerator generator = new PassiveGenerator(RATE, CAPACITY);
        generator.stored(0);
        assertEquals(CAPACITY, generator.stored(1_000_000));
    }

    @Test
    void extractingTakesWhatIsThereAndTheRestRefills() {
        PassiveGenerator generator = new PassiveGenerator(RATE, CAPACITY);
        generator.stored(0);
        assertEquals(20, generator.extract(50, 5), "5 ticks made 20");
        assertEquals(0, generator.extract(50, 5), "nothing more in the same tick");
        assertEquals(8, generator.extract(8, 10), "5 more ticks made 20, 8 asked");
        assertEquals(12, generator.stored(10));
        assertEquals(0, generator.extract(-3, 10), "a negative request takes nothing");
    }

    @Test
    void aClockSetBackGainsNothingAndCountsAgainFromThere() {
        PassiveGenerator generator = new PassiveGenerator(RATE, CAPACITY);
        generator.stored(500);
        assertEquals(20, generator.stored(505));
        assertEquals(20, generator.stored(100), "the past makes no energy");
        assertEquals(28, generator.stored(102));
    }

    @Test
    void theSavedFormKeepsTheReserveAndItsTime() {
        PassiveGenerator generator = new PassiveGenerator(RATE, CAPACITY);
        generator.stored(0);
        generator.extract(5, 10);
        CompoundTag tag = new CompoundTag();
        generator.save(tag);

        PassiveGenerator loaded = new PassiveGenerator(RATE, CAPACITY);
        loaded.load(tag);
        assertEquals(55, loaded.stored(15), "35 saved at 10, and the 5 ticks spent unloaded count");
    }

    @Test
    void aSaveFromBeforeTheGeneratorLoadsEmptyAndCountsFromItsFirstRead() {
        PassiveGenerator loaded = new PassiveGenerator(RATE, CAPACITY);
        loaded.load(new CompoundTag());
        assertEquals(0, loaded.stored(90_000), "no energy for the time before the generator existed");
        assertEquals(8, loaded.stored(90_002));
    }

    @Test
    void aSavedReserveAboveTheCapacityIsCut() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Reserve", 5000);
        tag.putLong("ReserveAt", 0);
        PassiveGenerator loaded = new PassiveGenerator(RATE, CAPACITY);
        loaded.load(tag);
        assertEquals(CAPACITY, loaded.stored(0));
    }
}
