package io.lakio.krios.industry.machine.rig;

import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.lakio.krios.industry.Constants;
import io.lakio.krios.industry.IndustryBalance;
import io.lakio.krios.industry.machine.module.ModuleType;
import io.lakio.krios.industry.machine.zone.ZoneMachineBlockEntity;
import io.lakio.krios.industry.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * Quantum Mining Rig (ADR-040, first build): mines its zone chunk by chunk,
 * each chunk from the top down, layer by layer, on order (Start/Pause).
 *
 * <ul>
 * <li>Pace: the zone budget (16 blocks a second at tier 2, 8 off the
 * network) times Speed; a skipped cell (air, a protected block, a fluid
 * left alone) takes 1/16 of a mined block's time and no energy.</li>
 * <li>Energy by the mined block's hardness, Efficiency and the config.</li>
 * <li>Drops through the block's loot table with the right netherite tool,
 * Fortune at the counted Yield points; a container's content is caught as
 * it spills. A full buffer pauses the Rig (thermostat model).</li>
 * <li>Never mined: unbreakable blocks, the Krios infrastructure (not its ores), the
 * {@code krios_industry:mining_rig_protected} tag.</li>
 * <li>A chunk that is not loaded is left for later; once every loaded
 * chunk is done the Rig waits for the others, probing them at no cost.</li>
 * <li>KOIOS: one operation per 64 blocks of the same kind, key
 * {@code mine:<block>}.</li>
 * </ul>
 *
 * The zone starts as one chunk behind the machine; the zone map draws
 * another behind it ({@link #applyZone}), which pauses the Rig. The filter
 * ({@link RigFilter}) names what to mine; the rest stays in place, a
 * skipped cell's 1/16 of the time. Editing it pauses the Rig too.
 *
 * <p>Every block is broken in the name of the player who placed the Rig
 * (a fake player with that profile, {@code IFakePlayers.mayBreak}), so
 * claim mods and spawn protection refuse it as they would that player; a
 * refused block stays, is counted for the terminal, and is not tried again
 * before the next Start. The server config names whole mods whose blocks
 * are never mined, and the longest side of a zone.
 */
public class QuantumMiningRigBlockEntity extends ZoneMachineBlockEntity {

    public static final TagKey<Block> PROTECTED = TagKey.create(Registries.BLOCK, Constants.id("mining_rig_protected"));

    public static final int STATE_WAITING_ORDER = 3;
    public static final int STATE_PAUSED = 4;
    public static final int STATE_WAITING_CHUNKS = 5;
    public static final int STATE_DONE = 6;

    public static final int BUTTON_START_PAUSE = 120;
    public static final int BUTTON_FLUIDS = 121;
    /** Applies the zone fields received since the last apply ({@link ZoneEditButtons}). */
    public static final int BUTTON_ZONE_APPLY = 122;
    /** Unchecks every entry of the filter; one entry travels as a {@link RigFilter} button. */
    public static final int BUTTON_FILTER_CLEAR = 123;

    // Machine data after the shared block.
    public static final int DATA_FLAGS = BASE_DATA_COUNT;
    public static final int DATA_CHUNKS_DONE = BASE_DATA_COUNT + 1;
    public static final int DATA_CHUNKS = BASE_DATA_COUNT + 2;
    public static final int DATA_LAYER = BASE_DATA_COUNT + 3;
    public static final int DATA_PROGRESS = BASE_DATA_COUNT + 4;
    public static final int DATA_SIZE_X = BASE_DATA_COUNT + 5;
    public static final int DATA_SIZE_Z = BASE_DATA_COUNT + 6;
    public static final int DATA_MIN_Y = BASE_DATA_COUNT + 7;
    public static final int DATA_MAX_Y = BASE_DATA_COUNT + 8;
    public static final int DATA_LEFT = BASE_DATA_COUNT + 9;
    public static final int DATA_RIGHT = BASE_DATA_COUNT + 10;
    public static final int DATA_DEPTH = BASE_DATA_COUNT + 11;
    public static final int DATA_CHUNKS_LOADED = BASE_DATA_COUNT + 12;
    public static final int DATA_FILTER_SIZE = BASE_DATA_COUNT + 13;
    public static final int DATA_REFUSED = BASE_DATA_COUNT + 14;
    public static final int DATA_MAX_SIDE = BASE_DATA_COUNT + 15;
    public static final int DATA_COUNT = BASE_DATA_COUNT + 16;

    public static final int FLAG_RUNNING = 1;
    public static final int FLAG_FLUIDS = 2;
    public static final int FLAG_DONE = 4;
    public static final int FLAG_STARTED = 8;

    /** The simulated tools, in the order they are tried (ADR-040: the right netherite tool). */
    private static final Item[] TOOLS = {Items.NETHERITE_PICKAXE, Items.NETHERITE_SHOVEL, Items.NETHERITE_AXE,
            Items.NETHERITE_HOE};

    /** Null: the default zone, one chunk behind the machine. */
    @Nullable
    private MiningZone zone;
    @Nullable
    private List<MiningZone.Slice> slices;

    private boolean running;
    private boolean started;
    private boolean done;
    private boolean removeFluids;
    private final RigFilter filter = new RigFilter();
    /** The player who placed the Rig: it mines in their name. Null when no player placed it. */
    @Nullable
    private java.util.UUID ownerId;
    private String ownerName = "";
    /** Blocks a protection refused in this sweep (shown, never retried before the next Start). */
    private int refused;
    // This wake's breaker and protected mods (not saved).
    @Nullable
    private net.minecraft.server.level.ServerPlayer breaker;
    private java.util.Set<String> protectedMods = java.util.Set.of();
    /**
     * Blocks the players brought into the filter window (from the inventory
     * or a recipe viewer), newest first: each heads the window's tree with its
     * tags. Shared by every player, kept with the Rig, not part of the filter.
     */
    private final List<Block> samples = new java.util.ArrayList<>();
    /** Slice being mined, -1 when none is chosen yet. */
    private int sliceIndex = -1;
    /**
     * With a chunk-loading module (ADR-042): the chunk of the next slice to
     * mine, which no player keeps loaded; held until it loads. Per wake.
     */
    @org.jetbrains.annotations.Nullable
    private ChunkPos loadTarget;
    private int layerY;
    private int cellIndex;
    private BitSet completed = new BitSet();
    /** Blocks mined per kind since their last KOIOS operation. */
    private final Map<String, Integer> minedCounts = new HashMap<>();

    // Last wake (not saved).
    private boolean progressed;
    private boolean waitingChunks;
    /** Chunks of the zone loaded on the server, counted at most once a second for the terminal. */
    private int loadedChunks;
    private long loadedChunksTick = Long.MIN_VALUE;

    public QuantumMiningRigBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.QUANTUM_MINING_RIG.get(), pos, state, 0, BUFFER_SLOTS);
    }

    @Override
    protected int operationXp() {
        return IndustryBalance.MINE_BASE_XP;
    }

    // --- Zone ---

    /** The zone the Rig mines (the default one until a zone is set). */
    public MiningZone zone() {
        if (zone == null) {
            int bottom = level != null ? level.getMinBuildHeight() : worldPosition.getY();
            return MiningZone.behind(worldPosition, zoneDirection(), MiningZone.DEFAULT_SIDE, bottom);
        }
        return zone;
    }

    /** The longest side a zone may have on this server (server config). */
    public int maxSide() {
        return io.lakio.krios.core.config.KriosConfig.get(level != null ? level.getServer() : null,
                io.lakio.krios.industry.IndustryConfig.RIG_MAX_SIDE);
    }

    /** The zone as extents behind the machine, what the zone map draws. */
    public MiningZone.Extents extents() {
        return zone().extents(worldPosition, zoneDirection());
    }

    /**
     * The zone map's Apply: the nearest drawable zone to {@code wanted}
     * (the machine's column kept, sides of {@link IndustryBalance#RIG_MAX_SIDE}
     * at most, heights inside the world). A new zone pauses the Rig, the
     * next Start sweeps it from the top; the same zone changes nothing.
     *
     * @return true when the zone changed
     */
    public boolean applyZone(MiningZone.Extents wanted) {
        if (level == null) {
            return false;
        }
        MiningZone.Extents extents = wanted.clamp(maxSide(), level.getMinBuildHeight(),
                level.getMaxBuildHeight() - 1);
        MiningZone next = MiningZone.of(worldPosition, zoneDirection(), extents);
        if (next.equals(zone())) {
            return false;
        }
        setZone(next);
        kick();
        return true;
    }

    /** Sets the zone (the zone map, tests): progress restarts and the Rig pauses. */
    public void setZone(MiningZone zone) {
        this.zone = zone;
        slices = null;
        loadedChunksTick = Long.MIN_VALUE;
        running = false;
        resetProgress();
        setChanged();
        syncToClients();
    }

    private List<MiningZone.Slice> slices() {
        if (slices == null) {
            slices = zone().slices();
        }
        return slices;
    }

    @Override
    protected boolean zoneResizable() {
        return false;
    }

    @Override
    protected int maxEdge() {
        return MiningZone.DEFAULT_SIDE;
    }

    @Override
    public BoundingBox zoneBounds() {
        MiningZone z = zone();
        return new BoundingBox(z.minX(), z.minY(), z.minZ(), z.maxX(), z.maxY(), z.maxZ());
    }

    // --- Owner ---

    /** The player who placed the Rig becomes the one it mines for. */
    public void setOwner(com.mojang.authlib.GameProfile profile) {
        ownerId = profile.getId();
        ownerName = profile.getName();
        setChanged();
        syncToClients();
    }

    /** The profile the Rig breaks blocks with: its owner's, or the Krios fake player's. */
    public com.mojang.authlib.GameProfile breakerProfile() {
        return ownerId != null ? new com.mojang.authlib.GameProfile(ownerId, ownerName) : Constants.FAKE_PLAYER_PROFILE;
    }

    /** The owner's name for the terminal; empty when no player placed the Rig. */
    public String ownerName() {
        return ownerId != null ? ownerName : "";
    }

    public int refused() {
        return refused;
    }

    private void resetProgress() {
        refused = 0;
        done = false;
        sliceIndex = -1;
        cellIndex = 0;
        completed = new BitSet();
    }

    // --- Buttons ---

    /** The filter as it stands (the terminal's Checked view reads it from the update tag). */
    public RigFilter filter() {
        return filter;
    }

    /** The blocks brought into the filter window, newest first. */
    public List<Block> samples() {
        return java.util.Collections.unmodifiableList(samples);
    }

    /**
     * A block brought in goes first (one already there moves up); a new one
     * is refused once the list is full. A block leaves on its cross. The
     * filter does not change, so the Rig keeps running.
     */
    private void editSamples(int id) {
        int index = RigFilter.index(id);
        if (index >= BuiltInRegistries.BLOCK.size()) {
            return;
        }
        Block block = BuiltInRegistries.BLOCK.byId(index);
        if (block.defaultBlockState().isAir()) {
            return;
        }
        boolean had = samples.remove(block);
        if (RigFilter.op(id) == RigFilter.OP_ADD_SAMPLE) {
            if (!had && samples.size() >= IndustryBalance.RIG_MAX_SAMPLES) {
                return;
            }
            samples.add(0, block);
        } else if (!had) {
            return;
        }
        setChanged();
        syncToClients();
    }

    /** A filter edit: progress restarts from the top and the Rig pauses, as for a new zone. */
    private void filterChanged() {
        running = false;
        resetProgress();
        setChanged();
        syncToClients();
    }

    @Override
    protected boolean handleMachineButton(int id) {
        if (RigFilter.isSampleButton(id)) {
            editSamples(id);
            return true;
        }
        if (RigFilter.isButton(id)) {
            if (filter.apply(id)) {
                filterChanged();
            }
            return true;
        }
        if (id == BUTTON_FILTER_CLEAR) {
            if (!filter.isEmpty()) {
                filter.clear();
                filterChanged();
            }
            return true;
        }
        switch (id) {
            case BUTTON_START_PAUSE -> {
                if (running) {
                    running = false;
                } else {
                    // Every start sweeps the zone again from the top (user, first
                    // play test): what was dug passes for free, what appeared
                    // since (or was missed) is mined.
                    resetProgress();
                    running = true;
                    started = true;
                    wakeSoon();
                }
            }
            case BUTTON_FLUIDS -> removeFluids = !removeFluids;
            default -> {
                return false;
            }
        }
        setChanged();
        kick();
        return true;
    }

    public boolean isRunning() {
        return running;
    }

    public boolean isDone() {
        return done;
    }

    // --- Work ---

    @Override
    protected void work(ServerLevel level, Work work) {
        progressed = false;
        waitingChunks = false;
        loadTarget = null;
        if (!running) {
            return;
        }
        List<MiningZone.Slice> all = slices();
        // Silk Touch wins over Fortune, as in vanilla; inert off the network like every module.
        boolean silk = work.online && modulePoints(ModuleType.SILK_TOUCH) > 0;
        ItemStack[] tools = tools(level, silk ? 0 : work.yieldPoints, silk);
        breaker = null;
        protectedMods = new java.util.HashSet<>(io.lakio.krios.core.config.KriosConfig.get(level.getServer(),
                io.lakio.krios.industry.IndustryConfig.RIG_PROTECTED_MODS));
        int units = IndustryBalance.rigWakeUnits(work.budget, work.speedPoints);
        // Air costs no time: the reads are what bounds a wake then.
        int reads = 0;
        while (units > 0 && reads < IndustryBalance.RIG_MAX_READS_PER_WAKE) {
            if (sliceIndex >= all.size()) {
                sliceIndex = -1;
            }
            if ((sliceIndex < 0 || completed.get(sliceIndex) || !isLoaded(level, all.get(sliceIndex)))
                    && !pickSlice(level, all, work.chunkLoading)) {
                break;
            }
            MiningZone.Slice slice = all.get(sliceIndex);
            reads++;
            if (cellIndex == 0 && skipEmptySection(level, slice)) {
                progressed = true;
                continue;
            }
            int spent = mineCell(level, work, slice.cell(layerY, cellIndex), tools);
            if (spent < 0) {
                break;
            }
            units -= spent;
            progressed = true;
            advance(slice);
        }
        if (progressed) {
            setChanged();
        }
    }

    /** Chunks of the zone the server holds now, recounted once a second. */
    private int loadedChunks() {
        long now = level.getGameTime();
        if (loadedChunksTick == Long.MIN_VALUE || now - loadedChunksTick >= 20 || now < loadedChunksTick) {
            loadedChunksTick = now;
            int count = 0;
            for (MiningZone.Slice slice : slices()) {
                if (isLoaded(level, slice)) {
                    count++;
                }
            }
            loadedChunks = count;
        }
        return loadedChunks;
    }

    private static boolean isLoaded(Level level, MiningZone.Slice slice) {
        return level.hasChunk(slice.chunkX(), slice.chunkZ());
    }

    /**
     * Chooses the next slice: the current one while it is unfinished and
     * loaded, else the next unfinished loaded one (from the top again).
     * False when none is left to mine now: done, or waiting for chunks.
     */
    private boolean pickSlice(Level level, List<MiningZone.Slice> all, boolean chunkLoading) {
        int count = all.size();
        int start = Math.max(0, sliceIndex);
        for (int i = 0; i < count; i++) {
            int candidate = (start + i) % count;
            if (!completed.get(candidate) && isLoaded(level, all.get(candidate))) {
                if (candidate != sliceIndex) {
                    sliceIndex = candidate;
                    layerY = zone().maxY();
                    cellIndex = 0;
                }
                return true;
            }
        }
        if (completed.cardinality() >= count) {
            running = false;
            done = true;
            sliceIndex = -1;
            setChanged();
        } else {
            waitingChunks = true;
            if (chunkLoading) {
                // No player keeps the rest loaded: the module loads the next slice's chunk.
                for (int i = 0; i < count; i++) {
                    int candidate = (start + i) % count;
                    if (!completed.get(candidate)) {
                        loadTarget = new ChunkPos(all.get(candidate).chunkX(), all.get(candidate).chunkZ());
                        break;
                    }
                }
            }
        }
        return false;
    }

    /** The Rig holds its own chunk and the one it works (or is about to): two chunks. */
    @Override
    protected Set<ChunkPos> chunksToHold() {
        Set<ChunkPos> chunks = new HashSet<>();
        chunks.add(new ChunkPos(worldPosition));
        List<MiningZone.Slice> all = slices();
        if (running && sliceIndex >= 0 && sliceIndex < all.size()) {
            chunks.add(new ChunkPos(all.get(sliceIndex).chunkX(), all.get(sliceIndex).chunkZ()));
        }
        if (loadTarget != null) {
            chunks.add(loadTarget);
        }
        return chunks;
    }

    /** What the Rig takes: every zone machine's modules, and Silk Touch (ADR-040). */
    public static boolean acceptsModule(ModuleType type) {
        return type.fitsZoneMachine() || type == ModuleType.SILK_TOUCH;
    }

    /**
     * At the start of a layer: when the chunk section holding it has only
     * air, the Rig drops below the section in one read instead of reading
     * its cells (a dug pit sweeps again in an instant).
     */
    private boolean skipEmptySection(Level level, MiningZone.Slice slice) {
        if (level.isOutsideBuildHeight(layerY)) {
            return false;
        }
        int sectionIndex = level.getSectionIndex(layerY);
        LevelChunkSection section = level.getChunk(slice.chunkX(), slice.chunkZ()).getSection(sectionIndex);
        if (!section.hasOnlyAir()) {
            return false;
        }
        layerY = SectionPos.sectionToBlockCoord(level.getSectionYFromSectionIndex(sectionIndex)) - 1;
        if (layerY < zone().minY()) {
            completed.set(sliceIndex);
        }
        return true;
    }

    private void advance(MiningZone.Slice slice) {
        if (++cellIndex < slice.cellsPerLayer()) {
            return;
        }
        cellIndex = 0;
        if (--layerY < zone().minY()) {
            completed.set(sliceIndex);
        }
    }

    /** One cell: the time units it took, or -1 when the Rig must stop (buffer full, no energy). */
    private int mineCell(ServerLevel level, Work work, BlockPos pos, ItemStack[] tools) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return 0;
        }
        if (isProtected(level, pos, state)) {
            return IndustryBalance.SKIP_TIME_UNITS;
        }
        FluidState fluid = state.getFluidState();
        if (state.getBlock() instanceof LiquidBlock) {
            if (!removeFluids) {
                return IndustryBalance.SKIP_TIME_UNITS;
            }
            if (fluid.isSource() && !energy.consume(
                    cost(level, IndustryBalance.FLUID_REMOVE_ENERGY, work.efficiencyPermille))) {
                work.starved = true;
                return -1;
            }
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            return IndustryBalance.SKIP_TIME_UNITS;
        }
        if (!filter.matches(state)) {
            // Under a filter the rest stays in place; sorting it out takes its 1/16.
            return IndustryBalance.SKIP_TIME_UNITS;
        }
        ItemStack tool = toolFor(state, tools);
        if (refuses(state, protectedMods) || !mayBreak(level, pos, state, tool)) {
            // The server protects the block's mod, or a claim, spawn protection or the
            // world border refused the owner: the block stays, counted for the terminal.
            refused++;
            return IndustryBalance.SKIP_TIME_UNITS;
        }
        int energyCost = cost(level, IndustryBalance.mineEnergy(state.getDestroySpeed(level, pos)),
                work.efficiencyPermille);
        if (energy.getStored() < energyCost) {
            work.starved = true;
            return -1;
        }
        BlockEntity blockEntity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
        List<ItemStack> drops = Block.getDrops(state, level, pos, blockEntity, null, tool);
        if (!stow(drops, true)) {
            work.blocked = true;
            return -1;
        }
        energy.consume(energyCost);
        stow(drops, false);
        BlockState after = removeFluids || fluid.isEmpty() ? Blocks.AIR.defaultBlockState() : fluid.createLegacyBlock();
        level.setBlock(pos, after, Block.UPDATE_ALL);
        if (blockEntity != null) {
            catchSpills(level, pos);
        }
        countMined(work, state);
        work.actions++;
        return IndustryBalance.MINE_TIME_UNITS;
    }

    /**
     * Never mined (ADR-040): unbreakable blocks, the protected tag, and the
     * Krios infrastructure — conduits, casings, cores, machines: what
     * carries the network or holds a block entity. Krios ores are mined
     * like any other (user, first play test).
     */
    public static boolean isProtected(Level level, BlockPos pos, BlockState state) {
        return state.getDestroySpeed(level, pos) < 0
                || state.is(PROTECTED)
                || isKriosInfrastructure(state);
    }

    /**
     * A block of a mod the server config protects, by mod id: never mined,
     * and counted with the refusals so the player sees why it stays (user,
     * PR 4 play test), where the blocks above pass silently.
     */
    public static boolean refuses(BlockState state, java.util.Set<String> mods) {
        return !mods.isEmpty() && mods.contains(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace());
    }

    /**
     * Whether the owner may break this block: asked through a fake player
     * carrying their profile and holding the tool, once per block.
     */
    private boolean mayBreak(ServerLevel level, BlockPos pos, BlockState state, ItemStack tool) {
        if (breaker == null) {
            breaker = io.lakio.krios.industry.platform.IndustryServices.FAKE_PLAYERS.get(level, breakerProfile());
        }
        breaker.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, tool);
        return io.lakio.krios.industry.platform.IndustryServices.FAKE_PLAYERS.mayBreak(level, pos, state, breaker);
    }

    private static boolean isKriosInfrastructure(BlockState state) {
        return (state.getBlock() instanceof io.lakio.krios.core.network.NetworkConductor || state.hasBlockEntity())
                && BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().startsWith("krios");
    }

    /** This wake's tools: Silk Touch with the module, else Fortune at the counted Yield points. */
    private static ItemStack[] tools(ServerLevel level, int fortune, boolean silk) {
        ItemStack[] tools = new ItemStack[TOOLS.length];
        var enchantments = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        for (int i = 0; i < TOOLS.length; i++) {
            tools[i] = new ItemStack(TOOLS[i]);
            if (silk) {
                tools[i].enchant(enchantments.getOrThrow(Enchantments.SILK_TOUCH), 1);
            } else if (fortune > 0) {
                tools[i].enchant(enchantments.getOrThrow(Enchantments.FORTUNE), fortune);
            }
        }
        return tools;
    }

    /** The first tool made for the block, the pickaxe when none is. */
    private static ItemStack toolFor(BlockState state, ItemStack[] tools) {
        for (ItemStack tool : tools) {
            if (tool.isCorrectToolForDrops(state) || tool.getDestroySpeed(state) > 1.0F) {
                return tool;
            }
        }
        return tools[0];
    }

    /**
     * What a mined container spilled where it stood, into the buffer; what
     * does not fit stays on the ground.
     */
    private void catchSpills(ServerLevel level, BlockPos pos) {
        ItemStack[] buffer = bufferView(false);
        for (ItemEntity spill : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1.0),
                entity -> entity.isAlive() && entity.tickCount == 0)) {
            ItemStack rest = merge(buffer, spill.getItem().copy());
            if (rest.isEmpty()) {
                spill.discard();
            } else {
                spill.setItem(rest);
            }
        }
        commitBuffer(buffer);
    }

    private void countMined(Work work, BlockState state) {
        String key = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        int count = minedCounts.merge(key, 1, Integer::sum);
        if (count >= IndustryBalance.MINE_BLOCKS_PER_OPERATION) {
            minedCounts.put(key, count - IndustryBalance.MINE_BLOCKS_PER_OPERATION);
            work.report("mine:" + key);
        }
    }

    @Override
    protected int nextDelay(Work work) {
        return running && progressed ? IndustryBalance.ZONE_ACTIVE_DELAY_TICKS : IndustryBalance.ZONE_IDLE_DELAY_TICKS;
    }

    @Override
    protected boolean isWorking(Work work) {
        return progressed;
    }

    @Override
    protected int idleState() {
        if (running) {
            return waitingChunks ? STATE_WAITING_CHUNKS : STATE_WAITING_ORDER;
        }
        return done ? STATE_DONE : started ? STATE_PAUSED : STATE_WAITING_ORDER;
    }

    // --- Synced data ---

    /** Progress over the whole zone, permille: finished chunks plus the current one's layers. */
    private int progressPermille() {
        int count = slices().size();
        if (done) {
            return 1000;
        }
        double finished = completed.cardinality();
        if (sliceIndex >= 0 && !completed.get(sliceIndex)) {
            MiningZone z = zone();
            finished += (double) (z.maxY() - layerY) / z.layers();
        }
        return (int) Math.min(1000, finished * 1000 / count);
    }

    @Override
    protected int dataCount() {
        return DATA_COUNT;
    }

    @Override
    protected int machineData(int index) {
        if (level == null) {
            return 0;
        }
        MiningZone z = zone();
        if (index >= DATA_LEFT && index <= DATA_DEPTH) {
            MiningZone.Extents e = extents();
            return index == DATA_LEFT ? e.left() : index == DATA_RIGHT ? e.right() : e.depth();
        }
        return switch (index - BASE_DATA_COUNT) {
            case 0 -> (running ? FLAG_RUNNING : 0) | (removeFluids ? FLAG_FLUIDS : 0) | (done ? FLAG_DONE : 0)
                    | (started ? FLAG_STARTED : 0);
            case 1 -> completed.cardinality();
            case 2 -> slices().size();
            case 3 -> sliceIndex >= 0 ? layerY : z.maxY();
            case 4 -> progressPermille();
            case 5 -> z.sizeX();
            case 6 -> z.sizeZ();
            case 7 -> z.minY();
            case 8 -> z.maxY();
            case 12 -> loadedChunks();
            case 13 -> filter.size();
            case 14 -> refused;
            case 15 -> maxSide();
            default -> super.machineData(index);
        };
    }

    // --- Persistence (the zone also rides the update tag, for the hologram) ---

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        if (zone != null) {
            zone.save(tag);
        }
        filter.save(tag);
        saveSamples(tag);
        saveOwner(tag);
        return tag;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (zone != null) {
            zone.save(tag);
        }
        tag.putBoolean("Running", running);
        tag.putBoolean("Started", started);
        tag.putBoolean("Done", done);
        tag.putBoolean("RemoveFluids", removeFluids);
        filter.save(tag);
        saveSamples(tag);
        saveOwner(tag);
        tag.putInt("Refused", refused);
        tag.putInt("Slice", sliceIndex);
        tag.putInt("LayerY", layerY);
        tag.putInt("Cell", cellIndex);
        tag.putLongArray("Completed", completed.toLongArray());
        CompoundTag mined = new CompoundTag();
        minedCounts.forEach((key, count) -> {
            if (count > 0) {
                mined.putInt(key, count);
            }
        });
        tag.put("Mined", mined);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        zone = MiningZone.load(tag);
        slices = null;
        running = tag.getBoolean("Running");
        started = tag.getBoolean("Started");
        done = tag.getBoolean("Done");
        removeFluids = tag.getBoolean("RemoveFluids");
        filter.load(tag);
        ownerId = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        ownerName = tag.getString("OwnerName");
        refused = tag.getInt("Refused");
        samples.clear();
        for (net.minecraft.nbt.Tag entry : tag.getList("FilterSamples", net.minecraft.nbt.Tag.TAG_STRING)) {
            net.minecraft.resources.ResourceLocation key = net.minecraft.resources.ResourceLocation.tryParse(
                    entry.getAsString());
            if (key != null && BuiltInRegistries.BLOCK.containsKey(key)
                    && samples.size() < IndustryBalance.RIG_MAX_SAMPLES) {
                samples.add(BuiltInRegistries.BLOCK.get(key));
            }
        }
        sliceIndex = tag.contains("Slice") ? tag.getInt("Slice") : -1;
        layerY = tag.getInt("LayerY");
        cellIndex = tag.getInt("Cell");
        completed = BitSet.valueOf(tag.getLongArray("Completed"));
        minedCounts.clear();
        CompoundTag mined = tag.getCompound("Mined");
        for (String key : mined.getAllKeys()) {
            minedCounts.put(key, mined.getInt(key));
        }
    }

    private void saveOwner(CompoundTag tag) {
        if (ownerId != null) {
            tag.putUUID("Owner", ownerId);
            tag.putString("OwnerName", ownerName);
        }
    }

    private void saveSamples(CompoundTag tag) {
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        for (Block block : samples) {
            list.add(net.minecraft.nbt.StringTag.valueOf(BuiltInRegistries.BLOCK.getKey(block).toString()));
        }
        tag.put("FilterSamples", list);
    }

    // --- MenuProvider ---

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.krios_industry.quantum_mining_rig");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new QuantumMiningRigMenu(containerId, playerInventory, this, dataAccess);
    }
}
