package io.lakio.krios.industry.gametest;

import java.util.List;

import io.lakio.krios.core.gametest.CoreGameTests;
import io.lakio.krios.industry.machine.rig.MiningZone;
import io.lakio.krios.industry.machine.rig.QuantumMiningRigBlockEntity;
import io.lakio.krios.industry.machine.rig.QuantumMiningRigMenu;
import io.lakio.krios.industry.machine.rig.ZoneEditButtons;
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
    /** On the network: core's shell fills 1..3, a conduit at (4, 1, 2), then the Rig and its reactor. */
    private static final BlockPos NET_RIG = new BlockPos(5, 1, 2);
    private static final BlockPos NET_REACTOR = new BlockPos(6, 1, 2);
    private static final BlockPos NET_ZONE = new BlockPos(5, 1, 4);
    /** Its own batch, run alone: it switches a server rule every other test would see. */
    private static final String RULE_BATCH = "krios_industry_server_rule";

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
                        300, 0L, true, MiningRigGameTests::passesEmptySectionsAndMinesBelow),
                new TestFunction(BATCH, "mining_rig_mines_the_zone_drawn_on_the_map", CoreGameTests.ARENA, 300, 0L,
                        true, MiningRigGameTests::minesTheZoneDrawnOnTheMap),
                new TestFunction(BATCH, "mining_rig_keeps_a_drawn_zone_drawable", CoreGameTests.ARENA, 100, 0L,
                        true, MiningRigGameTests::keepsADrawnZoneDrawable),
                new TestFunction(BATCH, "mining_rig_runs_on_when_the_same_zone_is_applied", CoreGameTests.ARENA, 100,
                        0L, true, MiningRigGameTests::runsOnWhenTheSameZoneIsApplied),
                new TestFunction(BATCH, "mining_rig_mines_only_the_filtered_block", CoreGameTests.ARENA, 300, 0L,
                        true, MiningRigGameTests::minesOnlyTheFilteredBlock),
                new TestFunction(BATCH, "mining_rig_filters_by_tag", CoreGameTests.ARENA, 300, 0L, true,
                        MiningRigGameTests::filtersByTag),
                new TestFunction(BATCH, "mining_rig_pauses_on_a_filter_edit", CoreGameTests.ARENA, 100, 0L, true,
                        MiningRigGameTests::pausesOnAFilterEdit),
                new TestFunction(BATCH, "mining_rig_keeps_a_list_of_brought_in_blocks", CoreGameTests.ARENA, 100, 0L,
                        true, MiningRigGameTests::keepsAListOfBroughtInBlocks),
                new TestFunction(BATCH, "mining_rig_mines_for_the_player_who_placed_it", CoreGameTests.ARENA, 100,
                        0L, true, MiningRigGameTests::minesForThePlayerWhoPlacedIt),
                new TestFunction(BATCH, "mining_rig_never_mines_a_protected_mod", CoreGameTests.ARENA, 20, 0L, true,
                        MiningRigGameTests::neverMinesAProtectedMod),
                new TestFunction(BATCH, "mining_rig_silk_touch_mines_blocks_whole", CoreGameTests.ARENA, 400, 0L,
                        true, MiningRigGameTests::silkTouchMinesBlocksWhole),
                new TestFunction(BATCH, "mining_rig_loads_the_chunk_it_mines", CoreGameTests.ARENA, 600, 0L, true,
                        MiningRigGameTests::loadsTheChunkItMines),
                new TestFunction(RULE_BATCH, "zone_chunk_loading_follows_its_module_and_the_server_rule",
                        CoreGameTests.ARENA, 1200, 0L, true,
                        MiningRigGameTests::chunkLoadingFollowsItsModuleAndTheServerRule));
    }

    /**
     * The player who places the Rig is the one it mines for (claims, spawn
     * protection); the owner survives a save. Placed by no player, it mines
     * in the name of Krios's own fake player.
     */
    private static void minesForThePlayerWhoPlacedIt(GameTestHelper helper) {
        QuantumMiningRigBlockEntity rig = placeRig(helper, ZONE, ZONE);
        helper.assertValueEqual(rig.breakerProfile(), io.lakio.krios.industry.Constants.FAKE_PLAYER_PROFILE,
                "the breaker of a Rig no player placed");
        net.minecraft.world.entity.player.Player player =
                helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        BlockPos at = helper.absolutePos(RIG);
        rig.getBlockState().getBlock().setPlacedBy(helper.getLevel(), at, rig.getBlockState(), player,
                new ItemStack(ModBlocks.QUANTUM_MINING_RIG.get()));
        helper.assertValueEqual(rig.breakerProfile().getId(), player.getUUID(), "the breaker's id");
        helper.assertValueEqual(rig.ownerName(), player.getGameProfile().getName(), "the owner's name");
        net.minecraft.nbt.CompoundTag saved = rig.saveWithoutMetadata(helper.getLevel().registryAccess());
        QuantumMiningRigBlockEntity copy = new QuantumMiningRigBlockEntity(at, rig.getBlockState());
        copy.loadCustomOnly(saved, helper.getLevel().registryAccess());
        helper.assertValueEqual(copy.breakerProfile().getId(), player.getUUID(), "the breaker's id read back");
        helper.succeed();
    }

    /**
     * A mod the server config protects: none of its blocks is mined, the
     * others are. Its blocks are refused (counted for the terminal), not
     * passed silently like bedrock or the Krios infrastructure.
     */
    private static void neverMinesAProtectedMod(GameTestHelper helper) {
        BlockPos at = helper.absolutePos(ZONE);
        net.minecraft.world.level.block.state.BlockState stone = Blocks.STONE.defaultBlockState();
        net.minecraft.world.level.block.state.BlockState ore =
                io.lakio.krios.core.registry.ModBlocks.NEURITE_ORE.get().defaultBlockState();
        java.util.Set<String> mods = java.util.Set.of("krios_core");
        helper.assertTrue(QuantumMiningRigBlockEntity.refuses(ore, mods),
                "a block of a protected mod is minable");
        helper.assertTrue(!QuantumMiningRigBlockEntity.isProtected(helper.getLevel(), at, ore),
                "a block of a protected mod passes silently instead of being counted");
        helper.assertTrue(!QuantumMiningRigBlockEntity.refuses(stone, mods),
                "a block of another mod is refused");
        helper.assertTrue(!QuantumMiningRigBlockEntity.refuses(ore, java.util.Set.of()),
                "an ore is refused with no mod listed");
        helper.succeed();
    }

    private static int sampleButton(int op, net.minecraft.world.level.block.Block block) {
        return io.lakio.krios.industry.machine.rig.RigFilter.encode(op,
                net.minecraft.core.registries.BuiltInRegistries.BLOCK.getId(block));
    }

    /**
     * The blocks brought into the filter window: newest first, no twice the
     * same, 100 at most, kept with the Rig; editing the list leaves the filter
     * alone and the Rig running.
     */
    private static void keepsAListOfBroughtInBlocks(GameTestHelper helper) {
        int add = io.lakio.krios.industry.machine.rig.RigFilter.OP_ADD_SAMPLE;
        int remove = io.lakio.krios.industry.machine.rig.RigFilter.OP_REMOVE_SAMPLE;
        QuantumMiningRigBlockEntity rig = placeRig(helper, ZONE, ZONE);
        start(rig);
        rig.handleButton(sampleButton(add, Blocks.OBSIDIAN));
        rig.handleButton(sampleButton(add, Blocks.STONE));
        rig.handleButton(sampleButton(add, Blocks.OBSIDIAN));
        helper.assertValueEqual(rig.samples(), List.of(Blocks.OBSIDIAN, Blocks.STONE), "the list, newest first");
        helper.assertTrue(rig.isRunning(), "a list edit paused the Rig");
        helper.assertTrue(rig.filter().isEmpty(), "a list edit changed the filter");
        rig.handleButton(sampleButton(remove, Blocks.STONE));
        helper.assertValueEqual(rig.samples(), List.of(Blocks.OBSIDIAN), "the list after a cross");
        // Saved with the Rig.
        net.minecraft.nbt.CompoundTag saved = rig.saveWithoutMetadata(helper.getLevel().registryAccess());
        rig.handleButton(sampleButton(remove, Blocks.OBSIDIAN));
        helper.assertTrue(rig.samples().isEmpty(), "the list is not empty");
        rig.loadCustomOnly(saved, helper.getLevel().registryAccess());
        helper.assertValueEqual(rig.samples(), List.of(Blocks.OBSIDIAN), "the list read back");
        // 100 at most: the 101st block is refused.
        int max = io.lakio.krios.industry.IndustryBalance.RIG_MAX_SAMPLES;
        net.minecraft.world.level.block.Block extra = null;
        for (net.minecraft.world.level.block.Block block : net.minecraft.core.registries.BuiltInRegistries.BLOCK) {
            if (block.defaultBlockState().isAir() || block == Blocks.OBSIDIAN) {
                continue;
            }
            if (rig.samples().size() < max) {
                rig.handleButton(sampleButton(add, block));
            } else {
                extra = block;
                break;
            }
        }
        helper.assertValueEqual(rig.samples().size(), max, "a full list");
        helper.assertTrue(extra != null, "a block left to try");
        rig.handleButton(sampleButton(add, extra));
        helper.assertValueEqual(rig.samples().size(), max, "the list past its cap");
        helper.assertTrue(!rig.samples().contains(extra), "the 101st block joined");
        helper.succeed();
    }

    /** Stone on the top layer of the 2 x 2 x 2 zone, the ores below. */
    private static void fillWithOres(GameTestHelper helper) {
        for (int x = 0; x < 2; x++) {
            for (int z = 0; z < 2; z++) {
                helper.setBlock(ZONE.offset(x, 1, z), Blocks.STONE);
            }
        }
        helper.setBlock(ZONE, Blocks.IRON_ORE);
        helper.setBlock(ZONE.offset(1, 0, 0), Blocks.DEEPSLATE_IRON_ORE);
        helper.setBlock(ZONE.offset(0, 0, 1), Blocks.COAL_ORE);
        helper.setBlock(ZONE.offset(1, 0, 1), Blocks.STONE);
    }

    private static int tagRank(net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> tag) {
        return io.lakio.krios.industry.machine.rig.RigFilter.tagIndex().indexOf(tag);
    }

    /** A filter naming one block: that block is mined, everything else stays, the stone above included. */
    private static void minesOnlyTheFilteredBlock(GameTestHelper helper) {
        fillWithOres(helper);
        QuantumMiningRigBlockEntity rig = placeRig(helper, ZONE, ZONE.offset(1, 1, 1));
        rig.handleButton(io.lakio.krios.industry.machine.rig.RigFilter.encode(
                io.lakio.krios.industry.machine.rig.RigFilter.OP_ADD_BLOCK,
                net.minecraft.core.registries.BuiltInRegistries.BLOCK.getId(Blocks.IRON_ORE)));
        start(rig);
        helper.succeedWhen(() -> {
            helper.assertTrue(rig.isDone(), "the Rig is not done");
            helper.assertBlockPresent(Blocks.AIR, ZONE);
            helper.assertBlockPresent(Blocks.DEEPSLATE_IRON_ORE, ZONE.offset(1, 0, 0));
            helper.assertBlockPresent(Blocks.COAL_ORE, ZONE.offset(0, 0, 1));
            helper.assertBlockPresent(Blocks.STONE, ZONE.offset(0, 1, 0));
            helper.assertValueEqual(buffered(rig, Items.RAW_IRON), 1, "raw iron in the buffer");
            helper.assertValueEqual(buffered(rig, Items.COBBLESTONE), 0, "cobblestone in the buffer");
        });
    }

    /** A filter naming a tag: every block carrying it is mined, the rest stays. */
    private static void filtersByTag(GameTestHelper helper) {
        fillWithOres(helper);
        QuantumMiningRigBlockEntity rig = placeRig(helper, ZONE, ZONE.offset(1, 1, 1));
        int rank = tagRank(net.minecraft.tags.BlockTags.IRON_ORES);
        helper.assertTrue(rank >= 0, "minecraft:iron_ores is a block tag");
        rig.handleButton(io.lakio.krios.industry.machine.rig.RigFilter.encode(
                io.lakio.krios.industry.machine.rig.RigFilter.OP_ADD_TAG, rank));
        start(rig);
        helper.succeedWhen(() -> {
            helper.assertTrue(rig.isDone(), "the Rig is not done");
            helper.assertBlockPresent(Blocks.AIR, ZONE);
            helper.assertBlockPresent(Blocks.AIR, ZONE.offset(1, 0, 0));
            helper.assertBlockPresent(Blocks.COAL_ORE, ZONE.offset(0, 0, 1));
            helper.assertBlockPresent(Blocks.STONE, ZONE.offset(1, 1, 1));
            helper.assertValueEqual(buffered(rig, Items.RAW_IRON), 2, "raw iron in the buffer");
        });
    }

    /** Checking an entry pauses a running Rig; Uncheck all empties the filter. */
    private static void pausesOnAFilterEdit(GameTestHelper helper) {
        QuantumMiningRigBlockEntity rig = placeRig(helper, ZONE, ZONE);
        start(rig);
        helper.assertTrue(rig.isRunning(), "the Rig did not start");
        rig.handleButton(io.lakio.krios.industry.machine.rig.RigFilter.encode(
                io.lakio.krios.industry.machine.rig.RigFilter.OP_ADD_BLOCK,
                net.minecraft.core.registries.BuiltInRegistries.BLOCK.getId(Blocks.STONE)));
        helper.assertTrue(!rig.isRunning(), "a filter edit did not pause the Rig");
        helper.assertValueEqual(rig.filter().size(), 1, "entries after a check");
        rig.handleButton(QuantumMiningRigBlockEntity.BUTTON_FILTER_CLEAR);
        helper.assertTrue(rig.filter().isEmpty(), "Uncheck all left entries");
        helper.succeed();
    }

    /** The zone map's buttons, as the client sends them: one per field, then Apply. */
    private static void applyFromTheMap(GameTestHelper helper, QuantumMiningRigBlockEntity rig, int... fields) {
        net.minecraft.world.entity.player.Player player =
                helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        QuantumMiningRigMenu menu = (QuantumMiningRigMenu) rig.createMenu(0, player.getInventory(), player);
        for (int field = 0; field < fields.length; field++) {
            helper.assertTrue(menu.clickMenuButton(player, ZoneEditButtons.encode(field, fields[field])),
                    "the menu refused a zone field");
        }
        helper.assertTrue(menu.clickMenuButton(player, QuantumMiningRigBlockEntity.BUTTON_ZONE_APPLY),
                "the menu refused Apply");
        menu.removed(player);
    }

    /**
     * A zone drawn on the map (one block wide, two deep behind the Rig, two
     * high) pauses the Rig, becomes its zone, and is mined at the next start;
     * what lies outside it stays.
     */
    private static void minesTheZoneDrawnOnTheMap(GameTestHelper helper) {
        QuantumMiningRigBlockEntity rig = placeRig(helper, ZONE, ZONE);
        start(rig);
        BlockPos machine = helper.absolutePos(RIG);
        net.minecraft.core.Direction back = rig.zoneDirection();
        MiningZone.Extents drawn = new MiningZone.Extents(0, 0, 2, machine.getY() - 1, machine.getY());
        applyFromTheMap(helper, rig, ZoneEditButtons.fields(drawn));
        MiningZone zone = MiningZone.of(machine, back, drawn);
        helper.assertValueEqual(rig.zone(), zone, "the Rig's zone");
        helper.assertTrue(!rig.isRunning(), "a new zone did not pause the Rig");
        // World positions: vanilla's relativePos turns a test without rotation by 180 degrees (1.21.1).
        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        BlockPos inside = machine.relative(back, 2).below();
        BlockPos outside = machine.relative(back, 3);
        level.setBlockAndUpdate(inside, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(outside, Blocks.STONE.defaultBlockState());
        start(rig);
        helper.succeedWhen(() -> {
            helper.assertTrue(rig.isDone(), "the Rig is not done");
            helper.assertTrue(level.getBlockState(inside).isAir(), "the block inside the drawn zone was not mined");
            helper.assertTrue(level.getBlockState(outside).is(Blocks.STONE), "the block outside the zone was mined");
        });
    }

    /**
     * Whatever the fields say, the zone stays drawable: the machine's column
     * kept, no side past the limit, the heights inside the world.
     */
    private static void keepsADrawnZoneDrawable(GameTestHelper helper) {
        QuantumMiningRigBlockEntity rig = placeRig(helper, ZONE, ZONE);
        applyFromTheMap(helper, rig, -5, 999, 0, 9999, -9999);
        int bottom = helper.getLevel().getMinBuildHeight();
        helper.assertValueEqual(rig.extents(),
                new MiningZone.Extents(0, io.lakio.krios.industry.IndustryBalance.RIG_MAX_SIDE - 1, 1, bottom, bottom),
                "the clamped zone");
        helper.succeed();
    }

    /** Applying the zone the Rig already has changes nothing: it keeps mining. */
    private static void runsOnWhenTheSameZoneIsApplied(GameTestHelper helper) {
        QuantumMiningRigBlockEntity rig = placeRig(helper, ZONE, ZONE);
        rig.applyZone(new MiningZone.Extents(1, 1, 1, helper.absolutePos(RIG).getY() - 1,
                helper.absolutePos(RIG).getY()));
        start(rig);
        applyFromTheMap(helper, rig, ZoneEditButtons.fields(rig.extents()));
        helper.assertTrue(rig.isRunning(), "the same zone paused the Rig");
        helper.succeed();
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

    /** A Rig on a formed tier 1 core's network, fed by a burning reactor beside it. */
    private static QuantumMiningRigBlockEntity placeRigOnNetwork(GameTestHelper helper, BlockPos from, BlockPos to) {
        CoreGameTests.buildShell(helper);
        helper.setBlock(new BlockPos(4, 1, 2), io.lakio.krios.core.registry.ModBlocks.NEURAL_CONDUIT.get());
        helper.setBlock(NET_REACTOR, ModBlocks.THERMAL_REACTOR.get());
        ThermalReactorBlockEntity reactor = helper.getBlockEntity(NET_REACTOR);
        reactor.setItem(ThermalReactorBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL_BLOCK));
        helper.setBlock(NET_RIG, ModBlocks.QUANTUM_MINING_RIG.get());
        QuantumMiningRigBlockEntity rig = helper.getBlockEntity(NET_RIG);
        BlockPos a = helper.absolutePos(from);
        BlockPos b = helper.absolutePos(to);
        rig.setZone(new MiningZone(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()),
                Math.min(a.getZ(), b.getZ()), Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()),
                Math.max(a.getZ(), b.getZ())));
        return rig;
    }

    private static void assertOnline(GameTestHelper helper, QuantumMiningRigBlockEntity rig) {
        io.lakio.krios.core.network.Network network = io.lakio.krios.core.network.NetworkManager.networkOf(rig);
        helper.assertTrue(network != null && network.isValid(), "the Rig is on no valid network");
    }

    /**
     * Silk Touch (ADR-040): the blocks come out whole, stone as stone and an
     * ore as its block, and it wins over Fortune sitting beside it.
     */
    private static void silkTouchMinesBlocksWhole(GameTestHelper helper) {
        helper.setBlock(NET_ZONE, Blocks.STONE);
        helper.setBlock(NET_ZONE.offset(1, 0, 0), Blocks.IRON_ORE);
        QuantumMiningRigBlockEntity rig = placeRigOnNetwork(helper, NET_ZONE, NET_ZONE.offset(1, 0, 0));
        int first = ZoneMachineBlockEntity.BUFFER_SLOTS;
        rig.setItem(first, new ItemStack(io.lakio.krios.industry.registry.ModItems.SILK_TOUCH_MODULE.get()));
        rig.setItem(first + 1, new ItemStack(io.lakio.krios.industry.registry.ModItems.YIELD_MODULE_MK2.get()));
        helper.startSequence()
                .thenWaitUntil(() -> assertOnline(helper, rig))
                .thenExecute(() -> start(rig))
                .thenWaitUntil(() -> {
                    helper.assertTrue(rig.isDone(), "the Rig is not done");
                    helper.assertValueEqual(buffered(rig, Items.STONE), 1, "stone in the buffer");
                    helper.assertValueEqual(buffered(rig, Items.IRON_ORE), 1, "iron ore in the buffer");
                    helper.assertValueEqual(buffered(rig, Items.COBBLESTONE), 0, "cobblestone in the buffer");
                    helper.assertValueEqual(buffered(rig, Items.RAW_IRON), 0, "raw iron in the buffer");
                })
                .thenSucceed();
    }

    /**
     * Chunk loading (ADR-042): a Rig whose zone lies where no player keeps
     * the world loaded holds the chunk of its next slice until it loads,
     * mines it, and lets its chunks go with the module.
     */
    private static void loadsTheChunkItMines(GameTestHelper helper) {
        QuantumMiningRigBlockEntity rig = placeRigOnNetwork(helper, NET_ZONE, NET_ZONE);
        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(NET_RIG);
        BlockPos far = at.offset(4000, 0, 0);
        net.minecraft.world.level.ChunkPos farChunk = new net.minecraft.world.level.ChunkPos(far);
        helper.assertTrue(!level.hasChunk(farChunk.x, farChunk.z), "the far chunk is loaded before the test");
        rig.setZone(new MiningZone(far.getX(), far.getY(), far.getZ(), far.getX(), far.getY(), far.getZ()));
        int first = ZoneMachineBlockEntity.BUFFER_SLOTS;
        rig.setItem(first, new ItemStack(io.lakio.krios.industry.registry.ModItems.CHUNK_LOADING_MODULE.get()));
        var loads = io.lakio.krios.industry.machine.zone.ZoneChunkLoads.of(level);
        helper.startSequence()
                .thenWaitUntil(() -> assertOnline(helper, rig))
                .thenExecute(() -> start(rig))
                .thenWaitUntil(() -> helper.assertTrue(loads.held(at).contains(farChunk),
                        "the Rig does not hold its slice's chunk"))
                .thenWaitUntil(() -> helper.assertTrue(rig.isDone(), "the Rig is not done"))
                .thenExecute(() -> rig.setItem(first, ItemStack.EMPTY))
                .thenWaitUntil(() -> helper.assertTrue(loads.held(at).isEmpty(),
                        "the Rig still holds chunks without its module"))
                .thenSucceed();
    }

    /**
     * Chunk loading (ADR-042): with the module on the network, a zone
     * machine holds its own chunk; the server rule set to 0 lets it go, set
     * back to 1 holds it again; the module taken out lets it go.
     */
    private static void chunkLoadingFollowsItsModuleAndTheServerRule(GameTestHelper helper) {
        QuantumMiningRigBlockEntity rig = placeRigOnNetwork(helper, NET_ZONE, NET_ZONE);
        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        net.minecraft.server.MinecraftServer server = level.getServer();
        var rule = io.lakio.krios.industry.IndustryConfig.ZONE_CHUNK_LOADING;
        io.lakio.krios.core.config.KriosConfig.set(server, rule, 1);
        BlockPos at = helper.absolutePos(NET_RIG);
        net.minecraft.world.level.ChunkPos own = new net.minecraft.world.level.ChunkPos(at);
        int first = ZoneMachineBlockEntity.BUFFER_SLOTS;
        var loads = io.lakio.krios.industry.machine.zone.ZoneChunkLoads.of(level);
        helper.startSequence()
                .thenWaitUntil(() -> assertOnline(helper, rig))
                .thenExecute(() -> {
                    helper.assertTrue(loads.held(at).isEmpty(), "chunks held before the module");
                    rig.setItem(first, new ItemStack(
                            io.lakio.krios.industry.registry.ModItems.CHUNK_LOADING_MODULE.get()));
                })
                .thenWaitUntil(() -> helper.assertTrue(loads.held(at).contains(own),
                        "the machine does not hold its own chunk"))
                .thenExecute(() -> io.lakio.krios.core.config.KriosConfig.set(server, rule, 0))
                .thenWaitUntil(() -> helper.assertTrue(loads.held(at).isEmpty(),
                        "chunks held while the server forbids it"))
                .thenExecute(() -> io.lakio.krios.core.config.KriosConfig.set(server, rule, 1))
                .thenWaitUntil(() -> helper.assertTrue(loads.held(at).contains(own),
                        "the chunk is not held again once allowed"))
                .thenExecute(() -> rig.setItem(first, ItemStack.EMPTY))
                .thenWaitUntil(() -> helper.assertTrue(loads.held(at).isEmpty(),
                        "chunks held without the module"))
                .thenSucceed();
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
