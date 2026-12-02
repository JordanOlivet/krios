package io.lakio.krios.industry.machine.zone;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import io.lakio.krios.core.config.KriosConfig;
import io.lakio.krios.core.tick.DeviceHandle;
import io.lakio.krios.core.tick.TickManager;
import io.lakio.krios.core.tick.TickingDevice;
import io.lakio.krios.industry.IndustryConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * The chunks a level's chunk-loading modules hold (ADR-042): per machine,
 * the chunks it keeps loaded, each held by a region ticket of Krios's own
 * type, so a player's {@code /forceload} is never touched. Tickets are not
 * saved by the game; this record is, with the level, and the tickets are
 * laid again when the server starts. A machine says what it wants on every
 * wake ({@link #hold}); it lets go when its block is removed, when the
 * module leaves, when it stays off the network, or when the server rule
 * forbids chunk loading.
 */
public final class ZoneChunkLoads extends SavedData {

    private static final String NAME = "krios_industry_chunk_loads";
    /** Distance 2, as vanilla's forced chunks: entities and block entities tick there. */
    private static final int TICKET_DISTANCE = 2;
    private static final TicketType<BlockPos> TICKET =
            TicketType.create("krios_industry:zone_machine", Comparator.comparingLong(BlockPos::asLong));
    /** After a start, how long the machines get to say again what they hold. */
    private static final int CHECK_DELAY_TICKS = 200;

    private final Map<BlockPos, Set<ChunkPos>> held = new HashMap<>();

    public static ZoneChunkLoads of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(ZoneChunkLoads::new, ZoneChunkLoads::load, null), NAME);
    }

    /** Whether the server allows chunk-loading modules. */
    public static boolean allowed(MinecraftServer server) {
        return KriosConfig.get(server, IndustryConfig.ZONE_CHUNK_LOADING) > 0;
    }

    /** What a machine holds now (empty when nothing). */
    public Set<ChunkPos> held(BlockPos machine) {
        return Set.copyOf(held.getOrDefault(machine, Set.of()));
    }

    public int machines() {
        return held.size();
    }

    /** The machine holds exactly these chunks: the others it held are let go. */
    public void hold(ServerLevel level, BlockPos machine, Set<ChunkPos> chunks) {
        Set<ChunkPos> before = held.getOrDefault(machine, Set.of());
        if (before.equals(chunks)) {
            return;
        }
        BlockPos key = machine.immutable();
        for (ChunkPos chunk : before) {
            if (!chunks.contains(chunk)) {
                level.getChunkSource().removeRegionTicket(TICKET, chunk, TICKET_DISTANCE, key);
            }
        }
        for (ChunkPos chunk : chunks) {
            if (!before.contains(chunk)) {
                level.getChunkSource().addRegionTicket(TICKET, chunk, TICKET_DISTANCE, key);
            }
        }
        if (chunks.isEmpty()) {
            held.remove(key);
        } else {
            held.put(key, new HashSet<>(chunks));
        }
        setDirty();
    }

    public void release(ServerLevel level, BlockPos machine) {
        hold(level, machine, Set.of());
    }

    /**
     * At server start: lays the saved tickets again, so every machine that
     * held its chunks wakes and works with no player around. Under a rule
     * that forbids chunk loading, everything is let go instead. A machine
     * whose block is gone (a world edited outside the game) is let go once
     * its chunk has loaded.
     */
    public static void restoreAll(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            restore(level);
        }
    }

    public static void restore(ServerLevel level) {
        ZoneChunkLoads loads = of(level);
        if (loads.held.isEmpty()) {
            return;
        }
        if (!allowed(level.getServer())) {
            loads.held.clear();
            loads.setDirty();
            return;
        }
        for (Map.Entry<BlockPos, Set<ChunkPos>> entry : loads.held.entrySet()) {
            for (ChunkPos chunk : entry.getValue()) {
                level.getChunkSource().addRegionTicket(TICKET, chunk, TICKET_DISTANCE, entry.getKey());
            }
            new Check(loads, entry.getKey()).start(level);
        }
    }

    /**
     * A one-shot device seated at a machine's place: the scheduler visits it
     * only once that chunk ticks, and it lets the machine go when no zone
     * machine stands there any more.
     */
    private static final class Check implements TickingDevice {
        private final ZoneChunkLoads loads;
        private final BlockPos machine;
        private DeviceHandle handle;

        Check(ZoneChunkLoads loads, BlockPos machine) {
            this.loads = loads;
            this.machine = machine;
        }

        void start(ServerLevel level) {
            handle = TickManager.of(level).register(this);
            handle.sleepFor(CHECK_DELAY_TICKS);
        }

        @Override
        public void deviceTick(ServerLevel level, long gameTime) {
            if (!(level.getBlockEntity(machine) instanceof ZoneMachineBlockEntity)) {
                loads.release(level, machine);
            }
            handle.remove();
        }

        @Override
        public BlockPos devicePos() {
            return machine;
        }
    }

    private static ZoneChunkLoads load(CompoundTag tag, HolderLookup.Provider registries) {
        ZoneChunkLoads loads = new ZoneChunkLoads();
        for (Tag raw : tag.getList("Machines", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) raw;
            Set<ChunkPos> chunks = new HashSet<>();
            for (long chunk : entry.getLongArray("Chunks")) {
                chunks.add(new ChunkPos(chunk));
            }
            if (!chunks.isEmpty()) {
                loads.held.put(BlockPos.of(entry.getLong("Pos")), chunks);
            }
        }
        return loads;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag machines = new ListTag();
        for (Map.Entry<BlockPos, Set<ChunkPos>> entry : held.entrySet()) {
            CompoundTag machine = new CompoundTag();
            machine.putLong("Pos", entry.getKey().asLong());
            machine.put("Chunks", new LongArrayTag(entry.getValue().stream().mapToLong(ChunkPos::toLong).toArray()));
            machines.add(machine);
        }
        tag.put("Machines", machines);
        return tag;
    }
}
