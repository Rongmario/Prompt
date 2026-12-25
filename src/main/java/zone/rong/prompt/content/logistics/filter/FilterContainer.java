/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.filter;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumHand;
import net.minecraftforge.items.SlotItemHandler;

/** The eighteen ghosts of a list filter. */
public class FilterContainer extends AbstractFilterContainer {

    public FilterContainer(InventoryPlayer inventory, EnumHand hand) {
        super(inventory, hand, FilterItem.SLOTS);
        List<ItemStack> items = FilterItem.getItems(this.filter());
        for (int slot = 0; slot < Math.min(FilterItem.SLOTS, items.size()); slot++) {
            this.ghosts.setStackInSlot(slot, items.get(slot));
        }
        for (int row = 0; row < 2; row++) {
            for (int column = 0; column < 9; column++) {
                this.addSlotToContainer(new SlotItemHandler(this.ghosts, row * 9 + column,
                    23 + column * 18, 25 + row * 18));
            }
        }
        this.addPlayerSlots(inventory, 38, 121);
    }

    @Override
    public void configure(FilterScreenPacket.Option option, NBTTagCompound data) {
        ItemStack filter = this.filter();
        switch (option) {
            case ALLOW -> FilterItem.setBlacklist(filter, false);
            case DENY -> FilterItem.setBlacklist(filter, true);
            case RESPECT_DATA -> FilterItem.setRespectNbt(filter, true);
            case IGNORE_DATA -> FilterItem.setRespectNbt(filter, false);
            case CLEAR -> {
                for (int slot = 0; slot < FilterItem.SLOTS; slot++) {
                    this.ghosts.setStackInSlot(slot, ItemStack.EMPTY);
                }
                this.save();
            }
            default -> {}
        }
    }

    @Override
    protected void save() {
        ItemStack filter = this.filter();
        if (!FilterItem.isFilter(filter)) {
            return;
        }
        List<ItemStack> items = new ArrayList<>();
        for (int slot = 0; slot < FilterItem.SLOTS; slot++) {
            ItemStack ghost = this.ghosts.getStackInSlot(slot);
            if (!ghost.isEmpty()) {
                items.add(ghost);
            }
        }
        FilterItem.setItems(filter, items);
    }
}
