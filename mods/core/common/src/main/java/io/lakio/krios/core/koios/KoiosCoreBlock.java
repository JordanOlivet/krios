package io.lakio.krios.core.koios;

import com.mojang.serialization.MapCodec;

import io.lakio.krios.core.network.NetworkConductor;
import io.lakio.krios.core.tool.CalibratorItem;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * The K.O.I.O.S. core: center block of the 3x3x3 hollow neural-casing frame.
 * Never ticks (ADR-012) — it only reacts to reported operations and to frame
 * changes. FORMED gates XP accrual and drives the visual/light state. Its one
 * scheduled tick follows a placement, so a core placed without a player (a
 * command, a structure) checks its shell too.
 */
public class KoiosCoreBlock extends BaseEntityBlock implements NetworkConductor {

    public static final BooleanProperty FORMED = BooleanProperty.create("formed");

    private static final MapCodec<KoiosCoreBlock> CODEC = simpleCodec(KoiosCoreBlock::new);

    public KoiosCoreBlock(Properties properties) {
        super(properties);
        registerDefaultState(getStateDefinition().any().setValue(FORMED, false));
    }

    @Override
    protected MapCodec<KoiosCoreBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FORMED);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new KoiosCoreBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer,
            ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof KoiosCoreBlockEntity core) {
            core.revalidateStructure();
        }
    }

    /**
     * Any placement, a player's or not: the block entity does not exist yet
     * here, so the shell is checked one tick later. Its own FORMED flips are
     * the same block and schedule nothing.
     */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide && !oldState.is(this)) {
            level.scheduleTick(pos, this, 1);
        }
    }

    /** One tick after a placement. A no-op when the placer hook already formed the shell. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof KoiosCoreBlockEntity core) {
            core.revalidateStructure();
        }
    }

    /** The Calibrator and the compute chip override the block's own right-click. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof CalibratorItem) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.getItem() instanceof ComputeChipItem) {
            return ComputeChipItem.useOnStructure(stack, level, pos, player);
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof KoiosCoreBlockEntity core) {
            // Opening the screen re-checks the shell too (cheap, and a safety net).
            core.revalidateStructure();
            player.openMenu(core);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && state.getValue(FORMED)
                && level.getBlockEntity(pos) instanceof KoiosCoreBlockEntity core) {
            core.releaseShell();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
