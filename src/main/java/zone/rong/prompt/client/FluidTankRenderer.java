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
}
