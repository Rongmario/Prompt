/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.tool;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraftforge.common.util.EnumHelper;

/**
 * Pretend swordplay. It barely hurts, and takes nothing but knockback.
 */
public class CardboardSwordItem extends ItemSword {

    private static final ToolMaterial CARDBOARD = EnumHelper.addToolMaterial("PROMPT_CARDBOARD",
        0, 59, 2.0F, -1.0F, 5);

    public CardboardSwordItem() {
        super(CARDBOARD);
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return enchantment.type == EnumEnchantmentType.WEAPON
            && enchantment.getName().endsWith("knockback");
    }
}
