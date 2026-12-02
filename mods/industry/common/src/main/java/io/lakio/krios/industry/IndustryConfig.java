package io.lakio.krios.industry;

import io.lakio.krios.core.config.KriosConfig;

/**
 * Industry's settings in the per-world server config ({@link KriosConfig},
 * ADR-015), declared at mod init and editable with {@code /krios_core config}.
 */
public final class IndustryConfig {

    /** The longest side of a Mining Rig's zone, the same at every tier (ADR-040). */
    public static final KriosConfig.IntSetting RIG_MAX_SIDE =
            KriosConfig.registerInt("rig_max_side", IndustryBalance.RIG_MAX_SIDE, 16, 1024);

    /**
     * Whole mods whose blocks a Mining Rig never mines, by mod id (a block
     * tag cannot say "every block of a mod"); empty as shipped.
     */
    public static final KriosConfig.ListSetting RIG_PROTECTED_MODS = KriosConfig.registerList("rig_protected_mods");

    /**
     * Whether chunk-loading modules work on this server (ADR-042): 1 allows
     * them (the default), 0 makes them inert and lets every chunk they held go.
     */
    public static final KriosConfig.IntSetting ZONE_CHUNK_LOADING =
            KriosConfig.registerInt("zone_chunk_loading", 1, 0, 1);

    private IndustryConfig() {
    }

    /** Declares the settings (loads this class) before any world reads the file. */
    public static void init() {
    }
}
