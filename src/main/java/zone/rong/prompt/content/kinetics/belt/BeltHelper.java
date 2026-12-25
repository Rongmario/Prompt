/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.belt;

import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;

/**
 * Turns a position along a belt run into a world position, and back.
 *
 * <p>An offset is measured in blocks from the start of the run, so 0.5 is the centre of the first
 * segment. Everything that rides a belt is tracked by offset rather than by position.
 */
public final class BeltHelper {

    private BeltHelper() {}

    public static BeltBlockEntity getSegmentBE(IBlockAccess world, BlockPos pos) {
        if (world instanceof World level && !level.isBlockLoaded(pos)) {
            return null;
        }
        TileEntity blockEntity = world.getTileEntity(pos);
        return blockEntity instanceof BeltBlockEntity belt ? belt : null;
    }

    public static BeltBlockEntity getControllerBE(IBlockAccess world, BlockPos pos) {
        BeltBlockEntity segment = getSegmentBE(world, pos);
        if (segment == null || segment.getControllerPos() == null) {
            return null;
        }
        return getSegmentBE(world, segment.getControllerPos());
    }

    public static BeltBlockEntity getBeltForOffset(BeltBlockEntity controller, float offset) {
        return getBeltAtSegment(controller, (int) Math.floor(offset));
    }

    public static BeltBlockEntity getBeltAtSegment(BeltBlockEntity controller, int segment) {
        return getSegmentBE(controller.getWorld(), getPositionForOffset(controller, segment));
    }

    public static BlockPos getPositionForOffset(BeltBlockEntity controller, int offset) {
        BlockPos pos = controller.getPos();
        Vec3i step = controller.getBeltFacing().getDirectionVec();
        int verticality = verticality(BeltBlock.getSlope(controller.getBlockState()));

        return pos.add(offset * step.getX(),
            MathHelper.clamp(offset, 0, controller.beltLength - 1) * verticality,
            offset * step.getZ());
    }

    /**
     * The centre of the belt surface at the given offset, which is where a carried item sits.
     */
    public static Vec3d getVectorForOffset(BeltBlockEntity controller, float offset) {
        BeltSlope slope = BeltBlock.getSlope(controller.getBlockState());
        float verticalMovement = verticality(slope);
        if (offset < 0.5F) {
            verticalMovement = 0;
        }
        verticalMovement = verticalMovement * (Math.min(offset, controller.beltLength - 0.5F) - 0.5F);

        BlockPos pos = controller.getPos();
        Vec3d centre = new Vec3d(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);

        Vec3i facing = controller.getBeltFacing().getDirectionVec();
        Vec3d horizontalMovement = slope == BeltSlope.VERTICAL ? Vec3d.ZERO
            : new Vec3d(facing.getX(), facing.getY(), facing.getZ()).scale(offset - 0.5F);

        return centre.add(horizontalMovement).add(0, verticalMovement, 0);
    }

    /**
     * A unit step along the run, before the direction of rotation is applied.
     */
    public static Vec3d getBeltVector(IBlockState state) {
        BeltSlope slope = BeltBlock.getSlope(state);
        EnumFacing facing = state.getValue(HorizontalKineticBlock.HORIZONTAL_FACING);
        if (slope == BeltSlope.VERTICAL) {
            return new Vec3d(0, facing.getAxisDirection().getOffset(), 0);
        }
        Vec3i step = facing.getDirectionVec();
        return new Vec3d(step.getX(), verticality(slope), step.getZ());
    }

    private static int verticality(BeltSlope slope) {
        return slope == BeltSlope.DOWNWARD ? -1 : slope == BeltSlope.UPWARD ? 1 : 0;
    }
}
