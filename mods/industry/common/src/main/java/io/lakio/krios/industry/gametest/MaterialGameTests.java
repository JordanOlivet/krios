package io.lakio.krios.industry.gametest;

import java.util.List;

import com.mojang.datafixers.util.Either;

import io.lakio.krios.core.gametest.CoreGameTests;
import io.lakio.krios.core.registry.ModItems;
import io.lakio.krios.industry.Constants;
import io.lakio.krios.industry.machine.grinder.GrindingRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;

/**
 * The materials' recipes (ADR-037, ADR-038), checked without a machine: what
 * each grinding recipe gives, and which ones can run. Registered through
 * {@link IndustryGameTests}.
 */
final class MaterialGameTests {

    private static final String BATCH = "krios_industry";

    private MaterialGameTests() {
    }

    static List<TestFunction> tests() {
        return List.of(
                new TestFunction(BATCH, "tag_result_gives_the_preferred_item", CoreGameTests.ARENA, 20, 0L, true,
                        MaterialGameTests::tagResultGivesThePreferredItem),
                new TestFunction(BATCH, "vanilla_material_recipes_are_available", CoreGameTests.ARENA, 20, 0L, true,
                        MaterialGameTests::vanillaMaterialRecipesAreAvailable),
                new TestFunction(BATCH, "absent_material_recipes_are_unavailable", CoreGameTests.ARENA, 20, 0L, true,
                        MaterialGameTests::absentMaterialRecipesAreUnavailable),
                new TestFunction(BATCH, "ores_grind_straight_into_dusts", CoreGameTests.ARENA, 20, 0L, true,
                        MaterialGameTests::oresGrindStraightIntoDusts),
                new TestFunction(BATCH, "modded_ore_falls_back_to_its_raw_metal", CoreGameTests.ARENA, 20, 0L, true,
                        MaterialGameTests::moddedOreFallsBackToItsRawMetal),
                new TestFunction(BATCH, "early_ores_each_have_a_use", CoreGameTests.ARENA, 20, 0L, true,
                        MaterialGameTests::earlyOresEachHaveAUse));
    }

    /**
     * The ores generated ahead of the mods that need them (ADR-049) serve
     * from their first release: the drill head takes Atlasium where it took
     * iron, the Magma Reactor Hyperion where it took nether bricks.
     */
    private static void earlyOresEachHaveAUse(GameTestHelper helper) {
        record Use(String recipe, Item now, Item before) {
        }
        for (Use use : List.of(
                new Use("drill_head", ModItems.ATLASIUM_INGOT.get(), Items.IRON_INGOT),
                new Use("magma_reactor", ModItems.HYPERION_SHARD.get(), Items.NETHER_BRICKS))) {
            ResourceLocation id = Constants.id(use.recipe());
            RecipeHolder<?> holder = helper.getLevel().getRecipeManager().byKey(id).orElse(null);
            helper.assertTrue(holder != null, id + " is missing");
            helper.assertTrue(asksFor(holder, use.now()), id + " does not ask for " + use.now());
            helper.assertTrue(!asksFor(holder, use.before()), id + " still takes " + use.before());
        }
        helper.succeed();
    }

    private static boolean asksFor(RecipeHolder<?> holder, Item item) {
        return holder.value().getIngredients().stream().anyMatch(ingredient -> ingredient.test(new ItemStack(item)));
    }

    /** An ore gives its material in one step; ancient debris and nether gold ore grind like the rest. */
    private static void oresGrindStraightIntoDusts(GameTestHelper helper) {
        record Expected(String recipe, Item item, int count) {
        }
        for (Expected expected : List.of(
                new Expected("iron_ore", ModItems.IRON_DUST.get(), 2),
                new Expected("gold_ore", ModItems.GOLD_DUST.get(), 2),
                new Expected("copper_ore", ModItems.COPPER_DUST.get(), 7),
                new Expected("neurite_ore", ModItems.NEURITE_DUST.get(), 2),
                new Expected("atlasium_ore", ModItems.ATLASIUM_DUST.get(), 2),
                new Expected("raw_atlasium", ModItems.ATLASIUM_DUST.get(), 2),
                new Expected("hyperion_ore", ModItems.HYPERION_SHARD.get(), 2),
                new Expected("ancient_debris", Items.NETHERITE_SCRAP, 2))) {
            GrindingRecipe recipe = grinding(helper, expected.recipe());
            helper.assertTrue(recipe.available(), "grinding_" + expected.recipe() + " is unavailable");
            ItemStack result = recipe.result();
            helper.assertTrue(result.is(expected.item()) && result.getCount() == expected.count(),
                    "grinding_" + expected.recipe() + " gives " + result);
        }
        helper.assertTrue(grinding(helper, "ancient_debris")
                .matches(new SingleRecipeInput(new ItemStack(Items.ANCIENT_DEBRIS)), helper.getLevel()),
                "ancient debris does not match its recipe");
        helper.assertTrue(grinding(helper, "gold_ore")
                .matches(new SingleRecipeInput(new ItemStack(Items.NETHER_GOLD_ORE)), helper.getLevel()),
                "nether gold ore does not match the gold ore recipe");
        helper.succeed();
    }

    /** A result list gives its first entry that has an item: the dust, else the raw metal. */
    private static void moddedOreFallsBackToItsRawMetal(GameTestHelper helper) {
        GrindingRecipe noDust = new GrindingRecipe(Ingredient.of(Items.IRON_ORE), List.of(
                Either.right(new GrindingRecipe.TagResult(itemTag("dusts/tin"), 2)),
                Either.right(new GrindingRecipe.TagResult(itemTag("raw_materials/iron"), 2))), 800, 160);
        helper.assertTrue(noDust.available(), "a recipe whose second entry has an item is unavailable");
        helper.assertTrue(noDust.result().is(Items.RAW_IRON) && noDust.result().getCount() == 2,
                "with no tin dust the recipe gave " + noDust.result());
        GrindingRecipe withDust = new GrindingRecipe(Ingredient.of(Items.IRON_ORE), List.of(
                Either.right(new GrindingRecipe.TagResult(itemTag("dusts/iron"), 2)),
                Either.right(new GrindingRecipe.TagResult(itemTag("raw_materials/iron"), 2))), 800, 160);
        helper.assertTrue(withDust.result().is(ModItems.IRON_DUST.get()),
                "with an iron dust the recipe gave " + withDust.result());
        helper.succeed();
    }

    /** The metals other mods bring, each with an ore and a raw recipe (ADR-037). */
    private static final List<String> MODDED_METALS = List.of("aluminum", "antimony", "chromium", "cobalt",
            "iridium", "lead", "nickel", "osmium", "platinum", "silver", "tin", "titanium", "tungsten", "uranium",
            "zinc");

    private static TagKey<Item> itemTag(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", path));
    }

    private static GrindingRecipe grinding(GameTestHelper helper, String name) {
        ResourceLocation id = Constants.id("grinding_" + name);
        RecipeHolder<?> holder = helper.getLevel().getRecipeManager().byKey(id).orElse(null);
        helper.assertTrue(holder != null && holder.value() instanceof GrindingRecipe,
                id + " is missing or did not load as a grinding recipe");
        return (GrindingRecipe) holder.value();
    }

    /**
     * A result written as a tag gives one item, the same on every run: the
     * Krios dust where Krios has one, the vanilla item otherwise.
     */
    private static void tagResultGivesThePreferredItem(GameTestHelper helper) {
        GrindingRecipe dust = new GrindingRecipe(Ingredient.of(Items.RAW_IRON),
                Either.right(new GrindingRecipe.TagResult(itemTag("dusts/iron"), 2)), 600, 120);
        helper.assertTrue(dust.available(), "a recipe with a populated result tag is unavailable");
        helper.assertTrue(dust.result().is(ModItems.IRON_DUST.get()) && dust.result().getCount() == 2,
                "c:dusts/iron x2 gave " + dust.result());
        GrindingRecipe raw = new GrindingRecipe(Ingredient.of(Items.IRON_ORE),
                Either.right(new GrindingRecipe.TagResult(itemTag("raw_materials/iron"), 2)), 800, 160);
        helper.assertTrue(raw.result().is(Items.RAW_IRON), "c:raw_materials/iron gave " + raw.result());
        helper.succeed();
    }

    /** Every vanilla ore and raw metal has its recipe, loaded and able to run. */
    private static void vanillaMaterialRecipesAreAvailable(GameTestHelper helper) {
        for (String name : List.of("iron_ore", "gold_ore", "copper_ore", "raw_iron", "raw_gold", "raw_copper",
                "coal_ore", "diamond_ore", "emerald_ore", "quartz_ore", "redstone_ore", "lapis_ore")) {
            helper.assertTrue(grinding(helper, name).available(), "grinding_" + name + " is unavailable");
        }
        GrindingRecipe rawGold = grinding(helper, "raw_gold");
        helper.assertTrue(rawGold.matches(new SingleRecipeInput(new ItemStack(Items.RAW_GOLD)), helper.getLevel()),
                "raw gold does not match its recipe");
        helper.assertTrue(rawGold.result().is(ModItems.GOLD_DUST.get()), "raw gold gives " + rawGold.result());
        helper.succeed();
    }

    /**
     * A recipe for a metal no installed mod brings is loaded but cannot run:
     * no result, nothing matches it (not even the barrier NeoForge shows for
     * an empty tag), and the recipe viewers skip it.
     */
    private static void absentMaterialRecipesAreUnavailable(GameTestHelper helper) {
        for (String metal : MODDED_METALS) {
            for (String name : List.of(metal + "_ore", "raw_" + metal)) {
                GrindingRecipe recipe = grinding(helper, name);
                helper.assertTrue(!recipe.available(), "grinding_" + name + " is available without its mod");
                helper.assertTrue(recipe.result().isEmpty(), "grinding_" + name + " gives " + recipe.result());
                helper.assertTrue(
                        !recipe.matches(new SingleRecipeInput(new ItemStack(Items.BARRIER)), helper.getLevel()),
                        "grinding_" + name + " matches a barrier");
            }
        }
        helper.succeed();
    }
}
