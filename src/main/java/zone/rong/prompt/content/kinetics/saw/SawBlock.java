/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.saw;

import java.util.List;
import java.util.Map;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.properties.PropertyBool;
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
 * <p>Which way round a vertical saw faces is kept in the block entity, metadata being full.
 */
public class SawBlock extends DirectionalAxisKineticBlock {

    private static final Map<EnumFacing, VoxelShape> SHAPES =
        Shapes.forDirectional(Shapes.boxPixels(0, 0, 0, 16, 12, 16));

    public static final PropertyBool FLIPPED = PropertyBool.create("flipped");

    public SawBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.getDefaultState().withProperty(FLIPPED, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, AXIS_ALONG_FIRST_COORDINATE, FLIPPED);
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        return world.getTileEntity(pos) instanceof SawBlockEntity saw
            ? state.withProperty(FLIPPED, saw.isFlipped()) : state;
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase placer,
                                ItemStack stack) {
        super.onBlockPlacedBy(world, pos, state, placer, stack);
        if (!world.isRemote && state.getValue(FACING).getAxis().isVertical()
            && placer.getHorizontalFacing().getAxisDirection() == EnumFacing.AxisDirection.POSITIVE
            && world.getTileEntity(pos) instanceof SawBlockEntity saw) {
            saw.setFlipped(true);
        }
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
