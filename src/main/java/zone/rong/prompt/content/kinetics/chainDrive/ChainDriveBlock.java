/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.chainDrive;

import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.foundation.utility.AxisHelper;

/**
 * A row of encased chain drives turns together, so rotation reaches sideways instead of only along
 * a shaft.
 *
 * <p>A drive knows three things about its row. Its own rotation axis, whether the row runs along
 * the first or the second of the two axes left over, and whether it is the start, the middle or the
 * end of that row. The last two live on the block entity rather than in the block state, because
 * 1.12.2 gives a block four bits of metadata and the three together need twenty-four values. The
 * state still carries them as properties, so Create's blockstate file resolves unchanged, and
 * {@link #getActualState} fills them in from the block entity before anything renders.
 *
 * <p>Which means the row is resolved on the server and sent to the client as block entity data, not
 * as a block state change. Placement and neighbour updates write into the block entity and tear the
 * kinetic network down by hand, where Create gets both for free from the state change.
 */
public class ChainDriveBlock extends RotatedPillarKineticBlock {

    public static final PropertyEnum<Part> PART = PropertyEnum.create("part", Part.class);

    public static final PropertyBool CONNECTED_ALONG_FIRST_COORDINATE =
        PropertyBool.create("axis_along_first");

    public ChainDriveBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.getDefaultState()
            .withProperty(PART, Part.NONE)
            .withProperty(CONNECTED_ALONG_FIRST_COORDINATE, false));
    }

    /**
     * The axis a row runs along, given the drive's own rotation axis.
     */
    public static EnumFacing.Axis getConnectionAxis(EnumFacing.Axis axis, boolean connectedAlongFirst) {
        if (connectedAlongFirst) {
            return axis == EnumFacing.Axis.X ? EnumFacing.Axis.Y : EnumFacing.Axis.X;
        }
        return axis == EnumFacing.Axis.Z ? EnumFacing.Axis.Y : EnumFacing.Axis.Z;
    }

    public static boolean areBlocksConnected(ChainDriveBlockEntity from, ChainDriveBlockEntity to,
                                             EnumFacing facing) {
        EnumFacing.Axis connectionAxis = from.getConnectionAxis();
        if (to.getConnectionAxis() != connectionAxis || facing.getAxis() != connectionAxis) {
            return false;
        }

        Part part = from.getPart();
        if (facing.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE) {
            return part == Part.MIDDLE || part == Part.START;
        }
        return part == Part.MIDDLE || part == Part.END;
    }

    /**
     * A chain gearshift stretches or shrinks the chain it drives, so a row can change speed where
     * one sits in it.
     */
    public static float getRotationSpeedModifier(KineticBlockEntity from, KineticBlockEntity to) {
        float fromModifier = from instanceof ChainGearshiftBlockEntity gearshift ? gearshift.getModifier() : 1;
        float toModifier = to instanceof ChainGearshiftBlockEntity gearshift ? gearshift.getModifier() : 1;
        return fromModifier / toModifier;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, AXIS, PART, CONNECTED_ALONG_FIRST_COORDINATE);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(AXIS, AxisHelper.AXES[meta % AxisHelper.AXES.length]);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(AXIS).ordinal();
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!(blockEntity instanceof ChainDriveBlockEntity drive)) {
            return state;
        }
        return state.withProperty(PART, drive.getPart())
            .withProperty(CONNECTED_ALONG_FIRST_COORDINATE, drive.isConnectedAlongFirst());
    }

    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing face) {
        return face.getAxis() == state.getValue(AXIS);
    }

    @Override
    public boolean shouldCheckWeakPower(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        return false;
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        super.onBlockAdded(world, pos, state);
        if (world.isRemote) {
            return;
        }
        ChainDriveBlockEntity drive = getDrive(world, pos);
        if (drive == null) {
            return;
        }

        // A fresh drive joins whichever row it was placed against, which is the loop Create runs in
        // getStateForPlacement.
        Connection connection = new Connection(Part.NONE, false);
        for (EnumFacing facing : AxisHelper.DIRECTIONS) {
            updateConnection(connection, state.getValue(AXIS), facing, world, pos.offset(facing));
        }
        drive.setConnection(connection.part, connection.connectedAlongFirst);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
        super.neighborChanged(state, world, pos, block, fromPos);
        if (world.isRemote) {
            return;
        }
        ChainDriveBlockEntity drive = getDrive(world, pos);
        if (drive == null) {
            return;
        }

        BlockPos diff = fromPos.subtract(pos);
        if (AxisHelper.manhattan(diff) != 1) {
            return;
        }
        EnumFacing facing = EnumFacing.getFacingFromVector(diff.getX(), diff.getY(), diff.getZ());

        Connection connection = new Connection(drive.getPart(), drive.isConnectedAlongFirst());
        updateConnection(connection, state.getValue(AXIS), facing, world, fromPos);
        drive.setConnection(connection.part, connection.connectedAlongFirst);
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new ChainDriveBlockEntity();
    }

    protected static ChainDriveBlockEntity getDrive(IBlockAccess world, BlockPos pos) {
        TileEntity blockEntity = world.getTileEntity(pos);
        return blockEntity instanceof ChainDriveBlockEntity drive ? drive : null;
    }

    /**
     * Create's {@code updateShape}, kept in step by step order. Where Create reads the neighbour's
     * block state, this reads the neighbour's block entity, since that is where the row lives.
     */
    private static void updateConnection(Connection connection, EnumFacing.Axis axis, EnumFacing face,
                                         World world, BlockPos neighbourPos) {
        Part part = connection.part;
        boolean connectedAlongFirst = connection.connectedAlongFirst;
        EnumFacing.Axis connectionAxis = getConnectionAxis(axis, connectedAlongFirst);

        EnumFacing.Axis faceAxis = face.getAxis();
        boolean facingAlongFirst =
            axis == EnumFacing.Axis.X ? faceAxis.isVertical() : faceAxis == EnumFacing.Axis.X;
        boolean positive = face.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE;

        if (axis == faceAxis) {
            return;
        }

        IBlockState neighbourState = world.getBlockState(neighbourPos);
        ChainDriveBlockEntity neighbour =
            neighbourState.getBlock() instanceof ChainDriveBlock ? getDrive(world, neighbourPos) : null;

        if (neighbour == null) {
            if (facingAlongFirst != connectedAlongFirst || part == Part.NONE) {
                return;
            }
            if (part == Part.MIDDLE) {
                connection.part = positive ? Part.END : Part.START;
                return;
            }
            if ((part == Part.START) == positive) {
                connection.part = Part.NONE;
            }
            return;
        }

        EnumFacing.Axis neighbourAxis = neighbourState.getValue(AXIS);
        if (neighbourAxis == faceAxis) {
            return;
        }
        if (neighbour.getPart() != Part.NONE && neighbour.getConnectionAxis() != faceAxis) {
            return;
        }

        if (part == Part.NONE) {
            part = positive ? Part.START : Part.END;
            connectedAlongFirst = facingAlongFirst;
        } else if (connectionAxis != faceAxis) {
            return;
        }

        if ((part == Part.START) != positive) {
            part = Part.MIDDLE;
        }

        connection.part = part;
        connection.connectedAlongFirst = connectedAlongFirst;
    }

    /**
     * Where a drive sits in its row.
     */
    public enum Part implements IStringSerializable {
        START, MIDDLE, END, NONE;

        private final String name = this.name().toLowerCase(java.util.Locale.ROOT);

        @Override
        public String getName() {
            return this.name;
        }
    }

    /**
     * The two values a row resolution produces, so the port can keep Create's shape without a block
     * state that cannot be stored.
     */
    private static final class Connection {

        private Part part;
        private boolean connectedAlongFirst;

        private Connection(Part part, boolean connectedAlongFirst) {
            this.part = part;
            this.connectedAlongFirst = connectedAlongFirst;
        }
    }
}
