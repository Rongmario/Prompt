/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.factoryBoard;

import net.minecraft.nbt.NBTTagList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.MathHelper;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.packager.PackagerBlockEntity;
import zone.rong.prompt.content.logistics.packagerLink.GlobalLogisticsManager;
import zone.rong.prompt.content.logistics.packagerLink.LogisticallyLinkedBlockItem;
import zone.rong.prompt.content.logistics.packagerLink.LogisticsManager;
import zone.rong.prompt.content.logistics.packagerLink.LogisticsNetwork;
import zone.rong.prompt.content.logistics.packagerLink.RequestPromise;
import zone.rong.prompt.content.logistics.packagerLink.RequestPromiseQueue;
import zone.rong.prompt.content.logistics.stockTicker.PackageOrderWithCrafts;
import zone.rong.prompt.content.logistics.stockTicker.StockCheckingBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BehaviourType;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueSettings;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueSettingsBoard;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.config.LogisticsConfig;

/**
 * One panel of a factory gauge, with its own item, amount, network and promises. A panel on a
 * packager restocks what the packager is attached to. Elsewhere it watches its whole network.
 */
public class FactoryPanelBehaviour extends FilteringBehaviour {

    private static final List<BehaviourType<FilteringBehaviour>> TYPES = List.of(
        new BehaviourType<>(), new BehaviourType<>(), new BehaviourType<>(),
        new BehaviourType<>());

    private static final int MAX_DEMAND = 100;

    public final PanelSlot slot;

    public boolean active;

    public boolean satisfied;

    public boolean promisedSatisfied;

    public boolean waitingForNetwork;

    public UUID network = UUID.randomUUID();

    /** Where the restocked packages go. A sign on the gauge is read when this is empty. */
    public String recipeAddress = "";

    /** Minutes before a promise is given up on, 0 for half a minute, -1 to wait forever. */
    public int promiseClearingInterval = -1;

    public final RequestPromiseQueue restockerPromises;

    private int timer;

    private int lastReportedLevel;

    private int lastReportedPromises;

    public FactoryPanelBehaviour(FactoryPanelBlockEntity blockEntity, PanelSlot slot) {
        super(blockEntity, new FactoryPanelSlotPositioning(slot));
        this.slot = slot;
        this.count = 0;
        this.restockerPromises = new RequestPromiseQueue(blockEntity::markDirty);
        this.onlyActiveWhen(() -> this.active);
        this.withLabel("prompt.block.factory_gauge");
    }

    private FactoryPanelBlockEntity gauge() {
        return (FactoryPanelBlockEntity) this.blockEntity;
    }

    @Override
    public BehaviourType<?> getType() {
        return TYPES.get(this.slot.ordinal());
    }

    @Override
    public int netId() {
        return 2 + this.slot.ordinal();
    }

    /** Takes the panel off the gauge, forgetting everything set on it. */
    public void disable() {
        this.destroy();
        this.active = false;
        this.reset();
    }

    private void reset() {
        this.setFilter(ItemStack.EMPTY);
        this.count = 0;
        this.upTo = true;
        this.satisfied = false;
        this.promisedSatisfied = false;
        this.waitingForNetwork = false;
        this.recipeAddress = "";
        this.restockerPromises.read(new NBTTagList());
    }

    /** Loads an item and amount from an older save, before there is a world to tell. */
    void setFilterSilently(ItemStack stack, int amount) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("Filter", stack.writeToNBT(new NBTTagCompound()));
        tag.setInteger("FilterAmount", Math.min(MAX_DEMAND, amount));
        tag.setBoolean("UpTo", true);
        super.read(tag, false);
    }

    public int getDemand() {
        ItemStack filter = this.getFilter();
        return this.getAmount() * (this.isUpTo() ? 1 : filter.getMaxStackSize());
    }

    public int getLevelInStorage() {
        ItemStack filter = this.getFilter();
        if (this.getWorld().isRemote) {
            return this.lastReportedLevel;
        }
        if (filter.isEmpty()) {
            return 0;
        }
        if (!this.gauge().restocker) {
            return LogisticsManager.getCachedSummaryOfNetwork(this.network).getCountOf(filter);
        }
        PackagerBlockEntity packager = this.gauge().getRestockedPackager();
        return packager == null ? 0 : packager.getAvailableItems().getCountOf(filter);
    }

    public int getPromised() {
        ItemStack filter = this.getFilter();
        if (this.getWorld().isRemote) {
            return this.lastReportedPromises;
        }
        if (filter.isEmpty()) {
            return 0;
        }
        RequestPromiseQueue promises = this.restockerPromises;
        if (!this.gauge().restocker) {
            LogisticsNetwork saved = GlobalLogisticsManager.get(this.network);
            if (saved == null) {
                return 0;
            }
            promises = saved.panelPromises;
        }
        int expiry = this.promiseClearingInterval == -1 ? -1
            : this.promiseClearingInterval == 0 ? 20 * 30 : this.promiseClearingInterval * 20 * 60;
        return promises.getTotalPromisedAndRemoveExpired(filter, expiry);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.active || this.getWorld().isRemote) {
            return;
        }
        this.monitor();
        if (this.gauge().restocker) {
            this.restockerPromises.tick();
            this.tickRequests();
        }
    }

    private void monitor() {
        boolean empty = this.getFilter().isEmpty();
        int level = this.getLevelInStorage();
        int promised = this.getPromised();
        int demand = empty ? 0 : this.getDemand();
        boolean satisfied = empty || level >= demand;
        boolean promisedSatisfied = empty || level + promised >= demand;
        boolean waiting = this.gauge().restocker ? this.gauge().getRestockedPackager() == null
            : GlobalLogisticsManager.getUnloadedLinkCount(this.network) > 0;
        if (level == this.lastReportedLevel && promised == this.lastReportedPromises
            && satisfied == this.satisfied && promisedSatisfied == this.promisedSatisfied
            && waiting == this.waitingForNetwork) {
            return;
        }
        if (!this.satisfied && satisfied && demand > 0) {
            AllSoundEvents.CONFIRM.playOnServer(this.getWorld(), this.getPos(), 0.075F, 1);
        }
        this.lastReportedLevel = level;
        this.lastReportedPromises = promised;
        this.satisfied = satisfied;
        this.promisedSatisfied = promisedSatisfied;
        this.waitingForNetwork = waiting;
        this.blockEntity.sendData();
    }

    private void tickRequests() {
        if (this.satisfied || this.promisedSatisfied || this.waitingForNetwork
            || this.blockEntity.getBlockState().getValue(FactoryPanelBlock.POWERED)) {
            return;
        }
        if (this.timer > 0) {
            this.timer = Math.min(this.timer, LogisticsConfig.FACTORY_GAUGE_TIMER) - 1;
            return;
        }
        this.timer = LogisticsConfig.FACTORY_GAUGE_TIMER;
        this.restock();
    }

    /** Orders what is missing and not already on its way, or as much of it as there is. */
    private void restock() {
        ItemStack item = this.getFilter();
        PackagerBlockEntity packager = this.gauge().getRestockedPackager();
        if (packager == null || packager.getTargetHandler() == null) {
            return;
        }
        int available = LogisticsManager.getStockOf(this.network, item, packager);
        int missing = this.getDemand() - this.getPromised() - this.getLevelInStorage();
        int amount = Math.min(available,
            MathHelper.clamp(missing, 0, item.getMaxStackSize() * 9));
        if (amount <= 0) {
            return;
        }
        String address = this.recipeAddress.isEmpty()
            ? StockCheckingBlockEntity.readSignAddress(this.getWorld(), this.getPos())
            : this.recipeAddress;
        BigItemStack ordered = new BigItemStack(item.copy(), amount);
        if (LogisticsManager.broadcastPackageRequest(this.network,
            LogisticsManager.RequestType.RESTOCK,
            PackageOrderWithCrafts.simple(List.of(ordered)), address, packager)) {
            this.restockerPromises.add(new RequestPromise(new BigItemStack(item.copy(), amount)));
        }
    }

    @Override
    public void onShortInteract(EntityPlayer player, EnumHand hand, EnumFacing side) {
        ItemStack held = player.getHeldItem(hand);
        if (this.bypassesInput(held)) {
            return;
        }
        if (!GlobalLogisticsManager.mayInteract(this.network, player)) {
            PromptLang.translate("logistically_linked.protected").sendStatus(player);
            return;
        }
        if (held.getItem() instanceof LogisticallyLinkedBlockItem) {
            LogisticallyLinkedBlockItem.setFrequency(held, this.network);
            return;
        }
        if (held.isEmpty()) {
            this.report(player);
            return;
        }
        super.onShortInteract(player, hand, side);
    }

    private void report(EntityPlayer player) {
        ItemStack filter = this.getFilter();
        if (filter.isEmpty()) {
            PromptLang.translate("factory_panel.no_item_set").sendStatus(player);
            return;
        }
        PromptLang.translate(this.waitingForNetwork || !this.satisfied
            ? "factory_panel.level_short" : "factory_panel.level", this.getLevelInStorage(),
            this.getDemand(), PromptLang.itemName(filter)).sendStatus(player);
    }

    @Override
    public boolean isCountVisible() {
        return !this.isEmpty();
    }

    @Override
    public String getCountLabel() {
        if (this.isEmpty()) {
            return "";
        }
        return this.isUpTo() ? Integer.toString(this.getAmount()) : this.getAmount() + "\u25A4";
    }

    @Override
    public ValueSettingsBoard createBoard() {
        return new ValueSettingsBoard("prompt.factory_panel.target_amount", MAX_DEMAND, 10,
            List.of("prompt.schedule.condition.threshold.items",
                "prompt.schedule.condition.threshold.stacks"),
            settings -> settings.value() + (settings.row() == 0 ? "" : "\u25A4"));
    }

    @Override
    public void setValueSettings(EntityPlayer player, ValueSettings settings, boolean ctrlDown) {
        if (this.getValueSettings().equals(settings)) {
            return;
        }
        this.count = MathHelper.clamp(settings.value(), 0, MAX_DEMAND);
        this.upTo = settings.row() == 0;
        this.timer = LogisticsConfig.FACTORY_GAUGE_TIMER / 2;
        this.blockEntity.markDirty();
        this.blockEntity.sendData();
        this.playFeedbackSound(this);
    }

    @Override
    public ValueSettings getValueSettings() {
        return new ValueSettings(this.isUpTo() ? 0 : 1, this.getAmount());
    }

    @Override
    public void write(NBTTagCompound tag, boolean clientPacket) {
        if (!this.active) {
            return;
        }
        NBTTagCompound panel = new NBTTagCompound();
        super.write(panel, clientPacket);
        panel.setUniqueId("Freq", this.network);
        panel.setString("Address", this.recipeAddress);
        panel.setInteger("Expiry", this.promiseClearingInterval);
        panel.setInteger("Timer", this.timer);
        panel.setInteger("Level", this.lastReportedLevel);
        panel.setInteger("Promised", this.lastReportedPromises);
        panel.setBoolean("Satisfied", this.satisfied);
        panel.setBoolean("PromisedSatisfied", this.promisedSatisfied);
        panel.setBoolean("Waiting", this.waitingForNetwork);
        if (!clientPacket) {
            panel.setTag("Promises", this.restockerPromises.write());
        }
        tag.setTag(this.slot.id(), panel);
    }

    @Override
    public void read(NBTTagCompound tag, boolean clientPacket) {
        this.active = tag.hasKey(this.slot.id());
        if (!this.active) {
            return;
        }
        NBTTagCompound panel = tag.getCompoundTag(this.slot.id());
        super.read(panel, clientPacket);
        // The base reads an amount of zero as unset, which for a gauge is a real amount
        this.count = panel.getInteger("FilterAmount");
        this.upTo = panel.getBoolean("UpTo");
        this.network = panel.getUniqueId("Freq");
        this.recipeAddress = panel.getString("Address");
        this.promiseClearingInterval = panel.getInteger("Expiry");
        this.timer = panel.getInteger("Timer");
        this.lastReportedLevel = panel.getInteger("Level");
        this.lastReportedPromises = panel.getInteger("Promised");
        this.satisfied = panel.getBoolean("Satisfied");
        this.promisedSatisfied = panel.getBoolean("PromisedSatisfied");
        this.waitingForNetwork = panel.getBoolean("Waiting");
        if (!clientPacket) {
            this.restockerPromises.read(panel.getTagList("Promises", 10));
        }
    }
}
