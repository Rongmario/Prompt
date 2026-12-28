/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.flywheel;

import java.util.List;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumBlockRenderType;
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

public class FlywheelBlock extends AbstractSimpleShaftBlock {

    private static final VoxelShape SHAPE_X = Shapes.or(Shapes.boxPixels(6, 0, 0, 10, 16, 16),
        Shapes.boxPixels(0, 5, 5, 16, 11, 11));
    private static final VoxelShape SHAPE_Y = Shapes.or(Shapes.boxPixels(0, 6, 0, 16, 10, 16),
        Shapes.boxPixels(5, 0, 5, 11, 16, 11));
    private static final VoxelShape SHAPE_Z = Shapes.or(Shapes.boxPixels(0, 0, 6, 16, 16, 10),
        Shapes.boxPixels(5, 5, 0, 11, 11, 16));

    public FlywheelBlock(BlockProperties properties) {
        super(properties);
    }

    private static VoxelShape shapeFor(IBlockState state) {
        return switch (state.getValue(AXIS)) {
            case X -> SHAPE_X;
            case Y -> SHAPE_Y;
            case Z -> SHAPE_Z;
        };
    }

    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB area,
                                      List<AxisAlignedBB> boxes, Entity entity, boolean isActualState) {
        shapeFor(state).addBoxesTo(pos, area, boxes);
    }

    @Override
    public RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos, Vec3d start,
                                            Vec3d end) {
        return shapeFor(state).clip(start, end, pos);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return shapeFor(state).bounds();
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new FlywheelBlockEntity();
    }

    @Override
    public float getParticleInitialRadius(IBlockState state) {
        return 1.75F;
    }

    @Override
    public float getParticleTargetRadius(IBlockState state) {
        return 2.0F;
    }
}
