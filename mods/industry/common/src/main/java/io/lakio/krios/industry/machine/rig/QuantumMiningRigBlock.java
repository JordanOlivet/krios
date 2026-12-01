package io.lakio.krios.industry.machine.rig;

import com.mojang.serialization.MapCodec;

import io.lakio.krios.industry.machine.zone.ZoneMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

/** Quantum Mining Rig (ADR-040): the mining line, born at tier 2 (copper data bits). */
public class QuantumMiningRigBlock extends ZoneMachineBlock {

    // The codec is registry plumbing vanilla never uses at runtime; the
    // real tier rides the registered instance.
    private static final MapCodec<QuantumMiningRigBlock> CODEC =
            simpleCodec(properties -> new QuantumMiningRigBlock(properties, 2));

    public QuantumMiningRigBlock(Properties properties, int tier) {
        super(properties, tier, new Vector3f(1.0F, 0.6F, 0.25F));
    }

    @Override
    protected MapCodec<QuantumMiningRigBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new QuantumMiningRigBlockEntity(pos, state);
    }

    /** The player who places the Rig is the one it mines for (claims, spawn protection). */
    @Override
    public void setPlacedBy(net.minecraft.world.level.Level level, BlockPos pos, BlockState state,
            @org.jetbrains.annotations.Nullable net.minecraft.world.entity.LivingEntity placer,
            net.minecraft.world.item.ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && placer instanceof net.minecraft.world.entity.player.Player player
                && level.getBlockEntity(pos) instanceof QuantumMiningRigBlockEntity rig) {
            rig.setOwner(player.getGameProfile());
        }
    }
}
