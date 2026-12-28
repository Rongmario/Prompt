/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.simpleRelays;

import java.util.List;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.content.kinetics.base.AbstractSimpleShaftBlock;
import zone.rong.prompt.content.kinetics.steamEngine.PoweredShaftBlock;

public class ShaftBlock extends AbstractSimpleShaftBlock {

    private static final VoxelShape SHAPE_Y = Shapes.boxPixels(6, 0, 6, 10, 16, 10);
    private static final VoxelShape SHAPE_X = Shapes.boxPixels(0, 6, 6, 16, 10, 10);
    private static final VoxelShape SHAPE_Z = Shapes.boxPixels(6, 6, 0, 10, 10, 16);

    public ShaftBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.ENTITYBLOCK_ANIMATED;
    }

    /** A shaft set down in front of a steam engine is a powered one from the start. */
    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        IBlockState state =
            super.getStateForPlacement(world, pos, facing, hitX, hitY, hitZ, meta, placer, hand);
        return PoweredShaftBlock.stillValid(state, world, pos) ? PoweredShaftBlock.getEquivalent(state)
            : state;
    }

    public static VoxelShape shapeFor(EnumFacing.Axis axis) {
        return switch (axis) {
            case X -> SHAPE_X;
            case Y -> SHAPE_Y;
            case Z -> SHAPE_Z;
        };
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB area,
                                      List<AxisAlignedBB> boxes, Entity entity, boolean isActualState) {
        shapeFor(state.getValue(AXIS)).addBoxesTo(pos, area, boxes);
    }

    @Override
    public RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos, Vec3d start,
                                            Vec3d end) {
        return shapeFor(state.getValue(AXIS)).clip(start, end, pos);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return shapeFor(state.getValue(AXIS)).bounds();
    }

    @Override
    public float getParticleInitialRadius(IBlockState state) {
        return 0.125F;
    }

    @Override
    public float getParticleTargetRadius(IBlockState state) {
        return 0.35F;
    }
}
