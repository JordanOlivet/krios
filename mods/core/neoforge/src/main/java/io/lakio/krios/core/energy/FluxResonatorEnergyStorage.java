package io.lakio.krios.core.energy;

import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * FE view of a Flux Resonator (ADR-053): other mods' cables may push,
 * never pull. A thin view built per query; the resonator converts and
 * decides how much fits.
 */
public record FluxResonatorEnergyStorage(FluxResonatorBlockEntity resonator) implements IEnergyStorage {

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        return (int) resonator.receive(maxReceive, simulate);
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        return 0;
    }

    @Override
    public int getEnergyStored() {
        return resonator.energyStored();
    }

    @Override
    public int getMaxEnergyStored() {
        return resonator.energyCapacity();
    }

    @Override
    public boolean canExtract() {
        return false;
    }

    @Override
    public boolean canReceive() {
        return true;
    }
}
