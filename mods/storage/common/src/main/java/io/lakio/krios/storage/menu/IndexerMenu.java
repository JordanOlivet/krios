package io.lakio.krios.storage.menu;

import java.util.List;

import io.lakio.krios.core.cable.piece.PieceContext;
import io.lakio.krios.storage.inventory.ItemInventory;
import io.lakio.krios.storage.piece.IndexerPiece;
import io.lakio.krios.storage.piece.TransceiverPiece;
import io.lakio.krios.storage.platform.StorageServices;
import io.lakio.krios.storage.registry.ModMenus;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** The Storage Indexer's screen: its priority, its filter, and what the inventory it gives holds. */
public class IndexerMenu extends PieceMenu {

    public static final int BUTTON_LOWER = 0;
    public static final int BUTTON_RAISE = 1;

    private static final int PRIORITY = 0;
    private static final int SLOTS = 1;
    private static final int SLOTS_USED = 2;
    private static final int KINDS = 3;
    private static final int OWN_VALUES = 4;

    @Nullable
    private final IndexerPiece indexer;
    // The inventory as last read: once a tick while the screen is open, for the three values it gives.
    private long readAt = -1;
    private int slots;
    private int slotsUsed;
    private int kinds;

    /** Client constructor. */
    public IndexerMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, null, null);
    }

    public IndexerMenu(int containerId, Inventory playerInventory, @Nullable IndexerPiece indexer,
            @Nullable PieceContext context) {
        super(ModMenus.STORAGE_INDEXER.get(), containerId, playerInventory, indexer,
                indexer == null ? null : indexer.filter(), context, OWN_VALUES);
        this.indexer = indexer;
    }

    @Override
    protected int ownValue(int index) {
        if (index == PRIORITY) {
            return indexer.priority();
        }
        readInventory();
        return switch (index) {
            case SLOTS -> slots;
            case SLOTS_USED -> slotsUsed;
            case KINDS -> kinds;
            default -> 0;
        };
    }

    private void readInventory() {
        long now = context.level().getGameTime();
        if (now == readAt) {
            return;
        }
        readAt = now;
        ItemInventory inventory = StorageServices.INVENTORIES.find(context.level(), context.servedPos(),
                context.face().getOpposite());
        if (inventory == null) {
            slots = 0;
            slotsUsed = 0;
            kinds = 0;
            return;
        }
        List<ItemStack> contents = inventory.contents();
        slots = Math.min(Short.MAX_VALUE, inventory.slots());
        slotsUsed = Math.min(Short.MAX_VALUE, contents.size());
        kinds = Math.min(Short.MAX_VALUE, TransceiverPiece.kinds(contents).size());
    }

    @Override
    protected void filterChanged() {
        context.changed();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (indexer == null || id != BUTTON_LOWER && id != BUTTON_RAISE) {
            return false;
        }
        indexer.addPriority(id == BUTTON_RAISE ? 1 : -1, context);
        return true;
    }

    // --- What the screen reads ---

    public int priority() {
        return own(PRIORITY);
    }

    public int slotCount() {
        return own(SLOTS);
    }

    public int slotsUsed() {
        return own(SLOTS_USED);
    }

    public int kinds() {
        return own(KINDS);
    }
}
