/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.elevator;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Keeps the contact's screen out of what a server loads. */
public final class ElevatorContactScreens {

    private ElevatorContactScreens() {}

    @SideOnly(Side.CLIENT)
    public static void open(EntityPlayer player, BlockPos pos) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        if (mc.player == player
            && mc.world.getTileEntity(pos) instanceof ElevatorContactBlockEntity contact) {
            mc.displayGuiScreen(new zone.rong.prompt.client.ElevatorContactScreen(contact));
        }
    }
}
