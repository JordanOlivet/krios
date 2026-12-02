package io.lakio.krios.industry;

/**
 * Industry's balance knobs: per-operation data XP and energy, machine
 * pacing, module unlock rungs and effects. The progression curve, the
 * diversity window and the difficulty multipliers live in core's
 * {@code KoiosBalance} (ADR-018); energy costs and XP still go through its
 * {@code scaled*} helpers. Values are placeholders-by-default; rebalancing
 * them is expected.
 */
public final class IndustryBalance {

    /** Base data XP per completed grinding operation. */
    public static final int GRIND_BASE_XP = 10;
    /** Base data XP per completed smelting operation (plasma forge). */
    public static final int SMELT_BASE_XP = 6;
    /** Base data XP per reactor burn cycle (per fuel item consumed). */
    public static final int BURN_BASE_XP = 2;

    /**
     * Self-sufficient processes teach KOIOS less (machine roadmap
     * 2026-10-06): one permille constant per machine class, calibrated
     * during the survival playthrough. Farms: a fifth of a grind.
     */
    public static final int FARM_XP_PERMILLE = 200;
    /** Base data XP per crop harvested by a Chrono Farmer. */
    public static final int HARVEST_BASE_XP = GRIND_BASE_XP * FARM_XP_PERMILLE / 1000;

    // Chrono Farmer energy, per action (placeholders until the numbers
    // pass; sized on park ratios then, per the energy-scale method).
    public static final int HARVEST_ENERGY = 60;
    public static final int PLANT_ENERGY = 20;
    public static final int TILL_ENERGY = 20;
    /** Topping one farmland block back up to full moisture. */
    public static final int HYDRATE_ENERGY = 5;

    /** Forester class: a whole tree teaches half a grind (placeholder). */
    public static final int FORESTER_XP_PERMILLE = 500;
    /** Base data XP per tree felled by a Cyclic Forester. */
    public static final int FELL_BASE_XP = GRIND_BASE_XP * FORESTER_XP_PERMILLE / 1000;
    // Cyclic Forester energy, per block cut (placeholders, numbers pass).
    public static final int LOG_CUT_ENERGY = 30;
    public static final int LEAF_CUT_ENERGY = 5;
    /**
     * Felling cuts one Y layer per wake (user call after play), one wake
     * every N ticks, divided by the effective-tier speed factor: a big oak
     * of ~15 layers falls in ~3 s at t1, visibly shrinking from the top.
     */
    public static final int FELL_LAYER_DELAY_TICKS = 4;
    /** Base data XP per birth in a Breeding Pod (farm class permille). */
    public static final int BREED_BASE_XP = GRIND_BASE_XP * FARM_XP_PERMILLE / 1000;
    /** Breeding Pod energy per birth (placeholder, numbers pass). */
    public static final int BREED_ENERGY = 100;
    /** Speed modules: energy per animal per accelerated second (placeholder). */
    public static final int ANIMAL_ACCEL_ENERGY_PER_SECOND = 2;
    /** Base data XP per Harvest Pod operation (farm class permille). */
    public static final int CREATURE_HARVEST_BASE_XP = GRIND_BASE_XP * FARM_XP_PERMILLE / 1000;
    // Harvest Pod energy (placeholders, numbers pass).
    public static final int SHEAR_ENERGY = 50;
    public static final int MILK_ENERGY = 50;
    public static final int PICKUP_ENERGY_PER_ITEM = 10;
    /** Base data XP per Phase Death Field kill (farm class permille). */
    public static final int KILL_BASE_XP = GRIND_BASE_XP * FARM_XP_PERMILLE / 1000;
    /** Phase Death Field damage per hit at tier 1, doubled per tier. */
    public static final int FIELD_BASE_DAMAGE = 4;
    /** Phase Death Field energy per damage point dealt (placeholder). */
    public static final int FIELD_ENERGY_PER_DAMAGE = 10;
    /** Phase Death Field hit cadence before Speed modules. */
    public static final int FIELD_HIT_INTERVAL_TICKS = 20;
    /** Base data XP per Bio Synthesizer spawn (farm class permille). */
    public static final int SPAWN_BASE_XP = GRIND_BASE_XP * FARM_XP_PERMILLE / 1000;
    /** Bio Synthesizer energy per maximum health point of the spawned mob (placeholder). */
    public static final int SYNTH_ENERGY_PER_HEALTH = 50;
    /** Bio Synthesizer cycle before Speed modules. */
    public static final int SYNTH_CYCLE_TICKS = 200;

    /** Lure class: a catch teaches under a third of a grind (placeholder). */
    public static final int LURE_XP_PERMILLE = 300;
    /** Base data XP per catch of a Quantum Lure. */
    public static final int CATCH_BASE_XP = GRIND_BASE_XP * LURE_XP_PERMILLE / 1000;
    /** Quantum Lure energy per catch (placeholder, numbers pass). */
    public static final int CATCH_ENERGY = 200;
    /**
     * Vanilla fishing wait (FishingHook): 100-600 ticks until a bite, then
     * 20-80 until the hook. A Lure module point takes off what one level of
     * the enchantment does (5 s); the floor guards the far end of the
     * points model.
     */
    public static final int FISH_LURED_MIN_TICKS = 100;
    public static final int FISH_LURED_MAX_TICKS = 600;
    public static final int FISH_HOOKED_MIN_TICKS = 20;
    public static final int FISH_HOOKED_MAX_TICKS = 80;
    public static final int LURE_TICKS_PER_POINT = 100;
    public static final int FISH_MIN_WAIT_TICKS = 20;

    // Quantum Mining Rig (ADR-040), placeholders to tune in play.
    /** Base data XP per KOIOS operation of the Rig (farm class permille). */
    public static final int MINE_BASE_XP = GRIND_BASE_XP * FARM_XP_PERMILLE / 1000;
    /** One KOIOS operation per this many blocks of the same kind. */
    public static final int MINE_BLOCKS_PER_OPERATION = 64;
    /** Energy of a mined block: a base, plus a share per point of hardness. */
    public static final int MINE_ENERGY_BASE = 10;
    public static final int MINE_ENERGY_PER_HARDNESS = 20;
    /** Removing one fluid source (the "remove fluids" option). */
    public static final int FLUID_REMOVE_ENERGY = 10;
    /**
     * Time units of one Rig action: a mined block costs all of them, a
     * skipped cell (a protected block, a fluid left alone, later the rock a
     * filter leaves) one, so a skipped cell takes 1/16 of a mined block's
     * time. Air costs none (user, first play test: there is nothing in it
     * to sort), so every start can sweep the zone again from the top.
     */
    public static final int MINE_TIME_UNITS = 16;
    public static final int SKIP_TIME_UNITS = 1;
    /**
     * Cells a Rig reads per wake at most, whatever their cost in time: the
     * server's guard once air is free. A chunk section of air is one read.
     */
    public static final int RIG_MAX_READS_PER_WAKE = 8192;
    /**
     * Longest side of a Rig's zone, the same at every tier (ADR-040); the
     * server config takes it over with the protection work (PR 4).
     */
    public static final int RIG_MAX_SIDE = 256;
    /** Blocks the filter's list of brought-in blocks holds at most (user: a wide cap, 2026-12-01). */
    public static final int RIG_MAX_SAMPLES = 100;

    /** Energy of one mined block of this hardness (before Efficiency and the config). */
    public static int mineEnergy(float hardness) {
        return MINE_ENERGY_BASE + Math.round(Math.max(0F, hardness) * MINE_ENERGY_PER_HARDNESS);
    }

    /**
     * Rig time units one wake may spend: the zone budget (actions per wake,
     * effective tier included) in mined blocks, times Speed's pace,
     * (2 + points) / 2 — four Speed II at tier 2 make 80 blocks a second.
     */
    public static int rigWakeUnits(int budget, int speedPoints) {
        return budget * MINE_TIME_UNITS * (2 + speedPoints) / 2;
    }

    /** One extra random tick forced on a growing crop (Speed modules). */
    public static final int GROWTH_TICK_ENERGY = 15;

    /**
     * Zone machine pacing (ADR-022): a wake that acted comes back after
     * ACTIVE ticks, a full pass with nothing to do backs off to IDLE. Each
     * wake performs at most ACTIONS_BASE x effective-tier speed factor
     * actions, so a ripe field is swept visibly instead of in one tick.
     */
    public static final int ZONE_ACTIVE_DELAY_TICKS = 10;
    public static final int ZONE_IDLE_DELAY_TICKS = 100;
    /**
     * Between work wakes, a non-empty output buffer is pushed every N
     * ticks while items keep leaving (a hopper moves one item per 8 ticks;
     * we move whole stacks).
     */
    public static final int ZONE_PUSH_DELAY_TICKS = 10;
    /** Live terminal data cadence while a player watches (census, ADR-027). */
    public static final int VIEW_REFRESH_TICKS = 20;
    public static final int ZONE_ACTIONS_BASE = 4;
    /** Forced growth ticks per wake are capped (no burst after a long gap). */
    public static final int ZONE_MAX_GROWTH_TICKS_PER_WAKE = 64;

    public static final int SPEED_UNLOCK_LEVEL = 2;
    public static final int EFFICIENCY_UNLOCK_LEVEL = 3;
    public static final int YIELD_UNLOCK_LEVEL = 4;
    // Tier 2 ladder (design 2026-10-01): N6 = Speed II + the energy
    // module (user call), N7 = Efficiency II, N8 = Yield II (capstone).
    public static final int SPEED2_UNLOCK_LEVEL = 6;
    public static final int ENERGY_UNLOCK_LEVEL = 6;
    public static final int EFFICIENCY2_UNLOCK_LEVEL = 7;
    public static final int YIELD2_UNLOCK_LEVEL = 8;
    // Quantum Lure modules (ADR-024) mirror the axes they echo: Lure with
    // Speed, Luck with Yield, Mk II on the same rungs of the t2 ladder.
    public static final int LURE_UNLOCK_LEVEL = SPEED_UNLOCK_LEVEL;
    public static final int LUCK_UNLOCK_LEVEL = YIELD_UNLOCK_LEVEL;
    public static final int LURE2_UNLOCK_LEVEL = SPEED2_UNLOCK_LEVEL;
    public static final int LUCK2_UNLOCK_LEVEL = YIELD2_UNLOCK_LEVEL;
    // The Mining Rig's two modules (ADR-040): chunk loading at N7 for every
    // zone machine, Silk Touch at N8 with Yield II (it wins over Fortune).
    public static final int CHUNK_LOADING_UNLOCK_LEVEL = EFFICIENCY2_UNLOCK_LEVEL;
    public static final int SILK_TOUCH_UNLOCK_LEVEL = YIELD2_UNLOCK_LEVEL;
    /**
     * A chunk-loading machine found off the network keeps its chunks this
     * long before letting them go (ADR-042): its KOIOS core may load a few
     * ticks after it, and a chunk let go would never bring it back.
     */
    public static final int CHUNK_LOADING_OFFLINE_GRACE_TICKS = 200;

    /**
     * Efficiency multiplier per POINT total, permille: ~x0.8 per point
     * (points model 2026-10-01 — Mk I = 1 pt, Mk II = 2). Sized for the
     * t2 ceiling (4 slots x 2 pts); clamped above.
     */
    private static final int[] EFFICIENCY_PERMILLE =
            {1000, 800, 640, 512, 410, 328, 262, 210, 168};

    public static int efficiencyPermille(int points) {
        return EFFICIENCY_PERMILLE[Math.min(points, EFFICIENCY_PERMILLE.length - 1)];
    }

    /**
     * Vanilla parity while disconnected from a valid network (design):
     * furnace-grade operation time (a furnace smelt is 200 ticks), half the
     * connected recipe yield (x2 recipes fall back to 1:1, never below one
     * item), and modules inert.
     */
    public static final int DISCONNECTED_TIME_TICKS = 200;

    /**
     * Quarter-items one grinding operation produces (ADR-038, quarter
     * accumulator of ADR-006). Online: the recipe's count, +25% per counted
     * Yield point, and nothing from the tier. Offline: exactly half the
     * count — two lapis ores give 13 lapis, vanilla's average — and never
     * below one item, so a one-for-one recipe stays one for one.
     */
    public static int grindQuarters(int count, boolean online, int countedYieldPoints) {
        return online ? count * (4 + countedYieldPoints) : Math.max(4, count * 2);
    }

    /**
     * Items pulled from an adjacent passive container per scheduled wake
     * (~1.5 s, ADR-017), times the effective-tier speed factor — 8/16/32/64.
     * The only transport number: machine-to-machine batches are the
     * produced lot, uncapped (design 2026-10-01).
     */
    public static final int ITEM_PULL_BATCH_BASE = 8;

    private IndustryBalance() {
    }
}
