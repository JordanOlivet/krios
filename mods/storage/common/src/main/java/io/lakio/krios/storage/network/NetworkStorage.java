package io.lakio.krios.storage.network;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import io.lakio.krios.core.cable.MountedConduitBlockEntity;
import io.lakio.krios.core.network.Network;
import io.lakio.krios.core.network.NetworkNode;
import io.lakio.krios.storage.inventory.ItemInventories;
import io.lakio.krios.storage.inventory.ItemInventory;
import io.lakio.krios.storage.logic.StorageOrder;
import io.lakio.krios.storage.logic.StorageOrder.Rank;
import io.lakio.krios.storage.piece.IndexerPiece;
import io.lakio.krios.storage.piece.PieceFilter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import org.jetbrains.annotations.Nullable;

/**
 * The storage of a network (ADR-051): the inventories its Storage Indexers
 * gave it, where every item an input draws goes and where every output
 * draws from. The list of Indexers is kept as long as the network's
 * snapshot lives (a piece set or taken off renews it); the inventories
 * themselves are read at each move, never kept, since a chest changes
 * without notice. It gives the inventories to try, in order: whoever moves
 * an item goes through them one at a time, so an inventory two Indexers
 * reach never has its free places counted twice. Server thread only.
 */
public final class NetworkStorage {

    private static final Map<Network, NetworkStorage> BY_NETWORK = new WeakHashMap<>();
    private static final Direction[] DIRECTIONS = Direction.values();

    /** One Storage Indexer: the conduit that carries it and the face it sits on. */
    private record Shelf(MountedConduitBlockEntity conduit, Direction face, IndexerPiece indexer) {

        BlockPos servedPos() {
            return conduit.getBlockPos().relative(face);
        }

        /** The inventory it gives, seen from the Indexer's side; null when the block shows none, is gone or is not loaded. */
        @Nullable
        ItemInventory inventory() {
            Level level = conduit.getLevel();
            if (level == null || conduit.isRemoved()) {
                return null;
            }
            return ItemInventories.find(level, servedPos(), face.getOpposite());
        }
    }

    private record Ranked(Rank rank, ItemInventory inventory) {
    }

    /** What two Indexers share when they reach one inventory: the block, and its side when its sides differ. */
    private record Reach(BlockPos block, @Nullable Direction side) {
    }

    private final List<Shelf> shelves = new ArrayList<>();

    private NetworkStorage(Network network) {
        for (NetworkNode member : network.members()) {
            if (member instanceof MountedConduitBlockEntity conduit) {
                for (Direction face : DIRECTIONS) {
                    if (conduit.piece(face) instanceof IndexerPiece indexer) {
                        shelves.add(new Shelf(conduit, face, indexer));
                    }
                }
            }
        }
    }

    public static NetworkStorage of(Network network) {
        return BY_NETWORK.computeIfAbsent(network, NetworkStorage::new);
    }

    /**
     * The inventories to store {@code model} in, the first to try first:
     * those whose Indexer takes the item, in the storing order. The
     * inventory at {@code served} is left out: an item never moves from an
     * inventory onto itself.
     */
    public List<ItemInventory> toStore(ItemStack model, Level level, BlockPos served) {
        BlockPos self = block(level, served);
        List<Ranked> ranked = new ArrayList<>();
        for (Shelf shelf : shelves) {
            PieceFilter filter = shelf.indexer().filter();
            boolean named = filter.names(model);
            if (!StorageOrder.accepts(filter.isEmpty(), named)) {
                continue;
            }
            ItemInventory inventory = shelf.inventory();
            if (inventory != null && !block(level, shelf.servedPos()).equals(self)) {
                boolean holds = inventory.extract(model, 1, true) > 0;
                ranked.add(new Ranked(new Rank(named, shelf.indexer().priority(), holds), inventory));
            }
        }
        return inOrder(ranked, StorageOrder.STORING);
    }

    /** The inventories that hold {@code model}, in the drawing order; the one at {@code served} is left out. */
    public List<ItemInventory> toDraw(ItemStack model, Level level, BlockPos served) {
        BlockPos self = block(level, served);
        List<Ranked> ranked = new ArrayList<>();
        for (Shelf shelf : shelves) {
            ItemInventory inventory = shelf.inventory();
            if (inventory != null && !block(level, shelf.servedPos()).equals(self)
                    && inventory.extract(model, 1, true) > 0) {
                PieceFilter filter = shelf.indexer().filter();
                ranked.add(new Ranked(new Rank(filter.names(model), shelf.indexer().priority(), true), inventory));
            }
        }
        return inOrder(ranked, StorageOrder.DRAWING);
    }

    private static List<ItemInventory> inOrder(List<Ranked> ranked, Comparator<Rank> order) {
        ranked.sort(Comparator.comparing(Ranked::rank, order));
        List<ItemInventory> inventories = new ArrayList<>(ranked.size());
        for (Ranked candidate : ranked) {
            inventories.add(candidate.inventory());
        }
        return inventories;
    }

    /**
     * Everything the storage holds, one stack per slot in use. An inventory
     * two Indexers reach is listed once: the two halves of a double chest,
     * two faces of a block whose sides show the same slots. A block whose
     * sides differ (a furnace) is listed side by side.
     */
    public List<ItemStack> contents() {
        return listing().stacks();
    }

    /** What the storage holds, with its slots in use and in all: the Storage Console's view of it. */
    public record Listing(List<ItemStack> stacks, int slotsUsed, int slots) {
    }

    /** {@link #contents()}, with the slots of the inventories listed. */
    public Listing listing() {
        List<ItemStack> stacks = new ArrayList<>();
        Set<Reach> listed = new HashSet<>();
        long used = 0;
        long slots = 0;
        for (Shelf shelf : shelves) {
            ItemInventory inventory = shelf.inventory();
            if (inventory != null && listed.add(reach(shelf.conduit().getLevel(), shelf.servedPos(), shelf.face().getOpposite()))) {
                List<ItemStack> held = inventory.contents();
                stacks.addAll(held);
                used += held.size();
                slots += inventory.slots();
            }
        }
        return new Listing(stacks, (int) Math.min(Integer.MAX_VALUE, used), (int) Math.min(Integer.MAX_VALUE, slots));
    }

    /** No Storage Indexer on the network: nothing can be stored. */
    public boolean isEmpty() {
        return shelves.isEmpty();
    }

    /** The block that names an inventory: itself, or for a double chest the lower of its two halves. */
    private static BlockPos block(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            BlockPos other = pos.relative(ChestBlock.getConnectedDirection(state));
            return pos.compareTo(other) <= 0 ? pos : other;
        }
        return pos;
    }

    /**
     * A vanilla container that is not sided shows every side the same
     * slots; anything else (a sided container, another mod's block) may
     * show each side its own, and is told apart by its side.
     */
    private static Reach reach(Level level, BlockPos pos, Direction side) {
        boolean sameOnEverySide = level.getBlockEntity(pos) instanceof Container container
                && !(container instanceof WorldlyContainer);
        return new Reach(block(level, pos), sameOnEverySide ? null : side);
    }
}
