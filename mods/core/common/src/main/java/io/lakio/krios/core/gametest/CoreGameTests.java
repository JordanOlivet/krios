package io.lakio.krios.core.gametest;

import java.util.List;
import java.util.Map;

import io.lakio.krios.core.Constants;
import io.lakio.krios.core.koios.KoiosCoreBlock;
import io.lakio.krios.core.koios.NeuralCasingBlock;
import io.lakio.krios.core.registry.ModBlocks;
import io.lakio.krios.core.registry.ModItems;
import io.lakio.krios.core.tool.CalibratorTarget;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.phys.Vec3;

/**
 * Core's in-world tests (ADR-035): the vanilla GameTest framework, one test
 * per rule, each in its own empty arena. Registered by each loader (NeoForge's
 * RegisterGameTestsEvent, Fabric's {@code fabric-gametest} entrypoint), run
 * by the game test servers (`gradlew neoforge:runGameTestServer`,
 * `gradlew fabric:runGametest`, or tools/acceptance/gametest.py). A
 * generator, not annotated methods, so the class stays plain vanilla in
 * common: the loaders' own annotations are never needed.
 */
public class CoreGameTests {

    /** An empty 8x8x8 arena, shipped in core's data for every Krios mod's tests. */
    public static final String ARENA = "krios_core:gametest/empty";

    private static final String BATCH = "krios_core";

    /** The KOIOS shell used by the tests: casings 1..3 on each axis, the core in the middle. */
    public static final BlockPos CORE = new BlockPos(2, 2, 2);

    @GameTestGenerator
    public List<TestFunction> tests() {
        return List.of(
                new TestFunction(BATCH, "koios_shell_forms", ARENA, 100, 0L, true, CoreGameTests::shellForms),
                new TestFunction(BATCH, "koios_shell_breaks", ARENA, 100, 0L, true, CoreGameTests::shellBreaks),
                new TestFunction(BATCH, "koios_core_placed_last_forms", ARENA, 100, 0L, true, CoreGameTests::corePlacedLastForms),
                new TestFunction(BATCH, "metal_dusts_smelt_into_their_ingots", ARENA, 20, 0L, true,
                        CoreGameTests::metalDustsSmeltIntoTheirIngots),
                new TestFunction(BATCH, "krios_ores_carry_the_common_ore_tags", ARENA, 20, 0L, true,
                        CoreGameTests::kriosOresCarryTheCommonOreTags),
                new TestFunction(BATCH, "krios_ores_generate_in_their_dimension", ARENA, 20, 0L, true,
                        CoreGameTests::kriosOresGenerateInTheirDimension),
                new TestFunction(BATCH, "calibrator_names_what_it_aims_at", ARENA, 100, 0L, true,
                        CoreGameTests::calibratorNamesWhatItAimsAt));
    }

    /**
     * Each loader adds the ore features to the biomes in its own way (a biome
     * modifier on NeoForge, code on Fabric): every biome a dimension of this
     * world generates must hold the placed features of that dimension's ores.
     * Fabric selects the biomes a dimension's generator can make, so a biome
     * the test world never generates may lack them there.
     */
    private static void kriosOresGenerateInTheirDimension(GameTestHelper helper) {
        Registry<PlacedFeature> placed = helper.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        Map<ResourceKey<Level>, List<String>> ores = Map.of(
                Level.OVERWORLD, List.of("chronite_ore", "neurite_ore", "atlasium_ore"),
                Level.NETHER, List.of("hyperion_ore"));
        ores.forEach((dimension, names) -> {
            ServerLevel level = helper.getLevel().getServer().getLevel(dimension);
            helper.assertTrue(level != null, "the test world has no " + dimension.location());
            for (Holder<Biome> biome : level.getChunkSource().getGenerator().getBiomeSource().possibleBiomes()) {
                List<PlacedFeature> features = biome.value().getGenerationSettings().features().stream()
                        .flatMap(HolderSet::stream).map(Holder::value).toList();
                for (String name : names) {
                    PlacedFeature feature = placed.get(Constants.id(name));
                    helper.assertTrue(feature != null && features.contains(feature),
                            biome.getRegisteredName() + " does not generate " + name);
                }
            }
        });
        helper.succeed();
    }

    /**
     * The Calibrator's clicks follow what it aims at: a casing of a formed
     * shell stands for the whole KOIOS core, a casing alone is one more
     * network block, like a conduit, and anything else is a plain block.
     */
    private static void calibratorNamesWhatItAimsAt(GameTestHelper helper) {
        BlockPos loneCasing = new BlockPos(6, 1, 6);
        BlockPos conduit = new BlockPos(6, 1, 4);
        BlockPos stone = new BlockPos(5, 3, 6);
        buildShell(helper);
        helper.setBlock(loneCasing, ModBlocks.NEURAL_CASING.get());
        helper.setBlock(conduit, ModBlocks.NEURAL_CONDUIT.get());
        helper.setBlock(stone, Blocks.STONE);
        helper.succeedWhen(() -> {
            assertTarget(helper, new BlockPos(1, 1, 1), CalibratorTarget.KOIOS_CORE);
            assertTarget(helper, loneCasing, CalibratorTarget.NETWORK_BLOCK);
            assertTarget(helper, conduit, CalibratorTarget.NETWORK_BLOCK);
            assertTarget(helper, stone, CalibratorTarget.PLAIN_BLOCK);
        });
    }

    private static void assertTarget(GameTestHelper helper, BlockPos pos, CalibratorTarget wanted) {
        BlockPos absolute = helper.absolutePos(pos);
        CalibratorTarget target = CalibratorTarget.of(helper.getLevel(), absolute, Vec3.atCenterOf(absolute),
                Direction.UP);
        helper.assertTrue(target == wanted, "the block at " + pos + " is " + target + ", not " + wanted);
    }

    private static net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> blockTag(String path) {
        return net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("c", path));
    }

    private static net.minecraft.tags.TagKey<Item> itemTag(String path) {
        return net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("c", path));
    }

    /**
     * Krios's ores carry the common ore tags, as blocks and as items: c:ores
     * and their own c:ores/<ore>, where they lie (stone or deepslate) and how
     * much they drop. Other mods' miners and filters find them by these.
     */
    private static void kriosOresCarryTheCommonOreTags(GameTestHelper helper) {
        Map<net.minecraft.world.level.block.Block, String[]> ores = Map.of(
                ModBlocks.CHRONITE_ORE.get(), new String[] {"ores/chronite", "ores_in_ground/stone"},
                ModBlocks.DEEPSLATE_CHRONITE_ORE.get(), new String[] {"ores/chronite", "ores_in_ground/deepslate"},
                ModBlocks.NEURITE_ORE.get(), new String[] {"ores/neurite", "ores_in_ground/stone"},
                ModBlocks.DEEPSLATE_NEURITE_ORE.get(), new String[] {"ores/neurite", "ores_in_ground/deepslate"},
                ModBlocks.ATLASIUM_ORE.get(), new String[] {"ores/atlasium", "ores_in_ground/stone"},
                ModBlocks.DEEPSLATE_ATLASIUM_ORE.get(), new String[] {"ores/atlasium", "ores_in_ground/deepslate"},
                ModBlocks.NETHER_HYPERION_ORE.get(), new String[] {"ores/hyperion", "ores_in_ground/netherrack"});
        ores.forEach((ore, own) -> {
            String name = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(ore).toString();
            ItemStack item = new ItemStack(ore);
            for (String path : new String[] {"ores", own[0], own[1], "ore_rates/singular"}) {
                helper.assertTrue(ore.defaultBlockState().is(blockTag(path)), name + " is not in block tag c:" + path);
                helper.assertTrue(item.is(itemTag(path)), name + " is not in item tag c:" + path);
            }
        });
        helper.succeed();
    }

    /** Each dust of a vanilla metal (ADR-037) smelts and blasts into that metal's ingot. */
    private static void metalDustsSmeltIntoTheirIngots(GameTestHelper helper) {
        Map<Item, Item> ingots = Map.of(
                ModItems.IRON_DUST.get(), Items.IRON_INGOT,
                ModItems.GOLD_DUST.get(), Items.GOLD_INGOT,
                ModItems.COPPER_DUST.get(), Items.COPPER_INGOT,
                ModItems.NEURITE_DUST.get(), ModItems.NEURITE_INGOT.get(),
                ModItems.ATLASIUM_DUST.get(), ModItems.ATLASIUM_INGOT.get());
        ingots.forEach((dust, ingot) -> {
            for (RecipeType<? extends AbstractCookingRecipe> type : List.of(RecipeType.SMELTING, RecipeType.BLASTING)) {
                ItemStack cooked = helper.getLevel().getRecipeManager()
                        .getRecipeFor(type, new SingleRecipeInput(new ItemStack(dust)), helper.getLevel())
                        .map(holder -> holder.value().getResultItem(helper.getLevel().registryAccess()))
                        .orElse(ItemStack.EMPTY);
                helper.assertTrue(cooked.is(ingot), dust + " in " + type + " gives " + cooked);
            }
        });
        helper.succeed();
    }

    /**
     * A core, then the casings around it: the last casing completes the shell
     * and its placement makes the core check it.
     */
    public static void buildShell(GameTestHelper helper) {
        helper.setBlock(CORE, ModBlocks.KOIOS_CORE.get());
        placeCasings(helper);
    }

    /** The 26 casings around {@link #CORE}. */
    private static void placeCasings(GameTestHelper helper) {
        for (int x = 1; x <= 3; x++) {
            for (int y = 1; y <= 3; y++) {
                for (int z = 1; z <= 3; z++) {
                    if (x != 2 || y != 2 || z != 2) {
                        helper.setBlock(x, y, z, ModBlocks.NEURAL_CASING.get());
                    }
                }
            }
        }
    }

    private static void shellForms(GameTestHelper helper) {
        buildShell(helper);
        helper.succeedWhen(() -> {
            helper.assertBlockProperty(CORE, KoiosCoreBlock.FORMED, true);
            helper.assertBlockProperty(new BlockPos(1, 1, 1), NeuralCasingBlock.FORMED, true);
        });
    }

    /** A casing taken out of a formed shell: the core and the casings let go. */
    private static void shellBreaks(GameTestHelper helper) {
        buildShell(helper);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertBlockProperty(CORE, KoiosCoreBlock.FORMED, true))
                .thenExecute(() -> helper.setBlock(3, 2, 2, Blocks.AIR))
                .thenWaitUntil(() -> {
                    helper.assertBlockProperty(CORE, KoiosCoreBlock.FORMED, false);
                    helper.assertBlockProperty(new BlockPos(1, 1, 1), NeuralCasingBlock.FORMED, false);
                })
                .thenSucceed();
    }

    /**
     * The casings first, then the core, placed by code as a command or a
     * structure would: no player, so no placer hook. The core checks its
     * shell on its own once placed.
     */
    private static void corePlacedLastForms(GameTestHelper helper) {
        placeCasings(helper);
        helper.setBlock(CORE, ModBlocks.KOIOS_CORE.get());
        helper.succeedWhen(() -> {
            helper.assertBlockProperty(CORE, KoiosCoreBlock.FORMED, true);
            helper.assertBlockProperty(new BlockPos(1, 1, 1), NeuralCasingBlock.FORMED, true);
        });
    }
}
