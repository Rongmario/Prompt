/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.blueprint;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Hangs a blueprint on the face that was clicked, or lays it there with its top away from the
 * player.
 */
public class BlueprintItem extends Item {

    public BlueprintItem() {
        this.setMaxStackSize(16);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        BlockPos target = pos.offset(facing);
        if (!player.canPlayerEdit(target, facing, player.getHeldItem(hand))) {
            return EnumActionResult.FAIL;
        }

        BlueprintEntity blueprint = new BlueprintEntity(world, target, facing,
            facing.getAxis().isHorizontal() ? EnumFacing.DOWN : player.getHorizontalFacing());
        if (!blueprint.onValidSurface()) {
            return EnumActionResult.FAIL;
        }
        if (!world.isRemote) {
            blueprint.playPlaceSound();
            world.spawnEntity(blueprint);
            if (!player.capabilities.isCreativeMode) {
                player.getHeldItem(hand).shrink(1);
            }
        }
        return EnumActionResult.SUCCESS;
    }
}
