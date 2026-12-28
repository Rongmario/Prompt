/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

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
import zone.rong.prompt.content.contraptions.actors.harvester.HarvesterBlockEntity;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.foundation.utility.AngleHelper;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * The blade. The arm it hangs from is chunk geometry.
 */
@SideOnly(Side.CLIENT)
public final class HarvesterRenderer extends BlockEntityRenderer<HarvesterBlockEntity> {

    private static final float PIVOT_Y = 6.0F / 16.0F;
    private static final float PIVOT_Z = 9.0F / 16.0F;

    @Override
    public void render(HarvesterBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        EnumFacing facing = blockEntity.getBlockState().getValue(AttachedActorBlock.FACING);
        double time = AnimationTickHolder.getRenderTime(partialTick) / 20.0D;
        float angle = (float) (time * blockEntity.getAnimatedSpeed() % 360.0D);

        draw(facing, angle, pose, buffer, packedLight, packedOverlay);
    }

    public static void renderInContraption(MovementContext context, PoseStack pose, MultiBufferSource buffer,
                                           float partialTick, int packedLight) {
        EnumFacing facing = context.state.getValue(AttachedActorBlock.FACING);
        float speed = context.contraption.stalled
            || VecHelper.isVecPointingTowards(context.relativeMotion, facing.getOpposite())
            ? 0 : context.getAnimationSpeed();
        float angle = (float) (AnimationTickHolder.getRenderTime(partialTick) / 20.0D * speed % 360.0D);
        draw(facing, angle, pose, buffer, packedLight, 0);
    }

    private static void draw(EnumFacing facing, float angle, PoseStack pose, MultiBufferSource buffer,
                             int packedLight, int packedOverlay) {
        pose.pushPose();
        transform(pose, facing, angle, PIVOT_Y, PIVOT_Z);
        ModelBuffer.emit(AllPartialModels.HARVESTER_BLADE.get(), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
        pose.popPose();
    }

    /**
     * Aims the part along the block's facing, then spins it about the pivot. Shared with the
     * roller, whose wheel turns the same way about its own pivot.
     */
    public static void transform(PoseStack pose, EnumFacing facing, float angle, float pivotY,
                                 float pivotZ) {
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf().rotateY(AngleHelper.rad(AngleHelper.horizontalAngle(facing))));
        pose.translate(-0.5F, -0.5F, -0.5F);

        pose.translate(0.0F, pivotY, pivotZ);
        pose.mulPose(new Quaternionf().rotateX(-AngleHelper.rad(angle)));
        pose.translate(0.0F, -pivotY, -pivotZ);
    }
}
