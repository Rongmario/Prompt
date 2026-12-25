/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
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
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;
import zone.rong.prompt.content.kinetics.clock.CuckooClockBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/**
 * A cuckoo clock's two hands, and the shaft out of its back.
 */
@SideOnly(Side.CLIENT)
public final class CuckooClockRenderer extends BlockEntityRenderer<CuckooClockBlockEntity> {

    /** The hands turn about a point on the clock face, not about the block's middle. */
    private static final float PIVOT_Y = 11 / 16.0F;

    @Override
    public void render(CuckooClockBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        IBlockState state = blockEntity.getBlockState();
        if (!(state.getBlock() instanceof HorizontalKineticBlock)) {
            return;
        }
        EnumFacing facing = state.getValue(HorizontalKineticBlock.HORIZONTAL_FACING);
        KineticBlockEntityRenderer.renderRotating(
            SuperByteBufferCache.partialFacing(AllPartialModels.SHAFT_HALF, facing.getOpposite()),
            blockEntity, facing.getAxis(),
            KineticBlockEntityRenderer.angle(blockEntity, partialTick, blockEntity.getSpeed()), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight);

        float facingAngle = AngleHelper.horizontalAngle(facing);
        float hourAngle = (blockEntity.getHours() % 12 + blockEntity.getMinutes() / 60.0F) / 12
            * 360;
        float minuteAngle = blockEntity.getMinutes() / 60.0F * 360;

        this.hand(AllPartialModels.CUCKOO_HOUR_HAND, hourAngle, facingAngle, pose, buffer,
            packedLight, packedOverlay);
        this.hand(AllPartialModels.CUCKOO_MINUTE_HAND, minuteAngle, facingAngle, pose, buffer,
            packedLight, packedOverlay);
    }

    private void hand(zone.rong.prompt.backport.render.PartialModel model, float angle,
                      float facingAngle, PoseStack pose, MultiBufferSource buffer,
                      int packedLight, int packedOverlay) {
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf().rotateY(AngleHelper.rad(facingAngle + 180)));
        pose.translate(-0.5F, -0.5F, -0.5F);
        pose.translate(0.5F, PIVOT_Y, 0.5F);
        pose.mulPose(new Quaternionf().rotateZ(AngleHelper.rad(-angle)));
        pose.translate(-0.5F, -PIVOT_Y, -0.5F);
        ModelBuffer.emit(model.get(), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
        pose.popPose();
    }
}
