package io.lakio.krios.core.tool;

import java.util.List;

import io.lakio.krios.core.cable.MountedConduitBlockEntity;
import io.lakio.krios.core.cable.PieceMounting;
import io.lakio.krios.core.cable.piece.ConduitPiece;
import io.lakio.krios.core.koios.KoiosCoreBlockEntity;
import io.lakio.krios.core.koios.NeuralCasingBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * The ecosystem's configuration tool. Sneak + right-click on a formed KOIOS
 * shell face selects that face as the AI's screen; on a conduit's piece, it
 * switches the piece's mode or takes it off (ADR-055), before the
 * diagnostic and the blueprint.
 */
public class CalibratorItem extends Item {

    public CalibratorItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        CalibratorTarget target = CalibratorTarget.of(level, pos, context.getClickLocation(), context.getClickedFace());
        if (target == CalibratorTarget.CONDUIT_PIECE) {
            InteractionResult result = usePiece(context);
            if (result != InteractionResult.PASS) {
                return result;
            }
        }
        if (!context.isSecondaryUseActive()) {
            if (target == CalibratorTarget.PLAIN_BLOCK) {
                return InteractionResult.PASS;
            }
            // Plain right-click on any network block: live diagnostic UI.
            Player user = context.getPlayer();
            if (!level.isClientSide && user != null) {
                user.openMenu(new net.minecraft.world.SimpleMenuProvider(
                        (id, inventory, p) -> new CalibratorMenu(id, inventory, level, pos),
                        Component.translatable("gui.krios_core.calibrator.diagnostic")));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        KoiosCoreBlockEntity core = target == CalibratorTarget.KOIOS_CORE
                ? NeuralCasingBlock.findFormedCore(level, pos) : null;
        if (core == null) {
            // Sneak + click any block but a formed shell: toggle the
            // construction blueprint on top of it. Pure visual aid,
            // client-side only.
            return handleBlueprint(context);
        }
        Direction face = context.getClickedFace();
        // The clicked casing must sit on that side of the structure, so the
        // whole multiblock behaves as one big block whichever casing is hit.
        BlockPos offset = pos.subtract(core.getBlockPos());
        if (offset.get(face.getAxis()) != face.getAxisDirection().getStep()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            core.setScreenSide(face);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.4F);
            Player player = context.getPlayer();
            if (player != null) {
                player.displayClientMessage(Component.translatable(
                        "gui.krios_core.calibrator.screen_set",
                        Component.translatable("gui.krios_core.direction." + face.getName())), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * On a piece (ADR-055): a sneak click takes it off, a plain click
     * switches its mode. PASS when the piece has no mode, so the click opens
     * the diagnostic as on any network block.
     */
    private static InteractionResult usePiece(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction face = PieceMounting.pieceFace(level, pos, context.getClickLocation(), context.getClickedFace());
        if (face == null || !(level.getBlockEntity(pos) instanceof MountedConduitBlockEntity conduit)) {
            return InteractionResult.PASS;
        }
        ConduitPiece piece = conduit.piece(face);
        Player player = context.getPlayer();
        if (piece == null || player == null) {
            return InteractionResult.PASS;
        }
        if (context.isSecondaryUseActive()) {
            if (!level.isClientSide) {
                PieceMounting.takeOff(level, pos, face, player);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!piece.switchesMode()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            piece.switchMode(conduit.context(face));
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.4F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** In either hand: what the overlays and the hint on screen ask before they show. */
    public static boolean heldBy(Player player) {
        return player.getMainHandItem().getItem() instanceof CalibratorItem
                || player.getOffhandItem().getItem() instanceof CalibratorItem;
    }

    /** Client-side blueprint anchor toggle (no server state to keep). */
    private static InteractionResult handleBlueprint(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) {
            // Single definition today; a picker arrives with the second
            // multiblock (Blueprint.ALL is the menu).
            Blueprint blueprint = Blueprint.KOIOS_CORE;
            boolean placed = io.lakio.krios.core.client.BlueprintState
                    .toggle(context.getClickedPos(), blueprint);
            Player player = context.getPlayer();
            if (player != null) {
                player.displayClientMessage(placed
                        ? Component.translatable("gui.krios_core.calibrator.blueprint_set",
                                Component.translatable(blueprint.nameKey()))
                        : Component.translatable("gui.krios_core.calibrator.blueprint_cleared"), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(getDescriptionId() + ".blueprint").withStyle(ChatFormatting.DARK_AQUA));
        tooltip.add(Component.translatable(getDescriptionId() + ".overlay").withStyle(ChatFormatting.DARK_AQUA));
    }
}
