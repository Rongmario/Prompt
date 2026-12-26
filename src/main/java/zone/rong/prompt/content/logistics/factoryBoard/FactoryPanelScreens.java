/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.factoryBoard;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.logistics.packagerLink.LogisticallyLinkedBlockItem;

public final class FactoryPanelScreens {

    private FactoryPanelScreens() {}

    /** A click on a panel as the client sees it. Returns true when the server need not hear of it. */
    @SideOnly(Side.CLIENT)
    public static boolean click(FactoryPanelBehaviour panel, ItemStack held) {
        if (held.getItem() == AllItems.WRENCH.get()) {
            return false;
        }
        if (zone.rong.prompt.client.FactoryPanelConnectionHandler.panelClicked(panel)) {
            return true;
        }
        if (panel.isEmpty() || held.getItem() instanceof LogisticallyLinkedBlockItem) {
            return false;
        }
        net.minecraft.client.Minecraft.getMinecraft()
            .displayGuiScreen(new zone.rong.prompt.client.FactoryPanelScreen(panel));
        return true;
    }
}
