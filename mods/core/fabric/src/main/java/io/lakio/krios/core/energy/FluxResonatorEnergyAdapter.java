package io.lakio.krios.core.energy;

import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import team.reborn.energy.api.EnergyStorage;

/**
 * TRE view of a Flux Resonator (ADR-053): other mods' cables may push,
 * never pull. The resonator pours what it receives into its network at
 * once, which no transaction could take back: the units accepted wait
 * here and reach the resonator only when the transaction commits.
 * Built per query.
 */
public class FluxResonatorEnergyAdapter extends SnapshotParticipant<Long> implements EnergyStorage {

    private final FluxResonatorBlockEntity resonator;
    /** Units accepted in the open transaction. */
    private long pending;

    public FluxResonatorEnergyAdapter(FluxResonatorBlockEntity resonator) {
        this.resonator = resonator;
    }

    @Override
    public boolean supportsInsertion() {
        return true;
    }

    @Override
    public long insert(long maxAmount, TransactionContext transaction) {
        long asked = Math.min(maxAmount, Long.MAX_VALUE - pending);
        long fits = resonator.receive(pending + asked, true) - pending;
        if (fits <= 0) {
            return 0;
        }
        updateSnapshots(transaction);
        pending += fits;
        return fits;
    }

    @Override
    public boolean supportsExtraction() {
        return false;
    }

    @Override
    public long extract(long maxAmount, TransactionContext transaction) {
        return 0;
    }

    @Override
    public long getAmount() {
        return resonator.energyStored();
    }

    @Override
    public long getCapacity() {
        return resonator.energyCapacity();
    }

    @Override
    protected Long createSnapshot() {
        return pending;
    }

    @Override
    protected void readSnapshot(Long snapshot) {
        pending = snapshot;
    }

    @Override
    protected void onFinalCommit() {
        resonator.receive(pending, false);
        pending = 0;
    }
}
