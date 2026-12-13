package io.lakio.krios.storage.gametest;

import java.util.List;
import java.util.function.Consumer;

import io.lakio.krios.core.cable.MountedConduitBlockEntity;
import io.lakio.krios.core.gametest.CoreGameTests;
import io.lakio.krios.core.network.Network;
import io.lakio.krios.core.network.NetworkManager;
import io.lakio.krios.core.registry.ModBlocks;
import io.lakio.krios.storage.StorageBalance;
import io.lakio.krios.storage.console.ConsoleAction;
import io.lakio.krios.storage.console.ConsoleClick;
import io.lakio.krios.storage.console.ConsoleContents;
import io.lakio.krios.storage.console.ConsoleStatus;
import io.lakio.krios.storage.menu.ConsoleMenu;
import io.lakio.krios.storage.piece.ConsolePiece;
import io.lakio.krios.storage.registry.ModItems;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Storage Console, on the server's side of its menu: what it reads of
 * the storage, what a click takes or puts, what each costs (taking out is
 * free, putting in is paid, ADR-053), and its two packets' saved form on
 * the wire. The drawing is the client scenario's.
 */
public class ConsoleGameTests {

    private static final String BATCH = "krios_storage_console";
    /** Against the shell's east side (the shell spans 1 to 3 on each axis). */
    private static final BlockPos CONSOLE = new BlockPos(4, 2, 2);
    private static final BlockPos INDEXER = new BlockPos(5, 2, 2);
    private static final BlockPos CHEST = INDEXER.below();

    @GameTestGenerator
    public List<TestFunction> tests() {
        return List.of(
                test("the_console_reads_the_storage", ConsoleGameTests::theConsoleReadsTheStorage),
                test("taking_out_is_free_even_with_no_energy", ConsoleGameTests::takingOutIsFreeEvenWithNoEnergy),
                test("putting_in_is_paid_and_waits_for_energy", ConsoleGameTests::puttingInIsPaidAndWaitsForEnergy),
                test("a_shift_click_puts_a_stack_of_the_inventory_in", ConsoleGameTests::aShiftClickPutsAStackOfTheInventoryIn),
                test("half_a_stack_and_a_stack_to_the_inventory", ConsoleGameTests::halfAStackAndAStackToTheInventory),
                test("the_console_with_no_storage_says_so", ConsoleGameTests::theConsoleWithNoStorageSaysSo),
                test("the_packets_cross_the_wire_unchanged", ConsoleGameTests::thePacketsCrossTheWireUnchanged),
                test("a_click_is_taken_from_its_own_console_only", ConsoleGameTests::aClickIsTakenFromItsOwnConsoleOnly),
                test("a_click_on_a_list_no_longer_shown_takes_nothing", ConsoleGameTests::aClickOnAListNoLongerShownTakesNothing),
                test("a_full_inventory_loses_no_item_in_creative", ConsoleGameTests::aFullInventoryLosesNoItemInCreative),
                test("a_shift_click_with_no_energy_keeps_the_stack", ConsoleGameTests::aShiftClickWithNoEnergyKeepsTheStack),
                test("a_hand_holding_a_stack_takes_nothing", ConsoleGameTests::aHandHoldingAStackTakesNothing));
    }

    private static TestFunction test(String name, Consumer<GameTestHelper> body) {
        return new TestFunction(BATCH, name, CoreGameTests.ARENA, 40, 0L, true, body);
    }

    /** A formed core, a Storage Console on its own conduit and a Storage Indexer over a chest. */
    private static void buildNetwork(GameTestHelper helper, boolean indexer) {
        CoreGameTests.buildShell(helper);
        helper.setBlock(CONSOLE, ModBlocks.NEURAL_CONDUIT.get());
        helper.setBlock(INDEXER, ModBlocks.NEURAL_CONDUIT.get());
        helper.setBlock(CHEST, Blocks.CHEST);
        mount(helper, CONSOLE, Direction.UP, ModItems.STORAGE_CONSOLE.get().getDefaultInstance());
        if (indexer) {
            mount(helper, INDEXER, Direction.DOWN, ModItems.STORAGE_INDEXER.get().getDefaultInstance());
        }
    }

    private static void mount(GameTestHelper helper, BlockPos pos, Direction face, ItemStack piece) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, piece);
        BlockPos absolute = helper.absolutePos(pos);
        Vec3 hit = Vec3.atCenterOf(absolute).add(face.getStepX() * 2 / 16.0, face.getStepY() * 2 / 16.0,
                face.getStepZ() * 2 / 16.0);
        helper.useBlock(pos, player, new BlockHitResult(hit, face, absolute, false));
    }

    /** A player beside the console, with the console's menu open. */
    private static Player player(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 near = Vec3.atCenterOf(helper.absolutePos(CONSOLE));
        player.setPos(near.x, near.y, near.z);
        return player;
    }

    private static ConsoleMenu menu(GameTestHelper helper, Player player) {
        if (!(helper.getBlockEntity(CONSOLE) instanceof MountedConduitBlockEntity conduit)
                || !(conduit.piece(Direction.UP) instanceof ConsolePiece piece)) {
            throw new IllegalStateException("no Storage Console at " + CONSOLE);
        }
        ConsoleMenu menu = new ConsoleMenu(1, player.getInventory(), piece, conduit.context(Direction.UP));
        player.containerMenu = menu;
        return menu;
    }

    /** Reads the storage as the server does before it sends, and gives the entry of that item's index in it. */
    private static int entry(ConsoleMenu menu, ItemStack item) {
        menu.refresh();
        List<ConsoleContents.Entry> entries = menu.contents().entries();
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).item().is(item.getItem())) {
                return i;
            }
        }
        throw new IllegalStateException("the console lists no " + item);
    }

    private static void take(ConsoleMenu menu, ItemStack item, ConsoleAction action) {
        int index = entry(menu, item);
        menu.click(menu.contents().revision(), index, action);
    }

    private static void put(ConsoleMenu menu, ConsoleAction action) {
        menu.refresh();
        menu.click(menu.contents().revision(), -1, action);
    }

    private static void fill(GameTestHelper helper, ItemStack stack, int count) {
        InventoryGameTests.inventory(helper, CHEST, Direction.UP).insert(stack, count, false);
    }

    private static int held(GameTestHelper helper, ItemStack stack) {
        return InventoryGameTests.count(InventoryGameTests.inventory(helper, CHEST, Direction.UP), stack.getItem());
    }

    /** Empties the network's pool, the core's reserve included: what a deposit could pay with is gone. */
    private static void drain(GameTestHelper helper) {
        Network network = NetworkManager.networkAt(helper.getLevel(), helper.absolutePos(CONSOLE));
        if (!(helper.getBlockEntity(CONSOLE) instanceof MountedConduitBlockEntity conduit) || network == null) {
            throw new IllegalStateException("the console is on no network");
        }
        network.requestEnergy(Integer.MAX_VALUE, conduit);
    }

    /** One entry per item, its count the sum over the slots; the slots in use and in all; the network's energy. */
    private static void theConsoleReadsTheStorage(GameTestHelper helper) {
        buildNetwork(helper, true);
        fill(helper, new ItemStack(Items.COBBLESTONE), 100);
        fill(helper, new ItemStack(Items.COAL), 5);
        helper.runAfterDelay(20, () -> {
            ConsoleContents contents = menu(helper, player(helper)).read();
            helper.assertTrue(contents.entries().size() == 2, "the console lists " + contents.entries().size() + " kinds, not 2");
            int cobble = 0;
            for (ConsoleContents.Entry entry : contents.entries()) {
                helper.assertTrue(entry.item().getCount() == 1, "an entry's item is a stack of " + entry.item().getCount());
                cobble += entry.item().is(Items.COBBLESTONE) ? entry.count() : 0;
            }
            helper.assertTrue(cobble == 100, "the console counts " + cobble + " cobblestone, not 100");
            helper.assertTrue(contents.slotsUsed() == 3 && contents.slots() == 27,
                    "the console reads " + contents.slotsUsed() + "/" + contents.slots() + " slots, not 3/27");
            helper.assertTrue(contents.status() == ConsoleStatus.READY, "the console says " + contents.status());
            helper.succeed();
        });
    }

    /** With the pool empty a click still takes a stack into the hand: taking out is free (ADR-053). */
    private static void takingOutIsFreeEvenWithNoEnergy(GameTestHelper helper) {
        buildNetwork(helper, true);
        fill(helper, new ItemStack(Items.COBBLESTONE), 100);
        helper.runAfterDelay(2, () -> {
            Player player = player(helper);
            ConsoleMenu menu = menu(helper, player);
            drain(helper);
            helper.assertTrue(menu.read().status() == ConsoleStatus.NO_ENERGY, "a dry network reads " + menu.read().status());
            take(menu, new ItemStack(Items.COBBLESTONE), ConsoleAction.TAKE_STACK);
            helper.assertTrue(menu.getCarried().is(Items.COBBLESTONE) && menu.getCarried().getCount() == 64,
                    "the hand holds " + menu.getCarried());
            helper.assertTrue(held(helper, new ItemStack(Items.COBBLESTONE)) == 36, "the storage holds "
                    + held(helper, new ItemStack(Items.COBBLESTONE)) + " cobblestone, not 36");
            helper.succeed();
        });
    }

    /** Putting a stack in draws its cost from the pool; with the pool empty the stack stays in hand. */
    private static void puttingInIsPaidAndWaitsForEnergy(GameTestHelper helper) {
        buildNetwork(helper, true);
        helper.runAfterDelay(20, () -> {
            Player player = player(helper);
            ConsoleMenu menu = menu(helper, player);
            Network network = NetworkManager.networkAt(helper.getLevel(), helper.absolutePos(CONSOLE));
            int before = network.energyStored();
            menu.setCarried(new ItemStack(Items.COAL, 10));
            put(menu, ConsoleAction.PUT_ALL);
            helper.assertTrue(menu.getCarried().isEmpty(), "the hand still holds " + menu.getCarried());
            helper.assertTrue(held(helper, new ItemStack(Items.COAL)) == 10, "the storage did not take the 10 coal");
            int paid = before - network.energyStored();
            helper.assertTrue(paid == 10 * StorageBalance.ENERGY_PER_ITEM, "putting 10 items in drew " + paid + " E");
            drain(helper);
            menu.setCarried(new ItemStack(Items.COAL, 5));
            put(menu, ConsoleAction.PUT_ONE);
            helper.assertTrue(menu.getCarried().getCount() == 5, "a dry network took an item: the hand holds " + menu.getCarried());
            helper.assertTrue(held(helper, new ItemStack(Items.COAL)) == 10, "a dry network took an item into the storage");
            helper.succeed();
        });
    }

    /** A shift click on a stack of the inventory puts it in the storage, and leaves the slot empty. */
    private static void aShiftClickPutsAStackOfTheInventoryIn(GameTestHelper helper) {
        buildNetwork(helper, true);
        helper.runAfterDelay(20, () -> {
            Player player = player(helper);
            player.getInventory().setItem(0, new ItemStack(Items.REDSTONE, 20));
            ConsoleMenu menu = menu(helper, player);
            // The hotbar's first slot is the menu's 28th: 27 inventory slots, then the hotbar.
            menu.quickMoveStack(player, 27);
            helper.assertTrue(player.getInventory().getItem(0).isEmpty(), "the slot still holds " + player.getInventory().getItem(0));
            helper.assertTrue(held(helper, new ItemStack(Items.REDSTONE)) == 20, "the storage did not take the 20 redstone");
            helper.succeed();
        });
    }

    /** A right click takes half of what a stack would be; a shift click takes a stack into the inventory. */
    private static void halfAStackAndAStackToTheInventory(GameTestHelper helper) {
        buildNetwork(helper, true);
        fill(helper, new ItemStack(Items.IRON_INGOT), 100);
        helper.runAfterDelay(2, () -> {
            Player player = player(helper);
            ConsoleMenu menu = menu(helper, player);
            take(menu, new ItemStack(Items.IRON_INGOT), ConsoleAction.TAKE_HALF);
            helper.assertTrue(menu.getCarried().getCount() == 32, "half a stack is " + menu.getCarried().getCount() + ", not 32");
            menu.setCarried(ItemStack.EMPTY);
            take(menu, new ItemStack(Items.IRON_INGOT), ConsoleAction.TAKE_TO_INVENTORY);
            helper.assertTrue(player.getInventory().countItem(Items.IRON_INGOT) == 64,
                    "the inventory holds " + player.getInventory().countItem(Items.IRON_INGOT) + " ingots, not 64");
            helper.assertTrue(held(helper, new ItemStack(Items.IRON_INGOT)) == 4, "the storage holds "
                    + held(helper, new ItemStack(Items.IRON_INGOT)) + " ingots, not 4");
            helper.succeed();
        });
    }

    /** With no Storage Indexer the console says what is missing, and a deposit leaves the stack in hand. */
    private static void theConsoleWithNoStorageSaysSo(GameTestHelper helper) {
        buildNetwork(helper, false);
        helper.runAfterDelay(20, () -> {
            ConsoleMenu menu = menu(helper, player(helper));
            helper.assertTrue(menu.read().status() == ConsoleStatus.NO_STORAGE, "the console says " + menu.read().status());
            menu.setCarried(new ItemStack(Items.COAL, 3));
            put(menu, ConsoleAction.PUT_ALL);
            helper.assertTrue(menu.getCarried().getCount() == 3, "the hand holds " + menu.getCarried());
            helper.succeed();
        });
    }

    /**
     * A click from the wire is taken from the player who has that very
     * console open and stands near it, with an action the mod knows, and
     * one a tick: anything else takes nothing. (A spectator is refused too;
     * the game's mock players cannot be one.)
     */
    private static void aClickIsTakenFromItsOwnConsoleOnly(GameTestHelper helper) {
        buildNetwork(helper, true);
        fill(helper, new ItemStack(Items.COBBLESTONE), 100);
        helper.runAfterDelay(2, () -> {
            ServerPlayer player = helper.makeMockServerPlayerInLevel();
            try {
                Vec3 near = Vec3.atCenterOf(helper.absolutePos(CONSOLE));
                player.setPos(near.x, near.y, near.z);
                ConsoleMenu menu = menu(helper, player);
                int index = entry(menu, new ItemStack(Items.COBBLESTONE));
                int revision = menu.contents().revision();
                int take = ConsoleAction.TAKE_STACK.ordinal();
                ConsoleMenu.clicked(player, new ConsoleClick(menu.containerId + 1, revision, index, take));
                ConsoleMenu.clicked(player, new ConsoleClick(menu.containerId, revision, index, 99));
                player.setPos(near.x + 20, near.y, near.z);
                ConsoleMenu.clicked(player, new ConsoleClick(menu.containerId, revision, index, take));
                helper.assertTrue(menu.getCarried().isEmpty(), "a refused click took " + menu.getCarried());
                player.setPos(near.x, near.y, near.z);
                ConsoleMenu.clicked(player, new ConsoleClick(menu.containerId, revision, index, take));
                helper.assertTrue(menu.getCarried().getCount() == 64, "the right click took " + menu.getCarried());
                menu.setCarried(ItemStack.EMPTY);
                ConsoleMenu.clicked(player, new ConsoleClick(menu.containerId, revision, index, take));
                helper.assertTrue(menu.getCarried().isEmpty(), "a second click in the same tick took " + menu.getCarried());
            } finally {
                // The mock's connection negotiated no channel: the menu must not send when the player ticks.
                player.containerMenu = player.inventoryMenu;
                player.discard();
            }
            helper.succeed();
        });
    }

    /** A click names an entry of the list the player saw: once the server sent another, that click takes nothing. */
    private static void aClickOnAListNoLongerShownTakesNothing(GameTestHelper helper) {
        buildNetwork(helper, true);
        fill(helper, new ItemStack(Items.COBBLESTONE), 100);
        helper.runAfterDelay(2, () -> {
            ConsoleMenu menu = menu(helper, player(helper));
            int index = entry(menu, new ItemStack(Items.COBBLESTONE));
            int seen = menu.contents().revision();
            fill(helper, new ItemStack(Items.COAL), 300);
            menu.refresh();
            helper.assertTrue(menu.contents().revision() != seen, "the server sent no new list");
            menu.click(seen, index, ConsoleAction.TAKE_STACK);
            helper.assertTrue(menu.getCarried().isEmpty(), "a click on an old list took " + menu.getCarried());
            menu.click(menu.contents().revision(), 99, ConsoleAction.TAKE_STACK);
            helper.assertTrue(menu.getCarried().isEmpty(), "a click past the list took " + menu.getCarried());
            helper.succeed();
        });
    }

    /** In creative, a stack taken to a full inventory goes back to the storage: no item is lost. */
    private static void aFullInventoryLosesNoItemInCreative(GameTestHelper helper) {
        buildNetwork(helper, true);
        fill(helper, new ItemStack(Items.IRON_INGOT), 100);
        helper.runAfterDelay(2, () -> {
            Player player = helper.makeMockPlayer(GameType.CREATIVE);
            player.getAbilities().instabuild = true;
            Vec3 near = Vec3.atCenterOf(helper.absolutePos(CONSOLE));
            player.setPos(near.x, near.y, near.z);
            for (int slot = 0; slot < 36; slot++) {
                player.getInventory().setItem(slot, new ItemStack(Items.DIRT, 64));
            }
            ConsoleMenu menu = menu(helper, player);
            take(menu, new ItemStack(Items.IRON_INGOT), ConsoleAction.TAKE_TO_INVENTORY);
            helper.assertTrue(held(helper, new ItemStack(Items.IRON_INGOT)) == 100, "the storage holds "
                    + held(helper, new ItemStack(Items.IRON_INGOT)) + " ingots, not 100");
            helper.assertItemEntityNotPresent(Items.IRON_INGOT, CONSOLE, 4.0);
            helper.succeed();
        });
    }

    /** With the pool empty a shift click leaves the stack where it is. */
    private static void aShiftClickWithNoEnergyKeepsTheStack(GameTestHelper helper) {
        buildNetwork(helper, true);
        helper.runAfterDelay(2, () -> {
            Player player = player(helper);
            player.getInventory().setItem(0, new ItemStack(Items.REDSTONE, 20));
            ConsoleMenu menu = menu(helper, player);
            drain(helper);
            menu.quickMoveStack(player, 27);
            helper.assertTrue(player.getInventory().getItem(0).getCount() == 20, "the slot holds " + player.getInventory().getItem(0));
            helper.assertTrue(held(helper, new ItemStack(Items.REDSTONE)) == 0, "a dry network took redstone");
            helper.succeed();
        });
    }

    /** A take while a stack is in hand takes nothing: the hand is not swapped nor merged. */
    private static void aHandHoldingAStackTakesNothing(GameTestHelper helper) {
        buildNetwork(helper, true);
        fill(helper, new ItemStack(Items.COBBLESTONE), 100);
        helper.runAfterDelay(2, () -> {
            ConsoleMenu menu = menu(helper, player(helper));
            menu.setCarried(new ItemStack(Items.COAL, 3));
            take(menu, new ItemStack(Items.COBBLESTONE), ConsoleAction.TAKE_STACK);
            helper.assertTrue(menu.getCarried().is(Items.COAL) && menu.getCarried().getCount() == 3, "the hand holds " + menu.getCarried());
            helper.assertTrue(held(helper, new ItemStack(Items.COBBLESTONE)) == 100, "the storage gave cobblestone");
            helper.succeed();
        });
    }

    /** Both packets come back from their bytes as they were sent, an item with its data included. */
    private static void thePacketsCrossTheWireUnchanged(GameTestHelper helper) {
        ItemStack named = new ItemStack(Items.DIAMOND_PICKAXE);
        named.setDamageValue(12);
        ConsoleContents sent = new ConsoleContents(7, 42, List.of(new ConsoleContents.Entry(named, 1),
                new ConsoleContents.Entry(new ItemStack(Items.COBBLESTONE), 4100)), 3, 54, ConsoleStatus.FULL);
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
        ConsoleContents.STREAM_CODEC.encode(buffer, sent);
        ConsoleContents read = ConsoleContents.STREAM_CODEC.decode(buffer);
        helper.assertTrue(read.containerId() == 7 && read.revision() == 42 && read.slotsUsed() == 3 && read.slots() == 54
                && read.status() == ConsoleStatus.FULL, "the contents' numbers changed: " + read);
        helper.assertTrue(read.entries().size() == 2 && read.entries().get(1).count() == 4100
                && ItemStack.isSameItemSameComponents(read.entries().get(0).item(), named), "the entries changed: " + read.entries());

        ConsoleClick click = new ConsoleClick(7, 42, 1, ConsoleAction.TAKE_HALF);
        ConsoleClick.STREAM_CODEC.encode(buffer, click);
        helper.assertTrue(ConsoleClick.STREAM_CODEC.decode(buffer).equals(click), "the click changed");
        helper.succeed();
    }
}
