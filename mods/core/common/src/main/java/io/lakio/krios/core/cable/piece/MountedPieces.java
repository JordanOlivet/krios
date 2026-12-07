package io.lakio.krios.core.cable.piece;

import java.util.function.Function;

import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * The pieces of one conduit, by face, and their saved form (ADR-055). A
 * piece whose kind no loaded mod declares stays inert: its saved form is
 * kept as read and written back unchanged, so the piece comes back with
 * its settings when its mod returns. The block entity warns of it, on the
 * server only: this class also reads each copy a client receives.
 */
public final class MountedPieces {

    private static final String TYPE = "type";
    private static final String DATA = "data";
    private static final Direction[] DIRECTIONS = Direction.values();

    private final PieceType[] types = new PieceType[DIRECTIONS.length];
    private final ConduitPiece[] pieces = new ConduitPiece[DIRECTIONS.length];
    /** The saved form of a piece of an absent kind, by face. */
    private final CompoundTag[] inert = new CompoundTag[DIRECTIONS.length];

    /** A face holds a piece, of a known kind or not. */
    public boolean occupied(Direction face) {
        int index = face.get3DDataValue();
        return pieces[index] != null || inert[index] != null;
    }

    public boolean isEmpty() {
        for (Direction face : DIRECTIONS) {
            if (occupied(face)) {
                return false;
            }
        }
        return true;
    }

    /** The saved form of the inert piece on that face (its kind's id under "type"), or null. */
    @Nullable
    public CompoundTag inert(Direction face) {
        return inert[face.get3DDataValue()];
    }

    /** The piece on that face, or null when the face is free or its piece is inert. */
    @Nullable
    public ConduitPiece piece(Direction face) {
        return pieces[face.get3DDataValue()];
    }

    @Nullable
    public PieceType type(Direction face) {
        return types[face.get3DDataValue()];
    }

    public void set(Direction face, PieceType type, ConduitPiece piece) {
        int index = face.get3DDataValue();
        types[index] = type;
        pieces[index] = piece;
        inert[index] = null;
    }

    /** Empties the face, an inert piece included. */
    public void clear(Direction face) {
        int index = face.get3DDataValue();
        types[index] = null;
        pieces[index] = null;
        inert[index] = null;
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag out = new CompoundTag();
        for (Direction face : DIRECTIONS) {
            int index = face.get3DDataValue();
            if (pieces[index] != null) {
                CompoundTag data = new CompoundTag();
                pieces[index].save(data, registries);
                CompoundTag entry = new CompoundTag();
                entry.putString(TYPE, types[index].id().toString());
                entry.put(DATA, data);
                out.put(face.getName(), entry);
            } else if (inert[index] != null) {
                out.put(face.getName(), inert[index].copy());
            }
        }
        return out;
    }

    /** Replaces every face with what {@code tag} holds; {@code kinds} finds a kind by its id. */
    public void load(CompoundTag tag, HolderLookup.Provider registries, Function<ResourceLocation, PieceType> kinds) {
        for (Direction face : DIRECTIONS) {
            clear(face);
            if (!tag.contains(face.getName(), Tag.TAG_COMPOUND)) {
                continue;
            }
            CompoundTag entry = tag.getCompound(face.getName());
            ResourceLocation id = ResourceLocation.tryParse(entry.getString(TYPE));
            PieceType type = id == null ? null : kinds.apply(id);
            if (type == null) {
                inert[face.get3DDataValue()] = entry.copy();
                continue;
            }
            ConduitPiece piece = type.create();
            piece.load(entry.getCompound(DATA), registries);
            set(face, type, piece);
        }
    }
}
