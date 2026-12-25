/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.actors.seat;

import net.minecraft.block.BlockSlab;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import zone.rong.prompt.api.behaviour.MovementBehaviour;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;

/** A seat that passes through something solid leaves its rider on top of it. */
public class SeatMovementBehaviour implements MovementBehaviour {

    @Override
    public void visitNewPosition(MovementContext context, BlockPos pos) {
        AbstractContraptionEntity entity = context.contraption.entity;
        if (context.world.isRemote || entity == null) {
            return;
        }
        IBlockState state = context.world.getBlockState(pos);
        boolean slab = state.getBlock() instanceof BlockSlab block && !block.isDouble()
            && state.getValue(BlockSlab.HALF) == BlockSlab.EnumBlockHalf.BOTTOM;
        if (!slab && !state.isOpaqueCube()) {
            return;
        }
        Entity rider = entity.getSeated(context.contraption.getSeats().indexOf(context.localPos));
        if (rider != null) {
            entity.ejectPassenger(rider, new Vec3d(pos).add(0.5, slab ? 0.5 : 1, 0.5));
        }
    }
}
