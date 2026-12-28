/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client.connected;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jspecify.annotations.Nullable;

/** Which of a block's textures join up, and with which neighbours. */
@SideOnly(Side.CLIENT)
public abstract class CTBehaviour {

    /** Null leaves the face as the model has it. */
    public abstract @Nullable CTShift getShift(IBlockState state, EnumFacing face);

    public boolean connectsTo(IBlockState state, IBlockState other, IBlockAccess world, BlockPos pos,
                              BlockPos otherPos, EnumFacing face) {
        return state.getBlock() == other.getBlock()
            && !this.isBeingBlocked(state, world, pos, otherPos, face);
    }

    /** A block in front of the neighbour that joins this one covers the seam between them. */
    protected boolean isBeingBlocked(IBlockState state, IBlockAccess world, BlockPos pos,
                                     BlockPos otherPos, EnumFacing face) {
        BlockPos blockingPos = otherPos.offset(face);
        IBlockState blocking = world.getBlockState(blockingPos);
        EnumFacing.Axis axis = face.getAxis();
        if (!blocking.isSideSolid(world, blockingPos, face.getOpposite())
            || along(axis, pos) != along(axis, otherPos)) {
            return false;
        }
        return this.connectsTo(state, blocking.getActualState(world, blockingPos), world, pos,
            blockingPos, face);
    }

    private static int along(EnumFacing.Axis axis, BlockPos pos) {
        return axis == EnumFacing.Axis.X ? pos.getX() : axis == EnumFacing.Axis.Y ? pos.getY() : pos.getZ();
    }

    protected boolean reverseUVs(IBlockState state, EnumFacing face) {
        return false;
    }

    protected boolean reverseUVsHorizontally(IBlockState state, EnumFacing face) {
        return this.reverseUVs(state, face);
    }

    protected boolean reverseUVsVertically(IBlockState state, EnumFacing face) {
        return this.reverseUVs(state, face);
    }

    /** The way the sheet's right runs in the world on that face. */
    protected EnumFacing right(IBlockState state, EnumFacing face) {
        EnumFacing right = face.getAxis() == EnumFacing.Axis.X ? EnumFacing.SOUTH : EnumFacing.WEST;
        if (face.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE) {
            right = right.getOpposite();
        }
        if (face == EnumFacing.DOWN) {
            right = right.getOpposite();
        }
        return this.reverseUVsHorizontally(state, face) ? right.getOpposite() : right;
    }

    /** The way the sheet's top points in the world on that face. */
    protected EnumFacing up(IBlockState state, EnumFacing face) {
        EnumFacing up = face.getAxis().isHorizontal() ? EnumFacing.UP : EnumFacing.NORTH;
        if (face == EnumFacing.DOWN) {
            up = up.getOpposite();
        }
        return this.reverseUVsVertically(state, face) ? up.getOpposite() : up;
    }

    /** The {@link CTType} bits of the neighbours a face joins. */
    public final int joined(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing face) {
        EnumFacing right = this.right(state, face);
        EnumFacing up = this.up(state, face);

        int joined = 0;
        EnumFacing left = right.getOpposite();
        EnumFacing down = up.getOpposite();
        if (this.test(world, pos, state, face, pos.offset(up))) {
            joined |= CTType.UP;
        }
        if (this.test(world, pos, state, face, pos.offset(down))) {
            joined |= CTType.DOWN;
        }
        if (this.test(world, pos, state, face, pos.offset(left))) {
            joined |= CTType.LEFT;
        }
        if (this.test(world, pos, state, face, pos.offset(right))) {
            joined |= CTType.RIGHT;
        }
        joined |= this.corner(world, pos, state, face, up, left, joined,
            CTType.UP | CTType.LEFT, CTType.TOP_LEFT);
        joined |= this.corner(world, pos, state, face, up, right, joined,
            CTType.UP | CTType.RIGHT, CTType.TOP_RIGHT);
        joined |= this.corner(world, pos, state, face, down, left, joined,
            CTType.DOWN | CTType.LEFT, CTType.BOTTOM_LEFT);
        joined |= this.corner(world, pos, state, face, down, right, joined,
            CTType.DOWN | CTType.RIGHT, CTType.BOTTOM_RIGHT);
        return joined;
    }

    private int corner(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing face,
                       EnumFacing vertical, EnumFacing horizontal, int joined, int sides, int corner) {
        return (joined & sides) == sides
            && this.test(world, pos, state, face, pos.offset(vertical).offset(horizontal)) ? corner : 0;
    }

    private boolean test(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing face,
                         BlockPos target) {
        IBlockState other = world.getBlockState(target).getActualState(world, target);
        return this.connectsTo(state, other, world, pos, target, face);
    }
}
