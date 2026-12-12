package io.lakio.krios.storage.gametest;

import java.util.List;
import java.util.function.Consumer;

import io.lakio.krios.core.cable.MountedConduitBlockEntity;
import io.lakio.krios.core.cable.PieceMounting;
import io.lakio.krios.core.cable.piece.PieceContext;
import io.lakio.krios.core.gametest.CoreGameTests;
import io.lakio.krios.core.registry.ModBlocks;
import io.lakio.krios.storage.StorageBalance;
import io.lakio.krios.storage.menu.IndexerMenu;
import io.lakio.krios.storage.menu.TransceiverMenu;
import io.lakio.krios.storage.piece.IndexerPiece;
import io.lakio.krios.storage.piece.TransceiverPiece;
import io.lakio.krios.storage.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * What the screens of the pieces do, on the server's side of their menus:
 * the clicks on a filter line, the buttons, and what the screen is told.
 * The drawing is the client scenario's.
 */
public class PieceMenuGameTests {

    private static final String BATCH = "krios_storage_menus";
    private static final BlockPos CONDUIT = new BlockPos(3, 1, 3);
    private static final Direction FACE = Direction.UP;

    @GameTestGenerator
    public List<TestFunction> tests() {
        return List.of(
                test("a_click_sets_a_filter_line_from_the_hand_and_takes_nothing",
                        PieceMenuGameTests::aClickSetsAFilterLineFromTheHandAndTakesNothing),
                test("a_right_click_switches_a_lines_mode", PieceMenuGameTests::aRightClickSwitchesALinesMode),
                test("a_shift_click_sets_the_first_free_line", PieceMenuGameTests::aShiftClickSetsTheFirstFreeLine),
                test("the_transceivers_buttons_set_its_mode_and_switch_it_off",
                        PieceMenuGameTests::theTransceiversButtonsSetItsModeAndSwitchItOff),
                test("the_indexers_priority_stays_within_its_limits", PieceMenuGameTests::theIndexersPriorityStaysWithinItsLimits),
                test("the_indexers_screen_counts_the_inventory_it_gives",
                        PieceMenuGameTests::theIndexersScreenCountsTheInventoryItGives),
                test("a_screen_closes_when_its_piece_is_taken_off", PieceMenuGameTests::aScreenClosesWhenItsPieceIsTakenOff));
    }

    private static TestFunction test(String name, Consumer<GameTestHelper> body) {
        return new TestFunction(BATCH, name, CoreGameTests.ARENA, 20, 0L, true, body);
    }

    /** A player beside the conduit: a menu closes for one who walked away. */
    private static Player player(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 near = Vec3.atCenterOf(helper.absolutePos(CONDUIT));
        player.setPos(near.x, near.y, near.z);
        return player;
    }

    private static MountedConduitBlockEntity conduit(GameTestHelper helper) {
        if (!(helper.getBlockEntity(CONDUIT) instanceof MountedConduitBlockEntity conduit)) {
            throw new IllegalStateException("no mounted conduit at " + CONDUIT);
        }
        return conduit;
    }

    private static <P> P mount(GameTestHelper helper, Item item, Class<P> kind) {
        helper.setBlock(CONDUIT, ModBlocks.NEURAL_CONDUIT.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        BlockPos absolute = helper.absolutePos(CONDUIT);
        helper.useBlock(CONDUIT, player, new BlockHitResult(Vec3.atCenterOf(absolute).add(0, 2 / 16.0, 0), FACE, absolute, false));
        return kind.cast(conduit(helper).piece(FACE));
    }

    private static TransceiverMenu transceiverMenu(GameTestHelper helper, TransceiverPiece piece, Player player) {
        PieceContext context = conduit(helper).context(FACE);
        return new TransceiverMenu(1, player.getInventory(), piece, context);
    }

    /** A line takes a copy of one item of the stack in hand, which stays whole; an empty hand empties the line. */
    private static void aClickSetsAFilterLineFromTheHandAndTakesNothing(GameTestHelper helper) {
        TransceiverPiece piece = mount(helper, ModItems.QUANTUM_TRANSCEIVER.get(), TransceiverPiece.class);
        Player player = player(helper);
        TransceiverMenu menu = transceiverMenu(helper, piece, player);
        menu.setCarried(new ItemStack(Items.COAL, 5));
        menu.clicked(0, 0, ClickType.PICKUP, player);
        ItemStack model = piece.filter().model(0);
        helper.assertTrue(model.is(Items.COAL) && model.getCount() == 1, "line 0 holds " + model);
        helper.assertTrue(menu.getCarried().getCount() == 5, "the hand holds " + menu.getCarried().getCount() + " coal, not 5");
        helper.assertTrue(menu.model(0).is(Items.COAL), "the screen's slot does not show the model");
        menu.setCarried(ItemStack.EMPTY);
        menu.clicked(0, 0, ClickType.PICKUP, player);
        helper.assertTrue(piece.filter().model(0).isEmpty(), "an empty hand did not empty the line");
        helper.succeed();
    }

    /** The right button switches a line between every item of the kind and identical to the model, and the screen is told. */
    private static void aRightClickSwitchesALinesMode(GameTestHelper helper) {
        TransceiverPiece piece = mount(helper, ModItems.QUANTUM_TRANSCEIVER.get(), TransceiverPiece.class);
        Player player = player(helper);
        TransceiverMenu menu = transceiverMenu(helper, piece, player);
        menu.clicked(2, 1, ClickType.PICKUP, player);
        helper.assertTrue(piece.filter().identical(2), "the right click left the line on its kind");
        helper.assertTrue(menu.identical(2) && !menu.identical(1), "the screen is told another set of identical lines");
        menu.clicked(2, 1, ClickType.PICKUP, player);
        helper.assertTrue(!piece.filter().identical(2), "a second right click did not switch back");
        helper.succeed();
    }

    /** A shift click on a stack of the inventory sets the first free line, once, and leaves the stack. */
    private static void aShiftClickSetsTheFirstFreeLine(GameTestHelper helper) {
        TransceiverPiece piece = mount(helper, ModItems.QUANTUM_TRANSCEIVER.get(), TransceiverPiece.class);
        Player player = player(helper);
        player.getInventory().setItem(0, new ItemStack(Items.IRON_INGOT, 12));
        TransceiverMenu menu = transceiverMenu(helper, piece, player);
        piece.filter().setModel(0, new ItemStack(Items.COAL));
        // The hotbar's first slot comes last in the menu: nine lines, twenty-seven inventory slots, then the hotbar.
        int hotbarFirst = StorageBalance.FILTER_LINES + 27;
        menu.quickMoveStack(player, hotbarFirst);
        menu.quickMoveStack(player, hotbarFirst);
        helper.assertTrue(piece.filter().model(1).is(Items.IRON_INGOT), "line 1 holds " + piece.filter().model(1));
        helper.assertTrue(piece.filter().model(2).isEmpty(), "the same item took a second line");
        helper.assertTrue(player.getInventory().getItem(0).getCount() == 12, "the shift click took items");
        helper.succeed();
    }

    private static void theTransceiversButtonsSetItsModeAndSwitchItOff(GameTestHelper helper) {
        TransceiverPiece piece = mount(helper, ModItems.QUANTUM_TRANSCEIVER.get(), TransceiverPiece.class);
        Player player = player(helper);
        TransceiverMenu menu = transceiverMenu(helper, piece, player);
        helper.assertTrue(!menu.isOutput() && menu.isEnabled(), "a new piece is not an input switched on");
        menu.clickMenuButton(player, TransceiverMenu.BUTTON_OUTPUT);
        helper.assertTrue(piece.output() && menu.isOutput(), "the output button did not set the mode");
        menu.clickMenuButton(player, TransceiverMenu.BUTTON_INPUT);
        helper.assertTrue(!piece.output(), "the input button did not set the mode");
        menu.clickMenuButton(player, TransceiverMenu.BUTTON_ENABLED);
        helper.assertTrue(!piece.enabled() && !menu.isEnabled(), "the ON/OFF button did not switch the piece off");
        helper.assertTrue(!menu.clickMenuButton(player, 99), "an unknown button was taken");
        helper.assertTrue(menu.itemsPerSecond() == StorageBalance.itemsPerSecond(1), "the rate told is " + menu.itemsPerSecond());
        helper.assertTrue(menu.costMilli() == 1000 * StorageBalance.ENERGY_PER_ITEM, "the cost told is " + menu.costMilli());
        helper.succeed();
    }

    private static void theIndexersPriorityStaysWithinItsLimits(GameTestHelper helper) {
        IndexerPiece piece = mount(helper, ModItems.STORAGE_INDEXER.get(), IndexerPiece.class);
        Player player = player(helper);
        IndexerMenu menu = new IndexerMenu(1, player.getInventory(), piece, conduit(helper).context(FACE));
        menu.clickMenuButton(player, IndexerMenu.BUTTON_RAISE);
        menu.clickMenuButton(player, IndexerMenu.BUTTON_RAISE);
        menu.clickMenuButton(player, IndexerMenu.BUTTON_LOWER);
        helper.assertTrue(piece.priority() == 1 && menu.priority() == 1, "the priority is " + piece.priority() + ", not 1");
        for (int press = 0; press < StorageBalance.PRIORITY_LIMIT + 5; press++) {
            menu.clickMenuButton(player, IndexerMenu.BUTTON_RAISE);
        }
        helper.assertTrue(piece.priority() == StorageBalance.PRIORITY_LIMIT, "the priority passed its limit: " + piece.priority());
        helper.succeed();
    }

    /** The rail of the Storage Indexer's screen: the slots of the inventory it gives, those in use and the kinds held. */
    private static void theIndexersScreenCountsTheInventoryItGives(GameTestHelper helper) {
        IndexerPiece piece = mount(helper, ModItems.STORAGE_INDEXER.get(), IndexerPiece.class);
        helper.setBlock(CONDUIT.above(), Blocks.CHEST);
        InventoryGameTests.inventory(helper, CONDUIT.above(), Direction.UP).insert(new ItemStack(Items.COBBLESTONE), 70, false);
        InventoryGameTests.inventory(helper, CONDUIT.above(), Direction.UP).insert(new ItemStack(Items.COAL), 3, false);
        Player player = player(helper);
        IndexerMenu menu = new IndexerMenu(1, player.getInventory(), piece, conduit(helper).context(FACE));
        helper.assertTrue(menu.slotCount() == 27, "the screen is told " + menu.slotCount() + " slots");
        helper.assertTrue(menu.slotsUsed() == 3, "the screen is told " + menu.slotsUsed() + " slots in use, not 3");
        helper.assertTrue(menu.kinds() == 2, "the screen is told " + menu.kinds() + " kinds, not 2");
        helper.succeed();
    }

    /** With a second piece the conduit stays mounted: the screen closes for its own piece, not for the block. */
    private static void aScreenClosesWhenItsPieceIsTakenOff(GameTestHelper helper) {
        TransceiverPiece piece = mount(helper, ModItems.QUANTUM_TRANSCEIVER.get(), TransceiverPiece.class);
        Player second = helper.makeMockPlayer(GameType.SURVIVAL);
        second.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.STORAGE_INDEXER.get()));
        BlockPos absolute = helper.absolutePos(CONDUIT);
        helper.useBlock(CONDUIT, second, new BlockHitResult(Vec3.atCenterOf(absolute).add(0, 0, -2 / 16.0), Direction.NORTH,
                absolute, false));
        Player player = player(helper);
        TransceiverMenu menu = transceiverMenu(helper, piece, player);
        helper.assertTrue(menu.stillValid(player), "the screen closes with its piece in place and the player beside it");
        Player far = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(!menu.stillValid(far), "the screen stays open for a player far away");
        PieceMounting.takeOff(helper.getLevel(), helper.absolutePos(CONDUIT), FACE, player);
        helper.assertTrue(!menu.stillValid(player), "the screen stays open with its piece taken off");
        helper.succeed();
    }
}
