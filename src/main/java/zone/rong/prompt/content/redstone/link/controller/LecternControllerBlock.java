/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.link.controller;

import java.util.Random;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.redstone.lectern.LecternBlock;

/** A lectern with a linked controller on it, which a player can use where it stands. */
public class LecternControllerBlock extends LecternBlock {

    public LecternControllerBlock(BlockProperties properties) {
        super(properties);
    }

    public static void replaceLectern(World world, BlockPos pos, IBlockState lectern,
                                      ItemStack controller) {
        world.setBlockState(pos, AllBlocks.LECTERN_CONTROLLER.get().getDefaultState()
            .withProperty(FACING, lectern.getValue(FACING)));
        if (world.getTileEntity(pos) instanceof LecternControllerBlockEntity stand) {
            stand.setController(controller);
        }
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new LecternControllerBlockEntity();
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        if (!(world.getTileEntity(pos) instanceof LecternControllerBlockEntity stand)) {
            return false;
        }
        if (!world.isRemote) {
            if (!player.isSneaking()) {
                stand.tryStartUsing(player);
            } else {
                AllSoundEvents.CONTROLLER_TAKE.playOnServer(world, pos);
                // Breaking the stand drops the controller it held.
                world.setBlockState(pos, AllBlocks.LECTERN.get().getDefaultState()
                    .withProperty(FACING, state.getValue(FACING)));
            }
        }
        return true;
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (world.getTileEntity(pos) instanceof LecternControllerBlockEntity stand) {
            stand.dropController();
        }
        super.breakBlock(world, pos, state);
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return Item.getItemFromBlock(AllBlocks.LECTERN.get());
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world,
                                  BlockPos pos, EntityPlayer player) {
        return new ItemStack(AllBlocks.LECTERN.get());
    }

    @Override
    public int getComparatorInputOverride(IBlockState state, World world, BlockPos pos) {
        return 15;
    }
}
