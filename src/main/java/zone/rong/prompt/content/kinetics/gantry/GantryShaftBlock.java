/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.gantry;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;

/**
 * A rail a gantry carriage rides along. The shaft turns, and the carriage attached to it translates
 * along the run instead of spinning.
 *
 * <p>A powered run is held still so a carriage can be attached or detached, and the power spreads
 * along the whole run rather than to the one block that received the signal.
 *
 * <p>Facing fills three of the four metadata bits and {@link #POWERED} takes the fourth, so
 * {@link #PART} is derived from the neighbours in {@link #getActualState} rather than stored.
 */
public class GantryShaftBlock extends DirectionalKineticBlock {

    public static final PropertyEnum<Part> PART = PropertyEnum.create("part", Part.class);
    public static final PropertyBool POWERED = PropertyBool.create("powered");

    private static final Map<EnumFacing.Axis, VoxelShape> SHAPES = shapes();

    public enum Part implements IStringSerializable {
        START, MIDDLE, END, SINGLE;

        @Override
        public String getName() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }

    public GantryShaftBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.UP)
            .withProperty(POWERED, false)
            .withProperty(PART, Part.SINGLE));
    }

    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        IBlockState state = super.getStateForPlacement(world, pos, facing, hitX, hitY, hitZ, meta,
            placer, hand);

        // A shaft placed against a run joins it rather than pointing at whatever face was clicked.
        IBlockState behind = world.getBlockState(pos.offset(state.getValue(FACING).getOpposite()));
        IBlockState clicked = isGantryShaft(behind) ? behind
            : world.getBlockState(pos.offset(facing.getOpposite()));

        if (isGantryShaft(clicked)
            && clicked.getValue(FACING).getAxis() == state.getValue(FACING).getAxis()) {
            EnumFacing runFacing = clicked.getValue(FACING);
            boolean reversed = placer != null && placer.isSneaking();
            state = state.withProperty(FACING, reversed ? runFacing.getOpposite() : runFacing);
        }

        return state.withProperty(POWERED, this.shouldBePowered(state, world, pos));
    }

    /** The part a shaft plays in its run follows from its neighbours, so it is never stored. */
    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.withProperty(PART, partAt(world, pos, state));
    }

    public static Part partAt(IBlockAccess world, BlockPos pos, IBlockState state) {
        EnumFacing facing = state.getValue(FACING);
        boolean ahead = continuesTowards(world, pos, state, facing);
        boolean behind = continuesTowards(world, pos, state, facing.getOpposite());
        if (ahead && behind) {
            return Part.MIDDLE;
        }
        if (ahead) {
            return Part.START;
        }
        return behind ? Part.END : Part.SINGLE;
    }

    private static boolean continuesTowards(IBlockAccess world, BlockPos pos, IBlockState state,
                                            EnumFacing direction) {
        IBlockState neighbour = world.getBlockState(pos.offset(direction));
        return isGantryShaft(neighbour)
            && neighbour.getValue(FACING) == state.getValue(FACING);
    }

    public static boolean isGantryShaft(IBlockState state) {
        return state.getBlock() == AllBlocks.GANTRY_SHAFT.get();
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new GantryShaftBlockEntity();
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        super.onBlockAdded(world, pos, state);
        if (!world.isRemote && world.getTileEntity(pos) instanceof GantryShaftBlockEntity shaft) {
            shaft.checkAttachedCarriageBlocks();
        }
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        if (world.isRemote) {
            return;
        }

        boolean previouslyPowered = state.getValue(POWERED);
        boolean shouldPower = world.isBlockPowered(pos);

        // A run already powered through a neighbour stays powered when this block's own signal goes.
        if (!previouslyPowered && !shouldPower && this.shouldBePowered(state, world, pos)) {
            world.setBlockState(pos, state.withProperty(POWERED, true), 3);
            return;
        }
        if (previouslyPowered == shouldPower) {
            return;
        }

        List<BlockPos> toUpdate = new ArrayList<>();
        EnumFacing facing = state.getValue(FACING);
        for (EnumFacing direction : new EnumFacing[] { facing, facing.getOpposite() }) {
            BlockPos current = pos.offset(direction);
            while (true) {
                if (!world.isBlockLoaded(current)) {
                    break;
                }
                IBlockState currentState = world.getBlockState(current);
                if (!(currentState.getBlock() instanceof GantryShaftBlock)
                    || currentState.getValue(FACING) != facing) {
                    break;
                }
                // Another block in the run is holding the signal, so nothing changes.
                if (!shouldPower && currentState.getValue(POWERED)
                    && world.isBlockPowered(current)) {
                    return;
                }
                if (currentState.getValue(POWERED) == shouldPower) {
                    break;
                }
                toUpdate.add(current);
                current = current.offset(direction);
            }
        }

        toUpdate.add(pos);
        for (BlockPos updatePos : toUpdate) {
            IBlockState updateState = world.getBlockState(updatePos);
            TileEntity blockEntity = world.getTileEntity(updatePos);
            if (blockEntity instanceof KineticBlockEntity kinetic) {
                kinetic.detachKinetics();
            }
            if (updateState.getBlock() instanceof GantryShaftBlock) {
                world.setBlockState(updatePos, updateState.withProperty(POWERED, shouldPower), 2);
            }
        }
    }

    protected boolean shouldBePowered(IBlockState state, World world, BlockPos pos) {
        if (world.isBlockPowered(pos)) {
            return true;
        }
        EnumFacing facing = state.getValue(FACING);
        for (EnumFacing direction : new EnumFacing[] { facing, facing.getOpposite() }) {
            BlockPos neighbourPos = pos.offset(direction);
            if (!world.isBlockLoaded(neighbourPos)) {
                continue;
            }
            IBlockState neighbour = world.getBlockState(neighbourPos);
            if (neighbour.getBlock() instanceof GantryShaftBlock
                && neighbour.getValue(FACING) == facing && neighbour.getValue(POWERED)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state,
                                   EnumFacing face) {
        return face.getAxis() == state.getValue(FACING).getAxis();
    }

    @Override
    public boolean areStatesKineticallyEquivalent(IBlockState oldState, IBlockState newState) {
        return super.areStatesKineticallyEquivalent(oldState, newState)
            && oldState.getValue(POWERED) == newState.getValue(POWERED);
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos,
                                      AxisAlignedBB area, List<AxisAlignedBB> boxes, Entity entity,
                                      boolean isActualState) {
        SHAPES.get(state.getValue(FACING).getAxis()).addBoxesTo(pos, area, boxes);
    }

    @Override
    public RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos, Vec3d start,
                                            Vec3d end) {
        return SHAPES.get(state.getValue(FACING).getAxis()).clip(start, end, pos);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPES.get(state.getValue(FACING).getAxis()).bounds();
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, POWERED, PART);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byIndex(meta & 7))
            .withProperty(POWERED, (meta & 8) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getIndex() | (state.getValue(POWERED) ? 8 : 0);
    }

    private static Map<EnumFacing.Axis, VoxelShape> shapes() {
        Map<EnumFacing.Axis, VoxelShape> shapes = new EnumMap<>(EnumFacing.Axis.class);
        shapes.put(EnumFacing.Axis.X, Shapes.boxPixels(0, 4, 4, 16, 12, 12));
        shapes.put(EnumFacing.Axis.Y, Shapes.boxPixels(4, 0, 4, 12, 16, 12));
        shapes.put(EnumFacing.Axis.Z, Shapes.boxPixels(4, 4, 0, 12, 12, 16));
        return shapes;
    }

    @Override
    public float getParticleInitialRadius(IBlockState state) {
        return 0.25F;
    }

    @Override
    public float getParticleTargetRadius(IBlockState state) {
        return 0.35F;
    }
}
