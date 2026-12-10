/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.processing.burner;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;

/**
 * An empty blaze burner. It places the burner unlit, and a blaze rod lights it afterwards.
 */
public class EmptyBlazeBurnerItem extends Item {

    public EmptyBlazeBurnerItem() {
        this.setMaxStackSize(64);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos,
                                      EnumHand hand, EnumFacing facing, float hitX, float hitY,
                                      float hitZ) {
        BlockPos placeAt = world.getBlockState(pos).getBlock().isReplaceable(world, pos)
            ? pos : pos.offset(facing);
        ItemStack held = player.getHeldItem(hand);
        if (!player.canPlayerEdit(placeAt, facing, held)
            || !world.mayPlace(AllBlocks.BLAZE_BURNER.get(), placeAt, false, facing, player)) {
            return EnumActionResult.FAIL;
        }
        if (!world.isRemote) {
            IBlockState state = AllBlocks.BLAZE_BURNER.get().getDefaultState()
                .withProperty(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.NONE);
            world.setBlockState(placeAt, state, 3);
        }
        held.shrink(1);
        return EnumActionResult.SUCCESS;
    }
}
