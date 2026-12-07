/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions.actors.harvester;

import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.api.behaviour.MovementBehaviour;
import zone.rong.prompt.content.contraptions.actors.AttachedActorBlock;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * A harvester riding a contraption, which cuts whatever crop it passes over.
 *
 * <p>Which blocks it cuts and what it leaves behind is {@link HarvesterLogic}; this is only the
 * part that needs a moving structure.
 */
public class HarvesterMovementBehaviour implements MovementBehaviour {

    @Override
    public boolean isActive(MovementContext context) {
        return MovementBehaviour.super.isActive(context)
            && !VecHelper.isVecPointingTowards(context.relativeMotion,
                context.state.getValue(AttachedActorBlock.FACING).getOpposite());
    }

    @Override
    public Vec3d getActiveAreaOffset(MovementContext context) {
        return new Vec3d(context.state.getValue(AttachedActorBlock.FACING).getDirectionVec())
            .scale(0.45D);
    }

    @Override
    public void visitNewPosition(MovementContext context, BlockPos pos) {
        World world = context.world;
        if (world.isRemote) {
            return;
        }

        IBlockState visited = world.getBlockState(pos);
        if (world.isAirBlock(pos) || !HarvesterLogic.isHarvestable(world, pos, visited)) {
            return;
        }

        this.collectDrops(context, pos, visited);

        IBlockState cut = HarvesterLogic.cutCrop(world, pos, visited);
        world.setBlockState(pos, cut.getBlock().canPlaceBlockAt(world, pos) ? cut
            : Blocks.AIR.getDefaultState());
    }
}
