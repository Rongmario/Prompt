/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.mixer;

import java.util.List;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.shape.BooleanOp;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.content.kinetics.base.KineticBlock;
import zone.rong.prompt.content.kinetics.simpleRelays.ICogWheel;
import zone.rong.prompt.content.processing.basin.BasinBlock;

/**
 * A cogwheel driven head that stirs the basin two blocks below it.
 */
public class MechanicalMixerBlock extends KineticBlock implements ICogWheel {

    /** The same hollowed block the press uses, so the pole and head can travel through it. */
    private static final VoxelShape SHAPE = Shapes.join(Shapes.block(),
        Shapes.boxPixels(4, 0, 4, 12, 16, 12), BooleanOp.ONLY_FIRST);

    private static final VoxelShape PLAYER_SHAPE = Shapes.boxPixels(0, 0, 0, 16, 14, 16);

    public MechanicalMixerBlock(BlockProperties properties) {
        super(properties);
    }

    /**
     * The mixer works on a basin two blocks down, so a basin directly below it would never be
     * reached. Refusing the placement is clearer than letting it sit there doing nothing.
     */
    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return super.canPlaceBlockAt(world, pos) && !BasinBlock.isBasin(world, pos.down());
    }

    @Override
    public EnumFacing.Axis getRotationAxis(IBlockState state) {
        return EnumFacing.Axis.Y;
    }

    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing face) {
        return false;
    }

    @Override
    public SpeedLevel getMinimumRequiredSpeedLevel() {
        return SpeedLevel.MEDIUM;
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB area,
                                      List<AxisAlignedBB> boxes, Entity entity, boolean isActualState) {
        (entity instanceof EntityPlayer ? PLAYER_SHAPE : SHAPE).addBoxesTo(pos, area, boxes);
    }

    @Override
    public RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos, Vec3d start,
                                            Vec3d end) {
        return SHAPE.clip(start, end, pos);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE.bounds();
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
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new MechanicalMixerBlockEntity();
    }

    @Override
    public float getParticleInitialRadius(IBlockState state) {
        return 0.75F;
    }

    @Override
    public float getParticleTargetRadius(IBlockState state) {
        return 0.85F;
    }
}
