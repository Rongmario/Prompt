/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.fluids.spout.SpoutBlockEntity;

/**
 * The spout's own fluid, and the stream while it is pouring.
 */
@SideOnly(Side.CLIENT)
public final class SpoutRenderer extends BlockEntityRenderer<SpoutBlockEntity> {

    @Override
    public void render(SpoutBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        FluidStack fluid = blockEntity.getRenderedFluid();
        if (fluid == null || fluid.amount == 0) {
            return;
        }
        FluidCuboid.render(pose, fluid, packedLight,
            5 / 16.0F, 2 / 16.0F, 5 / 16.0F, 11 / 16.0F, 12 / 16.0F, 11 / 16.0F);
        if (blockEntity.getProcessingTicks() > 0) {
            FluidCuboid.render(pose, fluid, packedLight,
                7 / 16.0F, -1.2F, 7 / 16.0F, 9 / 16.0F, 2 / 16.0F, 9 / 16.0F);
        }
    }
}
