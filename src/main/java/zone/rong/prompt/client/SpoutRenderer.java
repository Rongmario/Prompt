/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PartialModel;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.VertexConsumer;
import zone.rong.prompt.content.fluids.spout.SpoutBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;

/**
 * The spout's own fluid, and the stream while it is pouring.
 */
@SideOnly(Side.CLIENT)
public final class SpoutRenderer extends BlockEntityRenderer<SpoutBlockEntity> {

    @Override
    public void render(SpoutBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        SmartFluidTankBehaviour.TankSegment segment = blockEntity.getTank().getPrimaryTank();
        FluidStack fluid = segment.getRenderedFluid();
        float level = segment.getFluidLevel().getValue(partialTick);
        boolean held = fluid != null && level > 0;
        if (held) {
            float height = Math.max(level, 0.175F) * 11 / 16.0F;
            // Gas gathers under the lid.
            float bottom = fluid.getFluid().isLighterThanAir() ? 13.5F / 16 - height : 2.5F / 16;
            FluidCuboid.render(pose, fluid, packedLight,
                2.5F / 16, bottom, 2.5F / 16, 13.5F / 16, bottom + height, 13.5F / 16);
        }

        int ticks = blockEntity.getProcessingTicks();
        float left = ticks - partialTick;
        float radius = 0;
        if (held && ticks > 0) {
            float progress = MathHelper.clamp(1 - (left - 5) / 10, 0, 1);
            radius = (2 * progress - 1) * (2 * progress - 1) - 1;
            float half = Math.abs(radius) / 32;
            if (half > 0) {
                FluidCuboid.render(pose, fluid, packedLight,
                    0.5F - half, -1.2F, 0.5F - half, 0.5F + half, 0, 0.5F + half);
            }
        }

        // The nozzle squeezes up as it pours, one ring after another.
        float squeeze = left < 0 ? 0 : left < 2 ? -left / 2 : left < 10 ? -1 : radius;
        VertexConsumer consumer = buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT);
        pose.pushPose();
        for (PartialModel part : new PartialModel[] { AllPartialModels.SPOUT_TOP, AllPartialModels.SPOUT_MIDDLE,
            AllPartialModels.SPOUT_BOTTOM }) {
            ModelBuffer.emit(part.get(), pose, consumer, packedLight, packedOverlay);
            pose.translate(0, -3 * squeeze / 32, 0);
        }
        pose.popPose();
    }
}
