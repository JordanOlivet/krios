package io.lakio.krios.core.cable;

import io.lakio.krios.core.cable.piece.PieceGeometry;
import io.lakio.krios.core.cable.piece.PieceType;
import io.lakio.krios.core.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Setting a piece on a conduit and taking it off (ADR-055), for the two
 * conduit blocks and the Calibrator. A plain conduit becomes a mounted one
 * with its first piece and turns back with its last.
 */
public final class PieceMounting {

    private PieceMounting() {
    }

    /** The face a hit names on the conduit at {@code pos} (see {@link PieceGeometry}). */
    public static Direction faceAt(BlockPos pos, Vec3 hit, Direction clicked) {
        return PieceGeometry.faceAt(hit.x - pos.getX(), hit.y - pos.getY(), hit.z - pos.getZ(), clicked);
    }

    /** The face of the piece a hit lands on, or null when it lands on no piece. */
    @Nullable
    public static Direction pieceFace(Level level, BlockPos pos, Vec3 hit, Direction clicked) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof MountedConduitBlock)) {
            return null;
        }
        Direction face = faceAt(pos, hit, clicked);
        return state.getValue(MountedConduitBlock.FACES.get(face)) == ConduitFace.PIECE ? face : null;
    }

    /**
     * Sets a piece from {@code stack} on the face the hit names. Refused on a
     * face that carries a piece already or that faces another conduit: one
     * segment between two inventories serves both, a segment between two
     * conduits serves none.
     */
    static ItemInteractionResult mount(ItemStack stack, PieceType type, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        Direction face = faceAt(pos, hit.getLocation(), hit.getDirection());
        BlockState state = level.getBlockState(pos);
        boolean taken = state.getBlock() instanceof MountedConduitBlock
                && state.getValue(MountedConduitBlock.FACES.get(face)) == ConduitFace.PIECE;
        BlockState served = level.getBlockState(pos.relative(face));
        boolean conduit = served.getBlock() instanceof NeuralConduitBlock
                || served.getBlock() instanceof MountedConduitBlock;
        if (taken || conduit) {
            // Ends the click: FAIL would let the item in hand act on its own (a block item would be placed).
            return ItemInteractionResult.CONSUME;
        }
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        if (!(state.getBlock() instanceof MountedConduitBlock)) {
            MountedConduitBlock mounted = (MountedConduitBlock) ModBlocks.MOUNTED_CONDUIT.get();
            state = mounted.linkedState(level, pos);
        }
        level.setBlock(pos, state.setValue(MountedConduitBlock.FACES.get(face), ConduitFace.PIECE), 3);
        if (!(level.getBlockEntity(pos) instanceof MountedConduitBlockEntity conduitEntity)) {
            throw new IllegalStateException("No mounted conduit block entity at " + pos + " after setting a piece");
        }
        conduitEntity.mount(face, type);
        stack.consume(1, player);
        level.playSound(null, pos, SoundEvents.COPPER_PLACE, SoundSource.BLOCKS, 1.0F, 1.2F);
        return ItemInteractionResult.CONSUME;
    }

    /**
     * Takes the piece off that face into the player's inventory, as new (the
     * user, 2026-12-06), and gives the plain conduit back with the last
     * piece. Server side. False when the face holds no piece of a known kind.
     */
    public static boolean takeOff(Level level, BlockPos pos, Direction face, Player player) {
        if (!(level.getBlockEntity(pos) instanceof MountedConduitBlockEntity conduit)) {
            return false;
        }
        PieceType type = conduit.takeOff(face);
        if (type == null) {
            return false;
        }
        player.getInventory().placeItemBackInInventory(new ItemStack(type.item().get()));
        BlockState state = level.getBlockState(pos);
        if (conduit.isEmpty()) {
            NeuralConduitBlock plain = (NeuralConduitBlock) ModBlocks.NEURAL_CONDUIT.get();
            level.setBlock(pos, plain.connectedState(level, pos), 3);
        } else {
            boolean link = NeuralConduitBlock.connects(level.getBlockState(pos.relative(face)));
            level.setBlock(pos, state.setValue(MountedConduitBlock.FACES.get(face),
                    link ? ConduitFace.LINK : ConduitFace.NONE), 3);
        }
        level.playSound(null, pos, SoundEvents.COPPER_BREAK, SoundSource.BLOCKS, 1.0F, 1.2F);
        return true;
    }
}
