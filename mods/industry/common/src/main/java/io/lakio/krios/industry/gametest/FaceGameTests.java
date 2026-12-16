package io.lakio.krios.industry.gametest;

import java.util.List;
import java.util.function.Consumer;

import io.lakio.krios.core.gametest.CoreGameTests;
import io.lakio.krios.core.network.FaceConfig;
import io.lakio.krios.core.network.Flow;
import io.lakio.krios.industry.machine.forge.PlasmaForgeBlockEntity;
import io.lakio.krios.industry.machine.grinder.FractalGrinderBlockEntity;
import io.lakio.krios.industry.machine.zone.ZoneMachineBlockEntity;
import io.lakio.krios.industry.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

/**
 * A machine's face set by hand is its whole contract, on every side: the
 * user's setup of 2026-12-17, fed from below and emptied by a side.
 */
final class FaceGameTests {

    private static final String BATCH = "krios_industry_faces";
    private static final BlockPos MACHINE = new BlockPos(2, 2, 2);
    private static final short IN = FaceConfig.flowBits(Flow.ITEM, false);
    private static final short OUT = FaceConfig.flowBits(Flow.ITEM, true);

    private FaceGameTests() {
    }

    static List<TestFunction> tests() {
        return List.of(
                test("a_forge_is_fed_from_below_and_emptied_by_a_side", FaceGameTests::forge),
                test("a_grinder_is_fed_from_below_and_emptied_by_a_side", FaceGameTests::grinder),
                test("a_zone_machine_is_fed_from_below_and_emptied_by_a_side", FaceGameTests::zoneMachine),
                test("a_chest_below_feeds_a_machine_through_a_bottom_set_to_input", FaceGameTests::chestBelow),
                test("a_chest_below_keeps_what_a_bottom_set_to_both_gave_it", FaceGameTests::chestBelowKeeps));
    }

    private static TestFunction test(String name, Consumer<GameTestHelper> body) {
        return new TestFunction(BATCH, name, CoreGameTests.ARENA, 200, 0L, true, body);
    }

    private static void forge(GameTestHelper helper) {
        helper.setBlock(MACHINE, ModBlocks.PLASMA_FORGE.get());
        PlasmaForgeBlockEntity forge = helper.getBlockEntity(MACHINE);
        fedFromBelowEmptiedByASide(helper, forge, forge.faceConfig(), Items.COBBLESTONE.getDefaultInstance(),
                PlasmaForgeBlockEntity.OUTPUT_FIRST);
    }

    private static void grinder(GameTestHelper helper) {
        helper.setBlock(MACHINE, ModBlocks.FRACTAL_GRINDER.get());
        FractalGrinderBlockEntity grinder = helper.getBlockEntity(MACHINE);
        fedFromBelowEmptiedByASide(helper, grinder, grinder.faceConfig(), Items.COBBLESTONE.getDefaultInstance(),
                FractalGrinderBlockEntity.OUTPUT_FIRST);
    }

    private static void zoneMachine(GameTestHelper helper) {
        helper.setBlock(MACHINE, ModBlocks.CHRONO_FARMER.get());
        ZoneMachineBlockEntity farmer = helper.getBlockEntity(MACHINE);
        int firstOutput = farmer.getContainerSize() - ZoneMachineBlockEntity.MODULE_SLOT_COUNT
                - ZoneMachineBlockEntity.BUFFER_SLOTS;
        fedFromBelowEmptiedByASide(helper, farmer, farmer.faceConfig(), Items.WHEAT_SEEDS.getDefaultInstance(), firstOutput);
    }

    /** Asked as a hopper asks: the slots of the face, then what goes through it. */
    private static void fedFromBelowEmptiedByASide(GameTestHelper helper, WorldlyContainer machine, FaceConfig faces,
            ItemStack input, int outputSlot) {
        ItemStack product = new ItemStack(Items.STICK);
        machine.setItem(outputSlot, product);
        helper.assertTrue(!takesOut(machine, outputSlot, product, Direction.WEST), "a side left alone gave an output");
        helper.assertTrue(HopperBlockEntity.addItem(null, machine, input.copy(), Direction.DOWN).getCount() == 1,
                "a bottom left alone took an input");

        faces.enterManual(Direction.DOWN, IN);
        faces.enterManual(Direction.WEST, OUT);
        helper.assertTrue(takesOut(machine, outputSlot, product, Direction.WEST), "a side set to output gives no output");
        helper.assertTrue(!takesOut(machine, outputSlot, product, Direction.DOWN), "a bottom set to input gave an output");
        helper.assertTrue(HopperBlockEntity.addItem(null, machine, input.copy(), Direction.WEST).getCount() == 1,
                "a side set to output took an input");
        helper.assertTrue(HopperBlockEntity.addItem(null, machine, input.copy(), Direction.DOWN).isEmpty(),
                "a bottom set to input takes no input");
        helper.succeed();
    }

    private static boolean takesOut(WorldlyContainer machine, int slot, ItemStack stack, Direction face) {
        for (int shown : machine.getSlotsForFace(face)) {
            if (shown == slot) {
                return machine.canTakeItemThroughFace(slot, stack, face);
            }
        }
        return false;
    }

    /** The machine's own pull, with no hopper and no piece: the chest it touches with a face set to input. */
    private static void chestBelow(GameTestHelper helper) {
        helper.setBlock(MACHINE.below(), Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(MACHINE.below());
        chest.setItem(0, new ItemStack(Items.COBBLESTONE, 8));
        helper.setBlock(MACHINE, ModBlocks.PLASMA_FORGE.get());
        PlasmaForgeBlockEntity forge = helper.getBlockEntity(MACHINE);
        // Face button: face * 16 + sub, sub 10 = the "in" preset.
        forge.handleFaceButton(Direction.DOWN.get3DDataValue() * 16 + 10);
        helper.succeedWhen(() -> helper.assertTrue(
                forge.getItem(PlasmaForgeBlockEntity.INPUT_FIRST).is(Items.COBBLESTONE), "nothing came from the chest below"));
    }

    /** One click on Manual opens a face both ways: the gravel given to the chest below is not drawn back to be ground to sand. */
    private static void chestBelowKeeps(GameTestHelper helper) {
        helper.setBlock(MACHINE.below(), Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(MACHINE.below());
        helper.setBlock(MACHINE, ModBlocks.FRACTAL_GRINDER.get());
        FractalGrinderBlockEntity grinder = helper.getBlockEntity(MACHINE);
        // Face button: face * 16 + sub, sub 15 = Manual, seeded with both directions.
        grinder.handleFaceButton(Direction.DOWN.get3DDataValue() * 16 + 15);
        grinder.setItem(FractalGrinderBlockEntity.OUTPUT_FIRST, new ItemStack(Items.GRAVEL, 4));
        grinder.handleFaceButton(Direction.UP.get3DDataValue() * 16 + 15);
        helper.runAtTickTime(150, () -> {
            helper.assertTrue(chest.getItem(0).is(Items.GRAVEL) && chest.getItem(0).getCount() == 4,
                    "the chest below holds " + chest.getItem(0) + ", not the 4 gravel");
            helper.assertTrue(grinder.getItem(FractalGrinderBlockEntity.INPUT_FIRST).isEmpty(),
                    "the grinder drew back " + grinder.getItem(FractalGrinderBlockEntity.INPUT_FIRST));
            helper.succeed();
        });
    }
}
