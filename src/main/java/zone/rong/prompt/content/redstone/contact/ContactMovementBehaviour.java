/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.contact;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.api.behaviour.MovementBehaviour;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;

/**
 * A contact riding a structure powers a fixed one it passes, and lets go once it has moved on.
 *
 * <p>The contact it powered is remembered rather than searched for again, because by the time it
 * has to be released the structure is somewhere else entirely.
 */
public class ContactMovementBehaviour implements MovementBehaviour {

    private static final String LAST_CONTACT = "LastContact";

    /** Reaches just past its own face, which is where a contact it meets would be. */
    @Override
    public Vec3d getActiveAreaOffset(MovementContext context) {
        return new Vec3d(context.state.getValue(RedstoneContactBlock.FACING).getDirectionVec())
            .scale(0.65D);
    }

    @Override
    public void visitNewPosition(MovementContext context, BlockPos pos) {
        World world = context.world;
        if (world.isRemote || context.firstMovement) {
            return;
        }

        this.releaseLastContact(context);
        IBlockState visited = world.getBlockState(pos);
        if (!RedstoneContactBlock.isContact(visited)) {
            return;
        }

        Vec3d facingVec = context.rotation.apply(
            new Vec3d(context.state.getValue(RedstoneContactBlock.FACING).getDirectionVec()));
        EnumFacing direction = EnumFacing.getFacingFromVector((float) facingVec.x,
            (float) facingVec.y, (float) facingVec.z);
        if (RedstoneContactBlock.facingOf(visited) != direction.getOpposite()) {
            return;
        }

        if (visited.getBlock() instanceof RedstoneContactBlock) {
            world.setBlockState(pos,
                visited.withProperty(RedstoneContactBlock.POWERED, true));
        }
        context.data.setLong(LAST_CONTACT, pos.toLong());
    }

    @Override
    public void stopMoving(MovementContext context) {
        this.releaseLastContact(context);
    }

    @Override
    public void cancelStall(MovementContext context) {
        MovementBehaviour.super.cancelStall(context);
        this.releaseLastContact(context);
    }

    private void releaseLastContact(MovementContext context) {
        if (!context.data.hasKey(LAST_CONTACT)) {
            return;
        }
        BlockPos last = BlockPos.fromLong(context.data.getLong(LAST_CONTACT));
        context.data.removeTag(LAST_CONTACT);

        IBlockState state = context.world.getBlockState(last);
        if (state.getBlock() instanceof RedstoneContactBlock contact) {
            context.world.scheduleUpdate(last, contact, 1);
        }
    }
}
