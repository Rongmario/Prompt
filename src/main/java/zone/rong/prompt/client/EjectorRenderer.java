/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.nio.FloatBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import org.lwjgl.BufferUtils;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;
import zone.rong.prompt.content.logistics.depot.DepotBehaviour;
import zone.rong.prompt.content.logistics.depot.EjectorBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/**
 * The ejector's lid, the shaft driving it, and the items mid-flight along its arc.
 */
@SideOnly(Side.CLIENT)
public final class EjectorRenderer extends BlockEntityRenderer<EjectorBlockEntity> {

    /** Where the lid hinges, in block space. */
    private static final float PIVOT_Y = 11.25F / 16.0F;
    private static final float PIVOT_Z = 0.75F / 16.0F;

    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);

    @Override
    public void render(EjectorBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        EnumFacing facing =
            blockEntity.getBlockState().getValue(HorizontalKineticBlock.HORIZONTAL_FACING);
        float speed = blockEntity.getSpeed();

        if (speed != 0) {
            EnumFacing.Axis axis = facing.rotateY().getAxis();
            pose.pushPose();
            pose.translate(0.5F, 0.5F, 0.5F);
            pose.mulPose(KineticBlockEntityRenderer.spin(axis,
                KineticBlockEntityRenderer.angle(blockEntity, partialTick, speed)));
            pose.mulPose(KineticBlockEntityRenderer.spin(
                axis == EnumFacing.Axis.X ? EnumFacing.Axis.Z : EnumFacing.Axis.X, 90.0F));
            pose.translate(-0.5F, -0.5F, -0.5F);
            ModelBuffer.emit(AllPartialModels.SHAFT.get(), pose,
                buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
            pose.popPose();
        }

        float angle = blockEntity.lidProgress.getValue(partialTick) * 70;

        pose.pushPose();
        applyLidAngle(pose, facing, angle);
        ModelBuffer.emit(AllPartialModels.EJECTOR_TOP.get(), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
        pose.popPose();

        this.renderFlyingItems(blockEntity, partialTick, pose, facing, packedLight);

        DepotBehaviour behaviour = blockEntity.getBehaviour(DepotBehaviour.TYPE);
        if (behaviour == null || behaviour.isEmpty()) {
            return;
        }
        pose.pushPose();
        applyLidAngle(pose, facing, angle);
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf().rotateY(
            AngleHelper.rad(-180 - AngleHelper.horizontalAngle(facing))));
        pose.translate(-0.5F, -0.5F, -0.5F);
        DepotRenderer.renderItemsOf(behaviour, partialTick, pose, packedLight);
        pose.popPose();
    }

    private void renderFlyingItems(EjectorBlockEntity blockEntity, float partialTick,
                                   PoseStack pose, EnumFacing facing, int packedLight) {
        float maxTime = (float) blockEntity.getLauncher().getTotalFlyingTicks();
        for (EjectorBlockEntity.LaunchedItem launched : blockEntity.getLaunchedItems()) {
            float time = launched.ticks + partialTick;
            if (time > maxTime) {
                continue;
            }
            Vec3d location = blockEntity.getLaunchedItemLocation(time);
            pose.pushPose();
            pose.translate((float) (location.x - blockEntity.getPos().getX()),
                (float) (location.y - blockEntity.getPos().getY()),
                (float) (location.z - blockEntity.getPos().getZ()));
            pose.translate(0.0F, 2 / 16.0F, -1 / 16.0F);
            pose.scale(0.5F, 0.5F, 0.5F);
            pose.mulPose(new Quaternionf()
                .rotateY(AngleHelper.rad(AngleHelper.horizontalAngle(facing)))
                .rotateX(AngleHelper.rad(time * 40)));
            pose.translate(0.0F, -2 / 16.0F, 1 / 16.0F);

            MATRIX.clear();
            pose.last().pose().get(MATRIX);
            GlStateManager.pushMatrix();
            GlStateManager.multMatrix(MATRIX);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,
                packedLight % 65536, packedLight / 65536);
            Minecraft.getMinecraft().getRenderItem()
                .renderItem(launched.stack, ItemCameraTransforms.TransformType.FIXED);
            GlStateManager.popMatrix();
            pose.popPose();
        }
    }

    private static void applyLidAngle(PoseStack pose, EnumFacing facing, float angle) {
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf().rotateY(
            AngleHelper.rad(180 + AngleHelper.horizontalAngle(facing))));
        pose.translate(-0.5F, -0.5F, -0.5F);
        pose.translate(0.0F, PIVOT_Y, PIVOT_Z);
        pose.mulPose(new Quaternionf().rotateX(AngleHelper.rad(-angle)));
        pose.translate(0.0F, -PIVOT_Y, -PIVOT_Z);
    }

    @Override
    public boolean shouldRenderOffScreen(EjectorBlockEntity blockEntity) {
        return true;
    }
}
