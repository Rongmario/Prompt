/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.stockTicker;

import zone.rong.prompt.content.logistics.packagerLink.GlobalLogisticsManager;
import zone.rong.prompt.content.equipment.goggles.IHaveHoveringInformation;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.client.Minecraft;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.block.Block;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.foundation.item.ItemHelper;
import zone.rong.prompt.foundation.item.SmartInventory;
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
 * <p>Its keeper takes orders for anything the network holds, sorted into the ticker's categories.
 * A redstone pulse asks for the filtered item, in the amount the filter was set to.
 */
public class StockTickerBlockEntity extends StockCheckingBlockEntity implements IHaveHoveringInformation {

    private FilteringBehaviour filtering;

    /** Filter items, each naming a group the keeper's screen sorts stock into. */
    final List<ItemStack> categories = new ArrayList<>();

    /** The categories each player has folded away, where -1 is the unsorted rest. */
    private final Map<UUID, List<Integer>> hiddenCategories = new HashMap<>();

    /** What shoppers have paid, until someone who may use the ticker collects it. */
    public final SmartInventory payments = new SmartInventory(27, this);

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

    public List<ItemStack> getCategories() {
        return this.categories;
    }

    public List<Integer> getHiddenCategories(UUID player) {
        return this.hiddenCategories.getOrDefault(player, Collections.emptyList());
    }

    public void setHiddenCategories(UUID player, List<Integer> hidden) {
        if (hidden.isEmpty()) {
            this.hiddenCategories.remove(player);
        } else {
            this.hiddenCategories.put(player, new ArrayList<>(hidden));
        }
        this.notifyUpdate();
    }

    /** Those who may administrate the network see what is waiting to be collected. */
    @Override
    @SideOnly(Side.CLIENT)
    public boolean addToTooltip(List<ITextComponent> tooltip, boolean sneaking) {
        if (this.payments.isEmpty()
            || !GlobalLogisticsManager.mayAdministrate(this.behaviour.freqId, Minecraft.getMinecraft().player)) {
            return false;
        }
        PromptLang.translate("stock_ticker.contains_payments").style(TextFormatting.WHITE).forGoggles(tooltip);
        InventorySummary summary = new InventorySummary();
        for (int slot = 0; slot < this.payments.getSlots(); slot++) {
            summary.add(this.payments.getStackInSlot(slot));
        }
        for (BigItemStack entry : summary.getStacksByCount()) {
            PromptLang.text(entry.stack.getDisplayName() + " x" + entry.count)
                .style(TextFormatting.GREEN)
                .forGoggles(tooltip);
        }
        PromptLang.translate("stock_ticker.click_to_retrieve").style(TextFormatting.GRAY).forGoggles(tooltip);
        return true;
    }

    /** @return whether there was anything to collect */
    public boolean collectPayments(EntityPlayer player) {
        boolean collected = false;
        for (int slot = 0; slot < this.payments.getSlots(); slot++) {
            ItemStack stack = this.payments.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                this.payments.setStackInSlot(slot, ItemStack.EMPTY);
                ItemHandlerHelper.giveItemToPlayer(player, stack);
                collected = true;
            }
        }
        return collected;
    }

    @Override
    public void destroy() {
        super.destroy();
        ItemHelper.dropContents(this.world, this.pos, this.payments);
        for (ItemStack filter : this.categories) {
            Block.spawnAsEntity(this.world, this.pos, filter);
        }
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
        NBTTagList filters = new NBTTagList();
        this.categories.forEach(
            filter -> filters.appendTag(filter.writeToNBT(new NBTTagCompound())));
        tag.setTag("Categories", filters);
        NBTTagList hidden = new NBTTagList();
        this.hiddenCategories.forEach((player, indices) -> {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setUniqueId("Player", player);
            entry.setIntArray("Indices",
                indices.stream().mapToInt(Integer::intValue).toArray());
            hidden.appendTag(entry);
        });
        tag.setTag("HiddenCategories", hidden);
        tag.setTag("Payments", this.payments.serializeNBT());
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
        this.categories.clear();
        NBTTagList filters = tag.getTagList("Categories", 10);
        for (int index = 0; index < filters.tagCount(); index++) {
            this.categories.add(new ItemStack(filters.getCompoundTagAt(index)));
        }
        this.hiddenCategories.clear();
        NBTTagList hidden = tag.getTagList("HiddenCategories", 10);
        for (int index = 0; index < hidden.tagCount(); index++) {
            NBTTagCompound entry = hidden.getCompoundTagAt(index);
            this.hiddenCategories.put(entry.getUniqueId("Player"),
                Arrays.stream(entry.getIntArray("Indices")).boxed().collect(Collectors.toList()));
        }
        if (tag.hasKey("Payments")) {
            this.payments.deserializeNBT(tag.getCompoundTag("Payments"));
        }
    }
}
