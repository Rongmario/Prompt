/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PartialModel;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.kinetics.gauge.GaugeBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/**
 * A gauge's head and the dial inside it. The dial tips forward as the reading climbs.
 */
@SideOnly(Side.CLIENT)
public final class GaugeRenderer extends BlockEntityRenderer<GaugeBlockEntity> {

    private static final float DIAL_PIVOT = 5.75F / 16;

    private final PartialModel head;

    public GaugeRenderer(PartialModel head) {
        this.head = head;
    }

    @Override
    public void render(GaugeBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        IBlockState state = blockEntity.getBlockState();
        float progress = blockEntity.getDialState(partialTick);

        for (EnumFacing facing : EnumFacing.HORIZONTALS) {
            pose.pushPose();
            pose.translate(0.5F, 0.5F, 0.5F);
            pose.mulPose(new Quaternionf()
                .rotateY(AngleHelper.rad(-AngleHelper.horizontalAngle(facing) - 90)));
            pose.translate(-0.5F, -0.5F, -0.5F);

            pose.pushPose();
            pose.translate(0, DIAL_PIVOT, DIAL_PIVOT);
            pose.mulPose(new Quaternionf().rotateX((float) (Math.PI / 2 * -progress)));
            pose.translate(0, -DIAL_PIVOT, -DIAL_PIVOT);
            ModelBuffer.emit(AllPartialModels.GAUGE_DIAL.get(), pose,
                buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
            pose.popPose();

            ModelBuffer.emit(this.head.get(), pose,
                buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
            pose.popPose();
        }
    }
}
