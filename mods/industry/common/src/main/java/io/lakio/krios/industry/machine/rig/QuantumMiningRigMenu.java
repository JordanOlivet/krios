package io.lakio.krios.industry.machine.rig;

import io.lakio.krios.industry.machine.module.ModuleType;
import io.lakio.krios.industry.machine.zone.ZoneMachineBlockEntity;
import io.lakio.krios.industry.machine.zone.ZoneMachineMenu;
import io.lakio.krios.industry.registry.ModMenus;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;

/** Quantum Mining Rig menu: no inputs, the 3x3 buffer, the bay, the excavation's progress. */
public class QuantumMiningRigMenu extends ZoneMachineMenu {

    /** Client constructor. */
    public QuantumMiningRigMenu(int containerId, Inventory playerInventory) {
        super(ModMenus.QUANTUM_MINING_RIG.get(), containerId, playerInventory, 0,
                ZoneMachineBlockEntity.BUFFER_SLOTS, QuantumMiningRigBlockEntity.DATA_COUNT,
                stack -> false, ModuleType::isProcessAxis);
    }

    public QuantumMiningRigMenu(int containerId, Inventory playerInventory, Container container, ContainerData data) {
        super(ModMenus.QUANTUM_MINING_RIG.get(), containerId, playerInventory, container, data,
                0, ZoneMachineBlockEntity.BUFFER_SLOTS, stack -> false, ModuleType::isProcessAxis);
    }

    private boolean flag(int flag) {
        return (data(QuantumMiningRigBlockEntity.DATA_FLAGS) & flag) != 0;
    }

    public boolean running() {
        return flag(QuantumMiningRigBlockEntity.FLAG_RUNNING);
    }

    public boolean removeFluids() {
        return flag(QuantumMiningRigBlockEntity.FLAG_FLUIDS);
    }

    public boolean done() {
        return flag(QuantumMiningRigBlockEntity.FLAG_DONE);
    }

    public boolean started() {
        return flag(QuantumMiningRigBlockEntity.FLAG_STARTED);
    }

    public int chunksDone() {
        return data(QuantumMiningRigBlockEntity.DATA_CHUNKS_DONE);
    }

    public int chunks() {
        return Math.max(1, data(QuantumMiningRigBlockEntity.DATA_CHUNKS));
    }

    /** The layer being mined (signed: ContainerData ships shorts). */
    public int layer() {
        return (short) data(QuantumMiningRigBlockEntity.DATA_LAYER);
    }

    public int progressPermille() {
        return data(QuantumMiningRigBlockEntity.DATA_PROGRESS);
    }

    public int sizeX() {
        return data(QuantumMiningRigBlockEntity.DATA_SIZE_X);
    }

    public int sizeZ() {
        return data(QuantumMiningRigBlockEntity.DATA_SIZE_Z);
    }

    public int minY() {
        return (short) data(QuantumMiningRigBlockEntity.DATA_MIN_Y);
    }

    public int maxY() {
        return (short) data(QuantumMiningRigBlockEntity.DATA_MAX_Y);
    }
}
