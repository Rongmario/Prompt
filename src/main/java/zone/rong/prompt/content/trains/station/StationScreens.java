/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.station;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Keeps the station's screen out of what a server loads. */
public final class StationScreens {

    private StationScreens() {}

    @SideOnly(Side.CLIENT)
    public static void update(StationScreenPacket packet) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        if (mc.currentScreen instanceof zone.rong.prompt.client.StationScreen screen) {
            screen.update(packet);
        } else if (packet.open) {
            mc.displayGuiScreen(new zone.rong.prompt.client.StationScreen(packet));
        }
    }
}
