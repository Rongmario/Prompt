/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.filter;

import java.util.List;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumHand;
import net.minecraftforge.items.SlotItemHandler;
import zone.rong.prompt.content.logistics.filter.attribute.AttributeMode;
import zone.rong.prompt.content.logistics.filter.attribute.ItemAttribute;

/** A reference item to read attributes off, and a tag that stands for the chosen ones. */
public class AttributeFilterContainer extends AbstractFilterContainer {

    public static final int REFERENCE = 0;

    public static final int SELECTED = 1;

    public AttributeFilterContainer(InventoryPlayer inventory, EnumHand hand) {
        super(inventory, hand, 2);
        this.ghosts.setStackInSlot(SELECTED, new ItemStack(Items.NAME_TAG));
        this.addSlotToContainer(new SlotItemHandler(this.ghosts, REFERENCE, 16, 27));
        this.addSlotToContainer(new SlotItemHandler(this.ghosts, SELECTED, 16, 62));
        this.addPlayerSlots(inventory, 51, 107);
    }

    @Override
    public boolean isEditable(int slot) {
        return slot == REFERENCE;
    }

    @Override
    protected int shiftTarget() {
        return REFERENCE;
    }

    @Override
    public void configure(FilterScreenPacket.Option option, NBTTagCompound data) {
        ItemStack filter = this.filter();
        AttributeMode mode = FilterItem.getAttributeMode(filter);
        List<ItemAttribute.Entry> entries = FilterItem.getAttributes(filter);
        switch (option) {
            case ALLOW -> mode = AttributeMode.ANY;
            case ALLOW_ALL -> mode = AttributeMode.ALL;
            case DENY -> mode = AttributeMode.DENY;
            case ADD, ADD_INVERTED -> {
                ItemAttribute attribute = ItemAttribute.read(data);
                if (attribute == null
                    || entries.stream().anyMatch(entry -> entry.attribute().equals(attribute))) {
                    return;
                }
                entries.add(new ItemAttribute.Entry(attribute,
                    option == FilterScreenPacket.Option.ADD_INVERTED));
            }
            case CLEAR -> entries.clear();
            default -> {
                return;
            }
        }
        FilterItem.setAttributes(filter, mode, entries);
    }
}
