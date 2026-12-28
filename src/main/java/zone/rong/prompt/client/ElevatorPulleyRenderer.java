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
import zone.rong.prompt.backport.render.SpriteShift;
import zone.rong.prompt.backport.render.SuperByteBuffer;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.backport.render.VertexConsumer;
import zone.rong.prompt.content.contraptions.elevator.ElevatorPulleyBlockEntity;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;
import zone.rong.prompt.foundation.utility.AngleHelper;

/** The flat belt hanging under an elevator pulley, its magnet, and the coil. */
@SideOnly(Side.CLIENT)
public final class ElevatorPulleyRenderer extends AbstractPulleyRenderer<ElevatorPulleyBlockEntity> {

    @Override
    protected void renderLine(ElevatorPulleyBlockEntity pulley, IBlockState state, float partialTick,
                              PoseStack pose, MultiBufferSource buffer, VertexConsumer consumer,
                              int packedLight) {
        float offset = pulley.getInterpolatedOffset(partialTick);
        boolean running = pulley.running || pulley.getMirrorParent() != null;
        EnumFacing facing = state.getValue(HorizontalKineticBlock.HORIZONTAL_FACING);
        float yaw = AngleHelper.rad(180 + AngleHelper.horizontalAngle(facing));

        SuperByteBuffer coil = SuperByteBufferCache.partialFacing(AllPartialModels.ELEVATOR_COIL, facing);
        if (offset == 0) {
            coil.light(packedLight)
                .renderInto(pose, consumer);
        } else {
            renderCoil(coil, AllSpriteShifts.ELEVATOR_COIL, coilScroll(offset), pose, buffer, packedLight);
        }

        if (running || offset == 0) {
            this.renderAt(pulley, SuperByteBufferCache.partial(AllPartialModels.ELEVATOR_MAGNET)
                .rotateCentered(yaw, EnumFacing.Axis.Y), offset, pose, consumer);
        }
        if (offset == 0) {
            return;
        }

        SpriteShift belt = AllSpriteShifts.ELEVATOR_BELT;
        VertexConsumer scrolling = buffer.getBuffer(PromptRenderTypes.sheet(belt.sheetTexture()));
        double travelled = -(offset + 0.5);
        float scroll = (float) (travelled - Math.floor(travelled)) / 2;

        float fraction = offset % 1;
        if (fraction < 0.25F || fraction > 0.75F) {
            this.renderAt(pulley, SuperByteBufferCache.partial(AllPartialModels.ELEVATOR_BELT_HALF)
                    .rotateCentered(yaw, EnumFacing.Axis.Y)
                    .shiftUV(belt.scrolling(scroll)),
                fraction > 0.75F ? fraction - 1 : fraction, pose, scrolling);
        }
        if (!running) {
            return;
        }
        for (int i = 0; i < offset - 0.25F; i++) {
            this.renderAt(pulley, SuperByteBufferCache.partial(AllPartialModels.ELEVATOR_BELT)
                    .rotateCentered(yaw, EnumFacing.Axis.Y)
                    .shiftUV(belt.scrolling(scroll)),
                offset - i, pose, scrolling);
        }
    }
}
