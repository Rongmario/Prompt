/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.logistics.stockTicker;

import java.util.Collections;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.packager.InventorySummary;
import zone.rong.prompt.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import zone.rong.prompt.content.logistics.packagerLink.LogisticsManager;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;

/**
 * The stock ticker. It sits on a logistics network and asks it for what its filter names.
 *
 * <p>Create's ticker opens a shop screen listing the whole network, with categories, payments and
 * crafting chains. Prompt asks for one filtered item at a time, in the amount the filter was set
 * to. See {@code docs/divergences.md}.
 */
public class StockTickerBlockEntity extends SmartBlockEntity {

    public LogisticallyLinkedBehaviour behaviour;

    private FilteringBehaviour filtering;

    private String address = "";

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(this.behaviour = new LogisticallyLinkedBehaviour(this));
        behaviours.add(this.filtering = new FilteringBehaviour(this));
    }

    public FilteringBehaviour getFiltering() {
        return this.filtering;
    }

    /** Reports what the network holds of the filtered item, or of everything when unset. */
    public void reportStock(EntityPlayer player) {
        InventorySummary summary = LogisticsManager.getSummaryOfNetwork(this.behaviour.freqId);
        ItemStack filter = this.filtering.getFilter();
        String message = filter.isEmpty()
            ? summary.getTotalCount() + " items across " + summary.contributingLinks + " links"
            : summary.getCountOf(filter) + "x " + filter.getDisplayName();
        player.sendStatusMessage(new TextComponentString(message), true);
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
        this.updateAddress();
        LogisticsManager.broadcastPackageRequest(this.behaviour.freqId,
            Collections.singletonList(new BigItemStack(requested, Math.max(1, amount))),
            this.address);
    }

    private void updateAddress() {
        this.address = "";
        for (EnumFacing side : EnumFacing.VALUES) {
            TileEntity blockEntity = this.world.getTileEntity(this.pos.offset(side));
            if (!(blockEntity instanceof TileEntitySign sign)) {
                continue;
            }
            StringBuilder text = new StringBuilder();
            for (ITextComponent line : sign.signText) {
                String content = line.getUnformattedText().trim();
                if (!content.isEmpty()) {
                    text.append(text.length() == 0 ? "" : " ").append(content);
                }
            }
            if (text.length() > 0) {
                this.address = text.toString();
            }
        }
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setString("Address", this.address);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.address = tag.getString("Address");
    }
}
