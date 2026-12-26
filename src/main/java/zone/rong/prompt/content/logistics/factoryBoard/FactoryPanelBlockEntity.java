/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.factoryBoard;

import zone.rong.prompt.content.logistics.packagerLink.LogisticsManager.RequestType;
import zone.rong.prompt.content.logistics.stockTicker.PackageOrderWithCrafts;
import java.util.Collections;
import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.stockTicker.StockCheckingBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.config.LogisticsConfig;

/**
 * A factory gauge. It watches the inventory it is stuck to and asks its logistics network to top
 * the filtered item back up to one stack.
 *
 * <p>Create's board holds four panels per block, wires them to each other to drive whole crafting
 * chains, and reserves stock with promises while packages are in flight. Prompt keeps one panel
 * per block in Create's restocker role, with a cooldown in place of the promises.
 */
public class FactoryPanelBlockEntity extends StockCheckingBlockEntity {

    public boolean satisfied;

    public boolean waitingForNetwork;

    private FilteringBehaviour filtering;

    private int cooldown;

    private String address = "";

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        behaviours.add(this.filtering = new FilteringBehaviour(this));
    }

    public FilteringBehaviour getFiltering() {
        return this.filtering;
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (this.world.isRemote) {
            return;
        }
        if (this.cooldown > 0) {
            this.cooldown -= 10;
            return;
        }
        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof FactoryPanelBlock)
            || state.getValue(FactoryPanelBlock.POWERED)) {
            return;
        }
        ItemStack filter = this.filtering.getFilter();
        if (filter.isEmpty()) {
            return;
        }
        int target = Math.max(1, this.filtering.getAmount());
        int missing = target - this.getLevelInStorage(filter);
        boolean wasSatisfied = this.satisfied;
        boolean wasWaiting = this.waitingForNetwork;
        this.satisfied = missing <= 0;
        if (this.satisfied) {
            this.waitingForNetwork = false;
            if (!wasSatisfied || wasWaiting) {
                this.sendData();
            }
            return;
        }

        ItemStack single = filter.copy();
        single.setCount(1);
        this.address = this.readSignAddress();
        boolean sent = this.getSummary().getCountOf(filter) >= missing
            && this.broadcastPackageRequest(RequestType.RESTOCK, PackageOrderWithCrafts.simple(
            Collections.singletonList(new BigItemStack(single, missing))), this.address);
        this.waitingForNetwork = !sent;
        if (sent) {
            this.cooldown = LogisticsConfig.FACTORY_GAUGE_TIMER;
        }
        if (wasSatisfied || wasWaiting != this.waitingForNetwork) {
            this.sendData();
        }
    }

    /** How much of the filtered item the inventory this panel is stuck to already holds. */
    public int getLevelInStorage(ItemStack filter) {
        IItemHandler storage = this.getStorage();
        if (storage == null) {
            return 0;
        }
        int count = 0;
        for (int slot = 0; slot < storage.getSlots(); slot++) {
            ItemStack stack = storage.getStackInSlot(slot);
            if (ItemHandlerHelper.canItemStacksStack(stack, filter)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private IItemHandler getStorage() {
        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof FactoryPanelBlock)) {
            return null;
        }
        EnumFacing attached = state.getValue(FactoryPanelBlock.FACING);
        TileEntity blockEntity = this.world.getTileEntity(this.pos.offset(attached));
        if (blockEntity == null) {
            return null;
        }
        EnumFacing from = attached.getOpposite();
        return blockEntity.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, from)
            ? blockEntity.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, from)
            : null;
    }

    public void reportState(EntityPlayer player) {
        ItemStack filter = this.filtering.getFilter();
        if (filter.isEmpty()) {
            PromptLang.translate("factory_panel.no_item_set").sendStatus(player);
            return;
        }
        PromptLang.translate(this.waitingForNetwork ? "factory_panel.level_short" : "factory_panel.level",
            this.getLevelInStorage(filter), Math.max(1, this.filtering.getAmount()),
            PromptLang.itemName(filter)).sendStatus(player);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setBoolean("Satisfied", this.satisfied);
        tag.setBoolean("Waiting", this.waitingForNetwork);
        tag.setInteger("Cooldown", this.cooldown);
        tag.setString("Address", this.address);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.satisfied = tag.getBoolean("Satisfied");
        this.waitingForNetwork = tag.getBoolean("Waiting");
        this.cooldown = tag.getInteger("Cooldown");
        this.address = tag.getString("Address");
    }
}
