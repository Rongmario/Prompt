/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.equipment.bell.AbstractBellBlockEntity;
import zone.rong.prompt.content.equipment.bell.HauntedBellBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/**
 * Swings the bell itself. The mount is chunk geometry.
 */
@SideOnly(Side.CLIENT)
public class BellRenderer extends BlockEntityRenderer<AbstractBellBlockEntity> {

    /** How far the bell swings at the strike, in degrees. */
    private static final float SWING = 25.0F;

    @Override
    public void render(AbstractBellBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        float ticks = blockEntity.ringingTicks + (blockEntity.isRinging ? partialTick : 0.0F);
        float decay = Math.max(0.0F,
            1.0F - ticks / AbstractBellBlockEntity.RING_TICKS);
        float angle = blockEntity.isRinging
            ? (float) Math.sin(ticks * 0.5D) * SWING * decay : 0.0F;

        pose.pushPose();
        pose.translate(0.5F, 0.75F, 0.5F);
        pose.mulPose(new Quaternionf()
            .rotateY(AngleHelper.rad(AngleHelper.horizontalAngle(blockEntity.ringDirection)))
            .rotateX(AngleHelper.rad(angle)));
        pose.translate(-0.5F, -0.75F, -0.5F);
        ModelBuffer.emit(
            (blockEntity instanceof HauntedBellBlockEntity ? AllPartialModels.HAUNTED_BELL
                : AllPartialModels.PECULIAR_BELL).get(),
            pose, buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
        pose.popPose();
    }
}
