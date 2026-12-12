package io.lakio.krios.core.koios;

import java.util.ArrayList;
import java.util.List;

import io.lakio.krios.core.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The 3x3x3 shell of Neural Casings around a KOIOS core: the core is fully
 * encased so the shell faces can act as the AI's "screens" (head display).
 * Reads and flips the 26 casings; the core's block entity decides when.
 */
final class KoiosShell {

    private static final Vec3i[] OFFSETS = buildOffsets();

    private KoiosShell() {
    }

    /** Every one of the 26 positions around {@code core} holds a Neural Casing. */
    static boolean isComplete(Level level, BlockPos core) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (Vec3i offset : OFFSETS) {
            cursor.setWithOffset(core, offset.getX(), offset.getY(), offset.getZ());
            if (!level.getBlockState(cursor).is(ModBlocks.NEURAL_CASING.get())) {
                return false;
            }
        }
        return true;
    }

    /** Flips the casings' FORMED state: their seamless texture makes the structure read as one block. */
    static void setFormed(Level level, BlockPos core, boolean formed) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (Vec3i offset : OFFSETS) {
            cursor.setWithOffset(core, offset.getX(), offset.getY(), offset.getZ());
            BlockState casing = level.getBlockState(cursor);
            if (casing.is(ModBlocks.NEURAL_CASING.get())
                    && casing.getValue(NeuralCasingBlock.FORMED) != formed) {
                level.setBlock(cursor, casing.setValue(NeuralCasingBlock.FORMED, formed), 3);
            }
        }
    }

    /** Default screen: the horizontal face toward whoever just built it. */
    static Direction screenSideTowardBuilder(Level level, BlockPos core) {
        Player nearest = level.getNearestPlayer(
                core.getX() + 0.5, core.getY() + 0.5, core.getZ() + 0.5, 16, false);
        if (nearest == null) {
            return Direction.NORTH;
        }
        double dx = nearest.getX() - (core.getX() + 0.5);
        double dz = nearest.getZ() - (core.getZ() + 0.5);
        if (Math.abs(dx) < 0.01 && Math.abs(dz) < 0.01) {
            return Direction.NORTH;
        }
        return Direction.getNearest((float) dx, 0, (float) dz);
    }

    private static Vec3i[] buildOffsets() {
        List<Vec3i> offsets = new ArrayList<>();
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    if (x != 0 || y != 0 || z != 0) {
                        offsets.add(new Vec3i(x, y, z));
                    }
                }
            }
        }
        return offsets.toArray(new Vec3i[0]);
    }
}
