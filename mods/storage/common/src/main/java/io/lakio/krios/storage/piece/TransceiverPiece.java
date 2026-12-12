package io.lakio.krios.storage.piece;

import java.util.ArrayList;
import java.util.List;

import io.lakio.krios.core.cable.piece.ConduitPiece;
import io.lakio.krios.core.cable.piece.PieceContext;
import io.lakio.krios.core.config.KriosConfig;
import io.lakio.krios.core.koios.KoiosCoreBlockEntity;
import io.lakio.krios.core.network.Network;
import io.lakio.krios.core.tick.DeviceHandle;
import io.lakio.krios.storage.Constants;
import io.lakio.krios.storage.StorageBalance;
import io.lakio.krios.storage.inventory.ItemInventory;
import io.lakio.krios.storage.logic.TransferBudget;
import io.lakio.krios.storage.menu.TransceiverMenu;
import io.lakio.krios.storage.network.NetworkStorage;
import io.lakio.krios.storage.platform.StorageServices;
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
 * storage and the inventory it touches. An input draws from the inventory
 * into the storage, everything or what its filter names; an output draws
 * from the storage what its filter names, nothing without one, and pushes
 * it into the inventory. It works on a cadence of the device scheduler
 * (ADR-027), at the rate the core's tier gives (ADR-052), and each item
 * moved costs energy from the network's pool (ADR-053).
 */
public final class TransceiverPiece implements ConduitPiece {

    /** Thousandths of E in one E: the cost of an item is counted in thousandths, so a server's energy_cost below one still costs. */
    private static final int MILLI = 1000;

    private final PieceFilter filter = new PieceFilter();
    private boolean output;
    private boolean enabled = true;
    private TransceiverStatus status = TransceiverStatus.IDLE;
    /** Energy drawn and not spent yet, in thousandths of E. Not saved: at most one visit's cost. */
    private int energyMilli;

    public PieceFilter filter() {
        return filter;
    }

    public boolean output() {
        return output;
    }

    public boolean enabled() {
        return enabled;
    }

    public TransceiverStatus status() {
        return status;
    }

    /** Input or output, from its screen. */
    public void setOutput(boolean output, PieceContext context) {
        if (this.output != output) {
            this.output = output;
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
        setOutput(!output, context);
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
        ItemInventory served = StorageServices.INVENTORIES.find(context.level(), context.servedPos(),
                context.face().getOpposite());
        if (served == null) {
            say(TransceiverStatus.NO_INVENTORY, context);
            return 0;
        }
        int tier = network.controller() instanceof KoiosCoreBlockEntity core ? core.getTier() : 1;
        Visit visit = new Visit(context, NetworkStorage.of(network), served,
                TransferBudget.itemsPerVisit(StorageBalance.itemsPerSecond(tier), StorageBalance.TRANSCEIVER_CADENCE_TICKS));
        if (output) {
            visit.push();
        } else {
            visit.draw();
        }
        say(visit.moved > 0 ? TransceiverStatus.WORKING : visit.reason, context);
        return visit.moved;
    }

    private void say(TransceiverStatus next, PieceContext context) {
        if (status != next) {
            status = next;
            context.changed();
        }
    }

    /** The cost of one item in thousandths of E, with the server's energy_cost. */
    private static int costMilli(PieceContext context) {
        return StorageBalance.ENERGY_PER_ITEM * KriosConfig.permille(context.level().getServer(), KriosConfig.Key.ENERGY_COST);
    }

    /** One stack per different item of {@code stacks}, its count the sum. */
    public static List<ItemStack> kinds(List<ItemStack> stacks) {
        List<ItemStack> kinds = new ArrayList<>();
        for (ItemStack stack : stacks) {
            ItemStack known = null;
            for (ItemStack kind : kinds) {
                if (ItemStack.isSameItemSameComponents(kind, stack)) {
                    known = kind;
                    break;
                }
            }
            if (known == null) {
                kinds.add(stack.copy());
            } else {
                known.setCount((int) Math.min(Integer.MAX_VALUE, (long) known.getCount() + stack.getCount()));
            }
        }
        return kinds;
    }

    /** The state of one visit: what is left of the rate, what moved, and why the rest did not. */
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
            this.costMilli = costMilli(context);
        }

        /** An input: from the served inventory into the network's storage. */
        void draw() {
            for (ItemStack kind : kinds(served.contents())) {
                if (left <= 0) {
                    return;
                }
                if (!filter.isEmpty() && !filter.names(kind)) {
                    continue;
                }
                int wanted = served.extract(kind, Math.min(left, kind.getCount()), true);
                if (wanted == 0) {
                    continue;
                }
                int fits = storage.store(kind, wanted, true);
                if (fits == 0) {
                    reason = storage.anyAccepts(kind) ? TransceiverStatus.STORAGE_FULL : TransceiverStatus.NO_STORAGE;
                    continue;
                }
                int paid = pay(fits);
                if (paid == 0) {
                    reason = TransceiverStatus.NO_ENERGY;
                    return;
                }
                int taken = served.extract(kind, paid, false);
                int stored = storage.store(kind, taken, false);
                if (stored < taken) {
                    giveBack(kind, taken - stored, served.insert(kind, taken - stored, false));
                }
                done(stored);
            }
        }

        /** An output: from the network's storage into the served inventory, what the filter names. */
        void push() {
            if (filter.isEmpty()) {
                reason = TransceiverStatus.FILTER_EMPTY;
                return;
            }
            for (ItemStack kind : kinds(storage.contents())) {
                if (left <= 0) {
                    return;
                }
                if (!filter.names(kind)) {
                    continue;
                }
                int wanted = storage.draw(kind, Math.min(left, kind.getCount()), true);
                if (wanted == 0) {
                    continue;
                }
                int fits = served.insert(kind, wanted, true);
                if (fits == 0) {
                    reason = TransceiverStatus.TARGET_FULL;
                    continue;
                }
                int paid = pay(fits);
                if (paid == 0) {
                    reason = TransceiverStatus.NO_ENERGY;
                    return;
                }
                int drawn = storage.draw(kind, paid, false);
                int pushed = served.insert(kind, drawn, false);
                if (pushed < drawn) {
                    giveBack(kind, drawn - pushed, storage.store(kind, drawn - pushed, false));
                }
                done(pushed);
            }
        }

        /** Draws from the network what {@code wanted} items cost and are not paid yet; returns the items paid for. */
        private int pay(int wanted) {
            int missingMilli = TransferBudget.cost(wanted, costMilli) - energyMilli;
            if (missingMilli > 0) {
                int drawn = context.drawEnergy((missingMilli + MILLI - 1) / MILLI);
                energyMilli = (int) Math.min(Integer.MAX_VALUE, (long) energyMilli + (long) drawn * MILLI);
            }
            return TransferBudget.affordable(wanted, energyMilli, costMilli);
        }

        private void done(int items) {
            energyMilli -= TransferBudget.cost(items, costMilli);
            moved += items;
            left -= items;
        }

        /**
         * A move that was simulated whole came back short: what could not
         * go on went back where it came from, and what did not fit there
         * either falls at the conduit. An item is never destroyed.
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
        tag.putBoolean("Output", output);
        tag.putBoolean("Enabled", enabled);
        tag.putByte("Status", (byte) status.ordinal());
        filter.save(tag, registries);
    }

    @Override
    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        output = tag.getBoolean("Output");
        enabled = !tag.contains("Enabled") || tag.getBoolean("Enabled");
        status = TransceiverStatus.byIndex(tag.getByte("Status"));
        filter.load(tag, registries);
    }
}
