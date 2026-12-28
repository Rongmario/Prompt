/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.backport.render.VertexConsumer;
import zone.rong.prompt.content.redstone.deskBell.DeskBellBlock;
import zone.rong.prompt.content.redstone.deskBell.DeskBellBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/** Sinks the plunger and shakes the bell for as long as a ring lasts. */
@SideOnly(Side.CLIENT)
public class DeskBellRenderer extends BlockEntityRenderer<DeskBellBlockEntity> {

    @Override
    public void render(DeskBellBlockEntity bell, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        IBlockState state = bell.getBlockState();
        float ring = bell.animation.getValue(partialTick);
        if (!(state.getBlock() instanceof DeskBellBlock)
            || ring < 0.004F && !state.getValue(DeskBellBlock.POWERED)) {
            return;
        }
        EnumFacing facing = state.getValue(DeskBellBlock.FACING);
        float yaw = AngleHelper.rad(AngleHelper.horizontalAngle(facing));
        float tilt = AngleHelper.rad(AngleHelper.verticalAngle(facing) + 90);
        float press = (float) (1 - 4 * Math.pow(Math.max(ring - 0.5, 0) - 0.5, 2));
        float shake = AngleHelper.rad(Math.pow(ring, 1.25) * 8);
        double phase = ring * Math.PI * 4 + bell.animationOffset;
        VertexConsumer consumer = buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT);

        SuperByteBufferCache.partial(AllPartialModels.DESK_BELL_PLUNGER)
            .rotateCentered(yaw, EnumFacing.Axis.Y)
            .rotateCentered(tilt, EnumFacing.Axis.X)
            .translate(0, press * -0.75F / 16, 0)
            .light(packedLight)
            .renderInto(pose, consumer);
        SuperByteBufferCache.partial(AllPartialModels.DESK_BELL_BELL)
            .rotateCentered(yaw, EnumFacing.Axis.Y)
            .rotateCentered(tilt, EnumFacing.Axis.X)
            .rotateCentered(shake * (float) Math.sin(phase), EnumFacing.Axis.X)
            .rotateCentered(shake * (float) Math.cos(phase), EnumFacing.Axis.Z)
            .translate(0.5F, 0.5F, 0.5F)
            .scale(0.995F, 0.995F, 0.995F)
            .translate(-0.5F, -0.5F, -0.5F)
            .light(packedLight)
            .renderInto(pose, consumer);
    }
}
