package io.lakio.krios.core.koios;

/**
 * The client-side clocks of the KOIOS head's animations (see
 * KoiosCoreRenderer): each is the game time its animation started at, set
 * when the core's block event arrives. Never saved, never synced.
 */
public final class KoiosHeadClock {

    private long bootStart;
    private long pulseStart;
    private long levelUpStart;
    private long tierUpStart;
    /** Batch size behind the running pulse (event param, min 1). */
    private int pulseOps = 1;

    /** Starts the animation of a core block event; false when the event is none of the head's. */
    boolean trigger(int id, int param, long now) {
        switch (id) {
            case KoiosCoreBlockEntity.EVENT_PULSE -> {
                pulseStart = now;
                pulseOps = Math.max(1, param);
                return true;
            }
            case KoiosCoreBlockEntity.EVENT_LEVEL_UP -> {
                levelUpStart = now;
                return true;
            }
            case KoiosCoreBlockEntity.EVENT_BOOT -> {
                bootStart = now;
                return true;
            }
            case KoiosCoreBlockEntity.EVENT_TIER_UP -> {
                tierUpStart = now;
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    public long bootStart() {
        return bootStart;
    }

    public int pulseOps() {
        return pulseOps;
    }

    public long pulseStart() {
        return pulseStart;
    }

    public long levelUpStart() {
        return levelUpStart;
    }

    public long tierUpStart() {
        return tierUpStart;
    }
}
