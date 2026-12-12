package io.lakio.krios.core.registry;

import java.util.function.Supplier;

import io.lakio.krios.core.Constants;
import io.lakio.krios.core.cable.MountedConduitBlockEntity;
import io.lakio.krios.core.energy.FluxResonatorBlockEntity;
import io.lakio.krios.core.koios.KoiosCoreBlockEntity;
import io.lakio.krios.core.platform.Services;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ModBlockEntities {

    public static final Supplier<BlockEntityType<KoiosCoreBlockEntity>> KOIOS_CORE = register("koios_core",
            () -> Services.REGISTRAR.createBlockEntityType(KoiosCoreBlockEntity::new, ModBlocks.KOIOS_CORE.get()));

    public static final Supplier<BlockEntityType<MountedConduitBlockEntity>> MOUNTED_CONDUIT = register("mounted_conduit",
            () -> Services.REGISTRAR.createBlockEntityType(MountedConduitBlockEntity::new, ModBlocks.MOUNTED_CONDUIT.get()));

    public static final Supplier<BlockEntityType<FluxResonatorBlockEntity>> FLUX_RESONATOR = register("flux_resonator",
            () -> Services.REGISTRAR.createBlockEntityType(FluxResonatorBlockEntity::new, ModBlocks.FLUX_RESONATOR.get()));

    private ModBlockEntities() {
    }

    public static void init() {
        // Forces static registration; called once from CommonClass.init().
    }

    // The registry holds BlockEntityType<?>; the cast back to the concrete
    // generic is safe because we registered that exact instance.
    @SuppressWarnings("unchecked")
    private static <T extends BlockEntity> Supplier<BlockEntityType<T>> register(String name, Supplier<BlockEntityType<T>> factory) {
        Supplier<BlockEntityType<?>> registered =
                Services.REGISTRAR.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Constants.id(name), () -> factory.get());
        return () -> (BlockEntityType<T>) registered.get();
    }
}
