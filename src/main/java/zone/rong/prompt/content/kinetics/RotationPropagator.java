/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics;

import java.util.LinkedList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.content.kinetics.base.DirectionalShaftHalvesBlockEntity;
import zone.rong.prompt.content.kinetics.base.IRotate;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.kinetics.chainDrive.ChainDriveBlock;
import zone.rong.prompt.content.kinetics.chainDrive.ChainDriveBlockEntity;
import zone.rong.prompt.content.kinetics.gearbox.GearboxBlockEntity;
import zone.rong.prompt.content.kinetics.simpleRelays.CogWheelBlock;
import zone.rong.prompt.content.kinetics.simpleRelays.ICogWheel;
import zone.rong.prompt.content.kinetics.speedController.SpeedControllerBlock;
import zone.rong.prompt.content.kinetics.speedController.SpeedControllerBlockEntity;
import zone.rong.prompt.content.kinetics.transmission.SplitShaftBlockEntity;
import zone.rong.prompt.foundation.utility.AxisHelper;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/**
 * Works out which kinetic components are connected and what speed each one turns at.
 *
 * <p>A network is a tree. Every component other than the generator has a {@code source}, the
 * neighbour it took its speed from, and the speed is the source's speed times a ratio that depends
 * on how the two meet. A shaft passes rotation straight through, two meshed cogwheels reverse it,
 * and a large cogwheel against a small one doubles or halves it.
 *
 * <p>Two situations break the build rather than resolve. Two sources driving the same tree in
 * opposite directions, and a speed above the configured maximum. Both destroy the offending block,
 * which is how Create tells the player the contraption cannot work.
 *
 * <p>A large cogwheel on a speed controller is the one pair whose speed is not a ratio of the
 * source's. Each side asks the controller what it should be turning at instead.
 */
public final class RotationPropagator {

    /**
     * A component that keeps starting, stopping or reversing is in a loop the build cannot settle.
     */
    private static final int MAX_FLICKER_SCORE = 128;

    private RotationPropagator() {}

    /**
     * Brings a newly placed component into the network.
     */
    public static void handleAdded(World world, BlockPos pos, KineticBlockEntity added) {
        if (world.isRemote || !world.isBlockLoaded(pos)) {
            return;
        }
        propagateNewSource(added);
    }

    /**
     * Cuts a removed component out, and lets anything that depended on it look for a new source.
     */
    public static void handleRemoved(World world, BlockPos pos, KineticBlockEntity removed) {
        if (world.isRemote || removed == null || removed.getTheoreticalSpeed() == 0) {
            return;
        }

        for (BlockPos neighbourPos : getFormerNeighbourLocations(removed)) {
            IBlockState neighbourState = world.getBlockState(neighbourPos);
            if (!(neighbourState.getBlock() instanceof IRotate)) {
                continue;
            }
            TileEntity blockEntity = world.getTileEntity(neighbourPos);
            if (!(blockEntity instanceof KineticBlockEntity neighbour)) {
                continue;
            }
            if (!neighbour.hasSource() || !neighbour.source.equals(pos)) {
                continue;
            }
            propagateMissingSource(neighbour);
        }
    }

    public static boolean isConnected(KineticBlockEntity from, KineticBlockEntity to) {
        IBlockState stateFrom = from.getBlockState();
        IBlockState stateTo = to.getBlockState();
        return isLargeCogToSpeedController(stateFrom, stateTo, to.getPos().subtract(from.getPos()))
            || getRotationSpeedModifier(from, to) != 0
            || from.isCustomConnection(to, stateFrom, stateTo);
    }

    /**
     * How the target's speed relates to this component's, or zero when the two are not connected.
     * An axis connection is 1, two meshed cogwheels are -1.
     */
    private static float getRotationSpeedModifier(KineticBlockEntity from, KineticBlockEntity to) {
        IBlockState stateFrom = from.getBlockState();
        IBlockState stateTo = to.getBlockState();

        Block fromBlock = stateFrom.getBlock();
        Block toBlock = stateTo.getBlock();
        if (!(fromBlock instanceof IRotate definitionFrom) || !(toBlock instanceof IRotate definitionTo)) {
            return 0;
        }

        BlockPos diff = to.getPos().subtract(from.getPos());
        EnumFacing direction = EnumFacing.getFacingFromVector(diff.getX(), diff.getY(), diff.getZ());
        World world = from.getWorld();

        // Directly along one axis, rather than diagonally.
        boolean alignedAxes = true;
        for (EnumFacing.Axis axis : AxisHelper.AXES) {
            if (axis != direction.getAxis() && AxisHelper.choose(axis, diff) != 0) {
                alignedAxes = false;
            }
        }

        boolean connectedByAxis = alignedAxes
            && definitionFrom.hasShaftTowards(world, from.getPos(), stateFrom, direction)
            && definitionTo.hasShaftTowards(world, to.getPos(), stateTo, direction.getOpposite());

        boolean connectedByGears = ICogWheel.isSmallCog(stateFrom) && ICogWheel.isSmallCog(stateTo);

        float custom = from.propagateRotationTo(to, stateFrom, stateTo, diff, connectedByAxis, connectedByGears);
        if (custom != 0) {
            return custom;
        }

        if (connectedByAxis) {
            // Each end gets a say in what the connection does to the rotation. The target's say is
            // inverted, because its modifier describes rotation leaving it rather than entering.
            float axisModifier = getAxisModifier(to, direction.getOpposite());
            if (axisModifier != 0) {
                axisModifier = 1 / axisModifier;
            }
            return getAxisModifier(from, direction) * axisModifier;
        }

        // A row of chain drives all turn together, and a chain gearshift in the row scales it.
        if (fromBlock instanceof ChainDriveBlock && toBlock instanceof ChainDriveBlock) {
            if (!(from instanceof ChainDriveBlockEntity driveFrom)
                || !(to instanceof ChainDriveBlockEntity driveTo)) {
                return 0;
            }
            return ChainDriveBlock.areBlocksConnected(driveFrom, driveTo, direction)
                ? ChainDriveBlock.getRotationSpeedModifier(from, to) : 0;
        }

        if (isLargeToLargeGear(stateFrom, stateTo, diff)) {
            EnumFacing.Axis sourceAxis = stateFrom.getValue(CogWheelBlock.AXIS);
            EnumFacing.Axis targetAxis = stateTo.getValue(CogWheelBlock.AXIS);
            int sourceAxisDiff = AxisHelper.choose(sourceAxis, diff);
            int targetAxisDiff = AxisHelper.choose(targetAxis, diff);
            return sourceAxisDiff > 0 ^ targetAxisDiff > 0 ? -1 : 1;
        }

        // A large cogwheel has twice the teeth, so it turns half as fast as the small one it drives.
        if (ICogWheel.isLargeCog(stateFrom) && ICogWheel.isSmallCog(stateTo)
            && isLargeToSmallCog(stateFrom, stateTo, definitionTo, diff)) {
            return -2.0F;
        }
        if (ICogWheel.isLargeCog(stateTo) && ICogWheel.isSmallCog(stateFrom)
            && isLargeToSmallCog(stateTo, stateFrom, definitionFrom, diff)) {
            return -0.5F;
        }

        if (connectedByGears) {
            if (AxisHelper.manhattan(diff) != 1) {
                return 0;
            }
            if (ICogWheel.isLargeCog(stateTo)) {
                return 0;
            }
            // Two cogwheels sitting along their own axis are stacked, not meshed.
            if (direction.getAxis() == definitionFrom.getRotationAxis(stateFrom)) {
                return 0;
            }
            if (definitionFrom.getRotationAxis(stateFrom) == definitionTo.getRotationAxis(stateTo)) {
                return -1;
            }
        }

        return 0;
    }

    /**
     * What a component does to rotation passing out of the given face. A plain shaft does nothing,
     * a gearbox redirects and may reverse, a clutch or gearshift cuts or reverses.
     */
    private static float getAxisModifier(KineticBlockEntity be, EnumFacing direction) {
        // Without a source there is no "in" side, so there is nothing to redirect relative to.
        if (!be.hasSource() || !(be instanceof DirectionalShaftHalvesBlockEntity halves)) {
            return 1;
        }
        EnumFacing source = halves.getSourceFacing();

        if (be instanceof GearboxBlockEntity) {
            return GearboxBlockEntity.modifierFor(source, direction);
        }

        if (be instanceof SplitShaftBlockEntity split) {
            return split.getRotationSpeedModifier(direction);
        }

        return 1;
    }

    private static float getConveyedSpeed(KineticBlockEntity from, KineticBlockEntity to) {
        IBlockState stateFrom = from.getBlockState();
        IBlockState stateTo = to.getBlockState();

        if (isLargeCogToSpeedController(stateFrom, stateTo, to.getPos().subtract(from.getPos()))) {
            return SpeedControllerBlockEntity.getConveyedSpeed(from, to, true);
        }
        if (isLargeCogToSpeedController(stateTo, stateFrom, from.getPos().subtract(to.getPos()))) {
            return SpeedControllerBlockEntity.getConveyedSpeed(to, from, false);
        }

        return from.getTheoreticalSpeed() * getRotationSpeedModifier(from, to);
    }

    /**
     * A large cogwheel resting directly on a controller whose axis crosses the cogwheel's. The
     * two mesh there, which is the only way into or out of a controller.
     */
    private static boolean isLargeCogToSpeedController(IBlockState from, IBlockState to, BlockPos diff) {
        if (!ICogWheel.isLargeCog(from) || !(to.getBlock() instanceof SpeedControllerBlock)) {
            return false;
        }
        if (!diff.equals(BlockPos.ORIGIN.down())) {
            return false;
        }
        EnumFacing.Axis axis = from.getValue(CogWheelBlock.AXIS);
        return !axis.isVertical() && to.getValue(SpeedControllerBlock.HORIZONTAL_AXIS) != axis;
    }

    /**
     * Two large cogwheels mesh when their axes differ and they sit diagonally across both.
     */
    private static boolean isLargeToLargeGear(IBlockState from, IBlockState to, BlockPos diff) {
        if (!ICogWheel.isLargeCog(from) || !ICogWheel.isLargeCog(to)) {
            return false;
        }
        EnumFacing.Axis fromAxis = from.getValue(CogWheelBlock.AXIS);
        EnumFacing.Axis toAxis = to.getValue(CogWheelBlock.AXIS);
        if (fromAxis == toAxis) {
            return false;
        }
        for (EnumFacing.Axis axis : AxisHelper.AXES) {
            int axisDiff = AxisHelper.choose(axis, diff);
            if (axis == fromAxis || axis == toAxis) {
                if (axisDiff == 0) {
                    return false;
                }
            } else if (axisDiff != 0) {
                return false;
            }
        }
        return true;
    }

    /**
     * A small cogwheel meshes with a large one when it shares the large one's axis and sits
     * diagonally on the other two.
     */
    private static boolean isLargeToSmallCog(IBlockState from, IBlockState to, IRotate definitionTo,
                                             BlockPos diff) {
        EnumFacing.Axis axisFrom = from.getValue(CogWheelBlock.AXIS);
        if (axisFrom != definitionTo.getRotationAxis(to)) {
            return false;
        }
        if (AxisHelper.choose(axisFrom, diff) != 0) {
            return false;
        }
        for (EnumFacing.Axis axis : AxisHelper.AXES) {
            if (axis != axisFrom && Math.abs(AxisHelper.choose(axis, diff)) != 1) {
                return false;
            }
        }
        return true;
    }

    /**
     * Walks outward from a component that just gained speed, handing speed to everything it
     * reaches and taking over slower trees.
     */
    private static void propagateNewSource(KineticBlockEntity current) {
        BlockPos pos = current.getPos();
        World world = current.getWorld();

        for (KineticBlockEntity neighbour : getConnectedNeighbours(current)) {
            float speedOfCurrent = current.getTheoreticalSpeed();
            float speedOfNeighbour = neighbour.getTheoreticalSpeed();
            float newSpeed = getConveyedSpeed(current, neighbour);
            float oppositeSpeed = getConveyedSpeed(neighbour, current);

            if (newSpeed == 0 && oppositeSpeed == 0) {
                continue;
            }

            boolean incompatible = Math.signum(newSpeed) != Math.signum(speedOfNeighbour)
                && newSpeed != 0 && speedOfNeighbour != 0;

            // Checked in both directions, because either end can be the one that overspeeds.
            boolean tooFast = Math.abs(newSpeed) > KineticsConfig.MAX_ROTATION_SPEED
                || Math.abs(oppositeSpeed) > KineticsConfig.MAX_ROTATION_SPEED;

            if (tooFast || current.getFlickerScore() > MAX_FLICKER_SCORE || incompatible) {
                world.destroyBlock(pos, true);
                return;
            }

            // The neighbour is faster, so this component joins its tree instead.
            if (Math.abs(oppositeSpeed) > Math.abs(speedOfCurrent)) {
                float prevSpeed = current.getSpeed();
                current.setSource(neighbour.getPos());
                current.setSpeed(getConveyedSpeed(neighbour, current));
                current.onSpeedChanged(prevSpeed);
                current.sendData();
                propagateNewSource(current);
                return;
            }

            // This component is faster, so it takes the neighbour's tree over.
            if (Math.abs(newSpeed) >= Math.abs(speedOfNeighbour)) {
                // Overpowering a tree this component is already part of means the build loops back
                // on itself. A loop at one speed is fine, a loop that would change speed is not.
                if (!current.hasNetwork() || current.network.equals(neighbour.network)) {
                    float epsilon = Math.abs(speedOfNeighbour) / 256.0F / 256.0F;
                    if (Math.abs(newSpeed) > Math.abs(speedOfNeighbour) + epsilon) {
                        world.destroyBlock(pos, true);
                    }
                    continue;
                }

                if (current.hasSource() && current.source.equals(neighbour.getPos())) {
                    current.removeSource();
                }

                float prevSpeed = neighbour.getSpeed();
                neighbour.setSource(current.getPos());
                neighbour.setSpeed(getConveyedSpeed(current, neighbour));
                neighbour.onSpeedChanged(prevSpeed);
                neighbour.sendData();
                propagateNewSource(neighbour);
                continue;
            }

            if (Math.abs(neighbour.getTheoreticalSpeed() - newSpeed) <= 1.0E-4F) {
                continue;
            }

            float prevSpeed = neighbour.getSpeed();
            neighbour.setSpeed(newSpeed);
            neighbour.setSource(current.getPos());
            neighbour.onSpeedChanged(prevSpeed);
            neighbour.sendData();
            propagateNewSource(neighbour);
        }
    }

    /**
     * Clears the subtree that hung off a removed source, then restarts propagation from whichever
     * component in it still has a source of its own.
     */
    private static void propagateMissingSource(KineticBlockEntity update) {
        World world = update.getWorld();

        List<KineticBlockEntity> potentialNewSources = new LinkedList<>();
        List<BlockPos> frontier = new LinkedList<>();
        frontier.add(update.getPos());
        BlockPos missingSource = update.hasSource() ? update.source : null;

        while (!frontier.isEmpty()) {
            BlockPos pos = frontier.remove(0);
            TileEntity blockEntity = world.getTileEntity(pos);
            if (!(blockEntity instanceof KineticBlockEntity current)) {
                continue;
            }

            current.removeSource();
            current.sendData();

            for (KineticBlockEntity neighbour : getConnectedNeighbours(current)) {
                if (neighbour.getPos().equals(missingSource) || !neighbour.hasSource()) {
                    continue;
                }

                // Driven by something outside this subtree, so it can seed the rebuild.
                if (!neighbour.source.equals(pos)) {
                    potentialNewSources.add(neighbour);
                    continue;
                }

                if (neighbour.isSource()) {
                    potentialNewSources.add(neighbour);
                }

                frontier.add(neighbour.getPos());
            }
        }

        for (KineticBlockEntity newSource : potentialNewSources) {
            if (newSource.hasSource() || newSource.isSource()) {
                propagateNewSource(newSource);
                return;
            }
        }
    }

    private static KineticBlockEntity findConnectedNeighbour(KineticBlockEntity current, BlockPos neighbourPos) {
        World world = current.getWorld();
        IBlockState neighbourState = world.getBlockState(neighbourPos);
        if (!(neighbourState.getBlock() instanceof IRotate)) {
            return null;
        }
        if (!neighbourState.getBlock().hasTileEntity(neighbourState)) {
            return null;
        }
        TileEntity blockEntity = world.getTileEntity(neighbourPos);
        if (!(blockEntity instanceof KineticBlockEntity neighbour)) {
            return null;
        }
        if (!(neighbour.getBlockState().getBlock() instanceof IRotate)) {
            return null;
        }
        // Asked both ways round, since only one side has to declare a custom connection.
        if (!isConnected(current, neighbour) && !isConnected(neighbour, current)) {
            return null;
        }
        return neighbour;
    }

    private static List<KineticBlockEntity> getConnectedNeighbours(KineticBlockEntity be) {
        List<KineticBlockEntity> neighbours = new LinkedList<>();
        for (BlockPos neighbourPos : getPotentialNeighbourLocations(be)) {
            KineticBlockEntity neighbour = findConnectedNeighbour(be, neighbourPos);
            if (neighbour != null) {
                neighbours.add(neighbour);
            }
        }
        return neighbours;
    }

    /**
     * Everywhere a component that is gone or turned may have reached. The world already holds what
     * took its place, so its old axis is lost and every diagonal is asked. A component it never
     * drove does not name it as its source, so asking too widely changes nothing.
     */
    private static List<BlockPos> getFormerNeighbourLocations(KineticBlockEntity removed) {
        List<BlockPos> neighbours = new LinkedList<>();
        BlockPos pos = removed.getPos();
        for (BlockPos near : BlockPos.getAllInBox(pos.add(-1, -1, -1), pos.add(1, 1, 1))) {
            if (removed.getWorld().isBlockLoaded(near)) {
                neighbours.add(near);
            }
        }
        IBlockState state = removed.getBlockState();
        return removed.addPropagationLocations(
            state.getBlock() instanceof IRotate block ? block : null, state, neighbours);
    }

    private static List<BlockPos> getPotentialNeighbourLocations(KineticBlockEntity be) {
        List<BlockPos> neighbours = new LinkedList<>();
        BlockPos pos = be.getPos();
        World world = be.getWorld();

        if (!world.isBlockLoaded(pos)) {
            return neighbours;
        }

        for (EnumFacing facing : AxisHelper.DIRECTIONS) {
            BlockPos relative = pos.offset(facing);
            if (world.isBlockLoaded(relative)) {
                neighbours.add(relative);
            }
        }

        IBlockState state = be.getBlockState();
        if (!(state.getBlock() instanceof IRotate block)) {
            return neighbours;
        }
        return be.addPropagationLocations(block, state, neighbours);
    }
}
