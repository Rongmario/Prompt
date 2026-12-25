/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.clipboard;

import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Opens the clipboard window. Kept apart from the block so the server never loads the screen.
 */
public final class ClipboardScreens {

    private ClipboardScreens() {}

    @SideOnly(Side.CLIENT)
    public static void open(EntityPlayer player, @Nullable BlockPos pos) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        if (mc.player != player) {
            return;
        }
        mc.displayGuiScreen(new zone.rong.prompt.client.ClipboardScreen(
            player.inventory.currentItem, pos));
    }
}
