/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.deployer;

import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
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
import zone.rong.prompt.content.kinetics.base.DirectionalAxisKineticBlock;

/**
 * An arm on a shaft. Create switches it between punching and using with a wrench. Prompt's wrench
 * only turns it, and sneaking on it with an empty hand does the switching.
 */
public class DeployerBlock extends DirectionalAxisKineticBlock {

    /** The casing alone is solid; the pole is only there to be clicked on. */
    private static final Map<EnumFacing, VoxelShape> COLLISION =
        Shapes.forDirectional(Shapes.boxPixels(0, 0, 0, 16, 12, 16));

    private static final Map<EnumFacing, VoxelShape> INTERACTION =
        Shapes.forDirectional(Shapes.or(Shapes.boxPixels(0, 0, 0, 16, 12, 16),
            Shapes.boxPixels(5, 0, 5, 11, 16, 11)));

    public DeployerBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (!player.isSneaking() || !player.getHeldItem(hand).isEmpty()) {
            return false;
        }
        if (!world.isRemote && world.getTileEntity(pos) instanceof DeployerBlockEntity deployer) {
            deployer.cycleMode();
        }
        return true;
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
        super.neighborChanged(state, world, pos, block, fromPos);
        if (world.getTileEntity(pos) instanceof DeployerBlockEntity deployer) {
            deployer.redstoneUpdate();
        }
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (world.getTileEntity(pos) instanceof DeployerBlockEntity deployer) {
            deployer.discardPlayer();
        }
        super.breakBlock(world, pos, state);
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB area,
                                      List<AxisAlignedBB> boxes, Entity entity, boolean isActualState) {
        COLLISION.get(state.getValue(FACING)).addBoxesTo(pos, area, boxes);
    }

    @Override
    public RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos, Vec3d start,
                                            Vec3d end) {
        return INTERACTION.get(state.getValue(FACING)).clip(start, end, pos);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return INTERACTION.get(state.getValue(FACING)).bounds();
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
        return new DeployerBlockEntity();
    }
}
