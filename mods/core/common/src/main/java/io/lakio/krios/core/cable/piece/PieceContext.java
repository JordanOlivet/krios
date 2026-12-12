package io.lakio.krios.core.cable.piece;

import io.lakio.krios.core.network.Network;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Where a piece sits and what it may ask of its conduit (ADR-055). One per
 * occupied face; a piece receives it in each call rather than keeping it,
 * so a piece holds its own settings and nothing of the world.
 */
public interface PieceContext {

    Level level();

    /** The conduit carrying the piece. */
    BlockPos pos();

    /** The face the piece sits on: it faces the block it serves. */
    Direction face();

    /** The block the piece serves. */
    default BlockPos servedPos() {
        return pos().relative(face());
    }

    /** The conduit's network, or null client side and while it is not computed. */
    @Nullable
    Network network();

    /**
     * Draws up to {@code amount} of energy from the network's pool (ADR-053)
     * and returns what came; nothing on a network that is not valid.
     */
    int drawEnergy(int amount);

    /** The piece's settings changed: save them and show them to the players near. */
    void changed();

    /** Wakes the piece's device at the next tick (a piece that ticks only). */
    void alert();
}
