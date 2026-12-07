package io.lakio.krios.core.cable.piece;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.function.Function;

import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import org.junit.jupiter.api.Test;

class MountedPiecesTest {

    private static final HolderLookup.Provider REGISTRIES = RegistryAccess.EMPTY;
    /** The item is never read here: the saved form holds the kind's id only. */
    private static final PieceType COUNTER = new PieceType(ResourceLocation.fromNamespaceAndPath("test", "counter"),
            () -> (Item) null, CounterPiece::new);
    private static final Function<ResourceLocation, PieceType> KNOWN = Map.of(COUNTER.id(), COUNTER)::get;
    private static final Function<ResourceLocation, PieceType> NONE_KNOWN = id -> null;

    /** A piece whose one setting is a number. */
    static final class CounterPiece implements ConduitPiece {
        int count;

        @Override
        public void save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putInt("count", count);
        }

        @Override
        public void load(CompoundTag tag, HolderLookup.Provider registries) {
            count = tag.getInt("count");
        }
    }

    private static MountedPieces withCounter(Direction face, int count) {
        MountedPieces pieces = new MountedPieces();
        CounterPiece piece = new CounterPiece();
        piece.count = count;
        pieces.set(face, COUNTER, piece);
        return pieces;
    }

    @Test
    void aPieceComesBackFromItsSavedFormWithItsSettings() {
        CompoundTag saved = withCounter(Direction.EAST, 7).save(REGISTRIES);
        MountedPieces loaded = new MountedPieces();
        loaded.load(saved, REGISTRIES, KNOWN);
        assertSame(COUNTER, loaded.type(Direction.EAST));
        assertEquals(7, ((CounterPiece) loaded.piece(Direction.EAST)).count);
        assertFalse(loaded.occupied(Direction.WEST));
    }

    @Test
    void aPieceOfAnAbsentKindStaysInertAndComesBackWhenItsModReturns() {
        CompoundTag saved = withCounter(Direction.UP, 3).save(REGISTRIES);
        MountedPieces withoutMod = new MountedPieces();
        withoutMod.load(saved, REGISTRIES, NONE_KNOWN);
        assertTrue(withoutMod.occupied(Direction.UP), "the face stays taken");
        assertNull(withoutMod.piece(Direction.UP), "no behaviour without its mod");
        assertNull(withoutMod.type(Direction.UP));
        assertFalse(withoutMod.isEmpty());

        MountedPieces modBack = new MountedPieces();
        modBack.load(withoutMod.save(REGISTRIES), REGISTRIES, KNOWN);
        assertEquals(3, ((CounterPiece) modBack.piece(Direction.UP)).count);
    }

    @Test
    void anUnreadableTypeIsKeptInertToo() {
        CompoundTag entry = new CompoundTag();
        entry.putString("type", "Not A Valid Id");
        CompoundTag saved = new CompoundTag();
        saved.put("down", entry);
        MountedPieces pieces = new MountedPieces();
        pieces.load(saved, REGISTRIES, KNOWN);
        assertTrue(pieces.occupied(Direction.DOWN));
        assertEquals(saved, pieces.save(REGISTRIES));
    }

    @Test
    void clearingAFaceFreesItAndLoadingReplacesEveryFace() {
        MountedPieces pieces = withCounter(Direction.NORTH, 1);
        pieces.clear(Direction.NORTH);
        assertTrue(pieces.isEmpty());

        MountedPieces replaced = withCounter(Direction.SOUTH, 2);
        replaced.load(withCounter(Direction.NORTH, 5).save(REGISTRIES), REGISTRIES, KNOWN);
        assertFalse(replaced.occupied(Direction.SOUTH), "a face the saved form leaves out is freed");
        assertEquals(5, ((CounterPiece) replaced.piece(Direction.NORTH)).count);
    }
}
