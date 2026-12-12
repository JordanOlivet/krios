package io.lakio.krios.storage.menu;

import io.lakio.krios.core.cable.MountedConduitBlockEntity;
import io.lakio.krios.core.cable.piece.ConduitPiece;
import io.lakio.krios.core.cable.piece.PieceContext;
import io.lakio.krios.core.koios.KoiosCoreBlockEntity;
import io.lakio.krios.core.network.Network;
import io.lakio.krios.storage.StorageBalance;
import io.lakio.krios.storage.piece.PieceFilter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * What the screens of the pieces share: the nine filter lines, as slots
 * that hold a model and never an item of the player's, the player's
 * inventory, and the values every piece syncs (where it sits, the state of
 * its network). No custom packet: slots, data values and menu buttons are
 * vanilla's. A click on a line sets it from the stack in hand (one item is
 * copied, none is taken), empties it with an empty hand, and switches its
 * mode with the right button.
 */
public abstract class PieceMenu extends AbstractContainerMenu {

    public static final int FILTER_X = 47;
    public static final int FILTER_Y = 63;
    private static final int INVENTORY_X = 47;
    private static final int INVENTORY_Y = 116;
    private static final int HOTBAR_Y = 174;

    // The shared values. A position passes a short: x and z go as two halves (ContainerData syncs 16 bits).
    private static final int IDENTICAL_MASK = 0;
    private static final int NETWORK_STATUS = 1;
    private static final int X_LOW = 2;
    private static final int X_HIGH = 3;
    private static final int Y = 4;
    private static final int Z_LOW = 5;
    private static final int Z_HIGH = 6;
    private static final int FACE = 7;
    /** The first of a piece's own values. */
    protected static final int OWN = 8;

    private final ContainerData data;
    /** Server side: the piece, its filter and where it sits. Null on the client. */
    @Nullable
    private final ConduitPiece piece;
    @Nullable
    private final PieceFilter filter;
    @Nullable
    protected final PieceContext context;

    protected PieceMenu(MenuType<?> type, int containerId, Inventory playerInventory, @Nullable ConduitPiece piece,
            @Nullable PieceFilter filter, @Nullable PieceContext context, int ownValues) {
        super(type, containerId);
        this.piece = piece;
        this.filter = filter;
        this.context = context;
        int count = OWN + ownValues;
        this.data = context == null ? new SimpleContainerData(count) : new ContainerData() {
            @Override
            public int get(int index) {
                return index < OWN ? sharedValue(index) : ownValue(index - OWN);
            }

            @Override
            public void set(int index, int value) {
                // Server-authoritative: a menu never writes back.
            }

            @Override
            public int getCount() {
                return count;
            }
        };
        Container lines = filter == null ? new SimpleContainer(StorageBalance.FILTER_LINES) : new FilterLines(filter);
        for (int line = 0; line < StorageBalance.FILTER_LINES; line++) {
            addSlot(new ModelSlot(lines, line, FILTER_X + line * 18, FILTER_Y));
        }
        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, INVENTORY_X + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; ++col) {
            addSlot(new Slot(playerInventory, col, INVENTORY_X + col * 18, HOTBAR_Y));
        }
        addDataSlots(data);
    }

    /** One of the piece's own values, server side. */
    protected abstract int ownValue(int index);

    /** A filter line changed, server side: the piece saves it, and looks again if it works. */
    protected abstract void filterChanged();

    /** One of the piece's own values, as synced. */
    protected int own(int index) {
        return data.get(OWN + index);
    }

    private int sharedValue(int index) {
        BlockPos pos = context.pos();
        return switch (index) {
            case IDENTICAL_MASK -> identicalMask();
            case NETWORK_STATUS -> networkStatus(context.network());
            case X_LOW -> pos.getX() & 0xFFFF;
            case X_HIGH -> pos.getX() >> 16;
            case Y -> pos.getY();
            case Z_LOW -> pos.getZ() & 0xFFFF;
            case Z_HIGH -> pos.getZ() >> 16;
            case FACE -> context.face().get3DDataValue();
            default -> 0;
        };
    }

    private int identicalMask() {
        int mask = 0;
        for (int line = 0; line < StorageBalance.FILTER_LINES; line++) {
            if (filter.identical(line)) {
                mask |= 1 << line;
            }
        }
        return mask;
    }

    /** As every terminal reads it: negative for a fault, zero offline, else the level of KOIOS. */
    private static int networkStatus(@Nullable Network network) {
        if (network == null) {
            return 0;
        }
        if (network.isFault()) {
            return -1;
        }
        return network.controller() instanceof KoiosCoreBlockEntity core ? core.getKoiosLevel() : 0;
    }

    // --- What the screen reads ---

    public int networkStatus() {
        return data.get(NETWORK_STATUS);
    }

    public boolean identical(int line) {
        return (data.get(IDENTICAL_MASK) & 1 << line) != 0;
    }

    public ItemStack model(int line) {
        return slots.get(line).getItem();
    }

    /** The conduit that carries the piece. */
    public BlockPos conduitPos() {
        return new BlockPos(data.get(X_LOW) & 0xFFFF | data.get(X_HIGH) << 16, data.get(Y),
                data.get(Z_LOW) & 0xFFFF | data.get(Z_HIGH) << 16);
    }

    /** The block the piece serves. */
    public BlockPos servedPos() {
        return conduitPos().relative(Direction.from3DDataValue(data.get(FACE)));
    }

    // --- Clicks ---

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (slotId < 0 || slotId >= StorageBalance.FILTER_LINES) {
            super.clicked(slotId, button, clickType, player);
            return;
        }
        // A filter line: the server decides, and the slot's content comes back with the next sync.
        if (filter == null || clickType != ClickType.PICKUP && clickType != ClickType.QUICK_MOVE) {
            return;
        }
        if (clickType == ClickType.PICKUP && button == 1) {
            filter.toggleMode(slotId);
        } else {
            filter.setModel(slotId, getCarried());
        }
        filterChanged();
    }

    /** A shift click on a stack of the inventory sets the first free line to its item. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (filter == null || index < StorageBalance.FILTER_LINES) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slots.get(index).getItem();
        if (stack.isEmpty() || filter.names(stack)) {
            return ItemStack.EMPTY;
        }
        for (int line = 0; line < StorageBalance.FILTER_LINES; line++) {
            if (filter.model(line).isEmpty()) {
                filter.setModel(line, stack);
                filterChanged();
                break;
            }
        }
        return ItemStack.EMPTY;
    }

    /** Open while the player stands near and the piece is still on its face. */
    @Override
    public boolean stillValid(Player player) {
        if (context == null) {
            return true;
        }
        BlockPos pos = context.pos();
        return player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64
                && context.level().getBlockEntity(pos) instanceof MountedConduitBlockEntity conduit
                && conduit.piece(context.face()) == piece;
    }

    /** A line's slot: it shows a model and holds nothing the player could take or leave. */
    private static final class ModelSlot extends Slot {

        ModelSlot(Container lines, int line, int x, int y) {
            super(lines, line, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }
    }

    /** The filter's lines as the container the slots read, server side. */
    private record FilterLines(PieceFilter filter) implements Container {

        @Override
        public int getContainerSize() {
            return StorageBalance.FILTER_LINES;
        }

        @Override
        public boolean isEmpty() {
            return filter.isEmpty();
        }

        @Override
        public ItemStack getItem(int line) {
            return filter.model(line);
        }

        @Override
        public ItemStack removeItem(int line, int amount) {
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItemNoUpdate(int line) {
            return ItemStack.EMPTY;
        }

        @Override
        public void setItem(int line, ItemStack stack) {
            filter.setModel(line, stack);
        }

        @Override
        public void setChanged() {
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }

        @Override
        public void clearContent() {
        }
    }
}
