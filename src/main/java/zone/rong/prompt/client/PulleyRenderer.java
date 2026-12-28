/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBuffer;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.backport.render.VertexConsumer;
import zone.rong.prompt.content.contraptions.pulley.PulleyBlockEntity;

/** The rope hanging under a rope pulley, and the coil it is paid out from. */
@SideOnly(Side.CLIENT)
public final class PulleyRenderer extends AbstractPulleyRenderer<PulleyBlockEntity> {

    @Override
    protected void renderLine(PulleyBlockEntity pulley, IBlockState state, float partialTick,
                              PoseStack pose, MultiBufferSource buffer, VertexConsumer consumer,
                              int packedLight) {
        float offset = pulley.getInterpolatedOffset(partialTick);
        boolean running = pulley.running || pulley.getMirrorParent() != null;
        EnumFacing facing = EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE,
            KineticBlockEntityRenderer.axisOf(state));
        renderCoil(SuperByteBufferCache.partialFacing(AllPartialModels.ROPE_COIL, facing),
            AllSpriteShifts.ROPE_PULLEY_COIL, coilScroll(offset / 2), pose, buffer, packedLight);

        float fraction = offset % 1;
        if (running || offset == 0) {
            this.renderAt(pulley, offset > 0.25F ? SuperByteBufferCache.block(AllBlocks.PULLEY_MAGNET.getDefaultState()) : SuperByteBufferCache.partial(AllPartialModels.ROPE_HALF_MAGNET), offset, pose, consumer);
        }
        // A half segment covers the gap when the magnet sits between two whole blocks.
        if (offset > 0.75F && (fraction < 0.25F || fraction > 0.75F)) {
            this.renderAt(pulley, SuperByteBufferCache.partial(AllPartialModels.ROPE_HALF), fraction > 0.75F ? fraction - 1 : fraction, pose, consumer);
        }

        if (!running) {
            return;
        }
        for (int i = 0; i < offset - 1.25F; i++) {
            this.renderAt(pulley, SuperByteBufferCache.block(AllBlocks.ROPE.getDefaultState()),
                offset - i - 1, pose, consumer);
        }
    }
}
