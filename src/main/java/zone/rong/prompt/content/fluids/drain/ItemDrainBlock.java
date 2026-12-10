/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.fluids.drain;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * The item drain. Clicking it with a container puts it on the grate, clicking it empty takes it
 * back.
 */
public class ItemDrainBlock extends BaseBlock {

    private static final AxisAlignedBB SHAPE =
        new AxisAlignedBB(0, 0, 0, 1, 14 / 16.0D, 1);

    public ItemDrainBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new ItemDrainBlockEntity();
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE;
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
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!(blockEntity instanceof ItemDrainBlockEntity drain)) {
            return false;
        }
        if (world.isRemote) {
            return true;
        }
        ItemStack held = player.getHeldItem(hand);
        net.minecraftforge.items.IItemHandler inventory = drain.getCapability(
            net.minecraftforge.items.CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, facing);
        if (inventory == null) {
            return false;
        }
        if (held.isEmpty()) {
            ItemStack taken = inventory.extractItem(0, 1, false);
            if (!taken.isEmpty()) {
                ItemHandlerHelper.giveItemToPlayer(player, taken);
            }
            return true;
        }
        ItemStack remainder = inventory.insertItem(0, ItemHandlerHelper.copyStackWithSize(held, 1),
            false);
        if (remainder.isEmpty()) {
            held.shrink(1);
        }
        return true;
    }
}
