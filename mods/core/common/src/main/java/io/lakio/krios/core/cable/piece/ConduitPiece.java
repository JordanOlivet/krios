package io.lakio.krios.core.cable.piece;

import io.lakio.krios.core.tick.DeviceHandle;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import org.jetbrains.annotations.Nullable;

/**
 * One piece set on a face of a Neural Conduit (ADR-050, ADR-055): its
 * settings and its behaviour. A mod declares its kinds of piece as
 * {@link PieceType}s; Core carries them, saves them with the conduit and
 * routes the player's gestures to them. A piece knows nothing of the world
 * between calls: each one brings its {@link PieceContext}.
 */
public interface ConduitPiece {

    /** Writes the piece's settings, each time the conduit is saved or sent to the players near. */
    void save(CompoundTag tag, HolderLookup.Provider registries);

    /** Reads what {@link #save} wrote, into a piece fresh from the factory. */
    void load(CompoundTag tag, HolderLookup.Provider registries);

    /**
     * Its screen, opened by a right click on it; null when it has none.
     * Asked on both sides, so the client knows whether the click is taken:
     * build the provider, open nothing (the server opens it).
     */
    @Nullable
    default MenuProvider menu(PieceContext context) {
        return null;
    }

    /**
     * What the piece says of itself in one line (why it does nothing, what
     * it does): the Calibrator's hint shows it when it aims at the piece.
     * Read on the client, from the copy the conduit sends; null for nothing.
     */
    @Nullable
    default Component statusLine() {
        return null;
    }

    /** True when a right click with the Calibrator switches its mode; otherwise the click opens the diagnostic. */
    default boolean switchesMode() {
        return false;
    }

    /** The Calibrator's right click, server side, on a piece whose {@link #switchesMode()} is true. */
    default void switchMode(PieceContext context) {
    }

    /** True when the piece works on the device scheduler (ADR-027); read when it is set or loaded. */
    default boolean ticks() {
        return false;
    }

    /**
     * A visit of the piece's device, server side. It ends by telling the
     * handle when to come back: a cadence ({@code sleepFor}) or nothing
     * until an alert ({@code sleep}), so an idle piece costs nothing.
     */
    default void tick(PieceContext context, DeviceHandle handle) {
        handle.sleep();
    }
}
