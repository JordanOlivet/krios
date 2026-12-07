package io.lakio.krios.core.cable;

import java.util.EnumMap;
import java.util.Map;

import io.lakio.krios.core.cable.piece.ConduitPiece;
import io.lakio.krios.core.cable.piece.ConduitPieces;
import io.lakio.krios.core.cable.piece.PieceType;
import io.lakio.krios.core.network.NetworkConductor;
import io.lakio.krios.core.registry.ModBlocks;
import io.lakio.krios.core.tool.CalibratorItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A Neural Conduit carrying pieces (ADR-055): a second block, which the
 * player never holds, so a plain conduit keeps no block entity. It takes a
 * plain conduit's place when its first piece is set and gives it back when
 * its last piece is taken off; breaking it drops a Neural Conduit and its
 * pieces. Each face is empty, an arm to a network block, or a piece.
 */
public class MountedConduitBlock extends Block implements NetworkConductor, EntityBlock {

    private static final Direction[] DIRECTIONS = Direction.values();
    private static final Logger LOG = LoggerFactory.getLogger("krios-pieces");
    public static final Map<Direction, EnumProperty<ConduitFace>> FACES = new EnumMap<>(Direction.class);

    static {
        for (Direction direction : Direction.values()) {
            FACES.put(direction, EnumProperty.create(direction.getName(), ConduitFace.class));
        }
    }

    /** A piece: a 10 by 10 plate, 2 pixels thick, against the block it serves. Indexed like the arms. */
    private static final VoxelShape[] PLATE_SHAPES = {
            Block.box(3, 0, 3, 13, 2, 13),
            Block.box(3, 14, 3, 13, 16, 13),
            Block.box(3, 3, 0, 13, 13, 2),
            Block.box(3, 3, 14, 13, 13, 16),
            Block.box(0, 3, 3, 2, 13, 13),
            Block.box(14, 3, 3, 16, 13, 13)};
    /** By the faces' code in base 3 (see {@link #shapeCode}). */
    private final VoxelShape[] shapes = new VoxelShape[729];

    public MountedConduitBlock(Properties properties) {
        super(properties);
        BlockState state = getStateDefinition().any();
        for (EnumProperty<ConduitFace> property : FACES.values()) {
            state = state.setValue(property, ConduitFace.NONE);
        }
        registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        FACES.values().forEach(builder::add);
    }

    /** The mounted conduit at {@code pos}, arms to the blocks around it and no piece yet. */
    BlockState linkedState(BlockGetter level, BlockPos pos) {
        BlockState state = defaultBlockState();
        for (Direction direction : Direction.values()) {
            boolean link = NeuralConduitBlock.connects(level.getBlockState(pos.relative(direction)));
            state = state.setValue(FACES.get(direction), link ? ConduitFace.LINK : ConduitFace.NONE);
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
            LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(FACES.get(direction)) == ConduitFace.PIECE) {
            return state;
        }
        boolean link = NeuralConduitBlock.connects(neighborState);
        return state.setValue(FACES.get(direction), link ? ConduitFace.LINK : ConduitFace.NONE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int code = shapeCode(state);
        VoxelShape shape = shapes[code];
        if (shape == null) {
            shape = NeuralConduitBlock.CORE_SHAPE;
            for (Direction direction : Direction.values()) {
                ConduitFace face = state.getValue(FACES.get(direction));
                int index = direction.get3DDataValue();
                if (face != ConduitFace.NONE) {
                    shape = Shapes.or(shape, NeuralConduitBlock.ARM_SHAPES[index]);
                }
                if (face == ConduitFace.PIECE) {
                    shape = Shapes.or(shape, PLATE_SHAPES[index]);
                }
            }
            shapes[code] = shape;
        }
        return shape;
    }

    private static int shapeCode(BlockState state) {
        int code = 0;
        for (Direction direction : DIRECTIONS) {
            code = code * 3 + state.getValue(FACES.get(direction)).ordinal();
        }
        return code;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MountedConduitBlockEntity(pos, state);
    }

    // --- Gestures (ADR-055) ---

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof CalibratorItem) {
            // The Calibrator acts on the piece itself (CalibratorItem.useOn).
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        PieceType type = ConduitPieces.byItem(stack.getItem());
        if (type == null) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        return PieceMounting.mount(stack, type, level, pos, player, hit);
    }

    /** A right click on a piece opens its screen. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        Direction face = PieceMounting.pieceFace(level, pos, hit.getLocation(), hit.getDirection());
        if (face == null) {
            return InteractionResult.PASS;
        }
        if (!(level.getBlockEntity(pos) instanceof MountedConduitBlockEntity conduit)) {
            return InteractionResult.PASS;
        }
        ConduitPiece piece = conduit.piece(face);
        MenuProvider menu = piece == null ? null : piece.menu(conduit.context(face));
        if (menu == null) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            player.openMenu(menu);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Breaking it: the loot table drops the conduit, the pieces drop here, as new. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof MountedConduitBlockEntity conduit) {
            for (Direction face : Direction.values()) {
                PieceType type = conduit.type(face);
                if (type != null) {
                    Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), new ItemStack(type.item().get()));
                } else if (conduit.occupied(face)) {
                    LOG.warn("A piece of an absent mod on face {} of the conduit at {} is lost with it", face.getName(), pos);
                }
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(ModBlocks.NEURAL_CONDUIT.get());
    }
}
