package io.lakio.krios.core.gametest;

import java.util.List;

import io.lakio.krios.core.Constants;
import io.lakio.krios.core.cable.ConduitFace;
import io.lakio.krios.core.cable.MountedConduitBlock;
import io.lakio.krios.core.cable.MountedConduitBlockEntity;
import io.lakio.krios.core.cable.piece.ConduitPiece;
import io.lakio.krios.core.cable.piece.ConduitPieces;
import io.lakio.krios.core.cable.piece.PieceContext;
import io.lakio.krios.core.cable.piece.PieceType;
import io.lakio.krios.core.network.Network;
import io.lakio.krios.core.network.NetworkManager;
import io.lakio.krios.core.registry.ModBlocks;
import io.lakio.krios.core.registry.ModItems;
import io.lakio.krios.core.tick.DeviceHandle;
import io.lakio.krios.core.tool.CalibratorMenu;
import io.lakio.krios.core.tool.CalibratorTarget;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The pieces on a conduit (ADR-055), with a piece kind of the tests' own:
 * Core declares none, Storage's come later. The kind is declared when a
 * test first runs, so it exists in the game test server only.
 */
public class ConduitPieceGameTests {

    private static final String BATCH = "krios_core_pieces";
    private static final BlockPos CONDUIT = new BlockPos(3, 1, 3);
    /** The comparator stands for a piece's item: a vanilla item no Krios code takes as a piece. */
    private static PieceType testType;

    /** A piece that counts what is asked of it. */
    static final class TestPiece implements ConduitPiece {
        int modeSwitches;
        int menuRequests;
        int visits;

        @Override
        public void save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putInt("switches", modeSwitches);
        }

        @Override
        public void load(CompoundTag tag, HolderLookup.Provider registries) {
            modeSwitches = tag.getInt("switches");
        }

        @Override
        public MenuProvider menu(PieceContext context) {
            menuRequests++;
            return null;
        }

        @Override
        public boolean switchesMode() {
            return true;
        }

        @Override
        public void switchMode(PieceContext context) {
            modeSwitches++;
            context.changed();
        }

        @Override
        public boolean ticks() {
            return true;
        }

        @Override
        public void tick(PieceContext context, DeviceHandle handle) {
            visits++;
            handle.sleepFor(5);
        }
    }

    @GameTestGenerator
    public List<TestFunction> tests() {
        return List.of(
                test("a_piece_set_mounts_the_conduit", ConduitPieceGameTests::aPieceSetMountsTheConduit),
                test("no_piece_toward_another_conduit", ConduitPieceGameTests::noPieceTowardAnotherConduit),
                test("the_last_piece_off_gives_the_plain_conduit_back",
                        ConduitPieceGameTests::theLastPieceOffGivesThePlainConduitBack),
                test("breaking_drops_the_conduit_and_its_pieces", ConduitPieceGameTests::breakingDropsTheConduitAndItsPieces),
                test("the_calibrator_switches_a_piece_mode", ConduitPieceGameTests::theCalibratorSwitchesAPieceMode),
                test("a_click_on_a_piece_asks_for_its_screen", ConduitPieceGameTests::aClickOnAPieceAsksForItsScreen),
                test("a_piece_works_on_the_scheduler", ConduitPieceGameTests::aPieceWorksOnTheScheduler),
                test("a_taken_face_refuses_a_second_piece", ConduitPieceGameTests::aTakenFaceRefusesASecondPiece),
                test("a_mounted_conduit_is_no_machine", ConduitPieceGameTests::aMountedConduitIsNoMachine),
                test("a_piece_set_or_taken_off_renews_the_network", ConduitPieceGameTests::aPieceSetOrTakenOffRenewsTheNetwork),
                test("a_piece_draws_energy_from_a_valid_network_only",
                        ConduitPieceGameTests::aPieceDrawsEnergyFromAValidNetworkOnly));
    }

    private static TestFunction test(String name, java.util.function.Consumer<GameTestHelper> body) {
        return new TestFunction(BATCH, name, CoreGameTests.ARENA, 100, 0L, true, helper -> {
            declareTestType();
            body.accept(helper);
        });
    }

    private static synchronized void declareTestType() {
        if (testType == null) {
            testType = ConduitPieces.register(new PieceType(Constants.id("gametest_piece"), () -> Items.COMPARATOR,
                    TestPiece::new));
        }
    }

    /** A survival player holding {@code stack} clicks the conduit's {@code face}, on the core's side. */
    private static void click(GameTestHelper helper, Player player, ItemStack stack, Direction face) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos absolute = helper.absolutePos(CONDUIT);
        Vec3 hit = Vec3.atCenterOf(absolute).add(face.getStepX() * 2 / 16.0, face.getStepY() * 2 / 16.0,
                face.getStepZ() * 2 / 16.0);
        helper.useBlock(CONDUIT, player, new BlockHitResult(hit, face, absolute, false));
    }

    /** Sets a test piece on {@code face}, as a player would. */
    private static void mount(GameTestHelper helper, Direction face) {
        click(helper, helper.makeMockPlayer(GameType.SURVIVAL), new ItemStack(Items.COMPARATOR), face);
    }

    private static MountedConduitBlockEntity mounted(GameTestHelper helper) {
        if (!(helper.getBlockEntity(CONDUIT) instanceof MountedConduitBlockEntity conduit)) {
            throw new IllegalStateException("no mounted conduit at " + CONDUIT);
        }
        return conduit;
    }

    private static ConduitFace faceState(GameTestHelper helper, Direction face) {
        return helper.getBlockState(CONDUIT).getValue(MountedConduitBlock.FACES.get(face));
    }

    /**
     * A piece in hand on a conduit goes on the face clicked: the conduit
     * becomes a mounted one, the arm toward the next conduit stays, the
     * stack loses the piece, and the conduit is a node of the network.
     */
    private static void aPieceSetMountsTheConduit(GameTestHelper helper) {
        helper.setBlock(CONDUIT, ModBlocks.NEURAL_CONDUIT.get());
        helper.setBlock(CONDUIT.east(), ModBlocks.NEURAL_CONDUIT.get());
        helper.setBlock(CONDUIT.north(), Blocks.CHEST);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack stack = new ItemStack(Items.COMPARATOR, 2);
        click(helper, player, stack, Direction.NORTH);
        helper.assertBlockPresent(ModBlocks.MOUNTED_CONDUIT.get(), CONDUIT);
        helper.assertTrue(faceState(helper, Direction.NORTH) == ConduitFace.PIECE, "north holds no piece");
        helper.assertTrue(faceState(helper, Direction.EAST) == ConduitFace.LINK, "the arm to the next conduit is gone");
        helper.assertTrue(mounted(helper).type(Direction.NORTH) == testType, "the block entity holds no test piece");
        helper.assertTrue(stack.getCount() == 1, "the stack holds " + stack.getCount() + ", not 1");
        Network network = NetworkManager.networkAt(helper.getLevel(), helper.absolutePos(CONDUIT));
        helper.assertTrue(network != null && network.members().contains(mounted(helper)),
                "the mounted conduit is no node of its network");
        helper.succeed();
    }

    /** A face toward another conduit carries no piece: the conduit stays plain, the stack whole. */
    private static void noPieceTowardAnotherConduit(GameTestHelper helper) {
        helper.setBlock(CONDUIT, ModBlocks.NEURAL_CONDUIT.get());
        helper.setBlock(CONDUIT.north(), ModBlocks.NEURAL_CONDUIT.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack stack = new ItemStack(Items.COMPARATOR);
        click(helper, player, stack, Direction.NORTH);
        helper.assertBlockPresent(ModBlocks.NEURAL_CONDUIT.get(), CONDUIT);
        helper.assertTrue(stack.getCount() == 1, "the piece was taken from the stack");
        helper.succeed();
    }

    /**
     * The Calibrator's sneak click takes a piece off into the inventory;
     * with a piece left the conduit stays mounted, with none it is plain.
     */
    private static void theLastPieceOffGivesThePlainConduitBack(GameTestHelper helper) {
        helper.setBlock(CONDUIT, ModBlocks.NEURAL_CONDUIT.get());
        mount(helper, Direction.NORTH);
        mount(helper, Direction.UP);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        click(helper, player, new ItemStack(ModItems.CALIBRATOR.get()), Direction.NORTH);
        helper.assertBlockPresent(ModBlocks.MOUNTED_CONDUIT.get(), CONDUIT);
        helper.assertTrue(faceState(helper, Direction.NORTH) == ConduitFace.NONE, "north still shows a piece");
        helper.assertTrue(player.getInventory().countItem(Items.COMPARATOR) == 1, "the piece is not in the inventory");
        click(helper, player, new ItemStack(ModItems.CALIBRATOR.get()), Direction.UP);
        helper.assertBlockPresent(ModBlocks.NEURAL_CONDUIT.get(), CONDUIT);
        helper.assertTrue(player.getInventory().countItem(Items.COMPARATOR) == 2, "the second piece is not in the inventory");
        helper.assertItemEntityNotPresent(Items.COMPARATOR, CONDUIT, 2.0);
        helper.succeed();
    }

    /** Breaking a mounted conduit drops a Neural Conduit and each piece. */
    private static void breakingDropsTheConduitAndItsPieces(GameTestHelper helper) {
        helper.setBlock(CONDUIT, ModBlocks.NEURAL_CONDUIT.get());
        mount(helper, Direction.WEST);
        helper.getLevel().destroyBlock(helper.absolutePos(CONDUIT), true);
        helper.assertBlockPresent(Blocks.AIR, CONDUIT);
        helper.assertItemEntityPresent(ModBlocks.NEURAL_CONDUIT.get().asItem(), CONDUIT, 2.0);
        helper.assertItemEntityCountIs(Items.COMPARATOR, CONDUIT, 2.0, 1);
        helper.succeed();
    }

    /** The Calibrator aims at the piece and its plain click switches the piece's mode. */
    private static void theCalibratorSwitchesAPieceMode(GameTestHelper helper) {
        helper.setBlock(CONDUIT, ModBlocks.NEURAL_CONDUIT.get());
        mount(helper, Direction.SOUTH);
        BlockPos absolute = helper.absolutePos(CONDUIT);
        Vec3 onPlate = Vec3.atCenterOf(absolute).add(0, 0, 7 / 16.0);
        CalibratorTarget target = CalibratorTarget.of(helper.getLevel(), absolute, onPlate, Direction.SOUTH);
        helper.assertTrue(target == CalibratorTarget.CONDUIT_PIECE, "the Calibrator aims at " + target);
        click(helper, helper.makeMockPlayer(GameType.SURVIVAL), new ItemStack(ModItems.CALIBRATOR.get()), Direction.SOUTH);
        TestPiece piece = (TestPiece) mounted(helper).piece(Direction.SOUTH);
        helper.assertTrue(piece != null && piece.modeSwitches == 1, "the piece's mode was not switched once");
        helper.succeed();
    }

    /** A click on a piece with an empty hand asks the piece for its screen. */
    private static void aClickOnAPieceAsksForItsScreen(GameTestHelper helper) {
        helper.setBlock(CONDUIT, ModBlocks.NEURAL_CONDUIT.get());
        mount(helper, Direction.DOWN);
        click(helper, helper.makeMockPlayer(GameType.SURVIVAL), ItemStack.EMPTY, Direction.DOWN);
        TestPiece piece = (TestPiece) mounted(helper).piece(Direction.DOWN);
        helper.assertTrue(piece != null && piece.menuRequests == 1, "the piece was not asked for its screen");
        helper.succeed();
    }

    /**
     * A face that holds a piece refuses a second one, and the refusal ends
     * the click: the item in hand does nothing else (a comparator would
     * otherwise be placed on the free block beyond).
     */
    private static void aTakenFaceRefusesASecondPiece(GameTestHelper helper) {
        helper.setBlock(CONDUIT, ModBlocks.NEURAL_CONDUIT.get());
        // A comparator needs a solid block under it: without one the item could not act anyway.
        helper.setBlock(CONDUIT.north().below(), Blocks.STONE);
        mount(helper, Direction.NORTH);
        ItemStack stack = new ItemStack(Items.COMPARATOR);
        click(helper, helper.makeMockPlayer(GameType.SURVIVAL), stack, Direction.NORTH);
        helper.assertTrue(stack.getCount() == 1, "the second piece was taken from the stack");
        helper.assertBlockPresent(Blocks.AIR, CONDUIT.north());
        helper.succeed();
    }

    /** The Calibrator's diagnostic counts machines: a conduit carrying pieces is none, though it is a node. */
    private static void aMountedConduitIsNoMachine(GameTestHelper helper) {
        helper.setBlock(CONDUIT, ModBlocks.NEURAL_CONDUIT.get());
        mount(helper, Direction.NORTH);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        CalibratorMenu menu = new CalibratorMenu(0, player.getInventory(), helper.getLevel(),
                helper.absolutePos(CONDUIT));
        helper.assertTrue(menu.machineCount() == 0, "the diagnostic counts " + menu.machineCount() + " machines, not 0");
        helper.succeed();
    }

    /**
     * A second piece on a conduit already mounted, and a piece taken off,
     * each give the network a new snapshot: what a mod derived from the old
     * one (its storages) is not read again.
     */
    private static void aPieceSetOrTakenOffRenewsTheNetwork(GameTestHelper helper) {
        helper.setBlock(CONDUIT, ModBlocks.NEURAL_CONDUIT.get());
        mount(helper, Direction.NORTH);
        BlockPos absolute = helper.absolutePos(CONDUIT);
        Network first = NetworkManager.networkAt(helper.getLevel(), absolute);
        mount(helper, Direction.UP);
        Network second = NetworkManager.networkAt(helper.getLevel(), absolute);
        helper.assertTrue(first != null && second != null && first != second, "a second piece left the network's snapshot in place");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        click(helper, player, new ItemStack(ModItems.CALIBRATOR.get()), Direction.UP);
        Network third = NetworkManager.networkAt(helper.getLevel(), absolute);
        helper.assertTrue(third != null && third != second, "a piece taken off left the network's snapshot in place");
        helper.succeed();
    }

    /** A piece draws from the pool of a network with a formed core, and nothing from a conduit alone. */
    private static void aPieceDrawsEnergyFromAValidNetworkOnly(GameTestHelper helper) {
        BlockPos alone = new BlockPos(6, 1, 6);
        BlockPos onNetwork = new BlockPos(4, 2, 2);
        CoreGameTests.buildShell(helper);
        helper.setBlock(onNetwork, ModBlocks.NEURAL_CONDUIT.get());
        helper.setBlock(alone, ModBlocks.NEURAL_CONDUIT.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (BlockPos pos : List.of(onNetwork, alone)) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COMPARATOR));
            BlockPos absolute = helper.absolutePos(pos);
            helper.useBlock(pos, player, new BlockHitResult(Vec3.atCenterOf(absolute).add(0, 2 / 16.0, 0), Direction.UP, absolute, false));
        }
        helper.runAfterDelay(20, () -> {
            if (!(helper.getBlockEntity(onNetwork) instanceof MountedConduitBlockEntity fed)
                    || !(helper.getBlockEntity(alone) instanceof MountedConduitBlockEntity orphan)) {
                throw new IllegalStateException("the two conduits are not mounted");
            }
            int drawn = fed.context(Direction.UP).drawEnergy(10);
            helper.assertTrue(drawn == 10, "the piece drew " + drawn + " E of the 10 asked on a valid network");
            int none = orphan.context(Direction.UP).drawEnergy(10);
            helper.assertTrue(none == 0, "the piece drew " + none + " E with no core");
            helper.succeed();
        });
    }

    /** A piece that ticks is visited by the device scheduler, on its own cadence. */
    private static void aPieceWorksOnTheScheduler(GameTestHelper helper) {
        helper.setBlock(CONDUIT, ModBlocks.NEURAL_CONDUIT.get());
        mount(helper, Direction.EAST);
        helper.succeedWhen(() -> {
            TestPiece piece = (TestPiece) mounted(helper).piece(Direction.EAST);
            helper.assertTrue(piece != null && piece.visits >= 3, "the piece was visited fewer than 3 times");
        });
    }
}
