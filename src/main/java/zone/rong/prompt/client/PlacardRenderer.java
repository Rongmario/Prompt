/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.nio.FloatBuffer;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.RenderItem;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import org.lwjgl.BufferUtils;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.decoration.placard.PlacardBlock;
import zone.rong.prompt.content.decoration.placard.PlacardBlockEntity;
import zone.rong.prompt.content.redstone.analogLever.AnalogLeverBlock.Face;
import zone.rong.prompt.foundation.utility.AngleHelper;

/**
 * The item a placard is showing, flat against its frame. Blocks are drawn larger than flat items.
 */
@SideOnly(Side.CLIENT)
public final class PlacardRenderer extends BlockEntityRenderer<PlacardBlockEntity> {

    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);

    @Override
    public void render(PlacardBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        ItemStack held = blockEntity.getHeldItem();
        if (held.isEmpty()) {
            return;
        }
        IBlockState state = blockEntity.getBlockState();
        if (!(state.getBlock() instanceof PlacardBlock)) {
            return;
        }

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        Face face = state.getValue(PlacardBlock.FACE);
        float yaw = AngleHelper.horizontalAngle(state.getValue(PlacardBlock.FACING));
        pose.mulPose(new Quaternionf()
            .rotateY(AngleHelper.rad(face == Face.CEILING ? yaw : yaw + 180))
            .rotateX(AngleHelper.rad(switch (face) {
                case CEILING -> -90;
                case FLOOR -> 90;
                case WALL -> 0;
            })));
        pose.translate(0, 0, 4.5F / 16.0F);
        RenderItem renderer = Minecraft.getMinecraft().getRenderItem();
        float scale =
            renderer.getItemModelWithOverrides(held, null, null).isGui3d() ? 0.5F : 0.375F;
        pose.scale(scale, scale, scale);

        MATRIX.clear();
        pose.last().pose().get(MATRIX);

        GlStateManager.pushMatrix();
        GlStateManager.multMatrix(MATRIX);
        RenderHelper.enableStandardItemLighting();
        renderer.renderItem(held, ItemCameraTransforms.TransformType.FIXED);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
        pose.popPose();
    }
}
