/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.armor;

import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemArmor.ArmorMaterial;
import net.minecraftforge.common.util.EnumHelper;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.Prompt;

/**
 * The materials Create's own armour is made of. The numbers are Create's.
 */
public final class AllArmorMaterials {

    public static final ArmorMaterial COPPER = EnumHelper.addArmorMaterial("PROMPT_COPPER",
        Prompt.ID + ":copper_diving", 11, new int[] { 1, 2, 3, 1 }, 9,
        AllSoundEvents.COPPER_ARMOR_EQUIP.getMainEvent(), 0.0F);

    public static final ArmorMaterial NETHERITE = EnumHelper.addArmorMaterial("PROMPT_NETHERITE",
        Prompt.ID + ":netherite_diving", 37, new int[] { 3, 6, 8, 3 }, 15,
        SoundEvents.ITEM_ARMOR_EQUIP_IRON, 3.0F);

    public static final ArmorMaterial CARDBOARD = EnumHelper.addArmorMaterial("PROMPT_CARDBOARD",
        Prompt.ID + ":cardboard", 5, new int[] { 1, 2, 3, 1 }, 9,
        SoundEvents.ITEM_ARMOR_EQUIP_LEATHER, 0.0F);

    private AllArmorMaterials() {}
}
