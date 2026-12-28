/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBuffer;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.backport.render.VertexConsumer;
import zone.rong.prompt.content.fluids.hosePulley.HosePulleyBlockEntity;

/** The hose hanging under a hose pulley, and the coil it is paid out from. */
@SideOnly(Side.CLIENT)
public final class HosePulleyRenderer extends AbstractPulleyRenderer<HosePulleyBlockEntity> {

    @Override
    protected void renderLine(HosePulleyBlockEntity pulley, IBlockState state, float partialTick,
                              PoseStack pose, MultiBufferSource buffer, VertexConsumer consumer,
                              int packedLight) {
        float offset = pulley.getInterpolatedOffset(partialTick);
        EnumFacing facing = EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE,
            KineticBlockEntityRenderer.axisOf(state));
        renderCoil(SuperByteBufferCache.partialFacing(AllPartialModels.HOSE_COIL, facing),
            AllSpriteShifts.HOSE_PULLEY_COIL, coilScroll(offset / 2), pose, buffer, packedLight);

        float fraction = offset % 1;
        this.renderAt(pulley, SuperByteBufferCache.partial(offset > 0.25F
            ? AllPartialModels.HOSE_MAGNET : AllPartialModels.HOSE_HALF_MAGNET), offset, pose, consumer);
        // A half segment covers the gap when the magnet sits between two whole blocks.
        if (offset > 0.75F && (fraction < 0.25F || fraction > 0.75F)) {
            this.renderAt(pulley, SuperByteBufferCache.partial(AllPartialModels.HOSE_HALF),
                fraction > 0.75F ? fraction - 1 : fraction, pose, consumer);
        }
        for (int i = 0; i < offset - 1.25F; i++) {
            this.renderAt(pulley, SuperByteBufferCache.partial(AllPartialModels.HOSE),
                offset - i - 1, pose, consumer);
        }
    }
}
