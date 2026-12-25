/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.millstone;

import java.util.List;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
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
import net.minecraftforge.items.IItemHandlerModifiable;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.content.kinetics.base.KineticBlock;
import zone.rong.prompt.content.kinetics.simpleRelays.ICogWheel;

/**
 * A cogwheel driven millstone. Items dropped on it are ground one at a time into an output buffer
 * an empty hand takes back out.
 */
public class MillstoneBlock extends KineticBlock implements ICogWheel {

    private static final VoxelShape SHAPE = Shapes.or(Shapes.boxPixels(0, 0, 0, 16, 6, 16),
        Shapes.boxPixels(2, 6, 2, 14, 16, 14));

    public MillstoneBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public EnumFacing.Axis getRotationAxis(IBlockState state) {
        return EnumFacing.Axis.Y;
    }

    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing face) {
        return face == EnumFacing.DOWN;
    }

    /**
     * An empty hand empties the output, or the input when the output is already empty.
     */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (!player.getHeldItem(hand).isEmpty()) {
            return false;
        }
        if (world.isRemote) {
            return true;
        }
        if (!(world.getTileEntity(pos) instanceof MillstoneBlockEntity millstone)) {
            return true;
        }

        boolean emptyOutput = emptyInto(player, millstone.outputInv);
        if (emptyOutput) {
            emptyInto(player, millstone.inputInv);
        }
        millstone.markDirty();
        millstone.sendData();
        return true;
    }

    private static boolean emptyInto(EntityPlayer player, IItemHandlerModifiable inventory) {
        boolean wasEmpty = true;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            wasEmpty = false;
            if (!player.inventory.addItemStackToInventory(stack)) {
                player.dropItem(stack, false);
            }
            inventory.setStackInSlot(slot, ItemStack.EMPTY);
        }
        return wasEmpty;
    }

    /**
     * An item landing on the millstone, or on the block above it, goes into the input.
     */
    @Override
    public void onLanded(World world, Entity entity) {
        super.onLanded(world, entity);

        if (world.isRemote || !(entity instanceof EntityItem itemEntity) || !entity.isEntityAlive()) {
            return;
        }

        BlockPos at = new BlockPos(entity);
        MillstoneBlockEntity millstone = millstoneAt(world, at);
        if (millstone == null) {
            millstone = millstoneAt(world, at.down());
        }
        if (millstone == null) {
            return;
        }

        ItemStack remainder = millstone.getInventory().insertItem(0, itemEntity.getItem(), false);
        if (remainder.isEmpty()) {
            itemEntity.setDead();
        } else if (remainder.getCount() < itemEntity.getItem().getCount()) {
            itemEntity.setItem(remainder);
        }
    }

    private static MillstoneBlockEntity millstoneAt(World world, BlockPos pos) {
        TileEntity blockEntity = world.getTileEntity(pos);
        return blockEntity instanceof MillstoneBlockEntity millstone ? millstone : null;
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB area,
                                      List<AxisAlignedBB> boxes, Entity entity, boolean isActualState) {
        SHAPE.addBoxesTo(pos, area, boxes);
    }

    @Override
    public RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos, Vec3d start,
                                            Vec3d end) {
        return SHAPE.clip(start, end, pos);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE.bounds();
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
        return new MillstoneBlockEntity();
    }
}
