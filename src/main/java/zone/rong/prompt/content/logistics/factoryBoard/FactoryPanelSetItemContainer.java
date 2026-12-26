/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.factoryBoard;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.items.SlotItemHandler;
import zone.rong.prompt.foundation.gui.menu.GhostItemContainer;

/** One ghost slot that becomes the panel's item. */
public class FactoryPanelSetItemContainer extends GhostItemContainer {

    public final FactoryPanelBehaviour panel;

    public FactoryPanelSetItemContainer(EntityPlayer player, FactoryPanelBehaviour panel) {
        super(player, 1);
        this.panel = panel;
        this.addSlotToContainer(new SlotItemHandler(this.ghosts, 0, 74, 28));
        this.addPlayerSlots(player.inventory, 13, 112);
    }

    @Override
    protected void save() {
        if (!this.player.world.isRemote && this.panel.active
            && !this.ghosts.getStackInSlot(0).isEmpty()) {
            this.panel.setFilter(this.ghosts.getStackInSlot(0));
            this.panel.blockEntity.notifyUpdate();
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return this.panel.active && !this.panel.blockEntity.isInvalid()
            && player.getDistanceSqToCenter(this.panel.getPos()) <= 64;
    }
}
