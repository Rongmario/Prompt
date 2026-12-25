/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.piston;

import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import static zone.rong.prompt.content.contraptions.piston.MechanicalPistonBlock.isExtensionPole;
import static zone.rong.prompt.content.contraptions.piston.MechanicalPistonBlock.isPiston;
import static zone.rong.prompt.content.contraptions.piston.MechanicalPistonBlock.isPistonHead;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.content.contraptions.piston.MechanicalPistonBlock.PistonState;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/**
 * One segment of a piston's reach. A run of poles between a base and a head is how far that piston
 * can travel, and breaking any one of them collapses the whole run.
 */
public class PistonExtensionPoleBlock extends BaseBlock implements IWrenchable {

    public static final PropertyDirection FACING = PropertyDirection.create("facing");

    private static final Map<EnumFacing.Axis, VoxelShape> SHAPES = shapes();

    public PistonExtensionPoleBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.UP));
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        return this.getDefaultState().withProperty(FACING, facing.getOpposite());
    }

    @Override
    public EnumPushReaction getPushReaction(IBlockState state) {
        return EnumPushReaction.NORMAL;
    }

    /**
     * Breaking a pole in the middle of a run drops the rest of it and retracts the base, because
     * the segments between a base and a head only exist as one piece. Only a player does this. A
     * piston takes its own run apart one block at a time.
     */
    @Override
    public void onBlockHarvested(World world, BlockPos pos, IBlockState state, EntityPlayer player) {
        EnumFacing.Axis axis = state.getValue(FACING).getAxis();
        EnumFacing positive = EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, axis);
        BlockPos head = null;
        BlockPos base = null;

        for (int step : new int[] { 1, -1 }) {
            for (int offset = step; step * offset < KineticsConfig.MAX_PISTON_POLES; offset += step) {
                BlockPos current = pos.offset(positive, offset);
                IBlockState found = world.getBlockState(current);

                if (isExtensionPole(found) && found.getValue(FACING).getAxis() == axis) {
                    continue;
                }
                if (isPiston(found)
                    && found.getValue(MechanicalPistonBlock.FACING).getAxis() == axis) {
                    base = current;
                }
                if (isPistonHead(found)
                    && found.getValue(MechanicalPistonHeadBlock.FACING).getAxis() == axis) {
                    head = current;
                }
                break;
            }
        }

        collapse(world, pos, base, head, player);
        super.onBlockHarvested(world, pos, state, player);
    }

    /** Shared with the head, which collapses the same run from the other end. */
    static void collapse(World world, BlockPos pos, @Nullable BlockPos base, @Nullable BlockPos head,
                         EntityPlayer player) {
        if (world.isRemote || base == null || head == null) {
            return;
        }
        if (world.getBlockState(head).getValue(MechanicalPistonHeadBlock.FACING)
            != world.getBlockState(base).getValue(MechanicalPistonBlock.FACING)) {
            return;
        }

        for (BlockPos between : BlockPos.getAllInBoxMutable(base, head)) {
            if (!between.equals(pos) && !between.equals(base)) {
                world.destroyBlock(between.toImmutable(), !player.capabilities.isCreativeMode);
            }
        }

        if (world.getTileEntity(base) instanceof MechanicalPistonBlockEntity piston) {
            piston.setPistonState(PistonState.RETRACTED);
            piston.offset = 0;
            piston.onLengthBroken();
        }
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB area,
                                      List<AxisAlignedBB> boxes, Entity entity, boolean isActualState) {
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
    public IBlockState withRotation(IBlockState state, Rotation rotation) {
        return state.withProperty(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public IBlockState withMirror(IBlockState state, Mirror mirror) {
        return state.withProperty(FACING, mirror.mirror(state.getValue(FACING)));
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
        return new BlockStateContainer(this, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(FACING, EnumFacing.byIndex(meta));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getIndex();
    }

    private static Map<EnumFacing.Axis, VoxelShape> shapes() {
        Map<EnumFacing.Axis, VoxelShape> shapes = new EnumMap<>(EnumFacing.Axis.class);
        shapes.put(EnumFacing.Axis.X, Shapes.boxPixels(0, 6, 6, 16, 10, 10));
        shapes.put(EnumFacing.Axis.Y, Shapes.boxPixels(6, 0, 6, 10, 16, 10));
        shapes.put(EnumFacing.Axis.Z, Shapes.boxPixels(6, 6, 0, 10, 10, 16));
        return shapes;
    }
}
