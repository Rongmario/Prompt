/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.wrench;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Turns an {@link IWrenchable} block, or picks it up when the player sneaks.
 */
public class WrenchItem extends Item {

    public WrenchItem() {
        this.setMaxStackSize(1);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (!player.canPlayerEdit(pos, facing, player.getHeldItem(hand))) {
            return EnumActionResult.PASS;
        }

        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof IWrenchable wrenchable)) {
            return EnumActionResult.PASS;
        }

        return player.isSneaking()
            ? wrenchable.onSneakWrenched(state, world, pos, player)
            : wrenchable.onWrenched(state, world, pos, facing, player);
    }
}
