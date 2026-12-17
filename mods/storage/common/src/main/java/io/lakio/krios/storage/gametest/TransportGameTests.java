package io.lakio.krios.storage.gametest;

import java.util.List;
import java.util.function.Consumer;

import io.lakio.krios.core.cable.MountedConduitBlockEntity;
import io.lakio.krios.core.cable.piece.PieceContext;
import io.lakio.krios.core.gametest.CoreGameTests;
import io.lakio.krios.core.koios.KoiosCoreBlockEntity;
import io.lakio.krios.core.network.Network;
import io.lakio.krios.core.network.NetworkManager;
import io.lakio.krios.core.registry.ModBlocks;
import io.lakio.krios.core.tick.DeviceHandle;
import io.lakio.krios.core.tick.TickManager;
import io.lakio.krios.core.tick.TickingDevice;
import io.lakio.krios.storage.StorageBalance;
import io.lakio.krios.storage.inventory.ItemInventory;
import io.lakio.krios.storage.network.NetworkStorage;
import io.lakio.krios.storage.piece.IndexerPiece;
import io.lakio.krios.storage.piece.TransceiverPiece;
import io.lakio.krios.storage.piece.TransceiverStatus;
import io.lakio.krios.storage.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Transport through the network's storage (ADR-051 to ADR-053), on vanilla
 * blocks: a formed core, three conduits against its shell, and chests the
 * pieces face. The tests that count a rate or need a network with no
 * energy visit a Quantum Transceiver by hand, with a context of their own:
 * a real network always has the core's generator behind it.
 */
public class TransportGameTests {

    private static final String BATCH = "krios_storage_transport";
    /** Three conduits in a row against the shell's east side (the shell spans 1 to 3 on each axis). */
    private static final BlockPos FIRST = new BlockPos(4, 2, 2);
    private static final BlockPos SECOND = new BlockPos(5, 2, 2);
    private static final BlockPos THIRD = new BlockPos(6, 2, 2);

    @GameTestGenerator
    public List<TestFunction> tests() {
        return List.of(
                test("chest_to_chest_through_the_storage", TransportGameTests::chestToChestThroughTheStorage),
                test("an_input_draws_what_its_filter_names", TransportGameTests::anInputDrawsWhatItsFilterNames),
                test("a_new_transceiver_moves_nothing", TransportGameTests::aNewTransceiverMovesNothing),
                test("an_input_with_no_filter_does_nothing", TransportGameTests::anInputWithNoFilterDoesNothing),
                test("a_filter_sorts_between_storages", TransportGameTests::aFilterSortsBetweenStorages),
                test("an_item_no_storage_accepts_stays_in_its_source", TransportGameTests::anItemNoStorageAcceptsStaysInItsSource),
                test("a_side_that_takes_no_item_is_respected", TransportGameTests::aSideThatTakesNoItemIsRespected),
                test("a_network_with_no_energy_moves_nothing", TransportGameTests::aNetworkWithNoEnergyMovesNothing),
                test("the_cores_tier_sets_the_rate", TransportGameTests::theCoresTierSetsTheRate),
                test("a_double_chest_is_counted_once", TransportGameTests::aDoubleChestIsCountedOnce),
                test("a_transceiver_switched_off_moves_nothing", TransportGameTests::aTransceiverSwitchedOffMovesNothing),
                test("two_indexers_on_one_inventory_never_overfill_it", TransportGameTests::twoIndexersOnOneInventoryNeverOverfillIt),
                test("an_inventory_never_moves_onto_itself", TransportGameTests::anInventoryNeverMovesOntoItself),
                test("each_side_of_a_sided_block_is_listed", TransportGameTests::eachSideOfASidedBlockIsListed),
                test("the_priority_orders_storing_and_drawing", TransportGameTests::thePriorityOrdersStoringAndDrawing),
                test("a_transceiver_comes_back_from_its_saved_form", TransportGameTests::aTransceiverComesBackFromItsSavedForm));
    }

    private static TestFunction test(String name, Consumer<GameTestHelper> body) {
        return new TestFunction(BATCH, name, CoreGameTests.ARENA, 200, 0L, true, body);
    }

    // --- The scene ---

    private static void buildNetwork(GameTestHelper helper) {
        CoreGameTests.buildShell(helper);
        for (BlockPos pos : List.of(FIRST, SECOND, THIRD)) {
            helper.setBlock(pos, ModBlocks.NEURAL_CONDUIT.get());
        }
    }

    private static MountedConduitBlockEntity conduit(GameTestHelper helper, BlockPos pos) {
        if (!(helper.getBlockEntity(pos) instanceof MountedConduitBlockEntity conduit)) {
            throw new IllegalStateException("no mounted conduit at " + pos);
        }
        return conduit;
    }

    /** Sets a piece on a face of a conduit as a player would, and gives it back. */
    private static <P> P mount(GameTestHelper helper, BlockPos pos, Direction face, Item item, Class<P> kind) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        BlockPos absolute = helper.absolutePos(pos);
        Vec3 hit = Vec3.atCenterOf(absolute).add(face.getStepX() * 2 / 16.0, face.getStepY() * 2 / 16.0,
                face.getStepZ() * 2 / 16.0);
        helper.useBlock(pos, player, new BlockHitResult(hit, face, absolute, false));
        return kind.cast(conduit(helper, pos).piece(face));
    }

    private static TransceiverPiece transceiver(GameTestHelper helper, BlockPos pos, Direction face, boolean input,
            Item... filter) {
        TransceiverPiece piece = mount(helper, pos, face, ModItems.QUANTUM_TRANSCEIVER.get(), TransceiverPiece.class);
        PieceContext context = conduit(helper, pos).context(face);
        for (int line = 0; line < filter.length; line++) {
            piece.filter().setModel(line, new ItemStack(filter[line]));
        }
        piece.setInput(input, context);
        piece.filterChanged(context);
        return piece;
    }

    private static IndexerPiece indexer(GameTestHelper helper, BlockPos pos, Direction face, Item... filter) {
        IndexerPiece piece = mount(helper, pos, face, ModItems.STORAGE_INDEXER.get(), IndexerPiece.class);
        for (int line = 0; line < filter.length; line++) {
            piece.filter().setModel(line, new ItemStack(filter[line]));
        }
        return piece;
    }

    /** A chest at {@code pos}, holding {@code count} of {@code item} when there is any. */
    private static void chest(GameTestHelper helper, BlockPos pos, Item item, int count) {
        helper.setBlock(pos, Blocks.CHEST);
        if (count > 0) {
            InventoryGameTests.inventory(helper, pos, Direction.UP).insert(new ItemStack(item), count, false);
        }
    }

    private static int held(GameTestHelper helper, BlockPos pos, Item item) {
        return InventoryGameTests.count(InventoryGameTests.inventory(helper, pos, Direction.UP), item);
    }

    // --- A visit by hand ---

    /** A Quantum Transceiver set to output, on no conduit: the test visits it. */
    private static TransceiverPiece output(GameTestHelper helper) {
        TransceiverPiece piece = new TransceiverPiece();
        piece.setInput(false, new TestContext(helper.getLevel(), helper.absolutePos(FIRST), Direction.UP, 0));
        return piece;
    }

    /** A piece's place on a conduit, with the energy the test decides the network gives; it counts what it gave. */
    private static final class TestContext implements PieceContext {
        private final Level level;
        private final BlockPos pos;
        private final Direction face;
        private final int energy;
        int drawn;

        TestContext(Level level, BlockPos pos, Direction face, int energy) {
            this.level = level;
            this.pos = pos;
            this.face = face;
            this.energy = energy;
        }

        @Override
        public Level level() {
            return level;
        }

        @Override
        public BlockPos pos() {
            return pos;
        }

        @Override
        public Direction face() {
            return face;
        }

        @Override
        public Network network() {
            return NetworkManager.networkAt(level, pos);
        }

        @Override
        public int drawEnergy(int amount) {
            int given = Math.min(amount, energy);
            drawn += given;
            return given;
        }

        @Override
        public void changed() {
        }

        @Override
        public void alert() {
        }
    }

    /** One visit of {@code piece} as if it sat on {@code face} of the conduit at {@code pos}; returns the energy it drew. */
    private static int visit(GameTestHelper helper, TransceiverPiece piece, BlockPos pos, Direction face, int energy) {
        ServerLevel level = helper.getLevel();
        BlockPos absolute = helper.absolutePos(pos);
        DeviceHandle handle = TickManager.of(level).register(new TickingDevice() {
            @Override
            public void deviceTick(ServerLevel tickedLevel, long gameTime) {
            }

            @Override
            public BlockPos devicePos() {
                return absolute;
            }
        });
        TestContext context = new TestContext(level, absolute, face, energy);
        try {
            piece.tick(context, handle);
        } finally {
            handle.remove();
        }
        return context.drawn;
    }

    // --- The rules ---

    /** An output empties a chest into the network's storage: the chest a Storage Indexer gave it. */
    private static void chestToChestThroughTheStorage(GameTestHelper helper) {
        buildNetwork(helper);
        chest(helper, FIRST.above(), Items.COBBLESTONE, 16);
        chest(helper, SECOND.below(), Items.AIR, 0);
        indexer(helper, SECOND, Direction.DOWN);
        TransceiverPiece output = transceiver(helper, FIRST, Direction.UP, false);
        helper.succeedWhen(() -> {
            helper.assertTrue(held(helper, SECOND.below(), Items.COBBLESTONE) == 16,
                    "the storage holds " + held(helper, SECOND.below(), Items.COBBLESTONE) + " cobblestone, not 16");
            helper.assertTrue(held(helper, FIRST.above(), Items.COBBLESTONE) == 0, "the source still holds cobblestone");
            helper.assertTrue(output.status() != TransceiverStatus.NO_CORE, "the output says it has no network");
        });
    }

    /** An input takes from the storage what its filter names, and leaves the rest there. */
    private static void anInputDrawsWhatItsFilterNames(GameTestHelper helper) {
        buildNetwork(helper);
        chest(helper, SECOND.below(), Items.COAL, 8);
        InventoryGameTests.inventory(helper, SECOND.below(), Direction.UP).insert(new ItemStack(Items.COBBLESTONE), 8, false);
        chest(helper, THIRD.above(), Items.AIR, 0);
        indexer(helper, SECOND, Direction.DOWN);
        transceiver(helper, THIRD, Direction.UP, true, Items.COAL);
        // After a fixed time, not as soon as the coal is there: the cobblestone would follow it.
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(held(helper, THIRD.above(), Items.COAL) == 8,
                    "the target holds " + held(helper, THIRD.above(), Items.COAL) + " coal, not 8");
            helper.assertTrue(held(helper, THIRD.above(), Items.COBBLESTONE) == 0, "cobblestone no line names was pushed");
            helper.assertTrue(held(helper, SECOND.below(), Items.COBBLESTONE) == 8, "the cobblestone left the storage");
            helper.succeed();
        });
    }

    /** Set on a block, a new piece moves nothing until the player sets it: it must not empty a machine at once. */
    private static void aNewTransceiverMovesNothing(GameTestHelper helper) {
        buildNetwork(helper);
        chest(helper, FIRST.above(), Items.COBBLESTONE, 8);
        chest(helper, SECOND.below(), Items.AIR, 0);
        indexer(helper, SECOND, Direction.DOWN);
        TransceiverPiece piece = mount(helper, FIRST, Direction.UP, ModItems.QUANTUM_TRANSCEIVER.get(), TransceiverPiece.class);
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(held(helper, FIRST.above(), Items.COBBLESTONE) == 8, "a new piece emptied its chest");
            helper.assertTrue(piece.status() == TransceiverStatus.FILTER_EMPTY, "a new piece says " + piece.status());
            helper.succeed();
        });
    }

    /** With no filter an input draws nothing, and says so: a new machine is never filled from across the base. */
    private static void anInputWithNoFilterDoesNothing(GameTestHelper helper) {
        buildNetwork(helper);
        chest(helper, SECOND.below(), Items.COAL, 8);
        chest(helper, THIRD.above(), Items.AIR, 0);
        indexer(helper, SECOND, Direction.DOWN);
        TransceiverPiece input = transceiver(helper, THIRD, Direction.UP, true);
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(held(helper, THIRD.above(), Items.COAL) == 0, "an input with no filter pushed coal");
            helper.assertTrue(input.status() == TransceiverStatus.FILTER_EMPTY, "the input says " + input.status());
            helper.succeed();
        });
    }

    /** The dedicated chest takes what its filter names, the chest with no filter takes the rest. */
    private static void aFilterSortsBetweenStorages(GameTestHelper helper) {
        buildNetwork(helper);
        chest(helper, FIRST.above(), Items.IRON_INGOT, 8);
        InventoryGameTests.inventory(helper, FIRST.above(), Direction.UP).insert(new ItemStack(Items.COBBLESTONE), 8, false);
        chest(helper, SECOND.below(), Items.AIR, 0);
        chest(helper, THIRD.below(), Items.AIR, 0);
        indexer(helper, SECOND, Direction.DOWN, Items.IRON_INGOT);
        indexer(helper, THIRD, Direction.DOWN);
        transceiver(helper, FIRST, Direction.UP, false);
        helper.succeedWhen(() -> {
            helper.assertTrue(held(helper, SECOND.below(), Items.IRON_INGOT) == 8, "the dedicated chest lacks iron");
            helper.assertTrue(held(helper, THIRD.below(), Items.COBBLESTONE) == 8, "the catch-all lacks cobblestone");
            helper.assertTrue(held(helper, SECOND.below(), Items.COBBLESTONE) == 0, "cobblestone went to the iron chest");
            helper.assertTrue(held(helper, THIRD.below(), Items.IRON_INGOT) == 0, "iron went to the catch-all");
        });
    }

    /** Storages that all have a filter leave an item none of them names in its source. */
    private static void anItemNoStorageAcceptsStaysInItsSource(GameTestHelper helper) {
        buildNetwork(helper);
        chest(helper, FIRST.above(), Items.COBBLESTONE, 8);
        chest(helper, SECOND.below(), Items.AIR, 0);
        indexer(helper, SECOND, Direction.DOWN, Items.IRON_INGOT);
        TransceiverPiece output = transceiver(helper, FIRST, Direction.UP, false);
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(held(helper, FIRST.above(), Items.COBBLESTONE) == 8, "the cobblestone left its source");
            helper.assertTrue(held(helper, SECOND.below(), Items.COBBLESTONE) == 0, "the iron chest took cobblestone");
            helper.assertTrue(output.status() == TransceiverStatus.NO_STORAGE, "the output says " + output.status());
            helper.succeed();
        });
    }

    /**
     * A piece reaches a block as a hopper would from its side: under a
     * furnace an input finds no slot that takes raw iron, and says that
     * this side does not take it.
     */
    private static void aSideThatTakesNoItemIsRespected(GameTestHelper helper) {
        buildNetwork(helper);
        chest(helper, FIRST.above(), Items.RAW_IRON, 8);
        helper.setBlock(SECOND.above(), Blocks.FURNACE);
        indexer(helper, FIRST, Direction.UP);
        TransceiverPiece input = transceiver(helper, SECOND, Direction.UP, true, Items.RAW_IRON);
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(held(helper, FIRST.above(), Items.RAW_IRON) == 8, "raw iron left the storage");
            helper.assertTrue(input.status() == TransceiverStatus.TARGET_FULL, "the input says " + input.status());
            helper.succeed();
        });
    }

    /** With no energy nothing moves and the piece says the network is dry; with energy the same visit moves. */
    private static void aNetworkWithNoEnergyMovesNothing(GameTestHelper helper) {
        buildNetwork(helper);
        chest(helper, FIRST.above(), Items.COBBLESTONE, 16);
        chest(helper, SECOND.below(), Items.AIR, 0);
        indexer(helper, SECOND, Direction.DOWN);
        helper.runAfterDelay(2, () -> {
            TransceiverPiece output = output(helper);
            visit(helper, output, FIRST, Direction.UP, 0);
            helper.assertTrue(held(helper, SECOND.below(), Items.COBBLESTONE) == 0, "items moved with no energy");
            helper.assertTrue(output.status() == TransceiverStatus.NO_ENERGY, "the output says " + output.status());
            visit(helper, output, FIRST, Direction.UP, 1_000_000);
            helper.assertTrue(held(helper, SECOND.below(), Items.COBBLESTONE) > 0, "nothing moved with energy either");
            helper.succeed();
        });
    }

    /** One visit moves what the core's tier gives: 8 items a second at tier 1, 64 at tier 2. */
    private static void theCoresTierSetsTheRate(GameTestHelper helper) {
        buildNetwork(helper);
        chest(helper, FIRST.above(), Items.COBBLESTONE, 64);
        chest(helper, SECOND.below(), Items.AIR, 0);
        indexer(helper, SECOND, Direction.DOWN);
        helper.runAfterDelay(2, () -> {
            int cadence = StorageBalance.TRANSCEIVER_CADENCE_TICKS;
            TransceiverPiece output = output(helper);
            int drawn = visit(helper, output, FIRST, Direction.UP, 1_000_000);
            int atTierOne = held(helper, SECOND.below(), Items.COBBLESTONE);
            helper.assertTrue(atTierOne == 8 * cadence / 20, "a visit at tier 1 moved " + atTierOne + " items");
            helper.assertTrue(drawn == atTierOne * StorageBalance.ENERGY_PER_ITEM,
                    "moving " + atTierOne + " items drew " + drawn + " E");
            if (!(helper.getBlockEntity(CoreGameTests.CORE) instanceof KoiosCoreBlockEntity core)) {
                throw new IllegalStateException("no KOIOS core at " + CoreGameTests.CORE);
            }
            core.setTierAdmin(2);
            visit(helper, output, FIRST, Direction.UP, 1_000_000);
            int atTierTwo = held(helper, SECOND.below(), Items.COBBLESTONE) - atTierOne;
            helper.assertTrue(atTierTwo == 64 * cadence / 20, "a visit at tier 2 moved " + atTierTwo + " items");
            helper.succeed();
        });
    }

    /** Two Storage Indexers on the two halves of a double chest give one storage: its content is listed once. */
    private static void aDoubleChestIsCountedOnce(GameTestHelper helper) {
        buildNetwork(helper);
        helper.setBlock(SECOND.below(), Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.NORTH).setValue(ChestBlock.TYPE, ChestType.LEFT));
        helper.setBlock(THIRD.below(), Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.NORTH).setValue(ChestBlock.TYPE, ChestType.RIGHT));
        InventoryGameTests.inventory(helper, SECOND.below(), Direction.UP).insert(new ItemStack(Items.REDSTONE), 100, false);
        indexer(helper, SECOND, Direction.DOWN);
        indexer(helper, THIRD, Direction.DOWN);
        helper.runAfterDelay(2, () -> {
            Network network = NetworkManager.networkAt(helper.getLevel(), helper.absolutePos(SECOND));
            helper.assertTrue(network != null && network.isValid(), "the conduits are on no valid network");
            int listed = 0;
            for (ItemStack stack : NetworkStorage.of(network).contents()) {
                listed += stack.is(Items.REDSTONE) ? stack.getCount() : 0;
            }
            helper.assertTrue(listed == 100, "the storage lists " + listed + " redstone, not 100");
            helper.succeed();
        });
    }

    /**
     * A double chest with a Storage Indexer on each half has its free places
     * once: an output never draws more than fit, even from a source that takes
     * nothing back (a furnace's result, from below), so nothing falls.
     */
    private static void twoIndexersOnOneInventoryNeverOverfillIt(GameTestHelper helper) {
        buildNetwork(helper);
        helper.setBlock(FIRST.above(), Blocks.FURNACE);
        if (!(helper.getBlockEntity(FIRST.above()) instanceof AbstractFurnaceBlockEntity furnace)) {
            throw new IllegalStateException("no furnace above " + FIRST);
        }
        furnace.setItem(2, new ItemStack(Items.IRON_INGOT, 20));
        helper.setBlock(SECOND.below(), Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.NORTH).setValue(ChestBlock.TYPE, ChestType.LEFT));
        helper.setBlock(THIRD.below(), Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.NORTH).setValue(ChestBlock.TYPE, ChestType.RIGHT));
        int full = 54 * 64;
        InventoryGameTests.inventory(helper, SECOND.below(), Direction.UP).insert(new ItemStack(Items.IRON_INGOT), full - 2, false);
        indexer(helper, SECOND, Direction.DOWN);
        indexer(helper, THIRD, Direction.DOWN);
        helper.runAfterDelay(2, () -> {
            visit(helper, output(helper), FIRST, Direction.UP, 1_000_000);
            helper.assertTrue(held(helper, SECOND.below(), Items.IRON_INGOT) == full, "the double chest is not full");
            helper.assertTrue(furnace.getItem(2).getCount() == 18, "the furnace holds " + furnace.getItem(2).getCount() + " ingots, not 18");
            helper.assertItemEntityNotPresent(Items.IRON_INGOT, FIRST, 4.0);
            helper.succeed();
        });
    }

    /** An output on a chest that is itself the network's only storage has nowhere to move to, and pays nothing. */
    private static void anInventoryNeverMovesOntoItself(GameTestHelper helper) {
        buildNetwork(helper);
        chest(helper, FIRST.above(), Items.COBBLESTONE, 16);
        indexer(helper, FIRST, Direction.UP);
        helper.runAfterDelay(2, () -> {
            TransceiverPiece output = output(helper);
            int drawn = visit(helper, output, FIRST, Direction.UP, 1_000_000);
            helper.assertTrue(drawn == 0, "moving a chest onto itself drew " + drawn + " E");
            helper.assertTrue(output.status() == TransceiverStatus.NO_STORAGE, "the output says " + output.status());
            helper.assertTrue(held(helper, FIRST.above(), Items.COBBLESTONE) == 16, "the chest lost items");
            helper.succeed();
        });
    }

    /** A furnace given from below and from above shows the storage its result and its input: both sides are listed. */
    private static void eachSideOfASidedBlockIsListed(GameTestHelper helper) {
        buildNetwork(helper);
        BlockPos furnacePos = SECOND.above();
        helper.setBlock(furnacePos, Blocks.FURNACE);
        if (!(helper.getBlockEntity(furnacePos) instanceof AbstractFurnaceBlockEntity furnace)) {
            throw new IllegalStateException("no furnace at " + furnacePos);
        }
        furnace.setItem(0, new ItemStack(Items.RAW_COPPER, 3));
        furnace.setItem(2, new ItemStack(Items.IRON_INGOT, 5));
        // A conduit over the furnace, joined to the row by two more.
        for (BlockPos pos : List.of(FIRST.above(), FIRST.above(2), furnacePos.above())) {
            helper.setBlock(pos, ModBlocks.NEURAL_CONDUIT.get());
        }
        indexer(helper, SECOND, Direction.UP);
        indexer(helper, furnacePos.above(), Direction.DOWN);
        helper.runAfterDelay(2, () -> {
            Network network = NetworkManager.networkAt(helper.getLevel(), helper.absolutePos(SECOND));
            helper.assertTrue(network != null && network.isValid(), "the conduits are on no valid network");
            boolean input = false;
            boolean result = false;
            for (ItemStack stack : NetworkStorage.of(network).contents()) {
                input |= stack.is(Items.RAW_COPPER);
                result |= stack.is(Items.IRON_INGOT);
            }
            helper.assertTrue(input, "the furnace's input, seen from above, is not listed");
            helper.assertTrue(result, "the furnace's result, seen from below, is not listed");
            helper.succeed();
        });
    }

    /** Between two storages with no filter the higher priority is stored in first and drawn from last. */
    private static void thePriorityOrdersStoringAndDrawing(GameTestHelper helper) {
        buildNetwork(helper);
        chest(helper, FIRST.above(), Items.COBBLESTONE, 4);
        chest(helper, SECOND.below(), Items.COAL, 8);
        chest(helper, THIRD.below(), Items.COAL, 8);
        IndexerPiece preferred = indexer(helper, SECOND, Direction.DOWN);
        indexer(helper, THIRD, Direction.DOWN);
        preferred.addPriority(5, conduit(helper, SECOND).context(Direction.DOWN));
        helper.runAfterDelay(2, () -> {
            visit(helper, output(helper), FIRST, Direction.UP, 1_000_000);
            helper.assertTrue(held(helper, SECOND.below(), Items.COBBLESTONE) == 4, "the cobblestone is not in the preferred chest");
            TransceiverPiece input = new TransceiverPiece();
            input.filter().setModel(0, new ItemStack(Items.COAL));
            input.setInput(true, new TestContext(helper.getLevel(), helper.absolutePos(FIRST), Direction.UP, 0));
            visit(helper, input, FIRST, Direction.UP, 1_000_000);
            helper.assertTrue(held(helper, THIRD.below(), Items.COAL) == 4, "the coal was not drawn from the lower priority first");
            helper.assertTrue(held(helper, SECOND.below(), Items.COAL) == 8, "the preferred chest was drawn from first");
            helper.succeed();
        });
    }

    /** A Quantum Transceiver's settings survive its saved form: its mode, ON/OFF, and each line with its mode. */
    private static void aTransceiverComesBackFromItsSavedForm(GameTestHelper helper) {
        PieceContext context = new TestContext(helper.getLevel(), helper.absolutePos(FIRST), Direction.UP, 0);
        TransceiverPiece saved = new TransceiverPiece();
        saved.setInput(false, context);
        saved.setEnabled(false, context);
        saved.filter().setModel(3, new ItemStack(Items.IRON_SHOVEL));
        saved.filter().toggleMode(3);
        saved.filter().toggleMode(7);
        CompoundTag tag = new CompoundTag();
        saved.save(tag, helper.getLevel().registryAccess());
        TransceiverPiece loaded = new TransceiverPiece();
        loaded.load(tag, helper.getLevel().registryAccess());
        helper.assertTrue(!loaded.input() && !loaded.enabled(), "the mode or ON/OFF was lost");
        helper.assertTrue(loaded.filter().model(3).is(Items.IRON_SHOVEL) && loaded.filter().identical(3), "line 3 was lost");
        helper.assertTrue(loaded.filter().model(7).isEmpty() && loaded.filter().identical(7), "the mode of an empty line was lost");
        helper.assertTrue(loaded.filter().model(0).isEmpty() && !loaded.filter().identical(0), "an empty line came back set");
        helper.succeed();
    }

    /** OFF stops the flow without taking the piece off. */
    private static void aTransceiverSwitchedOffMovesNothing(GameTestHelper helper) {
        buildNetwork(helper);
        chest(helper, FIRST.above(), Items.COBBLESTONE, 8);
        chest(helper, SECOND.below(), Items.AIR, 0);
        indexer(helper, SECOND, Direction.DOWN);
        TransceiverPiece output = mount(helper, FIRST, Direction.UP, ModItems.QUANTUM_TRANSCEIVER.get(), TransceiverPiece.class);
        output.setInput(false, conduit(helper, FIRST).context(Direction.UP));
        output.setEnabled(false, conduit(helper, FIRST).context(Direction.UP));
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(held(helper, SECOND.below(), Items.COBBLESTONE) == 0, "a piece switched off moved items");
            helper.assertTrue(output.status() == TransceiverStatus.OFF, "the piece says " + output.status());
            helper.succeed();
        });
    }
}
