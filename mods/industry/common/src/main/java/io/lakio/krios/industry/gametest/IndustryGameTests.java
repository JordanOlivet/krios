package io.lakio.krios.industry.gametest;

import java.util.List;

import io.lakio.krios.core.gametest.CoreGameTests;
import io.lakio.krios.core.koios.KoiosCoreBlockEntity;
import io.lakio.krios.core.network.Network;
import io.lakio.krios.core.network.NetworkManager;
import io.lakio.krios.core.registry.ModBlocks;
import io.lakio.krios.core.registry.ModItems;
import io.lakio.krios.industry.machine.MachineTiers;
import io.lakio.krios.industry.machine.grinder.FractalGrinderBlockEntity;
import io.lakio.krios.industry.machine.magma.MagmaReactorBlockEntity;
import io.lakio.krios.industry.machine.reactor.ThermalReactorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Industry's in-world tests (ADR-035), one rule each, in core's empty arena.
 * Same registration and runs as {@link CoreGameTests}.
 */
public class IndustryGameTests {

    private static final String BATCH = "krios_industry";

    @GameTestGenerator
    public List<TestFunction> tests() {
        List<TestFunction> tests = new java.util.ArrayList<>(machineTests());
        tests.addAll(MiningRigGameTests.tests());
        tests.addAll(MaterialGameTests.tests());
        tests.addAll(FaceGameTests.tests());
        return tests;
    }

    /**
     * Switching a grinder to balance spreads what its columns already hold
     * (user, play test 2026-12-01): a stack in the first column is split
     * across the empty ones; a column holding another item keeps it.
     */
    private static void grinderBalancesItsColumnsWhenSwitched(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, io.lakio.krios.industry.registry.ModBlocks.FRACTAL_GRINDER_TIER2.get());
        FractalGrinderBlockEntity grinder = helper.getBlockEntity(pos);
        int first = FractalGrinderBlockEntity.INPUT_FIRST;
        int toggle = io.lakio.krios.industry.machine.MachineMenu.BUTTON_TOGGLE_DISTRIBUTION;
        // Two kinds: each keeps its column.
        grinder.setItem(first, new ItemStack(Items.COBBLESTONE, 31));
        grinder.setItem(first + 1, new ItemStack(Items.RAW_IRON, 1));
        grinder.handleFaceButton(toggle);
        helper.assertValueEqual(grinder.getItem(first).getCount(), 31, "cobblestone beside the iron");
        helper.assertTrue(grinder.getItem(first + 1).is(Items.RAW_IRON) && grinder.getItem(first + 1).getCount() == 1,
                "the raw iron column kept its item");
        grinder.handleFaceButton(toggle);
        // One kind and an empty column: split across both, the first one taking the rest.
        grinder.setItem(first + 1, ItemStack.EMPTY);
        grinder.handleFaceButton(toggle);
        helper.assertTrue(grinder.getItem(first).is(Items.COBBLESTONE) && grinder.getItem(first).getCount() == 16,
                "first column: 16 cobblestone, got " + grinder.getItem(first));
        helper.assertTrue(grinder.getItem(first + 1).is(Items.COBBLESTONE) && grinder.getItem(first + 1).getCount() == 15,
                "second column: 15 cobblestone, got " + grinder.getItem(first + 1));
        helper.succeed();
    }

    private static List<TestFunction> machineTests() {
        return List.of(
                new TestFunction(BATCH, "reactor_keeps_the_bucket", CoreGameTests.ARENA, 100, 0L, true,
                        IndustryGameTests::reactorKeepsTheBucket),
                new TestFunction(BATCH, "grinder_balances_its_columns_when_switched", CoreGameTests.ARENA, 20, 0L,
                        true, IndustryGameTests::grinderBalancesItsColumnsWhenSwitched),
                new TestFunction(BATCH, "grinder_off_network_runs_at_furnace_pace", CoreGameTests.ARENA, 400, 0L, true,
                        IndustryGameTests::grinderOffNetworkRunsAtFurnacePace),
                new TestFunction(BATCH, "machine_tier_capped_by_the_core", CoreGameTests.ARENA, 200, 0L, true,
                        IndustryGameTests::machineTierCappedByTheCore),
                new TestFunction(BATCH, "grinder_doubles_raw_iron_on_a_network", CoreGameTests.ARENA, 600, 0L, true,
                        IndustryGameTests::grinderDoublesRawIronOnANetwork),
                new TestFunction(BATCH, "grinder_counts_yield_up_to_its_tier_cap", CoreGameTests.ARENA, 600, 0L, true,
                        IndustryGameTests::grinderCountsYieldUpToItsTierCap),
                new TestFunction(BATCH, "module_bay_refuses_yield_past_the_cap", CoreGameTests.ARENA, 200, 0L, true,
                        IndustryGameTests::moduleBayRefusesYieldPastTheCap),
                new TestFunction(BATCH, "zone_machine_counts_yield_up_to_its_tier_cap", CoreGameTests.ARENA, 200, 0L,
                        true, IndustryGameTests::zoneMachineCountsYieldUpToItsTierCap),
                new TestFunction(BATCH, "grinder_off_network_gives_exactly_half", CoreGameTests.ARENA, 900, 0L, true,
                        IndustryGameTests::grinderOffNetworkGivesExactlyHalf),
                new TestFunction(BATCH, "plasma_forge_smelts_one_for_one", CoreGameTests.ARENA, 600, 0L, true,
                        IndustryGameTests::plasmaForgeSmeltsOneForOne),
                new TestFunction(BATCH, "magma_reactor_pours_a_bucket", CoreGameTests.ARENA, 100, 0L, true,
                        IndustryGameTests::magmaReactorPoursABucket),
                new TestFunction(BATCH, "magma_reactor_gets_640_energy_per_millibucket", CoreGameTests.ARENA, 400,
                        0L, true, IndustryGameTests::magmaReactorGets640EnergyPerMillibucket),
                new TestFunction(BATCH, "magma_reactor_drains_cauldrons_on_fluid_in_faces_only", CoreGameTests.ARENA,
                        200, 0L, true, IndustryGameTests::magmaReactorDrainsCauldronsOnFluidInFacesOnly),
                new TestFunction(BATCH, "magma_reactor_counts_energy_up_to_its_tier_cap", CoreGameTests.ARENA, 200,
                        0L, true, IndustryGameTests::magmaReactorCountsEnergyUpToItsTierCap),
                new TestFunction(BATCH, "magma_reactor_pipes_follow_the_face_contract", CoreGameTests.ARENA, 100,
                        0L, true, IndustryGameTests::magmaReactorPipesFollowTheFaceContract),
                new TestFunction(BATCH, "grinder_pulls_from_a_paused_magma_reactor", CoreGameTests.ARENA, 400,
                        0L, true, IndustryGameTests::grinderPullsFromAPausedMagmaReactor));
    }

    /**
     * Off the network a machine pulls from the generator it touches: a Magma
     * Reactor with a full buffer and no lava never pushes, the grinder beside
     * it still grinds.
     */
    private static void grinderPullsFromAPausedMagmaReactor(GameTestHelper helper) {
        MagmaReactorBlockEntity reactor = placeMagmaReactor(helper, new BlockPos(1, 1, 1));
        reactor.getEnergy().insert(reactor.getEnergy().getCapacity());
        BlockPos grinderPos = new BlockPos(2, 1, 1);
        helper.setBlock(grinderPos, io.lakio.krios.industry.registry.ModBlocks.FRACTAL_GRINDER.get());
        FractalGrinderBlockEntity grinder = helper.getBlockEntity(grinderPos);
        grinder.setItem(FractalGrinderBlockEntity.INPUT_FIRST, new ItemStack(Items.COBBLESTONE));
        helper.succeedWhen(() -> helper.assertTrue(
                grinder.getItem(FractalGrinderBlockEntity.OUTPUT_FIRST).is(Items.GRAVEL), "no gravel yet"));
    }

    // --- The Magma Reactor (design 2026-11-27, ADR-039) ---

    private static MagmaReactorBlockEntity placeMagmaReactor(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, io.lakio.krios.industry.registry.ModBlocks.MAGMA_REACTOR.get());
        return helper.getBlockEntity(pos);
    }

    /** A lava bucket pours into the tank and its empty bucket goes to the output slot. */
    private static void magmaReactorPoursABucket(GameTestHelper helper) {
        MagmaReactorBlockEntity reactor = placeMagmaReactor(helper, new BlockPos(1, 1, 1));
        reactor.setItem(MagmaReactorBlockEntity.BUCKET_IN_SLOT, new ItemStack(Items.LAVA_BUCKET));
        helper.succeedWhen(() -> {
            helper.assertTrue(reactor.getItem(MagmaReactorBlockEntity.BUCKET_IN_SLOT).isEmpty(),
                    "the lava bucket is still in the input");
            ItemStack out = reactor.getItem(MagmaReactorBlockEntity.BUCKET_OUT_SLOT);
            helper.assertTrue(out.is(Items.BUCKET) && out.getCount() == 1, "the output slot holds " + out);
            // The burner draws one cycle as soon as it lights.
            helper.assertValueEqual(reactor.getLavaTank().getStored(),
                    io.lakio.krios.industry.machine.magma.LavaTank.BUCKET
                            - MagmaReactorBlockEntity.BURN_CYCLE_MB, "lava in the tank");
            helper.assertTrue(reactor.energyStored() > 0, "the lava gave no energy");
        });
    }

    /** Ten millibuckets burn into exactly 6,400 E off the network: twice the Thermal Reactor's 320 E/mB. */
    private static void magmaReactorGets640EnergyPerMillibucket(GameTestHelper helper) {
        MagmaReactorBlockEntity reactor = placeMagmaReactor(helper, new BlockPos(1, 1, 1));
        reactor.getLavaTank().fill(10, false);
        reactor.onLavaChanged();
        helper.succeedWhen(() -> {
            helper.assertTrue(reactor.getLavaTank().getStored() == 0, "lava left in the tank");
            helper.assertTrue(!reactor.getBlockState().getValue(
                    net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT), "still burning");
            helper.assertValueEqual(reactor.energyStored(), 10 * 640, "energy from 10 mB");
        });
    }

    /**
     * A manual FLUID-in face empties the lava cauldron it touches; a virgin
     * face leaves its cauldron full.
     */
    private static void magmaReactorDrainsCauldronsOnFluidInFacesOnly(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        MagmaReactorBlockEntity reactor = placeMagmaReactor(helper, pos);
        BlockPos fed = pos.east();
        BlockPos spared = pos.west();
        helper.setBlock(fed, net.minecraft.world.level.block.Blocks.LAVA_CAULDRON);
        helper.setBlock(spared, net.minecraft.world.level.block.Blocks.LAVA_CAULDRON);
        // Face button: face * 16 + sub, sub 10 = the "in" preset (items and lava in).
        reactor.handleFaceButton(net.minecraft.core.Direction.EAST.get3DDataValue() * 16 + 10);
        helper.runAtTickTime(120, () -> {
            helper.assertBlockPresent(net.minecraft.world.level.block.Blocks.CAULDRON, fed);
            helper.assertBlockPresent(net.minecraft.world.level.block.Blocks.LAVA_CAULDRON, spared);
            helper.assertValueEqual(reactor.getLavaTank().getStored(),
                    io.lakio.krios.industry.machine.magma.LavaTank.BUCKET
                            - MagmaReactorBlockEntity.BURN_CYCLE_MB, "lava from one cauldron");
            helper.succeed();
        });
    }

    /**
     * Energy counts one point per effective tier (ADR-039): four modules in a
     * Magma Reactor on a tier 2 core count two, and the bay refuses a third
     * point before the KOIOS gate does.
     */
    private static void magmaReactorCountsEnergyUpToItsTierCap(GameTestHelper helper) {
        placeOnNetwork(helper, io.lakio.krios.industry.registry.ModBlocks.MAGMA_REACTOR.get());
        MagmaReactorBlockEntity reactor = helper.getBlockEntity(NETWORK_MACHINE);
        int first = MagmaReactorBlockEntity.MODULE_SLOT_FIRST;
        helper.startSequence()
                .thenWaitUntil(() -> assertOnline(helper, reactor))
                .thenExecute(() -> {
                    KoiosCoreBlockEntity core = helper.getBlockEntity(CoreGameTests.CORE);
                    core.setTierAdmin(2);
                    core.setXpAdmin(io.lakio.krios.core.koios.KoiosBalance.LEVEL_XP[
                            io.lakio.krios.industry.IndustryBalance.ENERGY_UNLOCK_LEVEL]);
                    net.minecraft.world.entity.player.Player player =
                            helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
                    var menu = reactor.createMenu(0, player.getInventory(), player);
                    ItemStack energy = new ItemStack(io.lakio.krios.industry.registry.ModItems.ENERGY_MODULE.get());

                    reactor.setItem(first, energy.copy());
                    helper.assertTrue(menu.getSlot(first + 1).mayPlace(energy.copy()),
                            "a second Energy point is refused at tier 2");
                    reactor.setItem(first + 1, energy.copy());
                    helper.assertTrue(!menu.getSlot(first + 2).mayPlace(energy.copy()),
                            "a third Energy point goes in at tier 2");
                    reactor.setItem(first + 2, energy.copy());
                    reactor.setItem(first + 3, energy.copy());
                    helper.assertValueEqual(reactor.countedEnergyPoints(), 2, "Energy points a tier 2 reactor counts");
                })
                .thenSucceed();
    }

    /**
     * Other mods' pipes (ADR-039): a virgin face takes lava in and never lets
     * it out; a face set by hand to FLUID out only lets it out, and takes none.
     */
    private static void magmaReactorPipesFollowTheFaceContract(GameTestHelper helper) {
        BlockPos rel = new BlockPos(1, 1, 1);
        MagmaReactorBlockEntity reactor = placeMagmaReactor(helper, rel);
        BlockPos pos = helper.absolutePos(rel);
        var fluids = io.lakio.krios.industry.platform.IndustryServices.FLUIDS;
        net.minecraft.core.Direction virgin = net.minecraft.core.Direction.NORTH;
        net.minecraft.core.Direction out = net.minecraft.core.Direction.UP;
        reactor.faceConfig().enterManual(out,
                (short) io.lakio.krios.core.network.FaceConfig.flowBits(io.lakio.krios.core.network.Flow.FLUID, true));

        helper.assertValueEqual(fluids.insertLava(helper.getLevel(), pos, virgin, 2000), 2000,
                "lava a virgin face takes");
        helper.assertValueEqual(fluids.extractLava(helper.getLevel(), pos, virgin, 500), 0,
                "lava out of a virgin face");
        helper.assertValueEqual(fluids.insertLava(helper.getLevel(), pos, out, 1000), 0,
                "lava into a FLUID-out face");
        helper.assertValueEqual(fluids.extractLava(helper.getLevel(), pos, out, 500), 500,
                "lava out of a FLUID-out face");
        helper.succeed();
    }

    // --- The yield pass (ADR-038) ---

    private static final BlockPos NETWORK_MACHINE = new BlockPos(5, 1, 2);
    private static final BlockPos NETWORK_REACTOR = new BlockPos(6, 1, 2);

    /** A machine beside a reactor, joined by a conduit to a formed tier 1 core. */
    private static void placeOnNetwork(GameTestHelper helper, net.minecraft.world.level.block.Block machine) {
        CoreGameTests.buildShell(helper);
        helper.setBlock(new BlockPos(4, 1, 2), ModBlocks.NEURAL_CONDUIT.get());
        helper.setBlock(NETWORK_MACHINE, machine);
        helper.setBlock(NETWORK_REACTOR, io.lakio.krios.industry.registry.ModBlocks.THERMAL_REACTOR.get());
    }

    private static void assertOnline(GameTestHelper helper, net.minecraft.world.level.block.entity.BlockEntity be) {
        Network network = NetworkManager.networkOf((io.lakio.krios.core.network.NetworkNode) be);
        helper.assertTrue(network != null && network.isValid(), "the machine is on no valid network");
    }

    private static ItemStack yieldModule(boolean mk2) {
        return new ItemStack(mk2 ? io.lakio.krios.industry.registry.ModItems.YIELD_MODULE_MK2.get()
                : io.lakio.krios.industry.registry.ModItems.YIELD_MODULE.get());
    }

    /** Four Yield points in a tier 1 grinder count two: one raw iron gives three dusts, not four. */
    private static void grinderCountsYieldUpToItsTierCap(GameTestHelper helper) {
        placeOnNetwork(helper, io.lakio.krios.industry.registry.ModBlocks.FRACTAL_GRINDER.get());
        FractalGrinderBlockEntity grinder = helper.getBlockEntity(NETWORK_MACHINE);
        ThermalReactorBlockEntity reactor = helper.getBlockEntity(NETWORK_REACTOR);
        helper.startSequence()
                .thenWaitUntil(() -> assertOnline(helper, grinder))
                .thenExecute(() -> {
                    grinder.setItem(FractalGrinderBlockEntity.MODULE_SLOT_FIRST, yieldModule(true));
                    grinder.setItem(FractalGrinderBlockEntity.MODULE_SLOT_FIRST + 1, yieldModule(true));
                    reactor.setItem(ThermalReactorBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL_BLOCK));
                    grinder.setItem(FractalGrinderBlockEntity.INPUT_FIRST, new ItemStack(Items.RAW_IRON));
                })
                .thenWaitUntil(() -> helper.assertTrue(
                        grinder.getItem(FractalGrinderBlockEntity.INPUT_FIRST).isEmpty(), "the raw iron is not ground"))
                .thenExecute(() -> {
                    ItemStack out = grinder.getItem(FractalGrinderBlockEntity.OUTPUT_FIRST);
                    helper.assertTrue(out.is(ModItems.IRON_DUST.get()), "the output slot holds " + out);
                    helper.assertValueEqual(out.getCount(), 3, "iron dusts from one raw iron at the tier 1 cap");
                })
                .thenSucceed();
    }

    /**
     * The bay refuses a Yield module past the tier's cap, before the KOIOS
     * gate: at level 4 a Yield I goes in beside a Yield I, not beside a Mk II.
     */
    private static void moduleBayRefusesYieldPastTheCap(GameTestHelper helper) {
        placeOnNetwork(helper, io.lakio.krios.industry.registry.ModBlocks.FRACTAL_GRINDER.get());
        FractalGrinderBlockEntity grinder = helper.getBlockEntity(NETWORK_MACHINE);
        helper.startSequence()
                .thenWaitUntil(() -> assertOnline(helper, grinder))
                .thenExecute(() -> {
                    KoiosCoreBlockEntity core = helper.getBlockEntity(CoreGameTests.CORE);
                    core.setXpAdmin(io.lakio.krios.core.koios.KoiosBalance.LEVEL_XP[
                            io.lakio.krios.industry.IndustryBalance.YIELD_UNLOCK_LEVEL]);
                    net.minecraft.world.entity.player.Player player =
                            helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
                    var menu = grinder.createMenu(0, player.getInventory(), player);
                    var secondBaySlot = menu.getSlot(FractalGrinderBlockEntity.MODULE_SLOT_FIRST + 1);

                    grinder.setItem(FractalGrinderBlockEntity.MODULE_SLOT_FIRST, yieldModule(false));
                    helper.assertTrue(secondBaySlot.mayPlace(yieldModule(false)),
                            "a second Yield I is refused in a tier 1 bay at level 4");
                    grinder.setItem(FractalGrinderBlockEntity.MODULE_SLOT_FIRST, yieldModule(true));
                    helper.assertTrue(!secondBaySlot.mayPlace(yieldModule(false)),
                            "a Yield I goes in beside a Yield II, past the tier 1 cap");
                })
                .thenSucceed();
    }

    /** Zone machines count Yield the same way: four points in a tier 1 Harvest Pod count two. */
    private static void zoneMachineCountsYieldUpToItsTierCap(GameTestHelper helper) {
        placeOnNetwork(helper, io.lakio.krios.industry.registry.ModBlocks.HARVEST_POD.get());
        io.lakio.krios.industry.machine.zone.ZoneMachineBlockEntity pod = helper.getBlockEntity(NETWORK_MACHINE);
        int firstModule = pod.getContainerSize()
                - io.lakio.krios.industry.machine.zone.ZoneMachineBlockEntity.MODULE_SLOT_COUNT;
        helper.startSequence()
                .thenWaitUntil(() -> assertOnline(helper, pod))
                .thenExecute(() -> {
                    pod.setItem(firstModule, yieldModule(true));
                    pod.setItem(firstModule + 1, yieldModule(true));
                    helper.assertValueEqual(pod.countedYieldPoints(), 2, "Yield points a tier 1 pod counts");
                })
                .thenSucceed();
    }

    /** Off a network a grinder gives exactly half: two copper ores give seven dusts, vanilla's average. */
    private static void grinderOffNetworkGivesExactlyHalf(GameTestHelper helper) {
        BlockPos reactorPos = new BlockPos(1, 1, 1);
        BlockPos grinderPos = new BlockPos(2, 1, 1);
        helper.setBlock(reactorPos, io.lakio.krios.industry.registry.ModBlocks.THERMAL_REACTOR.get());
        helper.setBlock(grinderPos, io.lakio.krios.industry.registry.ModBlocks.FRACTAL_GRINDER.get());
        ThermalReactorBlockEntity reactor = helper.getBlockEntity(reactorPos);
        FractalGrinderBlockEntity grinder = helper.getBlockEntity(grinderPos);
        reactor.setItem(ThermalReactorBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL_BLOCK));
        grinder.setItem(FractalGrinderBlockEntity.INPUT_FIRST, new ItemStack(Items.COPPER_ORE, 2));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(
                        grinder.getItem(FractalGrinderBlockEntity.INPUT_FIRST).isEmpty(), "the ores are not ground"))
                .thenExecute(() -> {
                    ItemStack out = grinder.getItem(FractalGrinderBlockEntity.OUTPUT_FIRST);
                    helper.assertTrue(out.is(ModItems.COPPER_DUST.get()), "the output slot holds " + out);
                    helper.assertValueEqual(out.getCount(), 7, "copper dusts from two ores off the network");
                })
                .thenSucceed();
    }

    /** The forge smelts one dust into one ingot, Yield modules in its bay or not. */
    private static void plasmaForgeSmeltsOneForOne(GameTestHelper helper) {
        placeOnNetwork(helper, io.lakio.krios.industry.registry.ModBlocks.PLASMA_FORGE.get());
        io.lakio.krios.industry.machine.forge.PlasmaForgeBlockEntity forge = helper.getBlockEntity(NETWORK_MACHINE);
        ThermalReactorBlockEntity reactor = helper.getBlockEntity(NETWORK_REACTOR);
        int bay = io.lakio.krios.industry.machine.forge.PlasmaForgeBlockEntity.MODULE_SLOT_FIRST;
        int input = io.lakio.krios.industry.machine.forge.PlasmaForgeBlockEntity.INPUT_FIRST;
        int output = io.lakio.krios.industry.machine.forge.PlasmaForgeBlockEntity.OUTPUT_FIRST;
        helper.startSequence()
                .thenWaitUntil(() -> assertOnline(helper, forge))
                .thenExecute(() -> {
                    forge.setItem(bay, yieldModule(true));
                    forge.setItem(bay + 1, yieldModule(true));
                    reactor.setItem(ThermalReactorBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL_BLOCK));
                    forge.setItem(input, new ItemStack(ModItems.IRON_DUST.get(), 2));
                })
                .thenWaitUntil(() -> helper.assertTrue(forge.getItem(input).isEmpty(), "the dusts are not smelted"))
                .thenExecute(() -> {
                    ItemStack out = forge.getItem(output);
                    helper.assertTrue(out.is(Items.IRON_INGOT), "the output slot holds " + out);
                    helper.assertValueEqual(out.getCount(), 2, "iron ingots from two dusts");
                })
                .thenSucceed();
    }

    /**
     * On a network a tier 1 grinder gives the recipe's own count: one raw
     * iron becomes two Krios iron dusts.
     */
    private static void grinderDoublesRawIronOnANetwork(GameTestHelper helper) {
        CoreGameTests.buildShell(helper);
        BlockPos grinderPos = new BlockPos(5, 1, 2);
        BlockPos reactorPos = new BlockPos(6, 1, 2);
        helper.setBlock(new BlockPos(4, 1, 2), ModBlocks.NEURAL_CONDUIT.get());
        helper.setBlock(grinderPos, io.lakio.krios.industry.registry.ModBlocks.FRACTAL_GRINDER.get());
        helper.setBlock(reactorPos, io.lakio.krios.industry.registry.ModBlocks.THERMAL_REACTOR.get());
        FractalGrinderBlockEntity grinder = helper.getBlockEntity(grinderPos);
        ThermalReactorBlockEntity reactor = helper.getBlockEntity(reactorPos);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    Network network = NetworkManager.networkOf(grinder);
                    helper.assertTrue(network != null && network.isValid(), "the grinder is on no valid network");
                })
                .thenExecute(() -> {
                    reactor.setItem(ThermalReactorBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL_BLOCK));
                    grinder.setItem(FractalGrinderBlockEntity.INPUT_FIRST, new ItemStack(Items.RAW_IRON));
                })
                .thenWaitUntil(() -> {
                    ItemStack out = grinder.getItem(FractalGrinderBlockEntity.OUTPUT_FIRST);
                    helper.assertTrue(out.is(ModItems.IRON_DUST.get()), "the output slot holds " + out);
                    helper.assertValueEqual(out.getCount(), 2, "iron dusts from one raw iron");
                })
                .thenSucceed();
    }

    /** A lava bucket burns and leaves its bucket in the fuel slot, as in a furnace. */
    private static void reactorKeepsTheBucket(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, io.lakio.krios.industry.registry.ModBlocks.THERMAL_REACTOR.get());
        ThermalReactorBlockEntity reactor = helper.getBlockEntity(pos);
        reactor.setItem(ThermalReactorBlockEntity.FUEL_SLOT, new ItemStack(Items.LAVA_BUCKET));
        helper.succeedWhen(() -> {
            ItemStack left = reactor.getItem(ThermalReactorBlockEntity.FUEL_SLOT);
            helper.assertTrue(left.is(Items.BUCKET), "the fuel slot holds " + left);
            helper.assertTrue(reactor.energyStored() > 0, "the lava gave no energy");
        });
    }

    /**
     * Off a network a grinder works like a furnace: 200 ticks an operation,
     * not the recipe's 60. Its energy comes from the reactor beside it.
     */
    private static void grinderOffNetworkRunsAtFurnacePace(GameTestHelper helper) {
        BlockPos reactorPos = new BlockPos(1, 1, 1);
        BlockPos grinderPos = new BlockPos(2, 1, 1);
        helper.setBlock(reactorPos, io.lakio.krios.industry.registry.ModBlocks.THERMAL_REACTOR.get());
        helper.setBlock(grinderPos, io.lakio.krios.industry.registry.ModBlocks.FRACTAL_GRINDER.get());
        ThermalReactorBlockEntity reactor = helper.getBlockEntity(reactorPos);
        FractalGrinderBlockEntity grinder = helper.getBlockEntity(grinderPos);
        reactor.setItem(ThermalReactorBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL_BLOCK));
        grinder.setItem(FractalGrinderBlockEntity.INPUT_FIRST, new ItemStack(Items.COBBLESTONE));
        // The recipe's own pace would be done by now.
        helper.runAtTickTime(150, () -> helper.assertTrue(
                grinder.getItem(FractalGrinderBlockEntity.OUTPUT_FIRST).isEmpty(),
                "off the network the grinder finished before 150 ticks"));
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getTick() >= 150, "too early");
            helper.assertTrue(grinder.getItem(FractalGrinderBlockEntity.OUTPUT_FIRST).is(Items.GRAVEL),
                    "no gravel yet");
        });
    }

    /** A tier 2 grinder on a tier 1 core's network works at tier 1: hardware performs, software caps. */
    private static void machineTierCappedByTheCore(GameTestHelper helper) {
        CoreGameTests.buildShell(helper);
        BlockPos conduitPos = new BlockPos(4, 1, 2);
        BlockPos grinderPos = new BlockPos(5, 1, 2);
        helper.setBlock(conduitPos, ModBlocks.NEURAL_CONDUIT.get());
        helper.setBlock(grinderPos, io.lakio.krios.industry.registry.ModBlocks.FRACTAL_GRINDER_TIER2.get());
        helper.succeedWhen(() -> {
            FractalGrinderBlockEntity grinder = helper.getBlockEntity(grinderPos);
            Network network = NetworkManager.networkOf(grinder);
            helper.assertTrue(network != null && network.isValid(), "the grinder is on no valid network");
            helper.assertTrue(network.controller() instanceof KoiosCoreBlockEntity core && core.getTier() == 1,
                    "the network's controller is not a tier 1 core");
            helper.assertValueEqual(grinder.machineTier(), 2, "machine tier");
            helper.assertValueEqual(MachineTiers.effectiveTier(network, grinder.machineTier()), 1, "effective tier");
        });
    }
}
