/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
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
    public void parts(SimpleKineticBlockEntity blockEntity, IBlockState state, KineticParts parts) {
        IBlockState bracket = blockEntity.getBehaviour(BracketedBlockEntityBehaviour.TYPE).getBracket();
        if (bracket != null) {
            parts.still(SuperByteBufferCache.block(bracket));
        }
        if (!(state.getBlock() instanceof ICogWheel cog)) {
            super.parts(blockEntity, state, parts);
            return;
        }

        EnumFacing.Axis axis = axisOf(state);
        float speed = blockEntity.getSpeed();
        float offset = angleOffset(blockEntity, axis);
        boolean encased = state.getBlock() instanceof EncasedCogwheelBlock;
        if (!encased && cog.isSmallCog()) {
            parts.turning(SuperByteBufferCache.block(state), axis, speed, offset);
            return;
        }

        EnumFacing along = EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, axis);
        parts.turning(SuperByteBufferCache.partialFacingVertical(
                cog.isLargeCog() ? AllPartialModels.SHAFTLESS_LARGE_COGWHEEL
                    : AllPartialModels.SHAFTLESS_COGWHEEL, along),
            axis, speed, offset);

        float shaftOffset = shaftOffset(blockEntity, axis);
        if (!encased) {
            parts.turning(SuperByteBufferCache.partialFacingVertical(AllPartialModels.COGWHEEL_SHAFT, along),
                axis, speed, shaftOffset);
            return;
        }
        for (EnumFacing end : new EnumFacing[] { along, along.getOpposite() }) {
            if (cog.hasShaftTowards(blockEntity.getWorld(), blockEntity.getPos(), state, end)) {
                parts.turning(SuperByteBufferCache.partialFacing(AllPartialModels.SHAFT_HALF, end), axis, speed,
                    shaftOffset);
            }
        }
    }
}
