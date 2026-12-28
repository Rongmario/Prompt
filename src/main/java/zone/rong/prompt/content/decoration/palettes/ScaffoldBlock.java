/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.palettes;

import java.util.List;

import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.block.Surroundings;

/**
 * Scaffolding. A player walks into it, climbs with jump, sinks with sneak and can stand on top.
 * Where nothing holds it up from below it has a floor of its own.
 */
public class ScaffoldBlock extends BaseBlock {

    public static final PropertyBool BOTTOM = PropertyBool.create("bottom");

    private static final double PLATE = 2 / 16.0D;

    private static final double EPSILON = 1.0E-5D;

    private static final AxisAlignedBB TOP_PLATE = new AxisAlignedBB(0, 1 - PLATE, 0, 1, 1, 1);

    private static final AxisAlignedBB BOTTOM_PLATE = new AxisAlignedBB(0, 0, 0, 1, PLATE, 1);

    public ScaffoldBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState().withProperty(BOTTOM, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return Surroundings.container(this, BOTTOM);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState();
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return 0;
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        BlockPos below = pos.down();
        IBlockState support = world.getBlockState(below);
        return state.withProperty(BOTTOM,
            support.getBlock() != this && !support.isSideSolid(world, below, EnumFacing.UP));
    }

    /** Only the floor under an entity's feet is solid, so it can be entered from the side and below. */
    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB area,
                                      List<AxisAlignedBB> boxes, @Nullable Entity entity, boolean isActualState) {
        double feet = entity == null ? pos.getY() + 1 : entity.getEntityBoundingBox().minY;
        boolean sinking = entity != null && entity.isSneaking();
        if (!sinking && feet >= pos.getY() + 1 - EPSILON) {
            addCollisionBoxToList(pos, area, boxes, TOP_PLATE);
        } else if (feet >= pos.getY() + PLATE - EPSILON
            && state.getActualState(world, pos).getValue(BOTTOM)) {
            addCollisionBoxToList(pos, area, boxes, BOTTOM_PLATE);
        }
    }

    @Override
    public boolean isLadder(IBlockState state, IBlockAccess world, BlockPos pos,
                            @Nullable EntityLivingBase entity) {
        return entity == null || !entity.isSneaking();
    }

    /** Sinking through is no fall, and no faster than down a ladder. */
    @Override
    public void onEntityCollision(World world, BlockPos pos, IBlockState state, Entity entity) {
        entity.fallDistance = 0.0F;
        if (entity.isSneaking() && entity.motionY < -0.15D) {
            entity.motionY = -0.15D;
        }
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    /** Frames that touch share the face between them. */
    @Override
    public boolean shouldSideBeRendered(IBlockState state, IBlockAccess world, BlockPos pos,
                                        EnumFacing side) {
        return side.getAxis().isVertical() || world.getBlockState(pos.offset(side)).getBlock() != this;
    }
}
