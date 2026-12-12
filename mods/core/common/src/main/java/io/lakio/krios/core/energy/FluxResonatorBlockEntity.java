package io.lakio.krios.core.energy;

import io.lakio.krios.core.config.KriosConfig;
import io.lakio.krios.core.koios.KoiosBalance;
import io.lakio.krios.core.network.EnergyPort;
import io.lakio.krios.core.network.Network;
import io.lakio.krios.core.network.NetworkManager;
import io.lakio.krios.core.network.NetworkNode;
import io.lakio.krios.core.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Flux Resonator (ADR-053): the inlet of other mods' energy. What a
 * cable pushes in is converted at the server's rate, held in a small
 * reserve and poured at once into the network's machines; the network
 * draws the rest from the reserve as from any producer. It never ticks:
 * everything happens when energy arrives or is asked for. No face is
 * closed and no rate is capped; a full reserve refuses, so nothing is lost.
 */
public class FluxResonatorBlockEntity extends BlockEntity implements NetworkNode, EnergyPort, EnergyStats {

    private final EnergyBuffer reserve = new EnergyBuffer(KoiosBalance.FLUX_RESONATOR_RESERVE, Integer.MAX_VALUE);
    private final FluxIntake intake = new FluxIntake();
    /** What came in lately, in E, for the diagnostic; never saved. */
    private final TickRate inflow = new TickRate();

    public FluxResonatorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FLUX_RESONATOR.get(), pos, state);
    }

    /**
     * Takes energy of another mod, in its own unit: returns how many units
     * were accepted, or would be when {@code simulate} is set. Each loader's
     * adapter (FE, TRE) calls this and nothing else.
     */
    public long receive(long offered, boolean simulate) {
        if (level == null || level.isClientSide) {
            return 0;
        }
        // First what the machines had no room for last time: a full reserve would otherwise refuse for good.
        // A simulated push does it too: the reserve is the resonator's own, whatever becomes of the push.
        pour();
        int rate = KriosConfig.permille(level.getServer(), KriosConfig.Key.ENERGY_CONVERSION);
        long accepted = intake.acceptable(offered, reserve.getCapacity() - reserve.getStored(), rate);
        if (simulate || accepted <= 0) {
            return accepted;
        }
        int made = intake.convert(accepted, rate);
        reserve.insert(made);
        inflow.add(level.getGameTime(), made);
        markUnsaved();
        pour();
        return accepted;
    }

    /** Offers the reserve to the network's machines; what they leave stays for the next draw. */
    private void pour() {
        Network network = NetworkManager.networkOf(this);
        if (network == null || reserve.getStored() == 0) {
            return;
        }
        int given = network.offerEnergy(reserve.getStored(), this);
        if (given > 0) {
            reserve.extract(given);
            markUnsaved();
        }
    }

    /** Not setChanged: a cable pushes every tick, and its comparator scan serves nothing here. */
    private void markUnsaved() {
        NetworkManager.markUnsaved(level, worldPosition);
    }

    // --- A port of the network's pool ---

    @Override
    public int extractNetworkEnergy(int max) {
        int taken = reserve.extract(max);
        if (taken > 0 && level != null) {
            markUnsaved();
        }
        return taken;
    }

    @Override
    public int storedNetworkEnergy() {
        return reserve.getStored();
    }

    @Override
    public int networkEnergyCapacity() {
        return reserve.getCapacity();
    }

    @Override
    public int energyDrawPerTick() {
        return 0;
    }

    /** Measured: what came in during the latest tick. */
    @Override
    public int energySupplyPerTick() {
        return level == null ? 0 : inflow.perTick(level.getGameTime());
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
        return reserve.getStored();
    }

    @Override
    public int energyCapacity() {
        return reserve.getCapacity();
    }

    @Override
    public boolean isMachineBuffer() {
        return false;
    }

    // --- Network node ---

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (!level.isClientSide) {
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
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        reserve.save(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        reserve.load(tag);
    }
}
