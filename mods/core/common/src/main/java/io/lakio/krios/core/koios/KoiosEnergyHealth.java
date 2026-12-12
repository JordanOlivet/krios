package io.lakio.krios.core.koios;

import io.lakio.krios.core.energy.EnergyReport;
import io.lakio.krios.core.network.Network;
import io.lakio.krios.core.network.NetworkManager;
import net.minecraft.nbt.CompoundTag;

/**
 * The energy health of the core's network as KOIOS shows it (the alerts
 * of its face, the gauge of its terminal): read live on the server, and
 * the last synced copy on the client.
 */
final class KoiosEnergyHealth {

    private final KoiosCoreBlockEntity core;
    private int clientPermille = 1000;
    private boolean clientDeficit;
    private boolean lastSyncedDeficit;

    KoiosEnergyHealth(KoiosCoreBlockEntity core) {
        this.core = core;
    }

    /**
     * The fill of the machines' buffers per-mille; 1000 (healthy) while none
     * exist. The core's own reserve (ADR-053) is left out: the alert is
     * about the machines, and a core that just formed has an empty reserve.
     */
    int permille() {
        Network network = NetworkManager.networkOf(core);
        if (network == null) {
            return 1000;
        }
        int capacity = EnergyReport.capacity(network) - core.energyCapacity();
        int stored = EnergyReport.stored(network) - core.energyStored();
        return capacity <= 0 ? 1000 : (int) ((long) stored * 1000 / capacity);
    }

    /** Machines are frozen for lack of energy right now (the KOIOS alert). */
    boolean deficit() {
        Network network = NetworkManager.networkOf(core);
        return network != null && EnergyReport.starvedCount(network) > 0;
    }

    /** True when the network-wide verdict changed since it was last told: the in-world screen resyncs then only. */
    boolean deficitChanged() {
        boolean deficit = deficit();
        if (deficit == lastSyncedDeficit) {
            return false;
        }
        lastSyncedDeficit = deficit;
        return true;
    }

    int displayPermille(boolean clientSide) {
        return clientSide ? clientPermille : permille();
    }

    boolean displayDeficit(boolean clientSide) {
        return clientSide ? clientDeficit : deficit();
    }

    void writeUpdate(CompoundTag tag) {
        tag.putInt("EnergyMille", permille());
        tag.putBoolean("Deficit", deficit());
    }

    void readUpdate(CompoundTag tag) {
        if (tag.contains("EnergyMille")) {
            clientPermille = tag.getInt("EnergyMille");
            clientDeficit = tag.getBoolean("Deficit");
        }
    }
}
