/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.palettes;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemDoor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * The item that places one of Create's doors.
 *
 * <p>1.12.2's own {@code ItemDoor} is not an {@code ItemBlock}, and the registry wants one for a
 * block's item, so this places both halves the way that class does.
 */
public class MetalDoorItem extends ItemBlock {

    public MetalDoorItem(Block block) {
        super(block);
        this.setMaxStackSize(64);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos,
                                      EnumHand hand, EnumFacing facing, float hitX, float hitY,
                                      float hitZ) {
        if (facing != EnumFacing.UP) {
            return EnumActionResult.FAIL;
        }
        BlockPos placeAt = world.getBlockState(pos).getBlock().isReplaceable(world, pos)
            ? pos : pos.offset(facing);
        ItemStack held = player.getHeldItem(hand);
        if (!player.canPlayerEdit(placeAt, facing, held)
            || !this.block.canPlaceBlockAt(world, placeAt)) {
            return EnumActionResult.FAIL;
        }

        EnumFacing placerFacing = EnumFacing.fromAngle(player.rotationYaw);
        int offsetX = placerFacing.getXOffset();
        int offsetZ = placerFacing.getZOffset();
        boolean rightHinge = offsetX < 0 && hitZ < 0.5F || offsetX > 0 && hitZ > 0.5F
            || offsetZ < 0 && hitX > 0.5F || offsetZ > 0 && hitX < 0.5F;
        ItemDoor.placeDoor(world, placeAt, placerFacing, this.block, rightHinge);

        SoundType sound = this.block.getSoundType(world.getBlockState(placeAt), world, placeAt,
            player);
        world.playSound(player, placeAt, sound.getPlaceSound(), SoundCategory.BLOCKS,
            (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
        held.shrink(1);
        return EnumActionResult.SUCCESS;
    }
}
