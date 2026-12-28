/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.backport.render.PartialModel;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.backport.render.VertexConsumer;
import zone.rong.prompt.content.equipment.armor.BacktankBlockEntity;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;

/** The shaft a placed tank is pumped by, and the two cogs on its back that turn with it. */
@SideOnly(Side.CLIENT)
public final class BacktankRenderer extends KineticBlockEntityRenderer<BacktankBlockEntity> {

    @Override
    protected void renderSafe(BacktankBlockEntity tank, IBlockState state, float partialTick, PoseStack pose,
                              VertexConsumer consumer, int packedLight) {
        boolean netherite = state.getBlock() == AllBlocks.NETHERITE_BACKTANK.get();
        renderRotating(SuperByteBufferCache.partial(shaft(netherite)), tank, EnumFacing.Axis.Y,
            angle(tank, partialTick, tank.getSpeed()), pose, consumer, packedLight);

        float facing = state.getValue(HorizontalKineticBlock.HORIZONTAL_FACING).getHorizontalAngle();
        double turned = AnimationTickHolder.getRenderTime(partialTick) * tank.getSpeed() / 4 % 360;
        SuperByteBufferCache.partial(cogs(netherite))
            .rotateCentered((float) Math.toRadians(180 - facing), EnumFacing.Axis.Y)
            .translate(0, 6.5F / 16, 11F / 16)
            .rotate((float) Math.toRadians(turned), EnumFacing.Axis.X)
            .translate(0, -6.5F / 16, -11F / 16)
            .light(packedLight)
            .renderInto(pose, consumer);
    }

    static PartialModel shaft(boolean netherite) {
        return netherite ? AllPartialModels.NETHERITE_BACKTANK_SHAFT : AllPartialModels.COPPER_BACKTANK_SHAFT;
    }

    static PartialModel cogs(boolean netherite) {
        return netherite ? AllPartialModels.NETHERITE_BACKTANK_COGS : AllPartialModels.COPPER_BACKTANK_COGS;
    }
}
