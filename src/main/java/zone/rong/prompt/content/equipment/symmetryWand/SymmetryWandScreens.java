/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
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
