package io.lakio.krios.core.energy;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import team.reborn.energy.api.EnergyStorage;

/**
 * TRE view of a Flux Resonator (ADR-053): other mods' cables may push,
 * never pull. The resonator pours what it receives into its network at
 * once, which no transaction could take back: the units accepted wait
 * here and reach the resonator only when the transaction commits. One
 * view per resonator, shared by its faces: a cable that pushes into two
 * faces in one transaction must find, on the second, what the first took.
 * It holds nothing of the resonator but those waiting units.
 */
public class FluxResonatorEnergyAdapter extends SnapshotParticipant<Long> implements EnergyStorage {

    private static final Logger LOG = LoggerFactory.getLogger("krios-energy");
    /** Weak: a view goes with its block entity. Synchronized: an integrated server and its client both look up. */
    private static final Map<FluxResonatorBlockEntity, FluxResonatorEnergyAdapter> VIEWS =
            Collections.synchronizedMap(new WeakHashMap<>());

    private final FluxResonatorBlockEntity resonator;
    /** Units accepted in the open transaction. */
    private long pending;

    private FluxResonatorEnergyAdapter(FluxResonatorBlockEntity resonator) {
        this.resonator = resonator;
    }

    /** The view of that resonator, the same for every face and every query. */
    public static FluxResonatorEnergyAdapter of(FluxResonatorBlockEntity resonator) {
        return VIEWS.computeIfAbsent(resonator, FluxResonatorEnergyAdapter::new);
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
        long delivered = resonator.receive(pending, false);
        if (delivered < pending) {
            LOG.warn("The Flux Resonator at {} took {} of the {} units a transaction committed: the rest is lost",
                    resonator.getBlockPos(), delivered, pending);
        }
        pending = 0;
    }
}
