/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.simpleRelays;

import java.util.List;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.EnumFacing;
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

public class ShaftBlock extends AbstractSimpleShaftBlock {

    private static final VoxelShape SHAPE_Y = Shapes.boxPixels(6, 0, 6, 10, 16, 10);
    private static final VoxelShape SHAPE_X = Shapes.boxPixels(0, 6, 6, 16, 10, 10);
    private static final VoxelShape SHAPE_Z = Shapes.boxPixels(6, 6, 0, 10, 10, 16);

    public ShaftBlock(BlockProperties properties) {
        super(properties);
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
}
