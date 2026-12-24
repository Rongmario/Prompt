/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.saw;

import java.util.List;
import java.util.Map;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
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
import zone.rong.prompt.content.kinetics.base.DirectionalAxisKineticBlock;
import zone.rong.prompt.foundation.damageTypes.PromptDamageSources;

/**
 * Facing up it cuts items that land on it. Facing sideways it chews through the block in front.
 *
 * <p>Create also has a {@code flipped} property, which only mirrors a vertical saw's blade model.
 * 1.12.2 has sixteen metadata values and the facing and axis alignment already take thirteen, so
 * the property is dropped and a vertical saw's blade always faces one way. See
 * {@code docs/divergences.md}.
 */
public class SawBlock extends DirectionalAxisKineticBlock {

    private static final Map<EnumFacing, VoxelShape> SHAPES =
        Shapes.forDirectional(Shapes.boxPixels(0, 0, 0, 16, 12, 16));

    public SawBlock(BlockProperties properties) {
        super(properties);
    }

    public static boolean isHorizontal(IBlockState state) {
        return state.getValue(FACING).getAxis().isHorizontal();
    }

    /**
     * An empty hand on an upward facing saw takes its buffer back.
     */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (state.getValue(FACING) != EnumFacing.UP) {
            return false;
        }
        if (!player.getHeldItem(hand).isEmpty()) {
            return facing == EnumFacing.UP && world.getTileEntity(pos) instanceof SawBlockEntity saw
                && saw.getFiltering().handleInteraction(player, hand);
        }
        if (world.isRemote) {
            return true;
        }
        if (!(world.getTileEntity(pos) instanceof SawBlockEntity saw)) {
            return true;
        }

        if (saw.inventory.isEmpty()) {
            return saw.getFiltering().handleInteraction(player, hand);
        }
        for (int slot = 0; slot < saw.inventory.getSlots(); slot++) {
            ItemStack stack = saw.inventory.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (!player.inventory.addItemStackToInventory(stack)) {
                player.dropItem(stack, false);
            }
        }
        saw.inventory.clear();
        saw.notifyUpdate();
        return true;
    }

    /**
     * Standing on the blade hurts. Items are left alone, since they are what it is for.
     */
    @Override
    public void onEntityCollision(World world, BlockPos pos, IBlockState state, Entity entity) {
        if (entity instanceof EntityItem) {
            return;
        }
        if (!new AxisAlignedBB(pos).shrink(0.1D).intersects(entity.getEntityBoundingBox())) {
            return;
        }
        if (world.getTileEntity(pos) instanceof SawBlockEntity saw && saw.getSpeed() != 0) {
            entity.attackEntityFrom(PromptDamageSources.SAW,
                Math.min(10.0F, Math.abs(saw.getSpeed()) / 100.0F + 1.0F));
        }
    }

    @Override
    public void onLanded(World world, Entity entity) {
        super.onLanded(world, entity);

        if (world.isRemote || !(entity instanceof EntityItem itemEntity) || !entity.isEntityAlive()) {
            return;
        }
        if (world.getTileEntity(new BlockPos(entity)) instanceof SawBlockEntity saw && saw.getSpeed() != 0) {
            saw.insertItem(itemEntity);
        }
    }

    @Override
    public EnumFacing.Axis getRotationAxis(IBlockState state) {
        return isHorizontal(state) ? state.getValue(FACING).getAxis() : super.getRotationAxis(state);
    }

    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing face) {
        return isHorizontal(state) ? face == state.getValue(FACING).getOpposite()
            : super.hasShaftTowards(world, pos, state, face);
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
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.MODEL;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new SawBlockEntity();
    }
}
