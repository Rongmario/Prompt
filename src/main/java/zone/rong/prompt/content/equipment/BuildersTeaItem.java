/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;

/**
 * Drunk for three minutes of haste, and leaves the bottle behind.
 */
public class BuildersTeaItem extends ItemFood {

    public BuildersTeaItem() {
        super(1, 0.6F, false);
        this.setMaxStackSize(16);
        this.setAlwaysEdible();
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return 42;
    }

    @Override
    protected void onFoodEaten(ItemStack stack, World world, EntityPlayer player) {
        super.onFoodEaten(stack, world, player);
        if (!world.isRemote) {
            player.addPotionEffect(new PotionEffect(MobEffects.HASTE, 3 * 60 * 20, 0, false, false));
        }
        if (!player.isCreative() && !player.inventory.addItemStackToInventory(
            new ItemStack(Items.GLASS_BOTTLE))) {
            player.dropItem(new ItemStack(Items.GLASS_BOTTLE), false);
        }
    }
}
