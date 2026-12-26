/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.redstoneRequester;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;
import zone.rong.prompt.foundation.gui.menu.GhostItemContainer;

/** The requester's nine ghost slots over the player's inventory. */
public class RedstoneRequesterContainer extends GhostItemContainer {

    public final RedstoneRequesterBlockEntity requester;

    public RedstoneRequesterContainer(EntityPlayer player,
                                      RedstoneRequesterBlockEntity requester) {
        super(player, RedstoneRequesterBlockEntity.ORDER_SIZE);
        this.requester = requester;
        for (int slot = 0; slot < this.ghostSlots(); slot++) {
            this.ghosts.setStackInSlot(slot, requester.getStack(slot).copy());
            this.addSlotToContainer(new SlotItemHandler(this.ghosts, slot, 27 + slot * 20, 28));
        }
        this.addPlayerSlots(player.inventory, 5, 142);
    }

    @Override
    protected void save() {
        if (this.player.world.isRemote) {
            return;
        }
        for (int slot = 0; slot < this.ghostSlots(); slot++) {
            ItemStack stack = this.ghosts.getStackInSlot(slot);
            this.requester.setStack(slot, stack);
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return !this.requester.isInvalid()
            && player.getDistanceSqToCenter(this.requester.getPos()) <= 64;
    }
}
