package io.lakio.krios.industry.client.screen;

import com.mojang.blaze3d.platform.NativeImage;
import io.lakio.krios.industry.Constants;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;

/**
 * The zone map's terrain (ADR-040, first pass): the chunks the client holds
 * around a machine, drawn from above with the vanilla map's surface colors,
 * darkened to the terminal's tone, with relief shading; chunks the client has
 * not loaded are hatched. One texel per block, in a texture centered on the
 * machine and wide enough for the largest zone. It is filled a few chunks per
 * frame within a small time budget, nearest chunks first, then swept again
 * so the pit a Rig digs shows up while the map is open. It also keeps each
 * column's surface height, for the duration estimate. Client only.
 */
final class ZoneMapTerrain implements AutoCloseable {

    /** Chunks per side: the largest zone (256 behind and beside the machine) with room around. */
    static final int CHUNKS = 36;
    static final int SIZE = CHUNKS * 16;
    /** Surface height of a column not read yet. */
    static final short UNKNOWN = Short.MIN_VALUE;

    private static final ResourceLocation ID = Constants.id("dynamic/rig_zone_map");
    private static final long BUDGET_NANOS = 2_000_000L;
    private static final long UPLOAD_MILLIS = 250;

    // ABGR (NativeImage order) of the terminal's tones: background and hatching.
    private static final int UNREAD = abgr(0x10141B);
    private static final int HATCH_DARK = abgr(0x0C0E13);
    private static final int HATCH_LIGHT = abgr(0x1B202A);

    private final int originX;
    private final int originZ;
    private final DynamicTexture texture;
    private final NativeImage image;
    private final short[] heights = new short[SIZE * SIZE];
    /** Per chunk: 0 not read, 1 read loaded, 2 hatched (not loaded). */
    private final byte[] chunkState = new byte[CHUNKS * CHUNKS];
    /** Chunk indexes, nearest to the machine first. */
    private final int[] order;
    private int cursor;
    private int sweep;
    private boolean dirty;
    private long lastUpload;
    private boolean closed;

    ZoneMapTerrain(BlockPos machine) {
        originX = ((machine.getX() >> 4) - CHUNKS / 2) << 4;
        originZ = ((machine.getZ() >> 4) - CHUNKS / 2) << 4;
        java.util.Arrays.fill(heights, UNKNOWN);
        image = new NativeImage(SIZE, SIZE, true);
        image.fillRect(0, 0, SIZE, SIZE, UNREAD);
        texture = new DynamicTexture(image);
        Minecraft.getInstance().getTextureManager().register(ID, texture);
        Integer[] boxed = new Integer[CHUNKS * CHUNKS];
        int center = CHUNKS / 2;
        for (int i = 0; i < boxed.length; i++) {
            boxed[i] = i;
        }
        java.util.Arrays.sort(boxed, java.util.Comparator.comparingInt(i -> {
            int dx = i % CHUNKS - center;
            int dz = i / CHUNKS - center;
            return dx * dx + dz * dz;
        }));
        order = new int[boxed.length];
        for (int i = 0; i < boxed.length; i++) {
            order[i] = boxed[i];
        }
    }

    ResourceLocation texture() {
        return ID;
    }

    int originX() {
        return originX;
    }

    int originZ() {
        return originZ;
    }

    /** Surface height of a column (its top block), or {@link #UNKNOWN}. */
    short height(int x, int z) {
        int tx = x - originX;
        int tz = z - originZ;
        if (tx < 0 || tz < 0 || tx >= SIZE || tz >= SIZE) {
            return UNKNOWN;
        }
        return heights[tz * SIZE + tx];
    }

    /** How many times every chunk has been read: a cache of what derives from the heights can follow it. */
    int version() {
        return sweep * order.length + cursor;
    }

    /** Reads chunks within the frame's budget and uploads the texture when it changed. */
    void update(ClientLevel level) {
        if (closed) {
            return;
        }
        long start = Util.getNanos();
        int read = 0;
        while (read < order.length && Util.getNanos() - start < BUDGET_NANOS) {
            readChunk(level, order[cursor]);
            read++;
            if (++cursor >= order.length) {
                cursor = 0;
                sweep++;
            }
        }
        long now = Util.getMillis();
        if (dirty && now - lastUpload >= UPLOAD_MILLIS) {
            texture.upload();
            lastUpload = now;
            dirty = false;
        }
    }

    private void readChunk(ClientLevel level, int index) {
        int cx = (originX >> 4) + index % CHUNKS;
        int cz = (originZ >> 4) + index / CHUNKS;
        int baseX = (index % CHUNKS) * 16;
        int baseZ = (index / CHUNKS) * 16;
        if (!(level.getChunk(cx, cz, ChunkStatus.FULL, false) instanceof LevelChunk chunk)) {
            if (chunkState[index] != 2) {
                chunkState[index] = 2;
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        heights[(baseZ + z) * SIZE + baseX + x] = UNKNOWN;
                        boolean dark = Math.floorMod(originX + baseX + x + originZ + baseZ + z, 6) < 3;
                        image.setPixelRGBA(baseX + x, baseZ + z, dark ? HATCH_DARK : HATCH_LIGHT);
                    }
                }
                dirty = true;
            }
            return;
        }
        chunkState[index] = 1;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int minY = level.getMinBuildHeight();
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int worldX = (cx << 4) + x;
                int worldZ = (cz << 4) + z;
                int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                pos.set(worldX, y, worldZ);
                BlockState state = chunk.getBlockState(pos);
                while (y > minY && state.getMapColor(level, pos) == MapColor.NONE) {
                    pos.setY(--y);
                    state = chunk.getBlockState(pos);
                }
                MapColor color = state.getMapColor(level, pos);
                MapColor.Brightness brightness;
                if (!state.getFluidState().isEmpty()) {
                    // Water and lava by depth, as the vanilla map shades them.
                    int depth = 0;
                    BlockState below = state;
                    while (depth < 10 && y - depth > minY && !below.getFluidState().isEmpty()) {
                        depth++;
                        pos.setY(y - depth);
                        below = chunk.getBlockState(pos);
                    }
                    brightness = depth < 2 ? MapColor.Brightness.HIGH
                            : depth < 5 ? MapColor.Brightness.NORMAL : MapColor.Brightness.LOW;
                } else {
                    // Relief: lit where the ground rises from the north, shaded where it falls.
                    int north = z > 0 ? heights[(baseZ + z - 1) * SIZE + baseX + x]
                            : baseZ > 0 ? heights[(baseZ - 1) * SIZE + baseX + x] : UNKNOWN;
                    brightness = north == UNKNOWN || north == y ? MapColor.Brightness.NORMAL
                            : y > north ? MapColor.Brightness.HIGH : MapColor.Brightness.LOW;
                }
                heights[(baseZ + z) * SIZE + baseX + x] = (short) y;
                int rgb = color == MapColor.NONE ? 0 : color.calculateRGBColor(brightness);
                image.setPixelRGBA(baseX + x, baseZ + z, color == MapColor.NONE ? UNREAD : toned(rgb));
            }
        }
        dirty = true;
    }

    /** A map color (ABGR) darkened toward the terminal's background. */
    private static int toned(int abgr) {
        int r = abgr & 0xFF;
        int g = abgr >> 8 & 0xFF;
        int b = abgr >> 16 & 0xFF;
        r = (r * 62 + 0x10 * 38) / 100;
        g = (g * 62 + 0x14 * 38) / 100;
        b = (b * 62 + 0x1B * 38) / 100;
        return 0xFF000000 | b << 16 | g << 8 | r;
    }

    private static int abgr(int rgb) {
        return 0xFF000000 | (rgb & 0xFF) << 16 | (rgb & 0xFF00) | (rgb >> 16 & 0xFF);
    }

    @Override
    public void close() {
        if (!closed) {
            closed = true;
            Minecraft.getInstance().getTextureManager().release(ID);
        }
    }
}
