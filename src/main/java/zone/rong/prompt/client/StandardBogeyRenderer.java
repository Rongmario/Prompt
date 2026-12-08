/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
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
 *
 * <p>Create scrolls the drive belt's texture along with the wheels. Prompt draws it still, because
 * the scroll needs a sprite shift on an OBJ material and the models are loaded by path.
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
            ModelBuffer.emit(AllPartialModels.BOGEY_DRIVE_BELT.get(), pose, consumer, packedLight,
                packedOverlay);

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
