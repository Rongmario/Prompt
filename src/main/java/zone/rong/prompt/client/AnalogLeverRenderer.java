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
import zone.rong.prompt.backport.render.SuperByteBuffer;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.backport.render.VertexConsumer;
import zone.rong.prompt.content.redstone.analogLever.AnalogLeverBlock;
import zone.rong.prompt.content.redstone.analogLever.AnalogLeverBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;
import zone.rong.prompt.foundation.utility.ColorHelper;

/** Leans the handle and reddens the indicator with the lever's strength. */
@SideOnly(Side.CLIENT)
public class AnalogLeverRenderer extends BlockEntityRenderer<AnalogLeverBlockEntity> {

    @Override
    public void render(AnalogLeverBlockEntity lever, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        IBlockState state = lever.getBlockState();
        if (!(state.getBlock() instanceof AnalogLeverBlock)) {
            return;
        }
        state = state.getActualState(lever.getWorld(), lever.getPos());
        float strength = lever.clientState.getValue(partialTick) / 15;
        VertexConsumer consumer = buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT);

        attach(SuperByteBufferCache.partial(AllPartialModels.ANALOG_LEVER_HANDLE), state)
            .translate(0.5F, 1 / 16.0F, 0.5F)
            .rotate(AngleHelper.rad(strength * 90), EnumFacing.Axis.X)
            .translate(-0.5F, -1 / 16.0F, -0.5F)
            .light(packedLight)
            .renderInto(pose, consumer);
        attach(SuperByteBufferCache.partial(AllPartialModels.ANALOG_LEVER_INDICATOR), state)
            .color(ColorHelper.mix(0x2C0300, 0xCD0000, strength))
            .light(packedLight)
            .renderInto(pose, consumer);
    }

    private static SuperByteBuffer attach(SuperByteBuffer model, IBlockState state) {
        float tilt = switch (state.getValue(AnalogLeverBlock.FACE)) {
            case FLOOR -> 0;
            case WALL -> 90;
            case CEILING -> 180;
        };
        return model
            .rotateCentered(AngleHelper.rad(AngleHelper.horizontalAngle(state.getValue(AnalogLeverBlock.FACING))),
                EnumFacing.Axis.Y)
            .rotateCentered(AngleHelper.rad(tilt), EnumFacing.Axis.X);
    }
}
