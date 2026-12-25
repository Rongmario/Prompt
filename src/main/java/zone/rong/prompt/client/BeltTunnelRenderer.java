/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.logistics.tunnel.BeltTunnelBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/**
 * The flaps on each open side of a tunnel. They swing as items pass underneath.
 */
@SideOnly(Side.CLIENT)
public final class BeltTunnelRenderer extends BlockEntityRenderer<BeltTunnelBlockEntity> {

    private static final int FLAP_COUNT = 4;

    private static final float X_OFFSET = 0.075F / 16.0F;

    private static final float SEGMENT_STEP = -3.05F / 16.0F;

    private static final float PIVOT_Y = 10.0F / 16.0F;
    private static final float PIVOT_Z = 1.0F / 16.0F;

    @Override
    public void render(BeltTunnelBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        for (EnumFacing direction : blockEntity.flaps.keySet()) {
            float flapness = blockEntity.flaps.get(direction).getValue(partialTick);
            pose.pushPose();
            pose.translate(0.5F, 0.5F, 0.5F);
            pose.mulPose(new Quaternionf().rotateY(
                AngleHelper.rad(AngleHelper.horizontalAngle(direction.getOpposite()))));
            pose.translate(-0.5F, -0.5F, -0.5F);
            pose.translate(X_OFFSET, 0.0F, 0.0F);

            for (int segment = 0; segment < FLAP_COUNT; segment++) {
                pose.pushPose();
                pose.translate(0.0F, PIVOT_Y, PIVOT_Z);
                pose.mulPose(
                    new Quaternionf().rotateX(AngleHelper.rad(flapAngle(flapness, segment))));
                pose.translate(0.0F, -PIVOT_Y, -PIVOT_Z);
                ModelBuffer.emit(AllPartialModels.BELT_TUNNEL_FLAP.get(), pose,
                    buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight,
                    packedOverlay);
                pose.popPose();
                pose.translate(SEGMENT_STEP, 0.0F, 0.0F);
            }
            pose.popPose();
        }
    }

    private static float flapAngle(float flapness, int segment) {
        float intensity = segment == 3 ? 1.5F : segment + 1;
        float remaining = 1 - Math.abs(flapness);
        float angle = MathHelper.sin((float) (remaining * Math.PI * intensity)) * 30 * flapness;
        return flapness < 0 ? angle * 0.5F : angle;
    }
}
