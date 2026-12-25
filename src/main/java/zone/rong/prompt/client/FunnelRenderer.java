/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.logistics.funnel.AbstractFunnelBlock;
import zone.rong.prompt.content.logistics.funnel.FunnelBlock;
import zone.rong.prompt.content.logistics.funnel.FunnelBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/**
 * The four flaps across a funnel's mouth. They swing when something passes through, each one a
 * little later than the last.
 */
@SideOnly(Side.CLIENT)
public final class FunnelRenderer extends BlockEntityRenderer<FunnelBlockEntity> {

    private static final int FLAP_COUNT = 4;

    private static final float X_OFFSET = 0.075F / 16.0F;

    private static final float SEGMENT_STEP = -3.05F / 16.0F;

    /** Where a flap hinges, in block space. */
    private static final float PIVOT_Y = 10.0F / 16.0F;
    private static final float PIVOT_Z = 9.5F / 16.0F;

    @Override
    public void render(FunnelBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        if (!blockEntity.hasFlap()) {
            return;
        }
        IBlockState state = blockEntity.getBlockState();
        EnumFacing facing = AbstractFunnelBlock.getFunnelFacing(state);
        if (facing == null) {
            return;
        }
        float flapness = blockEntity.flap.getValue(partialTick);
        float zOffset = -blockEntity.getFlapOffset();

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf()
            .rotateY(AngleHelper.rad(AngleHelper.horizontalAngle(facing.getOpposite()))));
        pose.translate(-0.5F, -0.5F, -0.5F);
        pose.translate(X_OFFSET, 0.0F, zOffset);

        zone.rong.prompt.backport.render.PartialModel model =
            state.getBlock() instanceof FunnelBlock
                ? AllPartialModels.FUNNEL_FLAP : AllPartialModels.BELT_FUNNEL_FLAP;

        for (int segment = 0; segment < FLAP_COUNT; segment++) {
            pose.pushPose();
            pose.translate(0.0F, PIVOT_Y, PIVOT_Z);
            pose.mulPose(new Quaternionf().rotateX(AngleHelper.rad(flapAngle(flapness, segment))));
            pose.translate(0.0F, -PIVOT_Y, -PIVOT_Z);
            ModelBuffer.emit(model.get(), pose,
                buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
            pose.popPose();
            pose.translate(SEGMENT_STEP, 0.0F, 0.0F);
        }
        pose.popPose();
    }

    /**
     * Each flap lags the one before it, so the swing travels along the mouth.
     */
    private static float flapAngle(float flapness, int segment) {
        float intensity = segment == 3 ? 1.5F : segment + 1;
        float remaining = 1 - Math.abs(flapness);
        float angle = MathHelper.sin((float) (remaining * Math.PI * intensity)) * 30 * flapness;
        return flapness < 0 ? angle * 0.5F : angle;
    }
}
