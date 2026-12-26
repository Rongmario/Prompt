/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink;

import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import zone.rong.prompt.infrastructure.config.LogisticsConfig;

/**
 * Placed in two clicks. The first picks the block to write to, and the second puts the link on the
 * block to read from.
 */
public class DisplayLinkBlockItem extends ItemBlock {

    private static final String SELECTED = "Selected";

    public DisplayLinkBlockItem(Block block) {
        super(block);
    }

    /** The picked block, or null. A pick made in another dimension does not count. */
    public static @Nullable BlockPos selected(ItemStack stack, World world) {
        NBTTagCompound tag = stack.getSubCompound(SELECTED);
        return tag == null || tag.getInteger("Dimension") != world.provider.getDimension()
            ? null : NBTUtil.getPosFromTag(tag.getCompoundTag("Pos"));
    }

    @Override
    public boolean hasEffect(ItemStack stack) {
        return stack.getSubCompound(SELECTED) != null;
    }

    /** Runs ahead of the clicked block, so that picking a block does not also open it. */
    @Override
    public EnumActionResult onItemUseFirst(EntityPlayer player, World world, BlockPos pos,
                                           EnumFacing side, float hitX, float hitY, float hitZ,
                                           EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        BlockPos selected = selected(stack, world);
        if (player.isSneaking() && selected != null) {
            stack.removeSubCompound(SELECTED);
            this.tell(world, player, "prompt.display_link.clear");
            return EnumActionResult.SUCCESS;
        }
        if (selected == null) {
            NBTTagCompound tag = stack.getOrCreateSubCompound(SELECTED);
            tag.setTag("Pos", NBTUtil.createPosTag(pos));
            tag.setInteger("Dimension", world.provider.getDimension());
            this.tell(world, player, "prompt.display_link.set");
            return EnumActionResult.SUCCESS;
        }
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof DisplayLinkBlock) {
            return EnumActionResult.PASS;
        }
        BlockPos placed = state.getBlock().isReplaceable(world, pos) ? pos : pos.offset(side);
        int range = LogisticsConfig.DISPLAY_LINK_RANGE;
        if (selected.distanceSq(placed) > range * range) {
            this.tell(world, player, "prompt.display_link.too_far");
            return EnumActionResult.FAIL;
        }
        return this.onItemUse(player, world, pos, hand, side, hitX, hitY, hitZ);
    }

    @Override
    public boolean placeBlockAt(ItemStack stack, EntityPlayer player, World world, BlockPos pos,
                                EnumFacing side, float hitX, float hitY, float hitZ,
                                IBlockState state) {
        BlockPos selected = selected(stack, world);
        if (!super.placeBlockAt(stack, player, world, pos, side, hitX, hitY, hitZ, state)) {
            return false;
        }
        if (!world.isRemote && selected != null
            && world.getTileEntity(pos) instanceof DisplayLinkBlockEntity link) {
            link.setTarget(selected);
            stack.removeSubCompound(SELECTED);
            this.tell(world, player, "prompt.display_link.success");
        }
        return true;
    }

    private void tell(World world, EntityPlayer player, String key) {
        if (!world.isRemote) {
            player.sendStatusMessage(new TextComponentTranslation(key), true);
        }
    }
}
