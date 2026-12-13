package io.lakio.krios.storage.menu;

import java.util.ArrayList;
import java.util.List;

import io.lakio.krios.core.cable.MountedConduitBlockEntity;
import io.lakio.krios.core.cable.piece.PieceContext;
import io.lakio.krios.core.koios.KoiosBalance;
import io.lakio.krios.core.koios.KoiosCoreBlockEntity;
import io.lakio.krios.core.network.Network;
import io.lakio.krios.storage.StorageBalance;
import io.lakio.krios.storage.console.ConsoleAction;
import io.lakio.krios.storage.console.ConsoleClick;
import io.lakio.krios.storage.console.ConsoleContents;
import io.lakio.krios.storage.console.ConsoleStatus;
import io.lakio.krios.storage.inventory.ItemInventory;
import io.lakio.krios.storage.inventory.Stacks;
import io.lakio.krios.storage.network.NetworkStorage;
import io.lakio.krios.storage.piece.ConsolePiece;
import io.lakio.krios.storage.platform.StorageServices;
import io.lakio.krios.storage.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The Storage Console's screen, server and client (ADR-058): the player's
 * inventory as slots, and the storage of the network as a list the server
 * sends (`ConsoleContents`) when the screen opens and when it changes.
 * A click in the grid comes back as a `ConsoleClick`. Taking out is free;
 * putting in is paid to the network's pool, item by item (ADR-053).
 */
public class ConsoleMenu extends AbstractContainerMenu {

    public static final int INVENTORY_X = 47;
    public static final int INVENTORY_Y = 153;
    private static final int HOTBAR_Y = 211;
    private static final int PLAYER_SLOTS = 36;

    /** The network's level of KOIOS, as every terminal reads it (ContainerData: no packet of ours for it). */
    private static final int NETWORK_STATUS = 0;

    private final ContainerData data;
    @Nullable
    private final ConsolePiece piece;
    @Nullable
    private final PieceContext context;
    private final Player player;
    /** Server: what the player was last sent. Client: what it was last told. */
    private ConsoleContents contents;
    private int ticksToRefresh;
    private boolean changed = true;

    /** Client constructor. */
    public ConsoleMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, null, null);
    }

    public ConsoleMenu(int containerId, Inventory playerInventory, @Nullable ConsolePiece piece,
            @Nullable PieceContext context) {
        super(ModMenus.STORAGE_CONSOLE.get(), containerId);
        this.piece = piece;
        this.context = context;
        this.player = playerInventory.player;
        this.contents = ConsoleContents.empty(containerId);
        this.data = context == null ? new SimpleContainerData(1) : new ContainerData() {
            @Override
            public int get(int index) {
                return networkLevel(context.network());
            }

            @Override
            public void set(int index, int value) {
                // Server-authoritative: a menu never writes back.
            }

            @Override
            public int getCount() {
                return 1;
            }
        };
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

    private static int networkLevel(@Nullable Network network) {
        if (network == null) {
            return 0;
        }
        if (network.isFault()) {
            return -1;
        }
        return network.controller() instanceof KoiosCoreBlockEntity core ? core.getKoiosLevel() : 0;
    }

    // --- The client's side ---

    /** As every terminal reads it: negative for a fault, zero offline, else the level of KOIOS. */
    public int networkStatus() {
        return data.get(NETWORK_STATUS);
    }

    public ConsoleContents contents() {
        return contents;
    }

    /** The contents of the console this player has open, from the server; contents for a menu since closed are dropped. */
    public static void received(@Nullable Player player, ConsoleContents contents) {
        if (player != null && player.containerMenu instanceof ConsoleMenu menu && menu.containerId == contents.containerId()) {
            menu.contents = contents;
        }
    }

    // --- The server's side ---

    /** What the storage holds now, as the screen shows it. Server side. */
    public ConsoleContents read() {
        Network network = context.network();
        if (network == null || !network.isValid()) {
            return new ConsoleContents(containerId, List.of(), 0, 0, 0, 0, ConsoleStatus.NO_CORE);
        }
        NetworkStorage storage = NetworkStorage.of(network);
        NetworkStorage.Listing listing = storage.listing();
        List<ConsoleContents.Entry> entries = new ArrayList<>();
        for (ItemStack kind : Stacks.kinds(listing.stacks(), stack -> true)) {
            entries.add(new ConsoleContents.Entry(kind.copyWithCount(1), kind.getCount()));
        }
        int energy = network.energyStored();
        ConsoleStatus status = storage.isEmpty() ? ConsoleStatus.NO_STORAGE
                : energy <= 0 ? ConsoleStatus.NO_ENERGY
                : listing.slots() > 0 && listing.slotsUsed() >= listing.slots() ? ConsoleStatus.FULL
                : ConsoleStatus.READY;
        return new ConsoleContents(containerId, entries, listing.slotsUsed(), listing.slots(), energy,
                network.energyCapacity(), status);
    }

    /**
     * Sends the contents when the screen opens, then on a cadence when they
     * changed, and at once after a click: a chest changes without notice,
     * so the storage is read again rather than watched.
     */
    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (context == null || !(player instanceof ServerPlayer server)) {
            return;
        }
        if (!changed && --ticksToRefresh > 0) {
            return;
        }
        ticksToRefresh = StorageBalance.CONSOLE_REFRESH_TICKS;
        changed = false;
        ConsoleContents now = read();
        if (!same(now, contents)) {
            contents = now;
            StorageServices.NETWORKING.sendToPlayer(server, now);
        }
    }

    private static boolean same(ConsoleContents first, ConsoleContents second) {
        if (first.slotsUsed() != second.slotsUsed() || first.slots() != second.slots()
                || first.energy() != second.energy() || first.energyCapacity() != second.energyCapacity()
                || first.status() != second.status() || first.entries().size() != second.entries().size()) {
            return false;
        }
        for (int i = 0; i < first.entries().size(); i++) {
            ConsoleContents.Entry a = first.entries().get(i);
            ConsoleContents.Entry b = second.entries().get(i);
            if (a.count() != b.count() || !ItemStack.isSameItemSameComponents(a.item(), b.item())) {
                return false;
            }
        }
        return true;
    }

    /** A click of the player who has this console open. Server side. */
    public static void clicked(ServerPlayer player, ConsoleClick click) {
        if (player.containerMenu instanceof ConsoleMenu menu && menu.containerId == click.containerId()
                && menu.stillValid(player)) {
            menu.click(click.model(), click.action());
        }
    }

    /** Takes from or puts into the storage what {@code action} asks. Server side. */
    public void click(ItemStack model, ConsoleAction action) {
        Network network = context.network();
        if (network == null || !network.isValid()) {
            return;
        }
        NetworkStorage storage = NetworkStorage.of(network);
        ItemStack carried = getCarried();
        if (action.puts()) {
            if (!carried.isEmpty()) {
                int stored = put(storage, carried, action == ConsoleAction.PUT_ONE ? 1 : carried.getCount());
                carried.shrink(stored);
                setCarried(carried);
            }
        } else if (!model.isEmpty() && (carried.isEmpty() || action == ConsoleAction.TAKE_TO_INVENTORY)) {
            take(storage, model.copyWithCount(1), action);
        }
        changed = true;
    }

    /** Taking out is free (ADR-053): into the hand, or into the inventory what fits. */
    private void take(NetworkStorage storage, ItemStack model, ConsoleAction action) {
        BlockPos self = context.pos();
        int stack = model.getMaxStackSize();
        int wanted = stack;
        if (action == ConsoleAction.TAKE_HALF) {
            int held = 0;
            for (ItemInventory shelf : storage.toDraw(model, context.level(), self)) {
                held += shelf.extract(model, stack - held, true);
                if (held >= stack) {
                    break;
                }
            }
            wanted = (held + 1) / 2;
        }
        int drawn = draw(storage, model, wanted);
        if (drawn == 0) {
            return;
        }
        ItemStack taken = model.copyWithCount(drawn);
        if (action == ConsoleAction.TAKE_TO_INVENTORY) {
            player.getInventory().add(taken);
            if (!taken.isEmpty()) {
                int back = storeFree(storage, taken, taken.getCount());
                taken.shrink(back);
                if (!taken.isEmpty()) {
                    player.drop(taken, false);
                }
            }
        } else {
            setCarried(taken);
        }
    }

    private int draw(NetworkStorage storage, ItemStack model, int wanted) {
        int drawn = 0;
        for (ItemInventory shelf : storage.toDraw(model, context.level(), context.pos())) {
            if (drawn >= wanted) {
                break;
            }
            drawn += shelf.extract(model, wanted - drawn, false);
        }
        return drawn;
    }

    /** Puts up to {@code count} of {@code stack} into the storage, paid; returns how many went in. */
    private int put(NetworkStorage storage, ItemStack stack, int count) {
        List<ItemInventory> shelves = storage.toStore(stack, context.level(), context.pos());
        int room = 0;
        for (ItemInventory shelf : shelves) {
            if (room >= count) {
                break;
            }
            room += shelf.insert(stack, count - room, true);
        }
        if (room == 0) {
            return 0;
        }
        int costMilli = KoiosBalance.scaledEnergyCostMilli(context.level(), StorageBalance.ENERGY_PER_ITEM);
        int paid = piece.purse().pay(context, room, costMilli);
        int stored = insert(shelves, stack, paid);
        piece.purse().spend(stored, costMilli);
        return stored;
    }

    /** What was drawn and did not fit the inventory goes back where it came from, free: it never left. */
    private int storeFree(NetworkStorage storage, ItemStack stack, int count) {
        return insert(storage.toStore(stack, context.level(), context.pos()), stack, count);
    }

    private static int insert(List<ItemInventory> shelves, ItemStack stack, int count) {
        int stored = 0;
        for (ItemInventory shelf : shelves) {
            if (stored >= count) {
                break;
            }
            stored += shelf.insert(stack, count - stored, false);
        }
        return stored;
    }

    /** A shift click on a stack of the inventory puts it into the storage, paid. */
    @Override
    public ItemStack quickMoveStack(Player clicker, int index) {
        if (context == null || index < 0 || index >= PLAYER_SLOTS) {
            return ItemStack.EMPTY;
        }
        Network network = context.network();
        Slot slot = slots.get(index);
        ItemStack stack = slot.getItem();
        if (network == null || !network.isValid() || stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int stored = put(NetworkStorage.of(network), stack, stack.getCount());
        if (stored > 0) {
            stack.shrink(stored);
            slot.setChanged();
            changed = true;
        }
        return ItemStack.EMPTY;
    }

    /** Open while the player stands near and the console is still on its face. */
    @Override
    public boolean stillValid(Player clicker) {
        if (context == null) {
            return true;
        }
        BlockPos pos = context.pos();
        return clicker.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64
                && context.level().getBlockEntity(pos) instanceof MountedConduitBlockEntity conduit
                && conduit.piece(context.face()) == piece;
    }
}
