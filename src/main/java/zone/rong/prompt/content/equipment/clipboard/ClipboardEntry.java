/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.clipboard;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

/**
 * One line on a clipboard: a tick box, its text, and an item it may show beside them.
 */
public class ClipboardEntry {

    public boolean checked;

    public String text;

    public ItemStack icon = ItemStack.EMPTY;

    public int itemAmount;

    public ClipboardEntry(boolean checked, String text) {
        this.checked = checked;
        this.text = text;
    }

    public ClipboardEntry displayItem(ItemStack icon, int amount) {
        this.icon = icon;
        this.itemAmount = amount;
        return this;
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setBoolean("Checked", this.checked);
        tag.setString("Text", this.text);
        if (!this.icon.isEmpty()) {
            tag.setTag("Icon", this.icon.writeToNBT(new NBTTagCompound()));
            tag.setInteger("Amount", this.itemAmount);
        }
        return tag;
    }

    public static ClipboardEntry read(NBTTagCompound tag) {
        ClipboardEntry entry = new ClipboardEntry(tag.getBoolean("Checked"), tag.getString("Text"));
        if (tag.hasKey("Icon")) {
            entry.displayItem(new ItemStack(tag.getCompoundTag("Icon")), tag.getInteger("Amount"));
        }
        return entry;
    }

    public static List<List<ClipboardEntry>> readPages(ItemStack clipboard) {
        return clipboard.hasTagCompound() ? readPages(clipboard.getTagCompound())
            : new ArrayList<>();
    }

    public static List<List<ClipboardEntry>> readPages(NBTTagCompound tag) {
        List<List<ClipboardEntry>> pages = new ArrayList<>();
        NBTTagList pageList = tag.getTagList("Pages", 9);
        for (int page = 0; page < pageList.tagCount(); page++) {
            NBTTagList entryList = (NBTTagList) pageList.get(page);
            List<ClipboardEntry> entries = new ArrayList<>();
            for (int entry = 0; entry < entryList.tagCount(); entry++) {
                entries.add(read(entryList.getCompoundTagAt(entry)));
            }
            pages.add(entries);
        }
        return pages;
    }

    public static void writePages(NBTTagCompound tag, List<List<ClipboardEntry>> pages) {
        NBTTagList pageList = new NBTTagList();
        for (List<ClipboardEntry> entries : pages) {
            NBTTagList entryList = new NBTTagList();
            entries.forEach(entry -> entryList.appendTag(entry.write()));
            pageList.appendTag(entryList);
        }
        tag.setTag("Pages", pageList);
    }

    /** True once anything has been written, which is what the block's own model goes by. */
    public static boolean isWritten(ItemStack clipboard) {
        for (List<ClipboardEntry> page : readPages(clipboard)) {
            for (ClipboardEntry entry : page) {
                if (!entry.text.trim().isEmpty()) {
                    return true;
                }
            }
        }
        return false;
    }
}
