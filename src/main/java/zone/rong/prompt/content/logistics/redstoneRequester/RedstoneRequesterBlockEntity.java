/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.redstoneRequester;

import zone.rong.prompt.content.logistics.packagerLink.LogisticsManager.RequestType;
import zone.rong.prompt.content.logistics.stockTicker.PackageOrderWithCrafts;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.packager.InventorySummary;
import zone.rong.prompt.content.logistics.stockTicker.StockCheckingBlockEntity;
import zone.rong.prompt.foundation.utility.PromptLang;

/**
 * The redstone requester. It keeps an order and sends it to its network on a pulse.
 *
 * <p>Create encodes the order through a screen and can copy it onto an item for a clipboard or a
 * factory panel. Prompt builds the order by clicking items onto the block, which records the item
 * and the amount held.
 */
public class RedstoneRequesterBlockEntity extends StockCheckingBlockEntity {

    public static final int ORDER_SIZE = 9;

    public boolean allowPartialRequests;

    public boolean lastRequestSucceeded;

    private final List<BigItemStack> order = new ArrayList<>();

    private String address = "";

    public List<BigItemStack> getOrder() {
        return this.order;
    }

    /** Adds what the player is holding to the order, or raises the amount if already there. */
    public void addToOrder(EntityPlayer player, ItemStack held) {
        for (BigItemStack entry : this.order) {
            if (ItemHandlerHelper.canItemStacksStack(entry.stack, held)) {
                entry.count += held.getCount();
                this.report(player, entry);
                return;
            }
        }
        if (this.order.size() >= ORDER_SIZE) {
            PromptLang.translate("redstone_requester.order_full").sendStatus(player);
            return;
        }
        ItemStack single = held.copy();
        single.setCount(1);
        BigItemStack entry = new BigItemStack(single, held.getCount());
        this.order.add(entry);
        this.report(player, entry);
    }

    public void clearOrder(EntityPlayer player) {
        this.order.clear();
        this.markDirty();
        this.sendData();
        PromptLang.translate("redstone_requester.order_cleared").sendStatus(player);
    }

    private void report(EntityPlayer player, BigItemStack entry) {
        this.markDirty();
        this.sendData();
        PromptLang.translate("redstone_requester.ordering", entry.count,
            PromptLang.itemName(entry.stack)).sendStatus(player);
    }

    /**
     * Sends the order. Unless partials are allowed, the network has to hold all of it or nothing
     * is sent.
     */
    public void triggerRequest() {
        if (this.order.isEmpty()) {
            return;
        }
        InventorySummary summary = this.getSummary();
        if (!this.allowPartialRequests) {
            for (BigItemStack entry : this.order) {
                if (summary.getCountOf(entry.stack) < entry.count) {
                    this.lastRequestSucceeded = false;
                    this.sendData();
                    return;
                }
            }
        }
        this.address = this.readSignAddress();
        this.lastRequestSucceeded = this.broadcastPackageRequest(RequestType.REDSTONE,
            PackageOrderWithCrafts.simple(this.order), this.address);
        this.sendData();
    }

    public void togglePartialRequests(EntityPlayer player) {
        this.allowPartialRequests = !this.allowPartialRequests;
        this.markDirty();
        this.sendData();
        PromptLang.translate(this.allowPartialRequests ? "gui.redstone_requester.allow_partial"
            : "gui.redstone_requester.dont_allow_partial").sendStatus(player);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        NBTTagList list = new NBTTagList();
        for (BigItemStack entry : this.order) {
            list.appendTag(entry.write());
        }
        tag.setTag("Order", list);
        tag.setString("Address", this.address);
        tag.setBoolean("AllowPartial", this.allowPartialRequests);
        tag.setBoolean("LastSucceeded", this.lastRequestSucceeded);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.order.clear();
        NBTTagList list = tag.getTagList("Order", 10);
        for (int index = 0; index < list.tagCount(); index++) {
            this.order.add(BigItemStack.read(list.getCompoundTagAt(index)));
        }
        this.address = tag.getString("Address");
        this.allowPartialRequests = tag.getBoolean("AllowPartial");
        this.lastRequestSucceeded = tag.getBoolean("LastSucceeded");
    }
}
