/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.chassis;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.Set;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.api.contraption.BlockMovementChecks;
import zone.rong.prompt.content.contraptions.StructureTransform;
import zone.rong.prompt.content.contraptions.TransformableBlockEntity;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/**
 * Holds a chassis block's range and its sticky faces, and answers which blocks the chassis drags
 * along when something moves it.
 *
 * <p>The sticky faces live here rather than in the block state because the radial chassis has four
 * of them across three axes, which overruns a metadata byte. See {@link AbstractChassisBlock}.
 */
public class ChassisBlockEntity extends SmartBlockEntity implements TransformableBlockEntity {

    private static final String RANGE_KEY = "Range";
    private static final String STICKY_KEY = "Sticky";

    private int range = KineticsConfig.MAX_CHASSIS_RANGE / 2;

    /** One bit per {@link EnumFacing#ordinal()}. */
    private int sticky;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    public int getRange() {
        return this.range;
    }

    public boolean isSticky(EnumFacing face) {
        return (this.sticky & 1 << face.ordinal()) != 0;
    }

    public void setSticky(EnumFacing face, boolean value) {
        int updated = value ? this.sticky | 1 << face.ordinal()
            : this.sticky & ~(1 << face.ordinal());
        if (updated == this.sticky) {
            return;
        }
        this.sticky = updated;
        this.notifyUpdate();
    }

    /**
     * Create scrolls the range in a value box. Clicking steps it up and wraps at the maximum.
     */
    public int cycleRange() {
        this.range = this.range % KineticsConfig.MAX_CHASSIS_RANGE + 1;
        this.notifyUpdate();
        return this.range;
    }

    @Override
    public void transform(TileEntity blockEntity, StructureTransform transform) {
        int rotated = 0;
        for (EnumFacing face : EnumFacing.VALUES) {
            if (this.isSticky(face)) {
                rotated |= 1 << transform.rotateFacing(transform.mirrorFacing(face)).ordinal();
            }
        }
        this.sticky = rotated;
    }

    /**
     * The positions this chassis pulls into a contraption. {@code forcedMovement} is the direction
     * whatever moves the chassis is pushing it, which a non-sticky face follows anyway.
     */
    public List<BlockPos> getIncludedBlockPositions(EnumFacing forcedMovement) {
        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof AbstractChassisBlock block)) {
            return Collections.emptyList();
        }
        return block instanceof RadialChassisBlock ? this.radialPositions(state)
            : this.linearPositions(state, block, forcedMovement);
    }

    /**
     * Every chassis reachable from this one through matching neighbours. Create uses it to scroll a
     * whole group's range at once; the capture search uses it to find the group's extent.
     */
    public List<ChassisBlockEntity> collectChassisGroup() {
        Queue<BlockPos> frontier = new LinkedList<>();
        List<ChassisBlockEntity> collected = new ArrayList<>();
        Set<BlockPos> visited = new HashSet<>();
        frontier.add(this.pos);

        while (!frontier.isEmpty()) {
            BlockPos current = frontier.poll();
            if (!visited.add(current)) {
                continue;
            }
            if (this.world.getTileEntity(current) instanceof ChassisBlockEntity chassis) {
                collected.add(chassis);
                chassis.addAttachedChasses(frontier, visited);
            }
        }
        return collected;
    }

    /**
     * @return whether the whole neighbourhood was loaded, so a caller can refuse to act on a
     *     partial answer
     */
    public boolean addAttachedChasses(Collection<BlockPos> frontier, Set<BlockPos> visited) {
        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof AbstractChassisBlock)) {
            return false;
        }
        EnumFacing.Axis axis = state.getValue(AbstractChassisBlock.AXIS);

        // A radial chassis only chains along its own axis, since that is the shaft it sits on.
        if (state.getBlock() instanceof RadialChassisBlock) {
            for (int offset : new int[] { -1, 1 }) {
                BlockPos current = this.pos.offset(
                    EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, axis), offset);
                if (!this.world.isBlockLoaded(current)) {
                    return false;
                }
                IBlockState neighbour = this.world.getBlockState(current);
                if (!(neighbour.getBlock() instanceof RadialChassisBlock)) {
                    continue;
                }
                if (axis != neighbour.getValue(AbstractChassisBlock.AXIS)) {
                    continue;
                }
                if (!visited.contains(current)) {
                    frontier.add(current);
                }
            }
            return true;
        }

        for (EnumFacing offset : EnumFacing.VALUES) {
            BlockPos current = this.pos.offset(offset);
            if (visited.contains(current)) {
                continue;
            }
            if (!this.world.isBlockLoaded(current)) {
                return false;
            }
            IBlockState neighbour = this.world.getBlockState(current);
            if (!LinearChassisBlock.isChassis(neighbour)
                || !LinearChassisBlock.sameKind(state, neighbour)
                || neighbour.getValue(AbstractChassisBlock.AXIS) != axis) {
                continue;
            }
            frontier.add(current);
        }
        return true;
    }

    private List<BlockPos> linearPositions(IBlockState state, AbstractChassisBlock block,
                                           EnumFacing forcedMovement) {
        List<BlockPos> positions = new ArrayList<>();
        EnumFacing.Axis axis = state.getValue(AbstractChassisBlock.AXIS);
        EnumFacing facing =
            EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, axis);

        for (int offset : new int[] { 1, -1 }) {
            if (offset == -1) {
                facing = facing.getOpposite();
            }

            // A face only pulls what is behind it when it is sticky. Pushing needs no glue.
            boolean sticky = this.isSticky(facing);
            if (forcedMovement != facing && !sticky) {
                continue;
            }

            for (int distance = 1; distance <= this.range; distance++) {
                BlockPos current = this.pos.offset(facing, distance);
                IBlockState currentState = this.world.getBlockState(current);

                if (!BlockMovementChecks.isMovementNecessary(currentState, this.world, current)) {
                    break;
                }
                if (BlockMovementChecks.isBrittle(currentState)) {
                    break;
                }

                positions.add(current);

                if (BlockMovementChecks.isNotSupportive(this.world, current, facing)) {
                    break;
                }
            }
        }
        return positions;
    }

    /**
     * A flood fill out of each sticky side, in the plane perpendicular to the axis, bounded by the
     * range as a radius rather than a distance along one line.
     */
    private List<BlockPos> radialPositions(IBlockState state) {
        List<BlockPos> positions = new ArrayList<>();
        EnumFacing.Axis axis = state.getValue(AbstractChassisBlock.AXIS);

        for (EnumFacing facing : EnumFacing.VALUES) {
            if (facing.getAxis() == axis || !this.isSticky(facing)) {
                continue;
            }

            List<BlockPos> frontier = new LinkedList<>();
            Set<BlockPos> visited = new HashSet<>();
            frontier.add(this.pos.offset(facing));

            while (!frontier.isEmpty()) {
                BlockPos current = frontier.remove(0);
                if (visited.contains(current)) {
                    continue;
                }
                if (current.distanceSq(this.pos) > (this.range + 0.5D) * (this.range + 0.5D)) {
                    continue;
                }

                IBlockState currentState = this.world.getBlockState(current);
                if (!BlockMovementChecks.isMovementNecessary(currentState, this.world, current)
                    || BlockMovementChecks.isBrittle(currentState)) {
                    continue;
                }

                visited.add(current);
                if (!current.equals(this.pos)) {
                    positions.add(current);
                }

                for (EnumFacing offset : EnumFacing.VALUES) {
                    if (offset.getAxis() == axis) {
                        continue;
                    }
                    if (current.equals(this.pos) && offset != facing) {
                        continue;
                    }
                    if (BlockMovementChecks.isNotSupportive(this.world, current, offset)) {
                        continue;
                    }
                    frontier.add(current.offset(offset));
                }
            }
        }
        return positions;
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.range = tag.hasKey(RANGE_KEY) ? tag.getInteger(RANGE_KEY) : KineticsConfig.MAX_CHASSIS_RANGE / 2;
        this.sticky = tag.getInteger(STICKY_KEY);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger(RANGE_KEY, this.range);
        tag.setInteger(STICKY_KEY, this.sticky);
        return super.write(tag, clientPacket);
    }
}
