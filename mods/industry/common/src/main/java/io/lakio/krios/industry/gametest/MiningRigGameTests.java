package io.lakio.krios.industry.gametest;

import java.util.List;

import io.lakio.krios.core.gametest.CoreGameTests;
import io.lakio.krios.industry.machine.rig.MiningZone;
import io.lakio.krios.industry.machine.rig.QuantumMiningRigBlockEntity;
import io.lakio.krios.industry.machine.reactor.ThermalReactorBlockEntity;
import io.lakio.krios.industry.machine.zone.ZoneMachineBlockEntity;
import io.lakio.krios.industry.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * The Quantum Mining Rig's rules (ADR-040), one per test. The Rig sits off
 * the network beside a burning Thermal Reactor, and its zone is a small box
 * inside the arena (the default one reaches the bottom of the world).
 */
public final class MiningRigGameTests {

    private static final String BATCH = "krios_industry";
    private static final BlockPos RIG = new BlockPos(1, 2, 1);
    private static final BlockPos REACTOR = new BlockPos(0, 2, 1);
    /** The zone's lower corner; tests use a box up to 2 x 2 x 2 from here. */
    private static final BlockPos ZONE = new BlockPos(4, 1, 4);

    static List<TestFunction> tests() {
        return List.of(
                new TestFunction(BATCH, "mining_rig_waits_for_the_order", CoreGameTests.ARENA, 300, 0L, true,
                        MiningRigGameTests::waitsForTheOrder),
                new TestFunction(BATCH, "mining_rig_digs_its_zone_into_the_buffer", CoreGameTests.ARENA, 300, 0L,
                        true, MiningRigGameTests::digsItsZoneIntoTheBuffer),
                new TestFunction(BATCH, "mining_rig_never_mines_protected_blocks", CoreGameTests.ARENA, 300, 0L,
                        true, MiningRigGameTests::neverMinesProtectedBlocks),
                new TestFunction(BATCH, "mining_rig_catches_a_chest_content", CoreGameTests.ARENA, 300, 0L, true,
                        MiningRigGameTests::catchesAChestContent),
                new TestFunction(BATCH, "mining_rig_removes_fluids_only_on_the_option", CoreGameTests.ARENA, 400,
                        0L, true, MiningRigGameTests::removesFluidsOnlyOnTheOption),
                new TestFunction(BATCH, "mining_rig_sweeps_again_from_the_top_after_a_pause", CoreGameTests.ARENA,
                        400, 0L, true, MiningRigGameTests::sweepsAgainFromTheTopAfterAPause),
                new TestFunction(BATCH, "mining_rig_passes_empty_sections_and_mines_below", CoreGameTests.ARENA,
                        300, 0L, true, MiningRigGameTests::passesEmptySectionsAndMinesBelow));
    }

    /**
     * Every start sweeps again from the top: a block put back in a layer
     * already dug, while the Rig was paused, is mined after the restart.
     */
    private static void sweepsAgainFromTheTopAfterAPause(GameTestHelper helper) {
        BlockPos top = ZONE.above(3);
        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 2; x++) {
                for (int z = 0; z < 2; z++) {
                    helper.setBlock(ZONE.offset(x, y, z), Blocks.STONE);
                }
            }
        }
        QuantumMiningRigBlockEntity rig = placeRig(helper, ZONE, ZONE.offset(1, 3, 1));
        start(rig);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    for (int x = 0; x < 2; x++) {
                        for (int z = 0; z < 2; z++) {
                            helper.assertBlockPresent(Blocks.AIR, top.offset(x, 0, z));
                        }
                    }
                    helper.assertTrue(rig.isRunning(), "the Rig finished before the pause");
                })
                .thenExecute(() -> {
                    start(rig); // pause
                    helper.assertTrue(!rig.isRunning(), "the Rig did not pause");
                    helper.setBlock(top, Blocks.STONE);
                    start(rig);
                })
                .thenWaitUntil(() -> helper.assertTrue(rig.isDone(), "the Rig is not done"))
                .thenExecute(() -> {
                    helper.assertBlockPresent(Blocks.AIR, top);
                    helper.assertValueEqual(buffered(rig, Items.COBBLESTONE), 17, "cobblestone in the buffer");
                })
                .thenSucceed();
    }

    /**
     * A chunk section of air is passed in one read; the blocks of the
     * section below are still mined.
     */
    private static void passesEmptySectionsAndMinesBelow(GameTestHelper helper) {
        for (int x = 0; x < 2; x++) {
            for (int z = 0; z < 2; z++) {
                helper.setBlock(ZONE.offset(x, 0, z), Blocks.STONE);
            }
        }
        // Forty layers of air above the stones: at least two whole sections.
        QuantumMiningRigBlockEntity rig = placeRig(helper, ZONE, ZONE.offset(1, 40, 1));
        start(rig);
        helper.succeedWhen(() -> {
            helper.assertTrue(rig.isDone(), "the Rig is not done");
            for (int x = 0; x < 2; x++) {
                for (int z = 0; z < 2; z++) {
                    helper.assertBlockPresent(Blocks.AIR, ZONE.offset(x, 0, z));
                }
            }
            helper.assertValueEqual(buffered(rig, Items.COBBLESTONE), 4, "cobblestone in the buffer");
        });
    }

    /** A Rig fed by a reactor, its zone set to the box between two relative corners. */
    private static QuantumMiningRigBlockEntity placeRig(GameTestHelper helper, BlockPos from, BlockPos to) {
        helper.setBlock(REACTOR, ModBlocks.THERMAL_REACTOR.get());
        ThermalReactorBlockEntity reactor = helper.getBlockEntity(REACTOR);
        reactor.setItem(ThermalReactorBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL_BLOCK));
        helper.setBlock(RIG, ModBlocks.QUANTUM_MINING_RIG.get());
        QuantumMiningRigBlockEntity rig = helper.getBlockEntity(RIG);
        BlockPos a = helper.absolutePos(from);
        BlockPos b = helper.absolutePos(to);
        rig.setZone(new MiningZone(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()),
                Math.min(a.getZ(), b.getZ()), Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()),
                Math.max(a.getZ(), b.getZ())));
        return rig;
    }

    private static void start(QuantumMiningRigBlockEntity rig) {
        rig.handleButton(QuantumMiningRigBlockEntity.BUTTON_START_PAUSE);
    }

    private static int buffered(QuantumMiningRigBlockEntity rig, Item item) {
        int count = 0;
        for (int slot = 0; slot < ZoneMachineBlockEntity.BUFFER_SLOTS; slot++) {
            ItemStack stack = rig.getItem(slot);
            if (stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    /** Fills the 2 x 2 x 2 zone: stone on the top layer, dirt below. */
    private static void fillZone(GameTestHelper helper) {
        for (int x = 0; x < 2; x++) {
            for (int z = 0; z < 2; z++) {
                helper.setBlock(ZONE.offset(x, 0, z), Blocks.DIRT);
                helper.setBlock(ZONE.offset(x, 1, z), Blocks.STONE);
            }
        }
    }

    /** Without the order, the Rig never mines. */
    private static void waitsForTheOrder(GameTestHelper helper) {
        fillZone(helper);
        QuantumMiningRigBlockEntity rig = placeRig(helper, ZONE, ZONE.offset(1, 1, 1));
        // Long enough for a few wakes with energy in the buffer (idle wakes come every 100 ticks).
        helper.runAfterDelay(250, () -> {
            helper.assertTrue(rig.energyStored() > 0, "the Rig got no energy: the test proves nothing");
            helper.assertBlockPresent(Blocks.STONE, ZONE.offset(0, 1, 0));
            helper.assertTrue(!rig.isRunning(), "the Rig started on its own");
            helper.succeed();
        });
    }

    /** Started, it empties its zone from the top down into its buffer, then reads done. */
    private static void digsItsZoneIntoTheBuffer(GameTestHelper helper) {
        fillZone(helper);
        QuantumMiningRigBlockEntity rig = placeRig(helper, ZONE, ZONE.offset(1, 1, 1));
        start(rig);
        helper.succeedWhen(() -> {
            helper.assertTrue(rig.isDone(), "the Rig is not done");
            for (int x = 0; x < 2; x++) {
                for (int z = 0; z < 2; z++) {
                    helper.assertBlockPresent(Blocks.AIR, ZONE.offset(x, 0, z));
                    helper.assertBlockPresent(Blocks.AIR, ZONE.offset(x, 1, z));
                }
            }
            helper.assertValueEqual(buffered(rig, Items.COBBLESTONE), 4, "cobblestone in the buffer");
            helper.assertValueEqual(buffered(rig, Items.DIRT), 4, "dirt in the buffer");
            helper.assertTrue(!rig.isRunning(), "a done Rig still runs");
        });
    }

    /**
     * Unbreakable blocks and the Krios infrastructure stay; the rest of the
     * zone goes, Krios ores included.
     */
    private static void neverMinesProtectedBlocks(GameTestHelper helper) {
        helper.setBlock(ZONE, Blocks.BEDROCK);
        helper.setBlock(ZONE.east(), io.lakio.krios.core.registry.ModBlocks.NEURAL_CONDUIT.get());
        helper.setBlock(ZONE.south(), Blocks.STONE);
        helper.setBlock(ZONE.south().east(), io.lakio.krios.core.registry.ModBlocks.NEURITE_ORE.get());
        QuantumMiningRigBlockEntity rig = placeRig(helper, ZONE, ZONE.offset(1, 0, 1));
        start(rig);
        helper.succeedWhen(() -> {
            helper.assertTrue(rig.isDone(), "the Rig is not done");
            helper.assertBlockPresent(Blocks.BEDROCK, ZONE);
            helper.assertBlockPresent(io.lakio.krios.core.registry.ModBlocks.NEURAL_CONDUIT.get(), ZONE.east());
            helper.assertBlockPresent(Blocks.AIR, ZONE.south());
            helper.assertBlockPresent(Blocks.AIR, ZONE.south().east());
        });
    }

    /** A mined chest goes to the buffer with its content; nothing is left on the ground. */
    private static void catchesAChestContent(GameTestHelper helper) {
        helper.setBlock(ZONE, Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(ZONE);
        chest.setItem(0, new ItemStack(Items.DIAMOND, 5));
        QuantumMiningRigBlockEntity rig = placeRig(helper, ZONE, ZONE);
        start(rig);
        helper.succeedWhen(() -> {
            helper.assertTrue(rig.isDone(), "the Rig is not done");
            helper.assertBlockPresent(Blocks.AIR, ZONE);
            helper.assertValueEqual(buffered(rig, Items.CHEST), 1, "chests in the buffer");
            helper.assertValueEqual(buffered(rig, Items.DIAMOND), 5, "diamonds in the buffer");
            BlockPos at = helper.absolutePos(ZONE);
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(2)).isEmpty(),
                    "items were left on the ground");
        });
    }

    /** A water source stays while the option is off, and goes once it is on. */
    private static void removesFluidsOnlyOnTheOption(GameTestHelper helper) {
        // A one-cell well: stone all around and below, open above.
        for (BlockPos around : List.of(ZONE.below(), ZONE.north(), ZONE.south(), ZONE.east(), ZONE.west())) {
            helper.setBlock(around, Blocks.STONE);
        }
        helper.setBlock(ZONE, Blocks.WATER);
        QuantumMiningRigBlockEntity rig = placeRig(helper, ZONE, ZONE);
        start(rig);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(rig.isDone(), "the first pass is not done"))
                .thenExecute(() -> {
                    helper.assertBlockPresent(Blocks.WATER, ZONE);
                    rig.handleButton(QuantumMiningRigBlockEntity.BUTTON_FLUIDS);
                    start(rig);
                })
                .thenWaitUntil(() -> helper.assertTrue(rig.isDone(), "the second pass is not done"))
                .thenExecute(() -> helper.assertBlockPresent(Blocks.AIR, ZONE))
                .thenSucceed();
    }

    private MiningRigGameTests() {
    }
}
