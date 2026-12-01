package io.lakio.krios.industry.machine.rig;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;

/**
 * The Quantum Mining Rig's volume (ADR-040): a box, inclusive on every
 * side, cut along chunk borders into slices. The Rig finishes one slice
 * from the top down, layer by layer, before it moves to the next, so the
 * pit advances one shaft after another and only one work chunk is needed
 * at a time. Plain value logic: the block entity walks it, the hologram
 * draws it, the unit tests check it.
 */
public record MiningZone(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {

    /** Side of the zone a Rig starts with: one chunk (PR 2 draws it on a map). */
    public static final int DEFAULT_SIDE = 16;

    public MiningZone {
        if (minX > maxX || minY > maxY || minZ > maxZ) {
            throw new IllegalArgumentException("empty zone");
        }
    }

    /**
     * The zone a Rig starts with: {@code side} by {@code side}, from the
     * block behind the machine away from it, centered on its axis, from the
     * machine's level down to {@code bottomY}.
     */
    public static MiningZone behind(BlockPos machine, Direction back, int side, int bottomY) {
        return of(machine, back, new Extents(side / 2, side - 1 - side / 2, side,
                Math.min(bottomY, machine.getY()), machine.getY()));
    }

    /**
     * A zone drawn behind a machine (the zone map, ADR-040): its side
     * against the machine is fixed, the three others are dragged, the two
     * heights set by numbers. Seen from the machine looking behind it,
     * {@code left} and {@code right} are how far the zone reaches beside the
     * machine's column, {@code depth} how far behind it. The zone always
     * holds the machine's column, so it always touches the machine.
     */
    public record Extents(int left, int right, int depth, int bottom, int top) {

        public int width() {
            return left + right + 1;
        }

        /**
         * The nearest drawable extents: the machine's column kept, no side
         * past {@code maxSide} (the right side gives way first), both
         * heights inside the world, the bottom not above the top.
         */
        public Extents clamp(int maxSide, int minY, int maxY) {
            int l = Math.max(0, Math.min(maxSide - 1, left));
            int r = Math.max(0, Math.min(maxSide - 1 - l, right));
            int t = Math.max(minY, Math.min(maxY, top));
            int b = Math.max(minY, Math.min(t, bottom));
            return new Extents(l, r, Math.max(1, Math.min(maxSide, depth)), b, t);
        }
    }

    /** The box of {@code extents} behind a machine. */
    public static MiningZone of(BlockPos machine, Direction back, Extents extents) {
        BlockPos near = machine.relative(back);
        BlockPos far = near.relative(back, Math.max(1, extents.depth()) - 1);
        Direction lateral = back.getClockWise();
        BlockPos a = near.relative(lateral, -extents.left());
        BlockPos b = far.relative(lateral, extents.right());
        return new MiningZone(Math.min(a.getX(), b.getX()), Math.min(extents.bottom(), extents.top()),
                Math.min(a.getZ(), b.getZ()), Math.max(a.getX(), b.getX()), Math.max(extents.bottom(), extents.top()),
                Math.max(a.getZ(), b.getZ()));
    }

    /** This box as extents behind a machine: the inverse of {@link #of}. */
    public Extents extents(BlockPos machine, Direction back) {
        return new Extents(reach(machine, back.getCounterClockWise()), reach(machine, back.getClockWise()),
                reach(machine, back), minY, maxY);
    }

    /** How far the box reaches from the machine's column toward {@code dir}. */
    private int reach(BlockPos machine, Direction dir) {
        int far = Math.max(along(dir, minX, minZ), along(dir, maxX, maxZ));
        far = Math.max(far, Math.max(along(dir, minX, maxZ), along(dir, maxX, minZ)));
        return far - along(dir, machine.getX(), machine.getZ());
    }

    private static int along(Direction dir, int x, int z) {
        return x * dir.getStepX() + z * dir.getStepZ();
    }

    public int sizeX() {
        return maxX - minX + 1;
    }

    public int sizeZ() {
        return maxZ - minZ + 1;
    }

    public int layers() {
        return maxY - minY + 1;
    }

    public long volume() {
        return (long) sizeX() * sizeZ() * layers();
    }

    public boolean contains(BlockPos pos) {
        return pos.getX() >= minX && pos.getX() <= maxX && pos.getY() >= minY && pos.getY() <= maxY
                && pos.getZ() >= minZ && pos.getZ() <= maxZ;
    }

    /**
     * The part of the zone inside one chunk. Its cells are numbered layer
     * by layer, rows along X: {@link #cell} turns a layer and an index into
     * a position.
     */
    public record Slice(int chunkX, int chunkZ, int minX, int minZ, int maxX, int maxZ) {

        public int sizeX() {
            return maxX - minX + 1;
        }

        public int cellsPerLayer() {
            return sizeX() * (maxZ - minZ + 1);
        }

        public BlockPos cell(int y, int index) {
            return new BlockPos(minX + index % sizeX(), y, minZ + index / sizeX());
        }
    }

    /** Chunk slices, row by row of chunks: north to south, then west to east in each row. */
    public List<Slice> slices() {
        List<Slice> slices = new ArrayList<>();
        for (int chunkZ = minZ >> 4; chunkZ <= maxZ >> 4; chunkZ++) {
            for (int chunkX = minX >> 4; chunkX <= maxX >> 4; chunkX++) {
                slices.add(new Slice(chunkX, chunkZ,
                        Math.max(minX, chunkX << 4), Math.max(minZ, chunkZ << 4),
                        Math.min(maxX, (chunkX << 4) + 15), Math.min(maxZ, (chunkZ << 4) + 15)));
            }
        }
        return slices;
    }

    public void save(CompoundTag tag) {
        tag.putIntArray("Zone", new int[] {minX, minY, minZ, maxX, maxY, maxZ});
    }

    /** The saved zone, or null when there is none (or it is malformed). */
    public static MiningZone load(CompoundTag tag) {
        int[] box = tag.getIntArray("Zone");
        if (box.length != 6 || box[0] > box[3] || box[1] > box[4] || box[2] > box[5]) {
            return null;
        }
        return new MiningZone(box[0], box[1], box[2], box[3], box[4], box[5]);
    }
}
