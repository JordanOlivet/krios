package io.lakio.krios.core.registry;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

import io.lakio.krios.core.Constants;
import io.lakio.krios.core.cable.MountedConduitBlock;
import io.lakio.krios.core.cable.NeuralConduitBlock;
import io.lakio.krios.core.energy.FluxResonatorBlock;
import io.lakio.krios.core.koios.KoiosCoreBlock;
import io.lakio.krios.core.koios.NeuralCasingBlock;
import io.lakio.krios.core.platform.Services;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public final class ModBlocks {

    public static final Supplier<Block> CHRONITE_ORE = registerWithItem("chronite_ore",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .requiresCorrectToolForDrops()
                    .strength(3.0F, 3.0F)
                    .sound(SoundType.STONE)));

    public static final Supplier<Block> NEURITE_ORE = registerWithItem("neurite_ore",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .requiresCorrectToolForDrops()
                    .strength(3.0F, 3.0F)
                    .sound(SoundType.STONE)));

    public static final Supplier<Block> DEEPSLATE_CHRONITE_ORE = registerWithItem("deepslate_chronite_ore",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DEEPSLATE)
                    .requiresCorrectToolForDrops()
                    .strength(4.5F, 3.0F)
                    .sound(SoundType.DEEPSLATE)));

    public static final Supplier<Block> DEEPSLATE_NEURITE_ORE = registerWithItem("deepslate_neurite_ore",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DEEPSLATE)
                    .requiresCorrectToolForDrops()
                    .strength(4.5F, 3.0F)
                    .sound(SoundType.DEEPSLATE)));

    // Ores of the mods to come (ADR-049): generated from now on, so the
    // chunks a world already holds have them when those mods ship.
    public static final Supplier<Block> ATLASIUM_ORE = registerWithItem("atlasium_ore",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .requiresCorrectToolForDrops()
                    .strength(3.0F, 3.0F)
                    .sound(SoundType.STONE)));

    public static final Supplier<Block> DEEPSLATE_ATLASIUM_ORE = registerWithItem("deepslate_atlasium_ore",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DEEPSLATE)
                    .requiresCorrectToolForDrops()
                    .strength(4.5F, 3.0F)
                    .sound(SoundType.DEEPSLATE)));

    public static final Supplier<Block> NETHER_HYPERION_ORE = registerWithItem("nether_hyperion_ore",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.NETHER)
                    .requiresCorrectToolForDrops()
                    .strength(3.0F, 3.0F)
                    .sound(SoundType.NETHER_ORE)));

    public static final Supplier<Block> NEURAL_CASING = registerWithItem("neural_casing",
            () -> new NeuralCasingBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .requiresCorrectToolForDrops()
                    .strength(3.5F, 6.0F)
                    .sound(SoundType.METAL)));

    public static final Supplier<Block> NEURAL_CONDUIT = registerWithItem("neural_conduit",
            () -> new NeuralConduitBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(0.8F)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    public static final Supplier<Block> FLUX_RESONATOR = registerWithItem("flux_resonator",
            () -> new FluxResonatorBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .requiresCorrectToolForDrops()
                    .strength(3.5F, 6.0F)
                    .sound(SoundType.METAL)));

    /** A conduit carrying pieces (ADR-055): no item, the player sets pieces on a Neural Conduit. */
    public static final Supplier<Block> MOUNTED_CONDUIT = Services.REGISTRAR.register(BuiltInRegistries.BLOCK,
            Constants.id("mounted_conduit"),
            () -> new MountedConduitBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(0.8F)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    public static final Supplier<Block> KOIOS_CORE = registerWithItem("koios_core",
            () -> new KoiosCoreBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .requiresCorrectToolForDrops()
                    .strength(5.0F, 6.0F)
                    .sound(SoundType.METAL)
                    // Sculpted model (graphics pass): crystal in an open frame.
                    .noOcclusion()
                    .lightLevel(state -> state.getValue(KoiosCoreBlock.FORMED) ? 7 : 0)),
            block -> new BlockItem(block, new Item.Properties()) {
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext context,
                        List<Component> tooltip, TooltipFlag flag) {
                    super.appendHoverText(stack, context, tooltip, flag);
                    tooltip.add(Component.translatable("block.krios_core.koios_core.hint")
                            .withStyle(ChatFormatting.GRAY));
                }
            });

    private ModBlocks() {
    }

    public static void init() {
        // Forces static registration; called once from CommonClass.init().
    }

    private static Supplier<Block> registerWithItem(String name, Supplier<Block> factory) {
        return registerWithItem(name, factory, block -> new BlockItem(block, new Item.Properties()));
    }

    private static Supplier<Block> registerWithItem(String name, Supplier<Block> factory,
            Function<Block, BlockItem> itemFactory) {
        Supplier<Block> block = Services.REGISTRAR.register(BuiltInRegistries.BLOCK, Constants.id(name), factory);
        Services.REGISTRAR.register(BuiltInRegistries.ITEM, Constants.id(name),
                () -> itemFactory.apply(block.get()));
        return block;
    }
}
