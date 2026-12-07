/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.saw;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.content.kinetics.base.BlockBreakingMovementBehaviour;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * A saw riding a contraption, which cuts the block in front of it.
 *
 * <p>Create fells a whole tree from one cut through its own {@code TreeCutter}, which Prompt has
 * not ported, so a moving saw takes one block at a time. See {@code docs/divergences.md}.
 */
public class SawMovementBehaviour extends BlockBreakingMovementBehaviour {

    private static final DamageSource DAMAGE_SOURCE = new DamageSource("create.saw");

    @Override
    public boolean isActive(MovementContext context) {
        return super.isActive(context) && !VecHelper.isVecPointingTowards(context.relativeMotion,
            context.state.getValue(SawBlock.FACING).getOpposite());
    }

    @Override
    public Vec3d getActiveAreaOffset(MovementContext context) {
        return new Vec3d(context.state.getValue(SawBlock.FACING).getDirectionVec()).scale(0.65D);
    }

    @Override
    public void visitNewPosition(MovementContext context, BlockPos pos) {
        super.visitNewPosition(context, pos);

        // A blade turned to face up or down cuts nothing, so it must not hold the structure still.
        Vec3d facing = context.rotation.apply(
            new Vec3d(context.state.getValue(SawBlock.FACING).getDirectionVec()));
        EnumFacing closest = EnumFacing.getFacingFromVector((float) facing.x, (float) facing.y,
            (float) facing.z);
        if (closest.getAxis().isVertical() && context.data.hasKey("BreakingPos")) {
            context.data.removeTag("BreakingPos");
            context.stall = false;
        }
    }

    @Override
    protected DamageSource getDamageSource() {
        return DAMAGE_SOURCE;
    }

    @Override
    public boolean canBreak(World world, BlockPos breakingPos, IBlockState state) {
        return super.canBreak(world, breakingPos, state) && SawBlockEntity.isSawable(state);
    }
}
