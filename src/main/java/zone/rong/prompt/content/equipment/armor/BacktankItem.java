/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.equipment.armor;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Worn on the back and filled by its block form. Diving gear breathes from it.
 */
public class BacktankItem extends ItemArmor {

    private final boolean fireResistant;

    public BacktankItem(ArmorMaterial material, boolean fireResistant) {
        super(material, 0, EntityEquipmentSlot.CHEST);
        this.fireResistant = fireResistant;
        this.setMaxStackSize(1);
    }

    /** A netherite tank keeps working in lava. */
    public boolean isFireResistant() {
        return this.fireResistant;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        tooltip.add("Air: " + BacktankUtil.getAir(stack) + " / " + BacktankUtil.MAX_AIR);
    }

    @Override
    public boolean showDurabilityBar(ItemStack stack) {
        return BacktankUtil.getAir(stack) < BacktankUtil.MAX_AIR;
    }

    @Override
    public double getDurabilityForDisplay(ItemStack stack) {
        return 1.0D - BacktankUtil.getAir(stack) / (double) BacktankUtil.MAX_AIR;
    }
}
