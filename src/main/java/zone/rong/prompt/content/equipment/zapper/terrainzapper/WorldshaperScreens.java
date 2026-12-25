/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.zapper.terrainzapper;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumHand;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Opens the shaper's window, away from anything the server loads. */
public final class WorldshaperScreens {

    private WorldshaperScreens() {}

    @SideOnly(Side.CLIENT)
    public static void open(EntityPlayer player, EnumHand hand) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        if (mc.player == player) {
            mc.displayGuiScreen(new zone.rong.prompt.client.WorldshaperScreen(hand));
        }
    }
}
