package io.lakio.krios.core.koios;

import io.lakio.krios.core.energy.EnergyReport;
import io.lakio.krios.core.network.Network;
import io.lakio.krios.core.network.NetworkManager;
import io.lakio.krios.core.network.NetworkNode;
import net.minecraft.nbt.CompoundTag;

/**
 * The energy health of the core's network as KOIOS shows it (the alerts
 * of its face, the gauge of its terminal): read live on the server, and
 * the last synced copy on the client.
 */
final class KoiosEnergyHealth {

    private final NetworkNode core;
    private int clientPermille = 1000;
    private boolean clientDeficit;
    private boolean lastSyncedDeficit;

    KoiosEnergyHealth(NetworkNode core) {
        this.core = core;
    }

    /**
     * The fill of the machines' buffers per-mille; 1000 (healthy) while none
     * exist. The core's and the Flux Resonators' reserves are left out
     * (ADR-056): the alert is about the machines.
     */
    int permille() {
        Network network = NetworkManager.networkOf(core);
        return network == null ? 1000 : EnergyReport.machineFillPermille(network);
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
