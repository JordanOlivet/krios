package io.lakio.krios.industry.machine.rig;

import io.lakio.krios.industry.machine.module.ModuleType;
import io.lakio.krios.industry.machine.zone.ZoneMachineBlockEntity;
import io.lakio.krios.industry.machine.zone.ZoneMachineMenu;
import io.lakio.krios.industry.registry.ModMenus;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import org.jetbrains.annotations.Nullable;

/**
 * Quantum Mining Rig menu: no inputs, the 3x3 buffer, the bay, the
 * excavation's progress, and the zone map's edit. The edit arrives as one
 * button per field ({@link ZoneEditButtons}), kept here for this player
 * until the Apply button hands it to the Rig.
 */
public class QuantumMiningRigMenu extends ZoneMachineMenu {

    /** The Rig, on the server; null on the client. */
    @Nullable
    private final QuantumMiningRigBlockEntity rig;
    /** Fields received since the last apply; null while none was. */
    @Nullable
    private int[] pending;

    /** Client constructor. */
    public QuantumMiningRigMenu(int containerId, Inventory playerInventory) {
        super(ModMenus.QUANTUM_MINING_RIG.get(), containerId, playerInventory, 0,
                ZoneMachineBlockEntity.BUFFER_SLOTS, QuantumMiningRigBlockEntity.DATA_COUNT,
                stack -> false, QuantumMiningRigBlockEntity::acceptsModule);
        rig = null;
    }

    public QuantumMiningRigMenu(int containerId, Inventory playerInventory, Container container, ContainerData data) {
        super(ModMenus.QUANTUM_MINING_RIG.get(), containerId, playerInventory, container, data,
                0, ZoneMachineBlockEntity.BUFFER_SLOTS, stack -> false, QuantumMiningRigBlockEntity::acceptsModule);
        rig = container instanceof QuantumMiningRigBlockEntity be ? be : null;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (rig != null && !player.level().isClientSide) {
            if (ZoneEditButtons.isField(id)) {
                if (pending == null) {
                    pending = ZoneEditButtons.fields(rig.extents());
                }
                pending[ZoneEditButtons.field(id)] = ZoneEditButtons.value(id);
                return true;
            }
            if (id == QuantumMiningRigBlockEntity.BUTTON_ZONE_APPLY) {
                if (pending != null) {
                    rig.applyZone(ZoneEditButtons.extents(pending));
                    pending = null;
                }
                return true;
            }
        }
        return super.clickMenuButton(player, id);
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

    /** Chunks of the zone the server holds loaded now. */
    public int chunksLoaded() {
        return data(QuantumMiningRigBlockEntity.DATA_CHUNKS_LOADED);
    }

    /** Blocks a protection refused in this sweep. */
    public int refused() {
        return data(QuantumMiningRigBlockEntity.DATA_REFUSED);
    }

    /** The longest side a zone may have on this server (its config). */
    public int maxSide() {
        return Math.max(1, data(QuantumMiningRigBlockEntity.DATA_MAX_SIDE));
    }

    /** Entries checked in the filter (0: the Rig mines everything). */
    public int filterSize() {
        return data(QuantumMiningRigBlockEntity.DATA_FILTER_SIZE);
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

    /** The zone as the map draws it: extents behind the machine. */
    public MiningZone.Extents extents() {
        return new MiningZone.Extents(data(QuantumMiningRigBlockEntity.DATA_LEFT),
                data(QuantumMiningRigBlockEntity.DATA_RIGHT),
                Math.max(1, data(QuantumMiningRigBlockEntity.DATA_DEPTH)), minY(), maxY());
    }
}
