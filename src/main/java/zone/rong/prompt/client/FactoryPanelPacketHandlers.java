/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelBehaviour;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelConnection;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelPosition;

@SideOnly(Side.CLIENT)
public final class FactoryPanelPacketHandlers {

    private FactoryPanelPacketHandlers() {}

    public static void effect(FactoryPanelPosition from, FactoryPanelPosition to, boolean success) {
        FactoryPanelBehaviour panel =
            FactoryPanelBehaviour.at(Minecraft.getMinecraft().world, to);
        if (panel == null) {
            return;
        }
        panel.bulb.setValue(1);
        FactoryPanelConnection connection = panel.targetedBy.get(from);
        if (connection != null) {
            connection.success = success;
        }
    }
}
