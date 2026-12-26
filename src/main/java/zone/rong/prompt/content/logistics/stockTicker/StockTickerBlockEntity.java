/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.stockTicker;

import zone.rong.prompt.content.logistics.packagerLink.LogisticsManager.RequestType;
import java.util.Collections;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.packager.InventorySummary;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.foundation.utility.PromptLang;

/**
 * The stock ticker. It sits on a logistics network and asks it for what its filter names.
 *
 * <p>Create's ticker opens a shop screen listing the whole network, with categories, payments and
 * crafting chains. Prompt asks for one filtered item at a time, in the amount the filter was set
 * to.
 */
public class StockTickerBlockEntity extends StockCheckingBlockEntity {

    private FilteringBehaviour filtering;

    private String address = "";

    private boolean redstonePowered;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        behaviours.add(this.filtering = new FilteringBehaviour(this));
    }

    public FilteringBehaviour getFiltering() {
        return this.filtering;
    }

    /** Reports what the network holds of the filtered item, or of everything when unset. */
    public void reportStock(EntityPlayer player) {
        InventorySummary summary = this.getSummary();
        ItemStack filter = this.filtering.getFilter();
        (filter.isEmpty()
            ? PromptLang.translate("stock_ticker.total", summary.getTotalCount(), summary.contributingLinks)
            : PromptLang.translate("stock_ticker.stock", summary.getCountOf(filter),
                PromptLang.itemName(filter))).sendStatus(player);
    }

    /** Only a rising edge sends a request, since a neighbour update arrives for any change. */
    public void onRedstonePowerChanged(boolean powered) {
        if (this.redstonePowered == powered) {
            return;
        }
        this.redstonePowered = powered;
        this.markDirty();
        if (powered) {
            this.requestFiltered();
        }
    }

    /** A pulse asks the network for the filtered item, addressed by any sign on the ticker. */
    public void requestFiltered() {
        ItemStack filter = this.filtering.getFilter();
        if (filter.isEmpty()) {
            return;
        }
        int amount = this.filtering.getAmount();
        ItemStack requested = filter.copy();
        requested.setCount(1);
        this.address = this.readSignAddress();
        this.broadcastPackageRequest(RequestType.PLAYER, PackageOrderWithCrafts.simple(
            Collections.singletonList(new BigItemStack(requested, Math.max(1, amount)))),
            this.address);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setString("Address", this.address);
        tag.setBoolean("Powered", this.redstonePowered);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.address = tag.getString("Address");
        this.redstonePowered = tag.getBoolean("Powered");
    }
}
