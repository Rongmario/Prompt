/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.contraptions.actors.AttachedActorBlock;
import zone.rong.prompt.content.contraptions.actors.roller.RollerBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/**
 * The wheel out in front and the frame holding it. The casing is chunk geometry.
 */
@SideOnly(Side.CLIENT)
public final class RollerRenderer extends BlockEntityRenderer<RollerBlockEntity> {

    /** How far past the casing the wheel sits, in blocks. */
    private static final float REACH = 17.0F / 16.0F;

    @Override
    public void render(RollerBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        double time = AnimationTickHolder.getRenderTime(partialTick) / 20.0D;
        float angle = (float) (time * blockEntity.getAnimatedSpeed() % 360.0D);
        draw(blockEntity.getBlockState(), angle, pose, buffer, packedLight, packedOverlay);
    }

    public static void renderInContraption(MovementContext context, PoseStack pose, MultiBufferSource buffer,
                                           float partialTick, int packedLight) {
        double time = AnimationTickHolder.getRenderTime(partialTick) / 20.0D;
        float angle = context.contraption.stalled ? 0
            : (float) (time * context.getAnimationSpeed() % 360.0D);
        draw(context.state, angle, pose, buffer, packedLight, 0);
    }

    private static void draw(IBlockState state, float angle, PoseStack pose, MultiBufferSource buffer,
                             int packedLight, int packedOverlay) {
        EnumFacing facing = state.getValue(AttachedActorBlock.FACING);

        pose.pushPose();
        pose.translate(0.0F, -0.25F, 0.0F);
        pose.translate(facing.getXOffset() * REACH, facing.getYOffset() * REACH,
            facing.getZOffset() * REACH);
        HarvesterRenderer.transform(pose, facing, angle, 0.0F, 0.0F);
        pose.translate(0.0F, -0.5F, 0.5F);
        pose.mulPose(new Quaternionf().rotateY(AngleHelper.rad(90.0D)));
        ModelBuffer.emit(AllPartialModels.ROLLER_WHEEL.get(), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
        pose.popPose();

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf()
            .rotateY(AngleHelper.rad(AngleHelper.horizontalAngle(facing) + 180.0F)));
        pose.translate(-0.5F, -0.5F, -0.5F);
        ModelBuffer.emit(AllPartialModels.ROLLER_FRAME.get(), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
        pose.popPose();
    }
}
