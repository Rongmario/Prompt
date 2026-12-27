/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.schematics.cannon;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.equipment.clipboard.ClipboardEntry;
import zone.rong.prompt.foundation.utility.PromptLang;

/** What a print still needs, set against what the cannon can reach. */
public class MaterialChecklist {

    private static final int ENTRIES_PER_PAGE = 5;
    private static final int ENTRIES_PER_CLIPBOARD_PAGE = 7;

    private record Kind(Item item, int meta) {

        static Kind of(ItemStack stack) {
            // A part used bottle of glue still counts as glue.
            return new Kind(stack.getItem(),
                stack.getItem() == AllItems.SUPER_GLUE.get() ? 0 : stack.getMetadata());
        }

        ItemStack stack() {
            return new ItemStack(this.item, 1, this.meta);
        }
    }

    private final Map<Kind, Integer> required = new LinkedHashMap<>();
    private final Map<Kind, Integer> gathered = new LinkedHashMap<>();
    public boolean blocksNotLoaded;

    public void clear() {
        this.required.clear();
        this.gathered.clear();
        this.blocksNotLoaded = false;
    }

    public void require(ItemStack stack) {
        if (!stack.isEmpty()) {
            this.required.merge(Kind.of(stack), stack.getCount(), Integer::sum);
        }
    }

    public void collect(ItemStack stack) {
        Kind kind = Kind.of(stack);
        if (!stack.isEmpty() && this.required.containsKey(kind)) {
            this.gathered.merge(kind, stack.getCount(), Integer::sum);
        }
    }

    public int required(Item item, int meta) {
        return this.required.getOrDefault(new Kind(item, meta), 0);
    }

    private int missing(Kind kind) {
        return this.required.get(kind) - this.gathered.getOrDefault(kind, 0);
    }

    /** Missing materials first, both by name. */
    private List<Kind> sorted() {
        return this.required.keySet().stream()
            .sorted(Comparator.<Kind>comparingInt(kind -> this.missing(kind) > 0 ? 0 : 1)
                .thenComparing(kind -> kind.stack().getDisplayName().toLowerCase(Locale.ROOT)))
            .toList();
    }

    public ItemStack createWrittenClipboard() {
        List<List<ClipboardEntry>> pages = new ArrayList<>();
        List<ClipboardEntry> page = new ArrayList<>();
        if (this.blocksNotLoaded) {
            page.add(new ClipboardEntry(false, TextFormatting.RED
                + PromptLang.translateDirect("materialChecklist.blocksNotLoaded").getFormattedText()));
        }
        int written = 0;
        for (Kind kind : this.sorted()) {
            boolean done = this.missing(kind) <= 0;
            if (written == ENTRIES_PER_CLIPBOARD_PAGE) {
                written = 0;
                page.add(new ClipboardEntry(done, ">>>"));
                pages.add(page);
                page = new ArrayList<>();
            }
            written++;
            int amount = done ? this.required.get(kind) : this.missing(kind);
            page.add(new ClipboardEntry(done, kind.stack().getDisplayName() + "\n x" + amount + " | " + amount / 64
                + "\u25A4 +" + amount % 64).displayItem(kind.stack(), done ? 0 : amount));
        }
        pages.add(page);
        ItemStack clipboard = new ItemStack(AllBlocks.CLIPBOARD.get());
        NBTTagCompound tag = new NBTTagCompound();
        ClipboardEntry.writePages(tag, pages);
        clipboard.setTagCompound(tag);
        clipboard.setTranslatableName("prompt.materialChecklist");
        return clipboard;
    }

    public ItemStack createWrittenBook() {
        List<ITextComponent> pages = new ArrayList<>();
        if (this.blocksNotLoaded) {
            pages.add(colored(new TextComponentTranslation("prompt.materialChecklist.blocksNotLoaded"),
                TextFormatting.RED));
        }
        ITextComponent page = new TextComponentString("");
        int written = 0;
        for (Kind kind : this.sorted()) {
            boolean done = this.missing(kind) <= 0;
            if (written == ENTRIES_PER_PAGE) {
                written = 0;
                page.appendSibling(colored(new TextComponentString("\n >>>"),
                    done ? TextFormatting.DARK_GREEN : TextFormatting.BLUE));
                pages.add(page);
                page = new TextComponentString("");
            }
            written++;
            int amount = done ? this.required.get(kind) : this.missing(kind);
            ITextComponent name = new TextComponentTranslation(kind.stack().getTranslationKey() + ".name");
            if (done) {
                name.appendText(" \u2714");
            }
            page.appendSibling(colored(name, done ? TextFormatting.DARK_GREEN : TextFormatting.BLUE));
            page.appendSibling(colored(new TextComponentString("\n x" + amount), TextFormatting.BLACK));
            page.appendSibling(colored(new TextComponentString(
                " | " + amount / 64 + "\u25A4 +" + amount % 64 + "\n"), TextFormatting.GRAY));
        }
        pages.add(page);

        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        NBTTagList list = new NBTTagList();
        pages.forEach(text -> list.appendTag(new NBTTagString(ITextComponent.Serializer.componentToJson(text))));
        book.setTagInfo("pages", list);
        book.setTagInfo("author", new NBTTagString("Schematicannon"));
        book.setTagInfo("title", new NBTTagString(TextFormatting.BLUE + "Material Checklist"));
        book.setTranslatableName("prompt.materialChecklist");
        return book;
    }

    private static ITextComponent colored(ITextComponent text, TextFormatting color) {
        text.getStyle().setColor(color);
        return text;
    }
}
