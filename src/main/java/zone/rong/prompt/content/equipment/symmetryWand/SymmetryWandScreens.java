/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.equipment.symmetryWand;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumHand;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Opens the wand's own window. Kept apart from the item so the server never loads the screen.
 */
public final class SymmetryWandScreens {

    private SymmetryWandScreens() {}

    @SideOnly(Side.CLIENT)
    public static void open(EntityPlayer player, EnumHand hand) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        if (mc.player == player) {
            mc.displayGuiScreen(new zone.rong.prompt.client.SymmetryWandScreen(hand));
        }
    }
}
