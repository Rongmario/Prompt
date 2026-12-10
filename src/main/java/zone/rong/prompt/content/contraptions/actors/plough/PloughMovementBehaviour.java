/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions.actors.plough;

import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.api.behaviour.MovementBehaviour;
import zone.rong.prompt.content.contraptions.actors.AttachedActorBlock;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;

/**
 * A plough riding a contraption. It shoves entities aside and clears the soft blocks it passes
 * through.
 *
 * <p>Create's plough also tills farmland, flattens paths and pushes entities along a curve read
 * from the contraption's motion. Prompt clears plants and snow and gives entities a nudge. See
 * {@code docs/divergences.md}.
 */
public class PloughMovementBehaviour implements MovementBehaviour {

    /** How hard a block may be before the plough leaves it alone. */
    private static final float MAX_HARDNESS = 0.2F;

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
        if (!world.isAirBlock(pos)) {
            float hardness = world.getBlockState(pos)
                .getBlockHardness(world, pos);
            if (hardness >= 0 && hardness <= MAX_HARDNESS) {
                world.destroyBlock(pos, true);
            }
        }

        Vec3d motion = context.relativeMotion;
        if (motion.lengthSquared() < 1.0E-4D) {
            return;
        }
        List<Entity> pushed = world.getEntitiesWithinAABB(Entity.class,
            new AxisAlignedBB(pos).grow(0.25D));
        for (Entity entity : pushed) {
            entity.addVelocity(motion.x * 2, 0.1D, motion.z * 2);
        }
    }
}
