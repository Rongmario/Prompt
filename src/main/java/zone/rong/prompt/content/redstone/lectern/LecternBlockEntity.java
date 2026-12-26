/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.lectern;

import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

public class LecternBlockEntity extends SmartBlockEntity {

    private ItemStack book = ItemStack.EMPTY;

    private int page;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    public ItemStack getBook() {
        return this.book;
    }

    public void setBook(ItemStack book) {
        this.book = book;
        this.page = 0;
        this.changed();
    }

    public int getPage() {
        return this.page;
    }

    public void setPage(int page) {
        this.page = Math.max(0, Math.min(page, this.pageCount() - 1));
        this.changed();
    }

    public int pageCount() {
        NBTTagCompound tag = this.book.getTagCompound();
        return tag == null ? 0 : tag.getTagList("pages", 8).tagCount();
    }

    public String pageText(int index) {
        NBTTagCompound tag = this.book.getTagCompound();
        NBTTagList pages = tag == null ? new NBTTagList() : tag.getTagList("pages", 8);
        return pages.getStringTagAt(index);
    }

    /** How far through the book the page is, from 1 to 15, as vanilla counts it. */
    public int comparatorSignal() {
        if (this.book.isEmpty()) {
            return 0;
        }
        int pages = this.pageCount();
        float through = pages > 1 ? this.page / (pages - 1.0F) : 1.0F;
        return (int) (through * 14) + 1;
    }

    private void changed() {
        this.markDirty();
        this.sendData();
        this.world.updateComparatorOutputLevel(this.pos, this.getBlockType());
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setTag("Book", this.book.serializeNBT());
        tag.setInteger("Page", this.page);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.book = new ItemStack(tag.getCompoundTag("Book"));
        this.page = tag.getInteger("Page");
    }
}
