/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.contact;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.content.contraptions.elevator.ElevatorColumn;
import zone.rong.prompt.content.contraptions.elevator.ElevatorContactBlock;

/** A contact placed into an elevator's column is a floor at once. */
public class RedstoneContactItem extends ItemBlock {

    public RedstoneContactItem(Block block) {
        super(block);
    }

    @Override
    public boolean placeBlockAt(ItemStack stack, EntityPlayer player, World world, BlockPos pos,
                                EnumFacing side, float hitX, float hitY, float hitZ,
                                IBlockState newState) {
        if (!super.placeBlockAt(stack, player, world, pos, side, hitX, hitY, hitZ, newState)) {
            return false;
        }
        EnumFacing facing = newState.getValue(RedstoneContactBlock.FACING);
        if (!world.isRemote && facing.getAxis().isHorizontal() && ElevatorColumn.get(world,
            new ElevatorColumn.ColumnCoords(pos.getX(), pos.getZ(), facing)) != null) {
            ElevatorContactBlock.convertToElevatorContact(world, pos);
        }
        return true;
    }
}
