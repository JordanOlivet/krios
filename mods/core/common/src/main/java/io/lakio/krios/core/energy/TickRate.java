package io.lakio.krios.core.energy;

/**
 * What came in during one tick, for a diagnostic that shows a measured
 * rate: the sum of the latest tick that received anything, as long as it
 * is this tick or the one before.
 */
public final class TickRate {

    private long tick = -1;
    private int sum;

    public void add(long gameTime, int amount) {
        if (gameTime != tick) {
            tick = gameTime;
            sum = 0;
        }
        sum += amount;
    }

    /** The rate as of {@code gameTime}; zero once a whole tick passed with nothing. */
    public int perTick(long gameTime) {
        return tick >= gameTime - 1 ? sum : 0;
    }
}
