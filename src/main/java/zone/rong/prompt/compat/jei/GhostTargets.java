/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.jei;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

import mezz.jei.api.IModRegistry;
import mezz.jei.api.gui.IGhostIngredientHandler;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import zone.rong.prompt.foundation.gui.menu.GhostItemContainer;
import zone.rong.prompt.foundation.gui.menu.GhostItemSubmitPacket;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/** Lets an item be dragged from HEI into a screen's ghost slots. */
final class GhostTargets<T extends GuiContainer> implements IGhostIngredientHandler<T> {

    static <T extends GuiContainer> void register(IModRegistry registry, Class<T> screen) {
        registry.addGhostIngredientHandler(screen, new GhostTargets<>());
    }

    @Override
    public <I> List<Target<I>> getTargets(T gui, I ingredient, boolean doStart) {
        List<Target<I>> targets = new ArrayList<>();
        if (!(ingredient instanceof ItemStack stack)) {
            return targets;
        }
        GhostItemContainer menu = (GhostItemContainer) gui.inventorySlots;
        for (Slot slot : gui.inventorySlots.inventorySlots) {
            int index = slot.slotNumber;
            if (index >= menu.ghostSlots() || !menu.isEditable(index)) {
                continue;
            }
            Rectangle area = new Rectangle(gui.getGuiLeft() + slot.xPos, gui.getGuiTop() + slot.yPos, 16, 16);
            targets.add(new Target<>() {
                @Override
                public Rectangle getArea() {
                    return area;
                }

                @Override
                public void accept(I dropped) {
                    menu.setGhost(index, stack);
                    PromptNetwork.sendToServer(new GhostItemSubmitPacket(index, stack));
                }
            });
        }
        return targets;
    }

    @Override
    public void onComplete() {}
}
