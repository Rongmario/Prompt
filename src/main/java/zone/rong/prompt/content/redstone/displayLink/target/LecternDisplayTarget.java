/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.target;

import java.util.List;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import zone.rong.prompt.content.redstone.lectern.LecternBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTarget;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTargetStats;

/** Writes pages into the book on a lectern, binding a book and quill to do it. */
public class LecternDisplayTarget extends DisplayTarget {

    private static final int PAGES = 50;

    @Override
    public boolean isValidFor(TileEntity blockEntity) {
        return blockEntity instanceof LecternBlockEntity;
    }

    @Override
    public void acceptText(int line, List<String> text, DisplayLinkContext context) {
        if (!(context.getTargetBlockEntity() instanceof LecternBlockEntity lectern)
            || lectern.getBook().isEmpty()) {
            return;
        }
        ItemStack book = lectern.getBook();
        if (book.getItem() == Items.WRITABLE_BOOK) {
            book = bind(lectern);
        }
        NBTTagCompound tag = book.getTagCompound();
        if (tag == null) {
            return;
        }
        NBTTagList pages = tag.getTagList("pages", 8);
        for (int index = 0; index < text.size() && line + index < PAGES; index++) {
            if (index == 0) {
                reserve(line, lectern, context);
            } else if (isReserved(line + index, lectern, context)) {
                break;
            }
            while (pages.tagCount() <= line + index) {
                pages.appendTag(page(""));
            }
            pages.set(line + index, page(text.get(index)));
        }
        tag.setTag("pages", pages);
        lectern.setPage(lectern.getPage());
    }

    private static NBTTagString page(String text) {
        return new NBTTagString(
            ITextComponent.Serializer.componentToJson(new TextComponentString(text)));
    }

    private static ItemStack bind(LecternBlockEntity lectern) {
        NBTTagList pages = new NBTTagList();
        for (int index = 0; index < lectern.pageCount(); index++) {
            pages.appendTag(page(lectern.pageText(index)));
        }
        ItemStack written = new ItemStack(Items.WRITTEN_BOOK);
        written.setTagInfo("pages", pages);
        written.setTagInfo("title", new NBTTagString("Printed Book"));
        written.setTagInfo("author", new NBTTagString("Data Gatherer"));
        lectern.setBook(written);
        return written;
    }

    @Override
    public DisplayTargetStats provideStats(DisplayLinkContext context) {
        return new DisplayTargetStats(PAGES, 256, true);
    }

    @Override
    public String lineKey() {
        return "display_target.page";
    }
}
