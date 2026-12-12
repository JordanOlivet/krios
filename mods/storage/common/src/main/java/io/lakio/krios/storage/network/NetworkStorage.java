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
import io.lakio.krios.storage.inventory.ItemInventory;
import io.lakio.krios.storage.logic.StorageOrder;
import io.lakio.krios.storage.logic.StorageOrder.Rank;
import io.lakio.krios.storage.piece.IndexerPiece;
import io.lakio.krios.storage.piece.PieceFilter;
import io.lakio.krios.storage.platform.StorageServices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
 * without notice. Server thread only.
 */
public final class NetworkStorage {

    private static final Map<Network, NetworkStorage> BY_NETWORK = new WeakHashMap<>();
    private static final Direction[] DIRECTIONS = Direction.values();

    /** One Storage Indexer: the conduit that carries it and the face it sits on. */
    private record Shelf(MountedConduitBlockEntity conduit, Direction face, IndexerPiece indexer) {

        BlockPos servedPos() {
            return conduit.getBlockPos().relative(face);
        }

        /** The inventory it gives, seen from the Indexer's side; null when the block shows none, or is gone. */
        @Nullable
        ItemInventory inventory() {
            Level level = conduit.getLevel();
            if (level == null || conduit.isRemoved()) {
                return null;
            }
            return StorageServices.INVENTORIES.find(level, servedPos(), face.getOpposite());
        }
    }

    private record Ranked(Rank rank, ItemInventory inventory) {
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

    /** No Storage Indexer on the network: nothing can be stored. */
    public boolean isEmpty() {
        return shelves.isEmpty();
    }

    /** Some Storage Indexer's filter takes the item, full or not. */
    public boolean anyAccepts(ItemStack model) {
        for (Shelf shelf : shelves) {
            PieceFilter filter = shelf.indexer().filter();
            if (StorageOrder.accepts(filter.isEmpty(), filter.names(model))) {
                return true;
            }
        }
        return false;
    }

    /** Stores up to {@code count} of {@code model}, in the storing order; returns how many went in, or would. */
    public int store(ItemStack model, int count, boolean simulate) {
        List<Ranked> ranked = new ArrayList<>();
        for (Shelf shelf : shelves) {
            PieceFilter filter = shelf.indexer().filter();
            boolean named = filter.names(model);
            if (!StorageOrder.accepts(filter.isEmpty(), named)) {
                continue;
            }
            ItemInventory inventory = shelf.inventory();
            if (inventory != null) {
                boolean holds = inventory.extract(model, 1, true) > 0;
                ranked.add(new Ranked(new Rank(named, shelf.indexer().priority(), holds), inventory));
            }
        }
        ranked.sort(Comparator.comparing(Ranked::rank, StorageOrder.STORING));
        int left = count;
        for (Ranked candidate : ranked) {
            if (left <= 0) {
                break;
            }
            left -= candidate.inventory().insert(model, left, simulate);
        }
        return count - left;
    }

    /** Draws up to {@code count} of what is identical to {@code model}, in the drawing order; returns how many came, or would. */
    public int draw(ItemStack model, int count, boolean simulate) {
        List<Ranked> ranked = new ArrayList<>();
        for (Shelf shelf : shelves) {
            ItemInventory inventory = shelf.inventory();
            if (inventory != null && inventory.extract(model, 1, true) > 0) {
                PieceFilter filter = shelf.indexer().filter();
                ranked.add(new Ranked(new Rank(filter.names(model), shelf.indexer().priority(), true), inventory));
            }
        }
        ranked.sort(Comparator.comparing(Ranked::rank, StorageOrder.DRAWING));
        int left = count;
        for (Ranked candidate : ranked) {
            if (left <= 0) {
                break;
            }
            left -= candidate.inventory().extract(model, left, simulate);
        }
        return count - left;
    }

    /**
     * Everything the storage holds, one stack per slot in use. An inventory
     * two Indexers reach is listed once: the two halves of a double chest,
     * two faces of one block.
     */
    public List<ItemStack> contents() {
        List<ItemStack> stacks = new ArrayList<>();
        Set<BlockPos> listed = new HashSet<>();
        for (Shelf shelf : shelves) {
            ItemInventory inventory = shelf.inventory();
            if (inventory != null && listed.add(identity(shelf.conduit().getLevel(), shelf.servedPos()))) {
                stacks.addAll(inventory.contents());
            }
        }
        return stacks;
    }

    /** What names an inventory: its block, or for a double chest the lower of its two halves. */
    public static BlockPos identity(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            BlockPos other = pos.relative(ChestBlock.getConnectedDirection(state));
            return pos.compareTo(other) <= 0 ? pos : other;
        }
        return pos;
    }
}
