/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */


package zone.rong.prompt.content.logistics.filter;

import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumHand;

/** The package filter holds an address and no items. */
public class PackageFilterContainer extends AbstractFilterContainer {

    public PackageFilterContainer(InventoryPlayer inventory, EnumHand hand) {
        super(inventory, hand, 0);
        this.addPlayerSlots(inventory, 40, 101);
    }

    @Override
    public void configure(FilterScreenPacket.Option option, NBTTagCompound data) {
        ItemStack filter = this.filter();
        if (!FilterItem.isFilter(filter)) {
            return;
        }
        if (option == FilterScreenPacket.Option.CLEAR) {
            FilterItem.setAddress(filter, "");
        } else if (option == FilterScreenPacket.Option.UPDATE_ADDRESS) {
            FilterItem.setAddress(filter, data.getString("Address"));
        }
    }

    @Override
    protected void save() {}
}
