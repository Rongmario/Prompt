/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.drill;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.content.kinetics.base.BlockBreakingMovementBehaviour;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * A drill riding a contraption, which breaks the block in front of it.
 */
public class DrillMovementBehaviour extends BlockBreakingMovementBehaviour {

    private static final DamageSource DAMAGE_SOURCE = new DamageSource("create.drill");

    @Override
    public boolean isActive(MovementContext context) {
        // Pulling the structure back out of its own hole must not re-break what is behind it.
        return super.isActive(context) && !VecHelper.isVecPointingTowards(context.relativeMotion,
            context.state.getValue(DrillBlock.FACING).getOpposite());
    }

    @Override
    public Vec3d getActiveAreaOffset(MovementContext context) {
        return new Vec3d(context.state.getValue(DrillBlock.FACING).getDirectionVec()).scale(0.65D);
    }

    @Override
    protected DamageSource getDamageSource() {
        return DAMAGE_SOURCE;
    }

    @Override
    public boolean canBreak(World world, BlockPos breakingPos, IBlockState state) {
        return super.canBreak(world, breakingPos, state)
            && state.getCollisionBoundingBox(world, breakingPos) != null;
    }
}
