/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.clipboard;

import net.minecraft.nbt.NBTTagByte;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;

/**
 * Carries what is written on it, and hands it to the block entity when placed.
 */
public class ClipboardBlockItem extends ItemBlock {

    public ClipboardBlockItem(Block block) {
        super(block);
        this.setMaxStackSize(1);
    }

    /** The board is only put down while sneaking. Otherwise it opens. */
    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        return player.isSneaking()
            ? super.onItemUse(player, world, pos, hand, facing, hitX, hitY, hitZ)
            : this.onItemRightClick(world, player, hand).getType();
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (hand == EnumHand.OFF_HAND) {
            return new ActionResult<>(EnumActionResult.PASS, stack);
        }
        // The server tells the client of a cooldown, and a deployer has no client.
        if (!(player instanceof FakePlayer)) {
            player.getCooldownTracker().setCooldown(this, 10);
        }
        if (!world.isRemote) {
            // The quill shows while the window is open, and the edit sent on closing clears it.
            stack.setTagInfo("Editing", new NBTTagByte((byte) 1));
        }
        if (world.isRemote) {
            ClipboardScreens.open(player, null);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    @Override
    public boolean placeBlockAt(ItemStack stack, EntityPlayer player, World world, BlockPos pos,
                                EnumFacing side, float hitX, float hitY, float hitZ,
                                IBlockState newState) {
        if (!super.placeBlockAt(stack, player, world, pos, side, hitX, hitY, hitZ, newState)) {
            return false;
        }
        if (!world.isRemote && stack.hasTagCompound()
            && world.getTileEntity(pos) instanceof ClipboardBlockEntity clipboard) {
            clipboard.setData(stack.getTagCompound().copy());
        }
        return true;
    }
}
