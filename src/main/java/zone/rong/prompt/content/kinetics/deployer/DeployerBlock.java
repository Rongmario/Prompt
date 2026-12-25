/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.deployer;

import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.content.kinetics.base.DirectionalAxisKineticBlock;

/**
 * An arm on a shaft. A wrench on the pole switches it between punching and using, and anywhere
 * else turns it. Clicking the pole swaps the held item, and clicking a side sets the filter.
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
        if (!(world.getTileEntity(pos) instanceof DeployerBlockEntity deployer)) {
            return false;
        }
        EnumFacing front = state.getValue(FACING);
        float hit = front.getAxis() == EnumFacing.Axis.X ? hitX
            : front.getAxis() == EnumFacing.Axis.Y ? hitY : hitZ;
        boolean onPole = (front.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE ? hit : 1 - hit)
            > 0.75F + 1.0E-3F;

        if (player.getHeldItem(hand).getItem() == AllItems.WRENCH.get()) {
            if (!onPole) {
                return false;
            }
            if (!world.isRemote) {
                deployer.cycleMode();
            }
            return true;
        }
        if (!onPole) {
            return facing.getAxis() != front.getAxis()
                && deployer.getFiltering().handleInteraction(player, hand);
        }
        if (!world.isRemote) {
            ItemStack held = player.getHeldItem(hand).copy();
            player.setHeldItem(hand, deployer.heldItem.copy());
            deployer.onExtract(held);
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
