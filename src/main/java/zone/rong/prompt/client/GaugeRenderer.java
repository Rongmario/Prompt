/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.render.PartialModel;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBuffer;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.backport.render.VertexConsumer;
import zone.rong.prompt.content.kinetics.gauge.GaugeBlock;
import zone.rong.prompt.content.kinetics.gauge.GaugeBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/**
 * A gauge's shaft, and a head with a dial inside it on every side that can be seen. The dial tips
 * forward as the reading climbs.
 */
@SideOnly(Side.CLIENT)
public final class GaugeRenderer extends ShaftRenderer<GaugeBlockEntity> {

    private static final float DIAL_PIVOT = 5.75F / 16;

    private final PartialModel head;

    public GaugeRenderer(PartialModel head) {
        this.head = head;
    }

    @Override
    protected void renderSafe(GaugeBlockEntity blockEntity, IBlockState state, float partialTick,
                              PoseStack pose, VertexConsumer consumer, int packedLight) {
        super.renderSafe(blockEntity, state, partialTick, pose, consumer, packedLight);

        GaugeBlock block = (GaugeBlock) state.getBlock();
        float progress = blockEntity.getDialState(partialTick);
        for (EnumFacing facing : EnumFacing.HORIZONTALS) {
            if (!block.shouldRenderHeadOnFace(blockEntity.getWorld(), blockEntity.getPos(), state,
                facing)) {
                continue;
            }
            towards(AllPartialModels.GAUGE_DIAL, facing)
                .translate(0, DIAL_PIVOT, DIAL_PIVOT)
                .rotate((float) (Math.PI / 2 * -progress), EnumFacing.Axis.X)
                .translate(0, -DIAL_PIVOT, -DIAL_PIVOT)
                .light(packedLight)
                .renderInto(pose, consumer);
            towards(this.head, facing).light(packedLight).renderInto(pose, consumer);
        }
    }

    /** The models are authored facing east. */
    private static SuperByteBuffer towards(PartialModel model, EnumFacing facing) {
        return SuperByteBufferCache.partial(model)
            .rotateCentered(AngleHelper.rad(-facing.getHorizontalAngle() - 90), EnumFacing.Axis.Y);
    }
}
