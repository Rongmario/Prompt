/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.chute;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Used on the side of a chute, continues it diagonally upwards unless the player sneaks. */
public class ChuteItem extends ItemBlock {

    public ChuteItem(Block block) {
        super(block);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos clicked, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (!continuesChute(player, world, clicked, facing)) {
            return super.onItemUse(player, world, clicked, hand, facing, hitX, hitY, hitZ);
        }
        BlockPos target = clicked.offset(facing).up();
        IBlockState state = world.getBlockState(target);
        if (state.getBlock().isReplaceable(world, target)) {
            return super.onItemUse(player, world, target, hand, facing, hitX, hitY, hitZ);
        }
        if (!(state.getBlock() instanceof ChuteBlock chute)
            || state.getValue(ChuteBlock.FACING) != EnumFacing.DOWN) {
            return EnumActionResult.FAIL;
        }
        if (!world.isRemote) {
            world.setBlockState(target, chute.updateChuteState(
                state.withProperty(ChuteBlock.FACING, facing),
                world.getBlockState(target.up()), world, target));
        }
        return EnumActionResult.SUCCESS;
    }

    /** The click has to reach the server even when the spot beside the chute is taken. */
    @Override
    @SideOnly(Side.CLIENT)
    public boolean canPlaceBlockOnSide(World world, BlockPos pos, EnumFacing side,
                                       EntityPlayer player, ItemStack stack) {
        return continuesChute(player, world, pos, side)
            || super.canPlaceBlockOnSide(world, pos, side, player, stack);
    }

    private static boolean continuesChute(EntityPlayer player, World world, BlockPos clicked,
                                    EnumFacing face) {
        return !player.isSneaking() && face.getAxis().isHorizontal()
            && AbstractChuteBlock.isChute(world.getBlockState(clicked));
    }
}
