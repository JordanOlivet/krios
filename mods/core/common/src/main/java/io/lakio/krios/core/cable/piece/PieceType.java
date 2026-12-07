package io.lakio.krios.core.cable.piece;

import java.util.function.Supplier;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/**
 * A kind of piece (ADR-055): its id, saved with each piece, the item the
 * player sets and gets back, and the factory of a piece as new. The item is
 * also the piece's look: the conduit draws its model, facing north, on the
 * piece's face. The suppliers resolve after the registries are built.
 */
public record PieceType(ResourceLocation id, Supplier<? extends Item> item,
        Supplier<? extends ConduitPiece> factory) {

    public ConduitPiece create() {
        return factory.get();
    }
}
