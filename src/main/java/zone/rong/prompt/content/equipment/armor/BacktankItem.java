/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.armor;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.config.EquipmentConfig;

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

    /** The unlisted block item does the placing, and the block keeps a copy of this stack. */
    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        return (this.fireResistant ? AllItems.NETHERITE_BACKTANK_PLACEABLE
            : AllItems.COPPER_BACKTANK_PLACEABLE).get()
            .onItemUse(player, world, pos, hand, facing, hitX, hitY, hitZ);
    }

    /** A netherite tank keeps working in lava. */
    public boolean isFireResistant() {
        return this.fireResistant;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        tooltip.add(PromptLang.translate("backtank.air", BacktankUtil.getAir(stack),
            EquipmentConfig.AIR_IN_BACKTANK).string());
    }

    @Override
    public boolean showDurabilityBar(ItemStack stack) {
        return BacktankUtil.getAir(stack) < EquipmentConfig.AIR_IN_BACKTANK;
    }

    @Override
    public double getDurabilityForDisplay(ItemStack stack) {
        return 1.0D - BacktankUtil.getAir(stack) / (double) EquipmentConfig.AIR_IN_BACKTANK;
    }
}
