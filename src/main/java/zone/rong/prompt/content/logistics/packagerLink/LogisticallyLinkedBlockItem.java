/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.packagerLink;

import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/**
 * A stock link or stock ticker in item form, carrying the frequency it will join when placed.
 *
 * <p>An item with no frequency gets a fresh one on placement, and clicking a placed link copies
 * that link's frequency onto the item, which is how several links end up on one network.
 */
public class LogisticallyLinkedBlockItem extends ItemBlock {

    private static final String FREQUENCY = "Frequency";

    public LogisticallyLinkedBlockItem(Block block) {
        super(block);
        this.setMaxStackSize(64);
    }

    @Nullable
    public static UUID getFrequency(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        return tag != null && tag.hasUniqueId(FREQUENCY) ? tag.getUniqueId(FREQUENCY) : null;
    }

    public static void setFrequency(ItemStack stack, UUID frequency) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            stack.setTagCompound(tag = new NBTTagCompound());
        }
        tag.setUniqueId(FREQUENCY, frequency);
    }
}
