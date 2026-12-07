package io.lakio.krios.core.client.render;

import java.util.HashMap;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import io.lakio.krios.core.cable.MountedConduitBlockEntity;
import io.lakio.krios.core.cable.piece.PieceType;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws each piece on its face of a mounted conduit (ADR-055). A piece
 * looks like its item: the item's model, in its {@code fixed} display, is
 * authored facing north, with the plate against the north side of the
 * block, and turned here toward the piece's face. A piece of an absent
 * kind draws nothing but the arm the block model gives every face that
 * carries a piece. Its cost per frame is not measured.
 */
public class MountedConduitRenderer implements BlockEntityRenderer<MountedConduitBlockEntity> {

    private static final Direction[] DIRECTIONS = Direction.values();

    private final ItemRenderer items;
    /** One stack per kind, so a frame allocates nothing. */
    private final Map<PieceType, ItemStack> stacks = new HashMap<>();

    public MountedConduitRenderer(BlockEntityRendererProvider.Context context) {
        this.items = context.getItemRenderer();
    }

    @Override
    public void render(MountedConduitBlockEntity conduit, float partialTick, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay) {
        for (Direction face : DIRECTIONS) {
            PieceType type = conduit.type(face);
            if (type == null) {
                continue;
            }
            ItemStack stack = stacks.computeIfAbsent(type, kind -> new ItemStack(kind.item().get()));
            pose.pushPose();
            pose.translate(0.5, 0.5, 0.5);
            turnToward(pose, face);
            items.renderStatic(stack, ItemDisplayContext.FIXED, light, overlay, pose, buffers,
                    conduit.getLevel(), (int) conduit.getBlockPos().asLong());
            pose.popPose();
        }
    }

    /** Turns a model that faces north toward {@code face}, about the block's centre. */
    private static void turnToward(PoseStack pose, Direction face) {
        switch (face) {
            case SOUTH -> pose.mulPose(Axis.YP.rotationDegrees(180));
            case EAST -> pose.mulPose(Axis.YP.rotationDegrees(-90));
            case WEST -> pose.mulPose(Axis.YP.rotationDegrees(90));
            case UP -> pose.mulPose(Axis.XP.rotationDegrees(90));
            case DOWN -> pose.mulPose(Axis.XP.rotationDegrees(-90));
            case NORTH -> {
                // The model's own direction.
            }
        }
    }
}
