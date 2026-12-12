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
                test("an_output_draws_what_its_filter_names", TransportGameTests::anOutputDrawsWhatItsFilterNames),
                test("an_output_with_no_filter_does_nothing", TransportGameTests::anOutputWithNoFilterDoesNothing),
                test("a_filter_sorts_between_storages", TransportGameTests::aFilterSortsBetweenStorages),
                test("an_item_no_storage_accepts_stays_in_its_source", TransportGameTests::anItemNoStorageAcceptsStaysInItsSource),
                test("a_side_that_takes_no_item_is_respected", TransportGameTests::aSideThatTakesNoItemIsRespected),
                test("a_network_with_no_energy_moves_nothing", TransportGameTests::aNetworkWithNoEnergyMovesNothing),
                test("the_cores_tier_sets_the_rate", TransportGameTests::theCoresTierSetsTheRate),
                test("a_double_chest_is_counted_once", TransportGameTests::aDoubleChestIsCountedOnce),
                test("a_transceiver_switched_off_moves_nothing", TransportGameTests::aTransceiverSwitchedOffMovesNothing));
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

    private static TransceiverPiece transceiver(GameTestHelper helper, BlockPos pos, Direction face, boolean output,
            Item... filter) {
        TransceiverPiece piece = mount(helper, pos, face, ModItems.QUANTUM_TRANSCEIVER.get(), TransceiverPiece.class);
        PieceContext context = conduit(helper, pos).context(face);
        for (int line = 0; line < filter.length; line++) {
            piece.filter().setModel(line, new ItemStack(filter[line]));
        }
        piece.setOutput(output, context);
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

    /** A piece's place on a conduit, with the energy the test decides the network gives. */
    private record TestContext(Level level, BlockPos pos, Direction face, int energy) implements PieceContext {

        @Override
        public Network network() {
            return NetworkManager.networkAt(level, pos);
        }

        @Override
        public int drawEnergy(int amount) {
            return Math.min(amount, energy);
        }

        @Override
        public void changed() {
        }

        @Override
        public void alert() {
        }
    }

    /** One visit of {@code piece} as if it sat on {@code face} of the conduit at {@code pos}. */
    private static void visit(GameTestHelper helper, TransceiverPiece piece, BlockPos pos, Direction face, int energy) {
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
        try {
            piece.tick(new TestContext(level, absolute, face, energy), handle);
        } finally {
            handle.remove();
        }
    }

    // --- The rules ---

    /** An input empties a chest into the network's storage: the chest a Storage Indexer gave it. */
    private static void chestToChestThroughTheStorage(GameTestHelper helper) {
        buildNetwork(helper);
        chest(helper, FIRST.above(), Items.COBBLESTONE, 16);
        chest(helper, SECOND.below(), Items.AIR, 0);
        indexer(helper, SECOND, Direction.DOWN);
        TransceiverPiece input = transceiver(helper, FIRST, Direction.UP, false);
        helper.succeedWhen(() -> {
            helper.assertTrue(held(helper, SECOND.below(), Items.COBBLESTONE) == 16,
                    "the storage holds " + held(helper, SECOND.below(), Items.COBBLESTONE) + " cobblestone, not 16");
            helper.assertTrue(held(helper, FIRST.above(), Items.COBBLESTONE) == 0, "the source still holds cobblestone");
            helper.assertTrue(input.status() != TransceiverStatus.NO_CORE, "the input says it has no network");
        });
    }

    /** An output takes from the storage what its filter names, and leaves the rest there. */
    private static void anOutputDrawsWhatItsFilterNames(GameTestHelper helper) {
        buildNetwork(helper);
        chest(helper, SECOND.below(), Items.COAL, 8);
        InventoryGameTests.inventory(helper, SECOND.below(), Direction.UP).insert(new ItemStack(Items.COBBLESTONE), 8, false);
        chest(helper, THIRD.above(), Items.AIR, 0);
        indexer(helper, SECOND, Direction.DOWN);
        transceiver(helper, THIRD, Direction.UP, true, Items.COAL);
        // After a fixed time, not as soon as the coal is there: the cobblestone would follow it.
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(held(helper, THIRD.above(), Items.COAL) == 8,
                    "the target holds " + held(helper, THIRD.above(), Items.COAL) + " coal, not 8");
            helper.assertTrue(held(helper, THIRD.above(), Items.COBBLESTONE) == 0, "cobblestone no line names was pushed");
            helper.assertTrue(held(helper, SECOND.below(), Items.COBBLESTONE) == 8, "the cobblestone left the storage");
            helper.succeed();
        });
    }

    /** With no filter an output draws nothing, and says so: a new machine is never filled from across the base. */
    private static void anOutputWithNoFilterDoesNothing(GameTestHelper helper) {
        buildNetwork(helper);
        chest(helper, SECOND.below(), Items.COAL, 8);
        chest(helper, THIRD.above(), Items.AIR, 0);
        indexer(helper, SECOND, Direction.DOWN);
        TransceiverPiece output = transceiver(helper, THIRD, Direction.UP, true);
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(held(helper, THIRD.above(), Items.COAL) == 0, "an output with no filter pushed coal");
            helper.assertTrue(output.status() == TransceiverStatus.FILTER_EMPTY, "the output says " + output.status());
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
        TransceiverPiece input = transceiver(helper, FIRST, Direction.UP, false);
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(held(helper, FIRST.above(), Items.COBBLESTONE) == 8, "the cobblestone left its source");
            helper.assertTrue(held(helper, SECOND.below(), Items.COBBLESTONE) == 0, "the iron chest took cobblestone");
            helper.assertTrue(input.status() == TransceiverStatus.NO_STORAGE, "the input says " + input.status());
            helper.succeed();
        });
    }

    /**
     * A piece reaches a block as a hopper would from its side: under a
     * furnace an output finds no slot that takes raw iron, and says the
     * block takes no more. The vanilla form of a face closed by hand.
     */
    private static void aSideThatTakesNoItemIsRespected(GameTestHelper helper) {
        buildNetwork(helper);
        chest(helper, FIRST.above(), Items.RAW_IRON, 8);
        helper.setBlock(SECOND.above(), Blocks.FURNACE);
        indexer(helper, FIRST, Direction.UP);
        TransceiverPiece output = transceiver(helper, SECOND, Direction.UP, true, Items.RAW_IRON);
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(held(helper, FIRST.above(), Items.RAW_IRON) == 8, "raw iron left the storage");
            helper.assertTrue(output.status() == TransceiverStatus.TARGET_FULL, "the output says " + output.status());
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
            TransceiverPiece input = new TransceiverPiece();
            visit(helper, input, FIRST, Direction.UP, 0);
            helper.assertTrue(held(helper, SECOND.below(), Items.COBBLESTONE) == 0, "items moved with no energy");
            helper.assertTrue(input.status() == TransceiverStatus.NO_ENERGY, "the input says " + input.status());
            visit(helper, input, FIRST, Direction.UP, 1_000_000);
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
            TransceiverPiece input = new TransceiverPiece();
            visit(helper, input, FIRST, Direction.UP, 1_000_000);
            int atTierOne = held(helper, SECOND.below(), Items.COBBLESTONE);
            helper.assertTrue(atTierOne == 8 * cadence / 20, "a visit at tier 1 moved " + atTierOne + " items");
            if (!(helper.getBlockEntity(CoreGameTests.CORE) instanceof KoiosCoreBlockEntity core)) {
                throw new IllegalStateException("no KOIOS core at " + CoreGameTests.CORE);
            }
            core.setTierAdmin(2);
            visit(helper, input, FIRST, Direction.UP, 1_000_000);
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

    /** OFF stops the flow without taking the piece off. */
    private static void aTransceiverSwitchedOffMovesNothing(GameTestHelper helper) {
        buildNetwork(helper);
        chest(helper, FIRST.above(), Items.COBBLESTONE, 8);
        chest(helper, SECOND.below(), Items.AIR, 0);
        indexer(helper, SECOND, Direction.DOWN);
        TransceiverPiece input = mount(helper, FIRST, Direction.UP, ModItems.QUANTUM_TRANSCEIVER.get(), TransceiverPiece.class);
        input.setEnabled(false, conduit(helper, FIRST).context(Direction.UP));
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(held(helper, SECOND.below(), Items.COBBLESTONE) == 0, "a piece switched off moved items");
            helper.assertTrue(input.status() == TransceiverStatus.OFF, "the piece says " + input.status());
            helper.succeed();
        });
    }
}
