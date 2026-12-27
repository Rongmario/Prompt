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
import zone.rong.prompt.backport.render.PartialModel;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.backport.render.VertexConsumer;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;
import zone.rong.prompt.content.kinetics.clock.CuckooClockBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/**
 * A cuckoo clock's hands, doors and figure, and the shaft out of its back. The models face west.
 */
@SideOnly(Side.CLIENT)
public final class CuckooClockRenderer extends BlockEntityRenderer<CuckooClockBlockEntity> {

    @Override
    public void render(CuckooClockBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        IBlockState state = blockEntity.getBlockState();
        if (!(state.getBlock() instanceof HorizontalKineticBlock)) {
            return;
        }
        EnumFacing facing = state.getValue(HorizontalKineticBlock.HORIZONTAL_FACING);
        VertexConsumer consumer = buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT);
        KineticBlockEntityRenderer.renderRotating(
            SuperByteBufferCache.partialFacing(AllPartialModels.SHAFT_HALF, facing.getOpposite()),
            blockEntity, facing.getAxis(),
            KineticBlockEntityRenderer.angle(blockEntity, partialTick, blockEntity.getSpeed()), pose,
            consumer, packedLight);

        float yaw = AngleHelper.rad(AngleHelper.horizontalAngle(facing.rotateYCCW()));
        hand(AllPartialModels.CUCKOO_HOUR_HAND, blockEntity.hourHand.getValue(partialTick), yaw, pose,
            consumer, packedLight);
        hand(AllPartialModels.CUCKOO_MINUTE_HAND, blockEntity.minuteHand.getValue(partialTick), yaw, pose,
            consumer, packedLight);

        CuckooClockBlockEntity.Animation animation = blockEntity.animationType;
        float open = animation == CuckooClockBlockEntity.Animation.NONE ? 0 : doorAngle(
            blockEntity.animationProgress.getValue(partialTick),
            animation == CuckooClockBlockEntity.Animation.SURPRISE ? 3 : 15);
        door(AllPartialModels.CUCKOO_LEFT_DOOR, -open, 6 / 16.0F, yaw, pose, consumer, packedLight);
        door(AllPartialModels.CUCKOO_RIGHT_DOOR, open, 10 / 16.0F, yaw, pose, consumer, packedLight);

        if (animation != CuckooClockBlockEntity.Animation.NONE) {
            SuperByteBufferCache.partial(animation == CuckooClockBlockEntity.Animation.PIG
                    ? AllPartialModels.CUCKOO_PIG : AllPartialModels.CUCKOO_CREEPER)
                .rotateCentered(yaw, EnumFacing.Axis.Y)
                .translate(10 / 16.0F - open / 135 / 2, 0, 0)
                .light(packedLight)
                .renderInto(pose, consumer);
        }
    }

    /** The doors swing out and back once around each call of the figure. */
    private static float doorAngle(float progress, int step) {
        float angle = 0;
        for (int phase = 30; phase <= 60; phase += step) {
            float local = progress - phase;
            if (local < -step / 3) {
                continue;
            }
            if (local < 0) {
                angle = (progress - (phase - 5)) / 5 * 135;
            } else if (local < step / 3) {
                angle = 135;
            } else if (local < 2 * step / 3) {
                angle = 135 - (progress - (phase + 5)) / 5 * 135;
            }
        }
        return angle;
    }

    private static void hand(PartialModel model, float angle, float yaw, PoseStack pose,
                             VertexConsumer consumer, int packedLight) {
        SuperByteBufferCache.partial(model)
            .rotateCentered(yaw, EnumFacing.Axis.Y)
            .translate(2 / 16.0F, 6 / 16.0F, 8 / 16.0F)
            .rotate(AngleHelper.rad(angle), EnumFacing.Axis.X)
            .translate(-2 / 16.0F, -6 / 16.0F, -8 / 16.0F)
            .light(packedLight)
            .renderInto(pose, consumer);
    }

    private static void door(PartialModel model, float angle, float hinge, float yaw, PoseStack pose,
                             VertexConsumer consumer, int packedLight) {
        SuperByteBufferCache.partial(model)
            .rotateCentered(yaw, EnumFacing.Axis.Y)
            .translate(2 / 16.0F, 0, hinge)
            .rotate(AngleHelper.rad(angle), EnumFacing.Axis.Y)
            .translate(-2 / 16.0F, 0, -hinge)
            .light(packedLight)
            .renderInto(pose, consumer);
    }
}
