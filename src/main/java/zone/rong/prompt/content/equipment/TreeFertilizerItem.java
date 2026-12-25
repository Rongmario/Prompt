/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment;

import net.minecraft.block.BlockSapling;
import net.minecraft.block.IGrowable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Grows a sapling into a tree in one go. Create builds the tree in a world of its own and copies
 * it back, which lets it grow where there is no room. Here the sapling simply grows in place.
 */
public class TreeFertilizerItem extends Item {

    public TreeFertilizerItem() {
        this.setMaxStackSize(16);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof BlockSapling sapling)) {
            return EnumActionResult.PASS;
        }

        if (world.isRemote) {
            return EnumActionResult.SUCCESS;
        }

        // A sapling grows on the second nudge, so it is told to grow until it is gone.
        for (int attempt = 0; attempt < 8 && world.getBlockState(pos).getBlock() == sapling; attempt++) {
            sapling.grow(world, pos, world.getBlockState(pos), world.rand);
        }

        if (world.getBlockState(pos).getBlock() != sapling && !player.isCreative()) {
            player.getHeldItem(hand).shrink(1);
        }
        return EnumActionResult.SUCCESS;
    }
}
