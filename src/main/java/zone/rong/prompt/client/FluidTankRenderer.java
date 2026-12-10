/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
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
 * What a tank column holds. The lowest tank draws the whole column, so the surface sits at the
 * right height however tall the stack is.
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
        if (fluid == null || fluid.amount == 0) {
            return;
        }
        float height = blockEntity.getColumnHeight() * blockEntity.getFillLevel();
        if (height <= 0) {
            return;
        }
        FluidCuboid.render(pose, fluid, packedLight,
            INSET, INSET, INSET, 1 - INSET, height - INSET, 1 - INSET);
    }
}
