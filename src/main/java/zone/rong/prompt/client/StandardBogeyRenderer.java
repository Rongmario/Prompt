/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.VertexConsumer;

/**
 * The bogey Prompt ships. Both sizes draw a frame and a set of wheels that turn with travel; the
 * large one adds the drive it is named for.
 */
@SideOnly(Side.CLIENT)
public final class StandardBogeyRenderer {

    private StandardBogeyRenderer() {}

    public static final class Small implements BogeyRenderer {

        @Override
        public void render(NBTTagCompound bogeyData, float wheelAngle, PoseStack pose,
                           MultiBufferSource buffer, int packedLight, int packedOverlay) {
            VertexConsumer consumer = buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT);
            ModelBuffer.emit(AllPartialModels.BOGEY_FRAME.get(), pose, consumer, packedLight,
                packedOverlay);

            for (int side : new int[] { 1, -1 }) {
                pose.pushPose();
                pose.translate(0.0F, 12 / 16.0F, side);
                pose.mulPose(KineticBlockEntityRenderer.spin(EnumFacing.Axis.X, wheelAngle));
                ModelBuffer.emit(AllPartialModels.SMALL_BOGEY_WHEELS.get(), pose, consumer,
                    packedLight, packedOverlay);
                pose.popPose();
            }
        }
    }

    public static final class Large implements BogeyRenderer {

        @Override
        public void render(NBTTagCompound bogeyData, float wheelAngle, PoseStack pose,
                           MultiBufferSource buffer, int packedLight, int packedOverlay) {
            VertexConsumer consumer = buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT);
            ModelBuffer.emit(AllPartialModels.BOGEY_DRIVE.get(), pose, consumer, packedLight,
                packedOverlay);
            // The belt runs on a five pixel wheel, so it travels that far round for each turn.
            float scroll = (float) (Math.toRadians(wheelAngle) * 5 / 16);
            scroll -= (float) Math.floor(scroll);
            ModelBuffer.emit(AllPartialModels.BOGEY_DRIVE_BELT.get(), pose,
                buffer.getBuffer(PromptRenderTypes.sheet(AllSpriteShifts.BOGEY_BELT.sheetTexture())), packedLight,
                packedOverlay, 0xFFFFFFFF, AllSpriteShifts.BOGEY_BELT.scrolling(scroll * 0.5F));
            consumer = buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT);

            pose.pushPose();
            pose.translate(0.0F, 0.0F,
                (float) (Math.sin(Math.toRadians(wheelAngle)) / 4.0D));
            ModelBuffer.emit(AllPartialModels.BOGEY_PISTON.get(), pose, consumer, packedLight,
                packedOverlay);
            pose.popPose();

            pose.pushPose();
            pose.translate(0.0F, 1.0F, 0.0F);
            pose.mulPose(KineticBlockEntityRenderer.spin(EnumFacing.Axis.X, wheelAngle));
            ModelBuffer.emit(AllPartialModels.LARGE_BOGEY_WHEELS.get(), pose, consumer,
                packedLight, packedOverlay);

            // The pin rides the wheel but stays upright, so the turn is undone under it.
            pose.translate(0.0F, 1 / 4.0F, 0.0F);
            pose.mulPose(KineticBlockEntityRenderer.spin(EnumFacing.Axis.X, -wheelAngle));
            ModelBuffer.emit(AllPartialModels.BOGEY_PIN.get(), pose, consumer, packedLight,
                packedOverlay);
            pose.popPose();
        }
    }
}
