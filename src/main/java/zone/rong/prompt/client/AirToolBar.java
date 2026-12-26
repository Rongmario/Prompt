/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.equipment.armor.BacktankUtil;

/** The bar of a tool that runs on air shows the air the player wears, and wear without any. */
@SideOnly(Side.CLIENT)
public final class AirToolBar {

    private AirToolBar() {}

    public static boolean isShown(ItemStack stack) {
        return !tanks().isEmpty() || stack.isItemDamaged();
    }

    /** How much of the bar is gone, as the item API counts it. */
    public static double missing(ItemStack stack) {
        List<ItemStack> tanks = tanks();
        if (tanks.isEmpty()) {
            return (double) stack.getItemDamage() / stack.getMaxDamage();
        }
        return 1 - tanks.stream()
            .mapToDouble(tank -> (double) BacktankUtil.getAir(tank) / BacktankUtil.maxAir(tank))
            .average().getAsDouble();
    }

    private static List<ItemStack> tanks() {
        EntityPlayer player = Minecraft.getMinecraft().player;
        return player == null ? List.of() : BacktankUtil.getAllWithAir(player);
    }
}
