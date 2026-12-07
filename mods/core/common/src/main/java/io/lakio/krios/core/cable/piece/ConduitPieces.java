package io.lakio.krios.core.cable.piece;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

/**
 * The kinds of piece the loaded mods declare (ADR-055), registered from a
 * mod's common init. NeoForge builds the mods in parallel, hence the
 * concurrent map; read on both sides once the game runs.
 */
public final class ConduitPieces {

    private static final Map<ResourceLocation, PieceType> BY_ID = new ConcurrentHashMap<>();

    private ConduitPieces() {
    }

    /** Declares a kind of piece; its id must be new. */
    public static PieceType register(PieceType type) {
        PieceType previous = BY_ID.putIfAbsent(type.id(), type);
        if (previous != null) {
            throw new IllegalStateException("A piece type is already registered as " + type.id());
        }
        return type;
    }

    @Nullable
    public static PieceType byId(ResourceLocation id) {
        return BY_ID.get(id);
    }

    /** The kind of piece this item sets, or null. A handful of kinds: a scan is enough. */
    @Nullable
    public static PieceType byItem(Item item) {
        for (PieceType type : BY_ID.values()) {
            if (type.item().get() == item) {
                return type;
            }
        }
        return null;
    }
}
