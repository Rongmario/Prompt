/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.funnel;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Placing a funnel onto a belt gives the belt-mounted shape instead of the wall one.
 */
public class FunnelItem extends ItemBlock {

    public FunnelItem(Block block) {
        super(block);
    }

    @Override
    public boolean placeBlockAt(ItemStack stack, EntityPlayer player, World world, BlockPos pos,
                                EnumFacing side, float hitX, float hitY, float hitZ,
                                IBlockState newState) {
        if (this.block instanceof FunnelBlock funnel
            && side.getAxis().isHorizontal()
            && BeltFunnelBlock.isOnValidBelt(world, pos)) {
            IBlockState beltFunnel = funnel.getEquivalentBeltFunnel(newState)
                .withProperty(BeltFunnelBlock.SHAPE, BeltFunnelBlock.getShapeForPosition(
                    world, pos, side, !player.isSneaking()));
            return super.placeBlockAt(stack, player, world, pos, side, hitX, hitY, hitZ,
                beltFunnel);
        }
        return super.placeBlockAt(stack, player, world, pos, side, hitX, hitY, hitZ, newState);
    }
}
