/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.drill;

import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;

/**
 * Grinds through the block it faces, and hurts anything standing in front of it.
 *
 * <p>Create also waterlogs. 1.12.2 has no waterlogged property, so that is dropped.
 */
public class DrillBlock extends DirectionalKineticBlock {

    private static final Map<EnumFacing, VoxelShape> SHAPES =
        Shapes.forDirectional(Shapes.boxPixels(0, 0, 0, 16, 12, 16));

    private static final DamageSource DRILL = new DamageSource("create.drill").setDamageBypassesArmor();

    public DrillBlock(BlockProperties properties) {
        super(properties);
    }

    /**
     * Create's curve: three capped terms, so the damage climbs quickly at low speed and then
     * tails off at ten.
     */
    public static float getDamage(float speed) {
        float absolute = Math.abs(speed);
        double first = Math.min(absolute / 16.0F, 2.0D);
        double second = Math.min(absolute / 32.0F, 4.0D);
        double third = Math.min(absolute / 64.0F, 4.0D);
        return MathHelper.clamp((float) (first + second + third), 1.0F, 10.0F);
    }

    @Override
    public void onEntityCollision(World world, BlockPos pos, IBlockState state, Entity entity) {
        if (entity instanceof EntityItem) {
            return;
        }
        if (!new AxisAlignedBB(pos).shrink(0.1D).intersects(entity.getEntityBoundingBox())) {
            return;
        }
        if (world.getTileEntity(pos) instanceof DrillBlockEntity drill && drill.getSpeed() != 0) {
            entity.attackEntityFrom(DRILL, getDamage(drill.getSpeed()));
        }
    }

    /**
     * A neighbour change can expose something new to grind, so the drill tries again at once
     * rather than waiting out its lazy tick.
     */
    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
        super.neighborChanged(state, world, pos, block, fromPos);
        if (world.getTileEntity(pos) instanceof DrillBlockEntity drill) {
            drill.destroyNextTick();
        }
    }

    @Override
    public EnumFacing.Axis getRotationAxis(IBlockState state) {
        return state.getValue(FACING).getAxis();
    }

    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing face) {
        return face == state.getValue(FACING).getOpposite();
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB area,
                                      List<AxisAlignedBB> boxes, Entity entity, boolean isActualState) {
        SHAPES.get(state.getValue(FACING)).addBoxesTo(pos, area, boxes);
    }

    @Override
    public RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos, Vec3d start,
                                            Vec3d end) {
        return SHAPES.get(state.getValue(FACING)).clip(start, end, pos);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPES.get(state.getValue(FACING)).bounds();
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
        return new DrillBlockEntity();
    }
}
