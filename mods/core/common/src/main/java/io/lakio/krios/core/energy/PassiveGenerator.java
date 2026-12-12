package io.lakio.krios.core.energy;

import net.minecraft.nbt.CompoundTag;

/**
 * A reserve that refills with the game time, settled only when it is read
 * or drawn from: its owner never ticks and costs nothing idle (ADR-027).
 * The KOIOS core's miniature generator (ADR-053).
 */
public final class PassiveGenerator {

    private static final long NEVER = -1;

    private final int ratePerTick;
    private final int capacity;
    private int stored;
    /** The game time {@link #stored} was settled at; saved, so the time spent unloaded counts, up to the capacity. */
    private long settledAt = NEVER;

    public PassiveGenerator(int ratePerTick, int capacity) {
        this.ratePerTick = ratePerTick;
        this.capacity = capacity;
    }

    /** The reserve at {@code gameTime}. */
    public int stored(long gameTime) {
        settle(gameTime);
        return stored;
    }

    /** Takes up to {@code max} from the reserve at {@code gameTime}, returns what was taken. */
    public int extract(int max, long gameTime) {
        settle(gameTime);
        int taken = Math.max(0, Math.min(max, stored));
        stored -= taken;
        return taken;
    }

    public int capacity() {
        return capacity;
    }

    public int ratePerTick() {
        return ratePerTick;
    }

    /** A game time before the last one (a world whose clock was set back) gains nothing and restarts the count. */
    private void settle(long gameTime) {
        if (settledAt != NEVER && gameTime > settledAt) {
            long gained = (gameTime - settledAt) * ratePerTick;
            stored = (int) Math.min(capacity, stored + gained);
        }
        settledAt = gameTime;
    }

    public void save(CompoundTag tag) {
        tag.putInt("Reserve", stored);
        tag.putLong("ReserveAt", settledAt);
    }

    /** A save from before the generator has neither key: an empty reserve, counted from its first read. */
    public void load(CompoundTag tag) {
        stored = Math.max(0, Math.min(capacity, tag.getInt("Reserve")));
        settledAt = tag.contains("ReserveAt") ? tag.getLong("ReserveAt") : NEVER;
    }
}
