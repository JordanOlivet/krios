package io.lakio.krios.storage.piece;

import java.util.List;

import io.lakio.krios.core.cable.piece.ConduitPiece;
import io.lakio.krios.core.cable.piece.PieceContext;
import io.lakio.krios.core.koios.KoiosBalance;
import io.lakio.krios.core.koios.KoiosCoreBlockEntity;
import io.lakio.krios.core.network.Network;
import io.lakio.krios.core.tick.DeviceHandle;
import io.lakio.krios.storage.Constants;
import io.lakio.krios.storage.StorageBalance;
import io.lakio.krios.storage.inventory.ItemInventories;
import io.lakio.krios.storage.inventory.ItemInventory;
import io.lakio.krios.storage.inventory.Stacks;
import io.lakio.krios.storage.logic.TransferBudget;
import io.lakio.krios.storage.menu.TransceiverMenu;
import io.lakio.krios.storage.network.NetworkStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.ItemStack;

/**
 * The Quantum Transceiver (ADR-051): it exchanges between the network's
 * storage and the inventory it touches. Its mode is said from that
 * inventory, as a machine's face configuration is (ADR-060). An output
 * draws from the inventory into the storage, everything or what its filter
 * names; an input draws from the storage what its filter names, nothing
 * without one, and puts it into the inventory. It works on a cadence of the
 * device scheduler (ADR-027), at the rate the core's tier gives (ADR-052),
 * and each item moved costs energy from the network's pool (ADR-053).
 */
public final class TransceiverPiece implements ConduitPiece {

    private final PieceFilter filter = new PieceFilter();
    /** A new piece is an input: with no filter it moves nothing until the player sets it (ADR-060). */
    private boolean input = true;
    private boolean enabled = true;
    private TransceiverStatus status = TransceiverStatus.IDLE;
    private final EnergyPurse purse = new EnergyPurse();

    public PieceFilter filter() {
        return filter;
    }

    public boolean input() {
        return input;
    }

    public boolean enabled() {
        return enabled;
    }

    public TransceiverStatus status() {
        return status;
    }

    /** Input or output, from its screen. */
    public void setInput(boolean input, PieceContext context) {
        if (this.input != input) {
            this.input = input;
            context.changed();
            context.alert();
        }
    }

    /** ON or OFF, from its screen. */
    public void setEnabled(boolean enabled, PieceContext context) {
        if (this.enabled != enabled) {
            this.enabled = enabled;
            context.changed();
            context.alert();
        }
    }

    /** A filter line changed: an idle piece looks again at once. */
    public void filterChanged(PieceContext context) {
        context.changed();
        context.alert();
    }

    @Override
    public MenuProvider menu(PieceContext context) {
        return new SimpleMenuProvider(
                (containerId, inventory, player) -> new TransceiverMenu(containerId, inventory, this, context),
                Component.translatable("item." + Constants.MOD_ID + ".quantum_transceiver"));
    }

    @Override
    public boolean switchesMode() {
        return true;
    }

    @Override
    public void switchMode(PieceContext context) {
        setInput(!input, context);
    }

    @Override
    public Component statusLine() {
        return status.line();
    }

    @Override
    public boolean ticks() {
        return true;
    }

    @Override
    public void tick(PieceContext context, DeviceHandle handle) {
        if (!enabled) {
            say(TransceiverStatus.OFF, context);
            handle.sleep();
            return;
        }
        int moved = work(context);
        handle.sleepFor(moved > 0 ? StorageBalance.TRANSCEIVER_CADENCE_TICKS : StorageBalance.TRANSCEIVER_IDLE_TICKS);
    }

    /** One visit: moves what the rate and the energy allow, says how it went, returns the items moved. */
    private int work(PieceContext context) {
        Network network = context.network();
        if (network == null || !network.isValid()) {
            say(TransceiverStatus.NO_CORE, context);
            return 0;
        }
        ItemInventory served = ItemInventories.find(context.level(), context.servedPos(), context.face().getOpposite());
        if (served == null) {
            say(TransceiverStatus.NO_INVENTORY, context);
            return 0;
        }
        int tier = network.controller() instanceof KoiosCoreBlockEntity core ? core.getTier() : 1;
        Visit visit = new Visit(context, NetworkStorage.of(network), served,
                TransferBudget.itemsPerVisit(StorageBalance.itemsPerSecond(tier), StorageBalance.TRANSCEIVER_CADENCE_TICKS));
        if (input) {
            visit.push();
        } else {
            visit.draw();
        }
        say(visit.moved > 0 ? TransceiverStatus.WORKING : visit.reason, context);
        return visit.moved;
    }

    /**
     * The status the screen reads at once. The players near are told only
     * when it is, or was, a reason to stop: a slow source makes a piece
     * work and idle in turn, and each telling sends the conduit again.
     * The Calibrator's hint may so read "working" for "nothing to move".
     */
    private void say(TransceiverStatus next, PieceContext context) {
        if (status == next) {
            return;
        }
        boolean calm = flows(status) && flows(next);
        status = next;
        if (!calm) {
            context.changed();
        }
    }

    private static boolean flows(TransceiverStatus status) {
        return status == TransceiverStatus.WORKING || status == TransceiverStatus.IDLE;
    }

    /**
     * The state of one visit: what is left of the rate, what moved, and why
     * the rest did not. A move goes one storage at a time: what a storage
     * says it takes is taken from the other side and put in it, then the
     * next storage is asked. So two Storage Indexers on one inventory never
     * promise its free places twice.
     */
    private final class Visit {
        private final PieceContext context;
        private final NetworkStorage storage;
        private final ItemInventory served;
        private final int costMilli;
        private int left;
        private int moved;
        private TransceiverStatus reason = TransceiverStatus.IDLE;

        Visit(PieceContext context, NetworkStorage storage, ItemInventory served, int budget) {
            this.context = context;
            this.storage = storage;
            this.served = served;
            this.left = budget;
            this.costMilli = KoiosBalance.scaledEnergyCostMilli(context.level(), StorageBalance.ENERGY_PER_ITEM);
        }

        /** An output: from the served inventory into the network's storage. */
        void draw() {
            for (ItemStack kind : Stacks.kinds(served.contents(), stack -> filter.isEmpty() || filter.names(stack))) {
                if (left <= 0) {
                    return;
                }
                int wanted = served.extract(kind, Math.min(left, kind.getCount()), true);
                if (wanted == 0) {
                    continue;
                }
                List<ItemInventory> shelves = storage.toStore(kind, context.level(), context.servedPos());
                if (shelves.isEmpty()) {
                    reason = TransceiverStatus.NO_STORAGE;
                    continue;
                }
                int room = room(shelves, kind, wanted);
                if (room == 0) {
                    reason = TransceiverStatus.STORAGE_FULL;
                    continue;
                }
                int paid = pay(room);
                if (paid == 0) {
                    reason = TransceiverStatus.NO_ENERGY;
                    return;
                }
                int stored = 0;
                for (ItemInventory shelf : shelves) {
                    if (stored >= paid) {
                        break;
                    }
                    int fits = shelf.insert(kind, paid - stored, true);
                    if (fits == 0) {
                        continue;
                    }
                    int taken = served.extract(kind, fits, false);
                    int put = shelf.insert(kind, taken, false);
                    if (put < taken) {
                        giveBack(kind, taken - put, served.insert(kind, taken - put, false));
                    }
                    stored += put;
                    if (taken < fits) {
                        break;
                    }
                }
                done(stored);
            }
        }

        /** An input: from the network's storage into the served inventory, what the filter names. */
        void push() {
            if (filter.isEmpty()) {
                reason = TransceiverStatus.FILTER_EMPTY;
                return;
            }
            for (ItemStack kind : Stacks.kinds(storage.contents(), filter::names)) {
                if (left <= 0) {
                    return;
                }
                List<ItemInventory> shelves = storage.toDraw(kind, context.level(), context.servedPos());
                if (shelves.isEmpty()) {
                    continue;
                }
                int fits = served.insert(kind, Math.min(left, kind.getCount()), true);
                if (fits == 0) {
                    reason = TransceiverStatus.TARGET_FULL;
                    continue;
                }
                int paid = pay(fits);
                if (paid == 0) {
                    reason = TransceiverStatus.NO_ENERGY;
                    return;
                }
                int pushed = 0;
                for (ItemInventory shelf : shelves) {
                    if (pushed >= paid) {
                        break;
                    }
                    int room = served.insert(kind, paid - pushed, true);
                    if (room == 0) {
                        break;
                    }
                    int drawn = shelf.extract(kind, room, false);
                    int put = served.insert(kind, drawn, false);
                    if (put < drawn) {
                        giveBack(kind, drawn - put, shelf.insert(kind, drawn - put, false));
                    }
                    pushed += put;
                }
                done(pushed);
            }
        }

        /** What the storages say they take of {@code wanted}, one after the other: an estimate, to know what to pay. */
        private int room(List<ItemInventory> shelves, ItemStack kind, int wanted) {
            int room = 0;
            for (ItemInventory shelf : shelves) {
                if (room >= wanted) {
                    break;
                }
                room += shelf.insert(kind, wanted - room, true);
            }
            return room;
        }

        private int pay(int wanted) {
            return purse.pay(context, wanted, costMilli);
        }

        private void done(int items) {
            purse.spend(items, costMilli);
            moved += items;
            left -= items;
        }

        /**
         * What a storage said it took came back short: the rest went back
         * where it came from, and what does not fit there either falls at
         * the conduit. An item is never destroyed.
         */
        private void giveBack(ItemStack kind, int count, int returned) {
            int lost = count - returned;
            if (lost > 0) {
                BlockPos pos = context.pos();
                Constants.LOG.warn("A Quantum Transceiver at {} could not place {} x {} after drawing them: dropped at the conduit",
                        pos, lost, kind.getItem());
                Containers.dropItemStack(context.level(), pos.getX(), pos.getY(), pos.getZ(), kind.copyWithCount(lost));
            }
        }
    }

    @Override
    public void save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putBoolean("Input", input);
        tag.putBoolean("Enabled", enabled);
        tag.putByte("Status", (byte) status.ordinal());
        filter.save(tag, registries);
    }

    @Override
    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        input = !tag.contains("Input") || tag.getBoolean("Input");
        enabled = !tag.contains("Enabled") || tag.getBoolean("Enabled");
        status = TransceiverStatus.byIndex(tag.getByte("Status"));
        filter.load(tag, registries);
    }
}
