package io.lakio.krios.core.koios;

import io.lakio.krios.core.energy.EnergyStats;
import io.lakio.krios.core.energy.PassiveGenerator;
import io.lakio.krios.core.network.EnergyPort;
import io.lakio.krios.core.network.Network;
import io.lakio.krios.core.network.NetworkManager;
import io.lakio.krios.core.network.NetworkNode;
import io.lakio.krios.core.registry.ModBlockEntities;
import io.lakio.krios.core.registry.ModDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class KoiosCoreBlockEntity extends BlockEntity
        implements MenuProvider, NetworkNode, EnergyPort, EnergyStats {

    // Block events driving the client-side head animations (vanilla blockEvent
    // channel — no custom packets, no per-tick sync).
    public static final int EVENT_PULSE = 1;
    public static final int EVENT_LEVEL_UP = 2;
    public static final int EVENT_BOOT = 3;
    /** Critical breakthrough paid: the big tier-up sequence (param = new tier). */
    public static final int EVENT_TIER_UP = 4;
    // Art direction: learning pulses aggregate at scale, max ~1/s. Ops
    // accumulate between pulses and ride the event param so the client can
    // read batch size (a busy factory keeps the activity LED lit longer).
    private static final int PULSE_MIN_INTERVAL_TICKS = 20;

    private int xp;
    /** Hardware tier of this core (1..MAX_TIER); rides KoiosData on drops. */
    private int tier = 1;
    private int koiosLevel = 1;
    /** Which face of the shell displays the AI's head; null = none yet. */
    @Nullable
    private Direction screenSide;
    private long lastPulseGameTime;
    /** Ops since the last pulse fired; visual only, never saved. */
    private int pendingPulseOps;
    /**
     * Derived from the graph, never saved: true while this core shares a
     * component with another active controller (one core per network). The
     * client renders TV static + a red error panel over the face.
     */
    private boolean networkFault;

    /** The miniature generator (ADR-053): its reserve refills with the game time, read when drawn from. */
    private final PassiveGenerator generator = new PassiveGenerator(
            KoiosBalance.GENERATOR_RATE_PER_TICK, KoiosBalance.GENERATOR_RESERVE);
    /** Client-side animation clocks, set by triggerEvent. */
    private final KoiosHeadClock headClock = new KoiosHeadClock();
    /** Diversity received via update tag (client); -1 = compute locally. */
    private int clientDiversity = -1;
    private final KoiosEnergyHealth energyHealth = new KoiosEnergyHealth(this);

    // Sliding diversity window (design: diminishing returns on repetition,
    // recovers as operations vary).
    private final DiversityWindow window = new DiversityWindow();
    /**
     * Codex badge state: the visible-entry signature the codex was last
     * opened at (see CodexPanel.visibleSignature). Written through the
     * menu's button channel; per-core by design (v0 — in multiplayer one
     * reader clears the dot for the structure, acceptable for now).
     */
    private int codexSeen;

    private final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> koiosLevel;
                case 1 -> isFormed() ? 1 : 0;
                case 2 -> diversityPermille();
                case 3 -> xp & 0xFFFF;
                case 4 -> (xp >> 16) & 0xFFFF;
                // 5..6: the raw numbers behind the diversity gauge (tooltip).
                case 5 -> window.distinct();
                case 6 -> window.fill();
                // 7..8: network energy health (KOIOS alerts).
                case 7 -> energyHealth.permille();
                case 8 -> energyHealth.deficit() ? 1 : 0;
                case 9 -> tier;
                // 10: codex badge — the visible-entry signature last seen.
                case 10 -> codexSeen;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            // Server-authoritative; menus never write back.
        }

        @Override
        public int getCount() {
            return KoiosCoreMenu.DATA_COUNT;
        }
    };

    public KoiosCoreBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.KOIOS_CORE.get(), pos, state);
    }

    // --- Network node: the core is the network's controller ---

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (!level.isClientSide) {
            // Starts the generator's clock, formed or not: without a first read, a core nothing draws from would make nothing.
            generator.stored(level.getGameTime());
            NetworkManager.addNode(this);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && !level.isClientSide) {
            NetworkManager.removeNode(this);
        }
    }

    @Override
    public BlockPos networkPos() {
        return worldPosition;
    }

    @Override
    public Level networkLevel() {
        return level;
    }

    @Override
    public boolean isController() {
        return true;
    }

    @Override
    public boolean isActiveController() {
        return isFormed();
    }

    @Override
    public void onNetworkChanged(Network network) {
        boolean fault = network.isFault();
        if (fault != networkFault) {
            networkFault = fault;
            syncToClients();
        }
    }

    public boolean isNetworkFault() {
        return networkFault;
    }

    // --- Miniature generator: a port of the network's pool (ADR-053) ---

    @Override
    public int extractNetworkEnergy(int max) {
        if (level == null) {
            return 0;
        }
        int taken = generator.extract(max, level.getGameTime());
        if (taken > 0) {
            // Not setChanged: a working network draws every tick, and its comparator scan serves nothing here.
            NetworkManager.markUnsaved(level, worldPosition);
        }
        return taken;
    }

    /** A machine leaves the pieces their share: it would take every E the generator makes, and they would wait (ADR-059). */
    @Override
    public int extractNetworkEnergy(int max, NetworkNode requester) {
        int open = storedNetworkEnergy() - (requester.isMachine() ? KoiosBalance.GENERATOR_KEPT_FOR_PIECES : 0);
        return extractNetworkEnergy(Math.min(max, open));
    }

    @Override
    public int storedNetworkEnergy() {
        return level == null ? 0 : generator.stored(level.getGameTime());
    }

    @Override
    public int networkEnergyCapacity() {
        return generator.capacity();
    }

    @Override
    public int energyDrawPerTick() {
        return 0;
    }

    /** What the generator makes while its reserve has room. */
    @Override
    public int energySupplyPerTick() {
        return storedNetworkEnergy() < generator.capacity() ? generator.ratePerTick() : 0;
    }

    @Override
    public int energyConsumedPerTick() {
        return 0;
    }

    @Override
    public boolean energyStarved() {
        return false;
    }

    @Override
    public int energyStored() {
        return storedNetworkEnergy();
    }

    @Override
    public int energyCapacity() {
        return generator.capacity();
    }

    @Override
    public boolean isMachineBuffer() {
        return false;
    }

    // --- Learning ---

    /**
     * Data XP entry point, called by machines on completed operations. The
     * key identifies the operation for the diversity window (recipe id,
     * "burn:&lt;item&gt;", ...).
     */
    public void reportOperations(String key, int count, int baseXp) {
        if (!isFormed()) {
            return;
        }
        int cap = KoiosBalance.xpCap(tier);
        for (int i = 0; i < count && xp < cap; i++) {
            xp = Math.min(cap, xp + KoiosBalance.scaledOpXp(level, baseXp, window.factorPermille(key)));
            window.push(key);
        }
        int previousLevel = koiosLevel;
        koiosLevel = KoiosBalance.levelForXp(xp, tier);
        setChanged();
        if (level == null) {
            return;
        }
        long now = level.getGameTime();
        pendingPulseOps += count;
        if (now - lastPulseGameTime >= PULSE_MIN_INTERVAL_TICKS) {
            lastPulseGameTime = now;
            // Capped: the client only needs a coarse busy read, and 255
            // keeps the param byte-safe on any packet encoding.
            level.blockEvent(worldPosition, getBlockState().getBlock(), EVENT_PULSE,
                    Math.min(pendingPulseOps, 255));
            pendingPulseOps = 0;
        }
        if (koiosLevel > previousLevel) {
            level.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.7F, 1.3F);
            level.blockEvent(worldPosition, getBlockState().getBlock(), EVENT_LEVEL_UP, koiosLevel);
            syncToClients();
        }
    }

    public int getKoiosLevel() {
        return koiosLevel;
    }

    public int getXp() {
        return xp;
    }

    /**
     * Admin entry point (/koios command): sets data XP directly, bypassing
     * the diversity window. Lowering XP is allowed (re-testing gates).
     */
    public void setXpAdmin(int newXp) {
        int clamped = Math.max(0, Math.min(KoiosBalance.xpCap(tier), newXp));
        if (clamped == xp) {
            return;
        }
        int previousLevel = koiosLevel;
        xp = clamped;
        koiosLevel = KoiosBalance.levelForXp(xp, tier);
        setChanged();
        if (level != null && koiosLevel > previousLevel) {
            level.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.7F, 1.3F);
            level.blockEvent(worldPosition, getBlockState().getBlock(), EVENT_LEVEL_UP, koiosLevel);
        }
        syncToClients();
    }

    /** Admin tier set (testing); recomputes the level, clamps XP down never. */
    public void setTierAdmin(int newTier) {
        tier = Math.max(1, Math.min(KoiosBalance.MAX_TIER, newTier));
        koiosLevel = KoiosBalance.levelForXp(xp, tier);
        setChanged();
        syncToClients();
    }

    public int getTier() {
        return tier;
    }

    /**
     * XP sits at the tier's critical threshold: the breakthrough is
     * payable — or announced as coming soon while the next tier's curve
     * does not exist yet.
     */
    public boolean isCriticalPending() {
        return isFormed() && tier < KoiosBalance.MAX_TIER && xp >= KoiosBalance.xpCap(tier);
    }

    /**
     * The critical breakthrough (design 2026-09-30): XP is a threshold —
     * never consumed — and the caller consumes the compute chip on true.
     * The new tier reopens the level curve (the paid critical level is
     * acquired on the spot) and fires the in-world tier-up sequence.
     */
    public boolean tryBreakthrough() {
        if (!isCriticalPending() || !KoiosBalance.hasTierCurve(tier + 1) || level == null) {
            return false;
        }
        tier++;
        koiosLevel = KoiosBalance.levelForXp(xp, tier);
        setChanged();
        level.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 1.1F);
        level.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.8F, 0.9F);
        level.blockEvent(worldPosition, getBlockState().getBlock(), EVENT_TIER_UP, tier);
        syncToClients();
        return true;
    }

    /** The codex was opened at this visible-entry signature (badge reset). */
    public void codexOpened(int signature) {
        if (signature != codexSeen) {
            codexSeen = signature;
            setChanged();
        }
    }

    public boolean isFormed() {
        // Read the LIVE world state, never the BE's cached one. When the
        // core entity is born inside another block's place/remove cascade
        // (replacing a casing, /setblock, structure paste), the formation
        // setBlock nests inside the outer setBlockState, and vanilla then
        // finishes the outer frame by clobbering the cache with its stale
        // pre-formation state — a core that looks formed in the world but
        // answers false here silently invalidates the whole network (no
        // controller, no XP, no energy pool, machines fall back offline).
        BlockState state = level != null
                ? level.getBlockState(worldPosition) : getBlockState();
        return state.hasProperty(KoiosCoreBlock.FORMED)
                && state.getValue(KoiosCoreBlock.FORMED);
    }

    /** Distinct operations over window fill, per-mille — the GUI's diversity gauge. */
    public int diversityPermille() {
        return window.diversityPermille();
    }

    /** Renderer-side diversity: the synced value on the client, live on the server. */
    public int displayDiversityPermille() {
        return clientDiversity >= 0 ? clientDiversity : diversityPermille();
    }

    /**
     * Called by machines on starved-state transitions (event-driven, the
     * core never ticks — ADR-012): resync the in-world screen only when the
     * network-wide verdict actually changed.
     */
    public void energyStateChanged() {
        if (level == null || level.isClientSide) {
            return;
        }
        if (energyHealth.deficitChanged()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /** Renderer-side energy health (synced on the client, live on the server). */
    public int displayEnergyPermille() {
        return energyHealth.displayPermille(level != null && level.isClientSide);
    }

    public boolean displayEnergyDeficit() {
        return energyHealth.displayDeficit(level != null && level.isClientSide);
    }

    // --- Multiblock ---

    /** Event-driven: called on placement, shell changes and GUI open. */
    public void revalidateStructure() {
        if (level == null || level.isClientSide) {
            return;
        }
        boolean formed = KoiosShell.isComplete(level, worldPosition);
        // Live state, same reason as isFormed(): comparing against a stale
        // cache both skips needed flips and makes the no-op setBlock below
        // unable to ever refresh that cache.
        BlockState state = level.getBlockState(worldPosition);
        if (!state.hasProperty(KoiosCoreBlock.FORMED)
                || state.getValue(KoiosCoreBlock.FORMED) == formed) {
            return;
        }
        level.setBlock(worldPosition, state.setValue(KoiosCoreBlock.FORMED, formed), 3);
        // The structure becomes one entity: flip all casings with it.
        KoiosShell.setFormed(level, worldPosition, formed);
        // Controller activity follows FORMED — recompute the component.
        NetworkManager.nodeChanged(this);
        if (formed) {
            if (screenSide == null) {
                screenSide = KoiosShell.screenSideTowardBuilder(level, worldPosition);
            }
            level.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.6F, 1.2F);
            level.blockEvent(worldPosition, getBlockState().getBlock(), EVENT_BOOT, 0);
        } else {
            level.playSound(null, worldPosition, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.6F, 1.0F);
        }
        syncToClients();
    }

    /** Called by the core block when it is broken while formed. */
    public void releaseShell() {
        if (level != null && !level.isClientSide) {
            KoiosShell.setFormed(level, worldPosition, false);
        }
    }

    @Nullable
    public Direction getScreenSide() {
        return screenSide;
    }

    public void setScreenSide(Direction side) {
        if (screenSide != side) {
            screenSide = side;
            setChanged();
            syncToClients();
        }
    }

    private void syncToClients() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    // --- MenuProvider ---

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.krios_core.koios_core");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new KoiosCoreMenu(containerId, playerInventory, this, dataAccess);
    }

    // --- Client head animations (see KoiosCoreRenderer) ---

    @Override
    public boolean triggerEvent(int id, int param) {
        long now = level == null ? 0 : level.getGameTime();
        return headClock.trigger(id, param, now) || super.triggerEvent(id, param);
    }

    public KoiosHeadClock headClock() {
        return headClock;
    }

    // --- Persistence and client sync ---

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("DataXp", xp);
        tag.putInt("Tier", tier);
        tag.putInt("CodexSeen", codexSeen);
        generator.save(tag);
        if (screenSide != null) {
            tag.putInt("ScreenSide", screenSide.get3DDataValue());
        }
        ListTag list = new ListTag();
        for (String key : window.keys()) {
            list.add(StringTag.valueOf(key));
        }
        tag.put("Window", list);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        // Pre-tier saves carry no Tier key: they are tier 1 cores.
        tier = Math.max(1, Math.min(KoiosBalance.MAX_TIER,
                tag.contains("Tier") ? tag.getInt("Tier") : 1));
        xp = Math.min(KoiosBalance.xpCap(tier), tag.getInt("DataXp"));
        codexSeen = tag.getInt("CodexSeen");
        generator.load(tag);
        screenSide = tag.contains("ScreenSide") ? Direction.from3DDataValue(tag.getInt("ScreenSide")) : null;
        if (tag.contains("Div")) {
            clientDiversity = tag.getInt("Div");
        }
        energyHealth.readUpdate(tag);
        // Client-only in practice: the update tag carries the fault flag; on
        // the server the graph rederives it after load (never persisted).
        networkFault = tag.getBoolean("Fault");
        window.clear();
        ListTag list = tag.getList("Window", Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            window.push(list.getString(i));
        }
        koiosLevel = KoiosBalance.levelForXp(xp, tier);
    }

    /** Chunk-load / sendBlockUpdated payload: what the renderer needs. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("DataXp", xp);
        tag.putInt("Tier", tier);
        tag.putInt("Div", diversityPermille());
        energyHealth.writeUpdate(tag);
        if (screenSide != null) {
            tag.putInt("ScreenSide", screenSide.get3DDataValue());
        }
        if (networkFault) {
            tag.putBoolean("Fault", true);
        }
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // --- Item round-trip: a broken core keeps its learning on the drop ---

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        if (xp > 0 || tier > 1) {
            builder.set(ModDataComponents.KOIOS_DATA.get(), new KoiosData(xp, window.keys(), tier));
        }
    }

    @Override
    protected void applyImplicitComponents(BlockEntity.DataComponentInput input) {
        super.applyImplicitComponents(input);
        KoiosData data = input.get(ModDataComponents.KOIOS_DATA.get());
        // Replacement keeps max(existing, item) — tier first, then XP; the
        // progression is never lost (design).
        if (data != null && data.outranks(tier, xp)) {
            tier = Math.max(1, Math.min(KoiosBalance.MAX_TIER, data.tier()));
            xp = Math.min(KoiosBalance.xpCap(tier), data.xp());
            window.clear();
            for (String key : data.window()) {
                window.push(key);
            }
            koiosLevel = KoiosBalance.levelForXp(xp, tier);
        }
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove("DataXp");
        tag.remove("Window");
        tag.remove("Tier");
    }
}
