/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.util.EnumFacing;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.VertexConsumer;
import zone.rong.prompt.content.fluids.tank.FluidTankBlock;
import zone.rong.prompt.content.fluids.tank.FluidTankBlockEntity;

/**
 * What a tank holds. The controller draws the whole multiblock, so the surface sits at the right
 * height however large it is.
 */
@SideOnly(Side.CLIENT)
public final class FluidTankRenderer extends BlockEntityRenderer<FluidTankBlockEntity> {

    private static final float INSET = 1.0F / 16.0F;

    @Override
    public void render(FluidTankBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        if (!blockEntity.isController()) {
            return;
        }
        if (blockEntity.getBoiler().isActive() && !FluidTankBlock.hasWindow(
            blockEntity.getWorld().getBlockState(blockEntity.getPos()))) {
            renderGauges(blockEntity, partialTick, pose,
                buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
            return;
        }
        FluidStack fluid = blockEntity.getRenderedFluid();
        if (fluid == null) {
            return;
        }
        float height = blockEntity.getHeight();
        float depth = (height - 2 * INSET) * blockEntity.getRenderedLevel(partialTick);
        if (depth < 1 / 256.0F) {
            return;
        }
        // Gas gathers under the lid.
        boolean rises = fluid.getFluid().isLighterThanAir();
        float bottom = rises ? height - INSET - depth : INSET;
        FluidCuboid.render(pose, fluid, packedLight, INSET, bottom, INSET,
            blockEntity.getWidth() - INSET, bottom + depth, blockEntity.getWidth() - INSET);
    }

    /** A pressure gauge on each side of a boiler that has room for one. */
    private static void renderGauges(FluidTankBlockEntity tank, float partialTick, PoseStack pose,
                                     VertexConsumer consumer, int packedLight, int packedOverlay) {
        float half = tank.getWidth() / 2.0F;
        float needle = tank.getBoiler().gauge.getValue(partialTick);
        for (EnumFacing side : EnumFacing.HORIZONTALS) {
            if (tank.getBoiler().occluded[side.getHorizontalIndex()]) {
                continue;
            }
            pose.pushPose();
            pose.translate(half, 0.5F, half);
            pose.mulPose(new Quaternionf().rotateY((float) Math.toRadians(-side.getHorizontalAngle() - 90)));
            pose.translate(-0.5F, -0.5F, -0.5F);
            pose.translate(half - 6 / 16.0F, 0, 0);
            ModelBuffer.emit(AllPartialModels.BOILER_GAUGE.get(), pose, consumer, packedLight, packedOverlay);
            pose.translate(0, 6 / 16.0F, 0.5F);
            pose.mulPose(new Quaternionf().rotateX((float) Math.toRadians(90 - 145 * needle)));
            pose.translate(0, -6 / 16.0F, -0.5F);
            ModelBuffer.emit(AllPartialModels.BOILER_GAUGE_DIAL.get(), pose, consumer, packedLight, packedOverlay);
            pose.popPose();
        }
    }
}
