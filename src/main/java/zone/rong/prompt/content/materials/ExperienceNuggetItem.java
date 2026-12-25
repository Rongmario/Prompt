/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.materials;

import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;

/**
 * Bottled experience in solid form. Three points a nugget, the whole stack unless the player is
 * sneaking.
 */
public class ExperienceNuggetItem extends Item {

    private static final int VALUE = 3;

    public ExperienceNuggetItem() {
        this.setMaxStackSize(64);
    }

    @Override
    public boolean hasEffect(ItemStack stack) {
        return true;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player,
                                                    EnumHand hand) {
        ItemStack nuggets = player.getHeldItem(hand);
        if (world.isRemote) {
            return new ActionResult<>(EnumActionResult.SUCCESS, nuggets);
        }

        int used = player.isSneaking() ? 1 : nuggets.getCount();
        world.spawnEntity(new EntityXPOrb(world, player.posX, player.posY + 0.5D, player.posZ,
            VALUE * used));
        nuggets.shrink(used);
        return new ActionResult<>(EnumActionResult.SUCCESS, nuggets);
    }
}
