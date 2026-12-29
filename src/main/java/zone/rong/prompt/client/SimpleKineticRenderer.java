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
import zone.rong.prompt.content.decoration.girder.BracketedBlockEntityBehaviour;
import zone.rong.prompt.content.kinetics.base.SimpleKineticBlockEntity;
import zone.rong.prompt.content.kinetics.simpleRelays.ICogWheel;
import zone.rong.prompt.content.kinetics.simpleRelays.encased.EncasedCogwheelBlock;

/**
 * Shafts and cogwheels, bare or encased.
 *
 * <p>A large cogwheel is drawn apart from its shaft, because its teeth are set off by less than a
 * shaft is and the shaft has to line up with the next one along.
 */
@SideOnly(Side.CLIENT)
public final class SimpleKineticRenderer extends ShaftRenderer<SimpleKineticBlockEntity> {

    @Override
    protected void renderSafe(SimpleKineticBlockEntity blockEntity, IBlockState state,
                              float partialTick, PoseStack pose, VertexConsumer consumer,
                              int packedLight) {
        IBlockState bracket = blockEntity.getBehaviour(BracketedBlockEntityBehaviour.TYPE).getBracket();
        if (bracket != null) {
            SuperByteBufferCache.block(bracket)
                .light(packedLight)
                .renderInto(pose, consumer);
        }
        if (!(state.getBlock() instanceof ICogWheel cog)) {
            super.renderSafe(blockEntity, state, partialTick, pose, consumer, packedLight);
            return;
        }

        EnumFacing.Axis axis = axisOf(state);
        float speed = blockEntity.getSpeed();
        float angle = angle(blockEntity, partialTick, speed);
        boolean encased = state.getBlock() instanceof EncasedCogwheelBlock;
        if (!encased && cog.isSmallCog()) {
            renderRotating(SuperByteBufferCache.block(state), blockEntity, axis, angle, pose,
                consumer, packedLight);
            return;
        }

        EnumFacing along = EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, axis);
        renderRotating(SuperByteBufferCache.partialFacingVertical(
                cog.isLargeCog() ? AllPartialModels.SHAFTLESS_LARGE_COGWHEEL
                    : AllPartialModels.SHAFTLESS_COGWHEEL, along),
            blockEntity, axis, angle, pose, consumer, packedLight);

        float shaftAngle = angle(partialTick, speed) + shaftOffset(blockEntity, axis);
        if (!encased) {
            renderRotating(SuperByteBufferCache.partialFacingVertical(
                    AllPartialModels.COGWHEEL_SHAFT, along),
                blockEntity, axis, shaftAngle, pose, consumer, packedLight);
            return;
        }
        for (EnumFacing end : new EnumFacing[] { along, along.getOpposite() }) {
            if (cog.hasShaftTowards(blockEntity.getWorld(), blockEntity.getPos(), state, end)) {
                renderRotating(SuperByteBufferCache.partialFacing(AllPartialModels.SHAFT_HALF, end),
                    blockEntity, axis, shaftAngle, pose, consumer, packedLight);
            }
        }
    }
}
