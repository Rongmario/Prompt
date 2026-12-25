/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.jei;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.IModRegistry;
import mezz.jei.api.gui.IAdvancedGuiHandler;
import mezz.jei.api.gui.IGhostIngredientHandler;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import zone.rong.prompt.client.AbstractFilterScreen;
import zone.rong.prompt.foundation.gui.menu.GhostItemContainer;
import zone.rong.prompt.foundation.gui.menu.GhostItemSubmitPacket;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/** Lets an item be dragged from HEI into a filter, and keeps HEI's list off the large item. */
final class FilterGhosts<T extends AbstractFilterScreen<?>>
    implements IGhostIngredientHandler<T>, IAdvancedGuiHandler<T> {

    private final Class<T> screen;

    private FilterGhosts(Class<T> screen) {
        this.screen = screen;
    }

    static <T extends AbstractFilterScreen<?>> void register(IModRegistry registry, Class<T> screen) {
        FilterGhosts<T> handler = new FilterGhosts<>(screen);
        registry.addGhostIngredientHandler(screen, handler);
        registry.addAdvancedGuiHandlers(handler);
    }

    @Override
    public <I> List<Target<I>> getTargets(T gui, I ingredient, boolean doStart) {
        List<Target<I>> targets = new ArrayList<>();
        if (!(ingredient instanceof ItemStack stack)) {
            return targets;
        }
        for (Slot slot : gui.inventorySlots.inventorySlots) {
            int index = slot.slotNumber;
            var menu = (GhostItemContainer) gui.inventorySlots;
            if (index >= menu.ghostSlots() || !menu.isEditable(index)) {
                continue;
            }
            Rectangle area = new Rectangle(gui.getGuiLeft() + slot.xPos, gui.getGuiTop() + slot.yPos,
                16, 16);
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

    @Override
    public Class<T> getGuiContainerClass() {
        return this.screen;
    }

    @Override
    public List<Rectangle> getGuiExtraAreas(T gui) {
        return List.of(gui.itemArea());
    }
}
