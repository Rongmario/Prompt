/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.backport.render.VertexConsumer;
import zone.rong.prompt.content.kinetics.flywheel.FlywheelBlockEntity;

/** The shaft at the network's speed, and the wheel around it at its own. */
@SideOnly(Side.CLIENT)
public final class FlywheelRenderer extends ShaftRenderer<FlywheelBlockEntity> {

    @Override
    protected void renderSafe(FlywheelBlockEntity blockEntity, IBlockState state, float partialTick,
                              PoseStack pose, VertexConsumer consumer, int packedLight) {
        super.renderSafe(blockEntity, state, partialTick, pose, consumer, packedLight);

        EnumFacing.Axis axis = axisOf(state);
        renderRotating(SuperByteBufferCache.partialFacingVertical(AllPartialModels.FLYWHEEL,
                EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, axis)),
            blockEntity, axis, blockEntity.getAngle(partialTick), pose, consumer, packedLight);
    }
}
