/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SpriteShift;
import zone.rong.prompt.backport.render.SuperByteBuffer;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.backport.render.VertexConsumer;
import zone.rong.prompt.content.kinetics.base.IRotate;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/**
 * The turning shaft every pulley has, and what hangs under it. A pulley's line is drawn from here
 * rather than placed as blocks while it runs, so each segment is lit where it hangs.
 */
@SideOnly(Side.CLIENT)
public abstract class AbstractPulleyRenderer<T extends KineticBlockEntity> extends BlockEntityRenderer<T> {

    @Override
    public final void render(T pulley, float partialTick, PoseStack pose, MultiBufferSource buffer,
                             int packedLight, int packedOverlay) {
        IBlockState state = pulley.getBlockState();
        // The block can be gone for a frame before its block entity is.
        if (!(state.getBlock() instanceof IRotate)) {
            return;
        }
        VertexConsumer consumer = buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT);
        EnumFacing.Axis axis = KineticBlockEntityRenderer.axisOf(state);
        KineticBlockEntityRenderer.renderRotating(
            SuperByteBufferCache.block(KineticBlockEntityRenderer.shaft(axis)), pulley, axis,
            KineticBlockEntityRenderer.angle(pulley, partialTick, pulley.getSpeed()), pose,
            consumer, packedLight);
        this.renderLine(pulley, state, partialTick, pose, buffer, consumer, packedLight);
    }

    protected abstract void renderLine(T pulley, IBlockState state, float partialTick,
                                       PoseStack pose, MultiBufferSource buffer,
                                       VertexConsumer consumer, int packedLight);

    /** Draws a part this far under the pulley, lit by the block it has reached. */
    protected final void renderAt(T pulley, SuperByteBuffer part, float offset, PoseStack pose,
                                  VertexConsumer consumer) {
        BlockPos reached = pulley.getPos().down((int) offset);
        part.translate(0, -offset, 0)
            .light(pulley.getWorld().getCombinedLight(reached, 0))
            .renderInto(pose, consumer);
    }

    /**
     * @param scroll how far down its sheet the coil's texture has slid, as a fraction of the sheet
     */
    protected static void renderCoil(SuperByteBuffer coil, SpriteShift shift, float scroll,
                                     PoseStack pose, MultiBufferSource buffer, int packedLight) {
        coil.shiftUV(shift.scrolling(scroll))
            .light(packedLight)
            .renderInto(pose, buffer.getBuffer(PromptRenderTypes.sheet(shift.sheetTexture())));
    }

    /**
     * Create's own figure, whose three sixteenths put the coil's seam under the line rather than
     * beside it.
     */
    protected static float coilScroll(float wound) {
        if (wound == 0) {
            return 0;
        }
        double turned = wound + 3 / 16.0F;
        return (float) (-turned - Math.floor(turned * -2) / 2);
    }

    @Override
    public boolean shouldRenderOffScreen(T pulley) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return KineticsConfig.MAX_ROPE_LENGTH;
    }
}
