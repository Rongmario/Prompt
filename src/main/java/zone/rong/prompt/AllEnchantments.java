/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraftforge.common.util.EnumHelper;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import zone.rong.prompt.content.equipment.armor.BacktankItem;

@Mod.EventBusSubscriber(modid = Prompt.ID)
public final class AllEnchantments {

    private static final EnumEnchantmentType BACKTANKS =
        EnumHelper.addEnchantmentType("PROMPT_BACKTANK", item -> item instanceof BacktankItem);

    /** A backtank holds more air for each level. */
    public static final Enchantment CAPACITY = new Levelled(BACKTANKS, EntityEquipmentSlot.CHEST, 3)
        .setName(Prompt.ID + ".capacity")
        .setRegistryName(Prompt.ID, "capacity");

    private AllEnchantments() {}

    @SubscribeEvent
    public static void register(RegistryEvent.Register<Enchantment> event) {
        event.getRegistry().register(CAPACITY);
    }

    /** Offered at the same enchanting levels as Create's. */
    private static final class Levelled extends Enchantment {

        private final int levels;

        private Levelled(EnumEnchantmentType type, EntityEquipmentSlot slot, int levels) {
            super(Rarity.COMMON, type, new EntityEquipmentSlot[] {slot});
            this.levels = levels;
        }

        @Override
        public int getMaxLevel() {
            return this.levels;
        }

        @Override
        public int getMinEnchantability(int level) {
            return 15 * level;
        }

        @Override
        public int getMaxEnchantability(int level) {
            return 15 * level + 30;
        }
    }
}
