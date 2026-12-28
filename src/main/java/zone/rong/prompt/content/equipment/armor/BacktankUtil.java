/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.armor;

import zone.rong.prompt.compat.baubles.BaublesCompat;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.SPacketTitle;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import zone.rong.prompt.AllEnchantments;
import zone.rong.prompt.AllSoundEvents;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import zone.rong.prompt.infrastructure.config.EquipmentConfig;

/**
 * The air a worn backtank holds, and who is drawing on it.
 */
public final class BacktankUtil {

    private static final String AIR = "Air";

    private BacktankUtil() {}

    public static int getAir(ItemStack backtank) {
        NBTTagCompound tag = backtank.getTagCompound();
        return tag == null ? 0 : Math.min(tag.getInteger(AIR), maxAir(backtank));
    }

    public static int maxAir(ItemStack backtank) {
        return EquipmentConfig.AIR_IN_BACKTANK + EquipmentConfig.ENCHANTED_BACKTANK_CAPACITY
            * EnchantmentHelper.getEnchantmentLevel(AllEnchantments.CAPACITY, backtank);
    }

    public static void setAir(ItemStack backtank, int air) {
        NBTTagCompound tag = backtank.hasTagCompound()
            ? backtank.getTagCompound() : new NBTTagCompound();
        tag.setInteger(AIR, Math.max(0, Math.min(air, maxAir(backtank))));
        backtank.setTagCompound(tag);
    }

    public static boolean hasAirRemaining(ItemStack backtank) {
        return getAir(backtank) > 0;
    }

    /** Every tank the entity is wearing that still has air, emptiest first. */
    public static List<ItemStack> getAllWithAir(EntityLivingBase entity) {
        List<ItemStack> tanks = new ArrayList<>();
        for (EntityEquipmentSlot slot : EntityEquipmentSlot.values()) {
            if (slot.getSlotType() != EntityEquipmentSlot.Type.ARMOR) {
                continue;
            }
            ItemStack stack = entity.getItemStackFromSlot(slot);
            if (stack.getItem() instanceof BacktankItem && hasAirRemaining(stack)) {
                tanks.add(stack);
            }
        }
        for (ItemStack stack : BaublesCompat.worn(entity)) {
            if (stack.getItem() instanceof BacktankItem && hasAirRemaining(stack)) {
                tanks.add(stack);
            }
        }
        tanks.sort((first, second) -> Integer.compare(getAir(first), getAir(second)));
        return tanks;
    }

    /** Takes air from the emptiest tank first, and says whether there was any to take. */
    public static boolean consumeAir(EntityLivingBase entity, int amount) {
        List<ItemStack> tanks = getAllWithAir(entity);
        if (tanks.isEmpty()) {
            return false;
        }
        ItemStack tank = tanks.get(0);
        int before = getAir(tank);
        setAir(tank, before - amount);
        if (entity instanceof EntityPlayerMP player) {
            warn(player, before, getAir(tank), maxAir(tank) / 10, false);
            warn(player, before, getAir(tank), 1, true);
        }
        return true;
    }

    /**
     * Spends air for one use of a tool, so that the tool itself does not wear.
     *
     * @param usesPerTank how many uses one unenchanted tank pays for. 0 means the tool never wears
     * @return false when the tool has to take the wear
     */
    public static boolean canAbsorbDamage(EntityLivingBase entity, int usesPerTank) {
        return usesPerTank == 0
            || entity instanceof EntityPlayer player && player.isCreative()
            || consumeAir(entity, Math.max(EquipmentConfig.AIR_IN_BACKTANK / usesPerTank, 1));
    }

    private static void warn(EntityPlayerMP player, int before, int after, int threshold,
                             boolean depleted) {
        if (after > threshold || before <= threshold) {
            return;
        }
        AllSoundEvents.DENY.playOnServer(player.world, player.getPosition(), 1.0F, 1.25F);
        AllSoundEvents.STEAM.playOnServer(player.world, player.getPosition(), 0.5F, 0.5F);
        // A player who is only a test fixture or a machine has nowhere to read it.
        if (player.connection == null) {
            return;
        }
        ITextComponent sign = new TextComponentString("\u26A0 ");
        sign.getStyle().setColor(depleted ? TextFormatting.RED : TextFormatting.GOLD);
        ITextComponent message = new TextComponentTranslation(
            depleted ? "prompt.backtank.depleted" : "prompt.backtank.low");
        message.getStyle().setColor(TextFormatting.GRAY);
        player.connection.sendPacket(new SPacketTitle(10, 40, 10));
        player.connection.sendPacket(new SPacketTitle(SPacketTitle.Type.SUBTITLE,
            sign.appendSibling(message)));
        player.connection.sendPacket(new SPacketTitle(SPacketTitle.Type.TITLE,
            new TextComponentString("")));
    }
}
