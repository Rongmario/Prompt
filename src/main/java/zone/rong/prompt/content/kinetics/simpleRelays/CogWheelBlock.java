/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.simpleRelays;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumBlockRenderType;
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

/**
 * A cogwheel. Carries rotation along its own axis like a shaft, and also meshes sideways with
 * other cogwheels.
 */
public class CogWheelBlock extends AbstractSimpleShaftBlock implements ICogWheel {

    private static final VoxelShape SMALL_Y = Shapes.boxPixels(2, 6, 2, 14, 10, 14);
    private static final VoxelShape SMALL_X = Shapes.boxPixels(6, 2, 2, 10, 14, 14);
    private static final VoxelShape SMALL_Z = Shapes.boxPixels(2, 2, 6, 14, 14, 10);

    private static final VoxelShape LARGE_Y = Shapes.boxPixels(0, 6, 0, 16, 10, 16);
    private static final VoxelShape LARGE_X = Shapes.boxPixels(6, 0, 0, 10, 16, 16);
    private static final VoxelShape LARGE_Z = Shapes.boxPixels(0, 0, 6, 16, 16, 10);

    private final boolean large;

    protected CogWheelBlock(BlockProperties properties, boolean large) {
        super(properties);
        this.large = large;
    }

    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.ENTITYBLOCK_ANIMATED;
    }

    public static CogWheelBlock small(BlockProperties properties) {
        return new CogWheelBlock(properties, false);
    }

    public static CogWheelBlock large(BlockProperties properties) {
        return new CogWheelBlock(properties, true);
    }

    @Override
    public boolean isLargeCog() {
        return this.large;
    }

    public VoxelShape shapeFor(EnumFacing.Axis axis) {
        if (this.large) {
            return switch (axis) {
                case X -> LARGE_X;
                case Y -> LARGE_Y;
                case Z -> LARGE_Z;
            };
        }
        return switch (axis) {
            case X -> SMALL_X;
            case Y -> SMALL_Y;
            case Z -> SMALL_Z;
        };
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB area,
                                      java.util.List<AxisAlignedBB> boxes, net.minecraft.entity.Entity entity,
                                      boolean isActualState) {
        this.shapeFor(state.getValue(AXIS)).addBoxesTo(pos, area, boxes);
    }

    @Override
    public RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos, Vec3d start,
                                            Vec3d end) {
        return this.shapeFor(state.getValue(AXIS)).clip(start, end, pos);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return this.shapeFor(state.getValue(AXIS)).bounds();
    }
}
