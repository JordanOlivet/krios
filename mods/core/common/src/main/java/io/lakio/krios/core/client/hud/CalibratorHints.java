package io.lakio.krios.core.client.hud;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * What the other Krios mods add to the Calibrator's hint on screen
 * (ADR-043): core knows the Calibrator's own actions, a mod knows what its
 * blocks have to say (a machine's zone). Registered at client init, which
 * NeoForge runs on a worker thread, hence the copy-on-write list; read on
 * the client thread while the Calibrator is held.
 */
public final class CalibratorHints {

    /**
     * One mod's lines. Called on the client thread when the tick or the block
     * aimed at changes: up to once a frame while the aim sweeps, so an answer
     * must be cheap.
     */
    public interface Source {

        /** A line about the network block aimed at, or null when there is nothing to say. */
        @Nullable
        Component aimed(Level level, BlockPos pos);

        /** A line for when no block is aimed at, or null. */
        @Nullable
        Component idle();
    }

    private static final List<Source> SOURCES = new CopyOnWriteArrayList<>();

    private CalibratorHints() {
    }

    public static void register(Source source) {
        SOURCES.add(source);
    }

    static List<Source> sources() {
        return SOURCES;
    }
}
