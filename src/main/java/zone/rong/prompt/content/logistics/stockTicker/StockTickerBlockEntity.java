/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.stockTicker;

import java.util.ArrayList;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.contraptions.actors.seat.SeatEntity;
import zone.rong.prompt.content.logistics.packagerLink.LogisticsManager;
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlockEntity;
import zone.rong.prompt.infrastructure.network.PromptNetwork;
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

    private int activeLinks;

    /** Client side, the last whole stock list the server sent. Null until one arrives. */
    private List<BigItemStack> clientStock;

    private List<BigItemStack> incomingStock;

    private int ticksSinceLastUpdate;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        behaviours.add(this.filtering = new FilteringBehaviour(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.world.isRemote && this.ticksSinceLastUpdate < 100) {
            this.ticksSinceLastUpdate++;
        }
    }

    /** A stock keeper is anyone seated beside the ticker or below it, or a lit burner beside it. */
    public boolean isKeeperPresent() {
        for (int below = 0; below <= 1; below++) {
            for (EnumFacing side : EnumFacing.HORIZONTALS) {
                BlockPos seat = this.pos.down(below).offset(side);
                for (SeatEntity entity : this.world.getEntitiesWithinAABB(SeatEntity.class,
                    new AxisAlignedBB(seat))) {
                    if (entity.isBeingRidden()) {
                        return true;
                    }
                }
                if (below == 0
                    && this.world.getTileEntity(seat) instanceof BlazeBurnerBlockEntity) {
                    return true;
                }
            }
        }
        return false;
    }

    public List<BigItemStack> getClientStock() {
        return this.clientStock;
    }

    public int getActiveLinks() {
        return this.activeLinks;
    }

    public int getTicksSinceLastUpdate() {
        return this.ticksSinceLastUpdate;
    }

    public void setTicksSinceLastUpdate(int ticks) {
        this.ticksSinceLastUpdate = ticks;
    }

    public void forgetClientStock() {
        this.clientStock = null;
        this.incomingStock = null;
    }

    /** The list arrives in parts, and only replaces the old one once it is complete. */
    public void receiveStock(List<BigItemStack> stacks, boolean last) {
        if (this.incomingStock == null) {
            this.incomingStock = new ArrayList<>();
        }
        this.incomingStock.addAll(stacks);
        if (last) {
            this.clientStock = this.incomingStock;
            this.incomingStock = null;
        }
    }

    public void sendStockTo(EntityPlayerMP player) {
        InventorySummary summary =
            LogisticsManager.getCachedSummaryOfNetwork(this.behaviour.freqId);
        if (this.activeLinks != summary.contributingLinks) {
            this.activeLinks = summary.contributingLinks;
            this.sendData();
        }
        List<BigItemStack> stacks = summary.getStacksByCount();
        int from = 0;
        do {
            int to = Math.min(stacks.size(), from + LogisticalStockResponsePacket.PART);
            PromptNetwork.sendToClient(player, new LogisticalStockResponsePacket(this.pos,
                stacks.subList(from, to), to == stacks.size()));
            from = to;
        } while (from < stacks.size());
    }

    public String getPreviouslyUsedAddress() {
        return this.address;
    }

    public void setPreviouslyUsedAddress(String address) {
        this.address = address;
        this.notifyUpdate();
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
        if (clientPacket) {
            tag.setInteger("ActiveLinks", this.activeLinks);
        }
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.address = tag.getString("Address");
        this.redstonePowered = tag.getBoolean("Powered");
        if (clientPacket) {
            this.activeLinks = tag.getInteger("ActiveLinks");
        }
    }
}
