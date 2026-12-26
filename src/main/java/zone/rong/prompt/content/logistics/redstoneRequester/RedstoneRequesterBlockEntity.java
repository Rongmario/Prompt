/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.redstoneRequester;

import net.minecraft.util.math.MathHelper;
import zone.rong.prompt.content.logistics.stockTicker.PackageOrderWithCrafts.CraftingEntry;
import zone.rong.prompt.infrastructure.network.PromptNetwork;
import zone.rong.prompt.content.logistics.packagerLink.LogisticsManager.RequestType;
import zone.rong.prompt.content.logistics.stockTicker.PackageOrderWithCrafts;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.packager.InventorySummary;
import zone.rong.prompt.content.logistics.stockTicker.StockCheckingBlockEntity;

/** The redstone requester. It keeps an order, set in its screen, and sends it on a pulse. */
public class RedstoneRequesterBlockEntity extends StockCheckingBlockEntity {

    public static final int ORDER_SIZE = 9;

    public static final int MAX_AMOUNT = 256;

    public boolean allowPartialRequests;

    public boolean lastRequestSucceeded;

    /** One entry per ghost slot of the screen, empty where nothing is ordered. */
    private final BigItemStack[] slots = new BigItemStack[ORDER_SIZE];

    private List<CraftingEntry> crafts = List.of();

    private String address = "";

    public RedstoneRequesterBlockEntity() {
        for (int slot = 0; slot < ORDER_SIZE; slot++) {
            this.slots[slot] = new BigItemStack(ItemStack.EMPTY, 1);
        }
    }

    public ItemStack getStack(int slot) {
        return this.slots[slot].stack;
    }

    public int getAmount(int slot) {
        return this.slots[slot].count;
    }

    public String getAddress() {
        return this.address;
    }

    public PackageOrderWithCrafts getOrder() {
        List<BigItemStack> stacks = new ArrayList<>();
        for (BigItemStack entry : this.slots) {
            if (!entry.stack.isEmpty()) {
                stacks.add(new BigItemStack(entry.stack, entry.count));
            }
        }
        return new PackageOrderWithCrafts(stacks, this.crafts);
    }

    public void setOrder(PackageOrderWithCrafts order, String address) {
        for (int slot = 0; slot < ORDER_SIZE; slot++) {
            this.slots[slot] = slot < order.stacks().size()
                ? new BigItemStack(order.stacks().get(slot).stack.copy(),
                    order.stacks().get(slot).count)
                : new BigItemStack(ItemStack.EMPTY, 1);
        }
        this.crafts = order.crafts();
        this.address = address;
        this.notifyUpdate();
    }

    /** A slot keeps its amount while it keeps its item. A changed order is no longer a recipe. */
    public void setStack(int slot, ItemStack stack) {
        if (ItemStack.areItemStacksEqual(this.slots[slot].stack, stack)) {
            return;
        }
        this.slots[slot] = new BigItemStack(stack.copy(), 1);
        this.crafts = List.of();
        this.notifyUpdate();
    }

    public void configure(String address, boolean allowPartial, List<Integer> amounts) {
        this.address = address;
        this.allowPartialRequests = allowPartial;
        for (int slot = 0; slot < Math.min(ORDER_SIZE, amounts.size()); slot++) {
            int amount = MathHelper.clamp(amounts.get(slot), 1, MAX_AMOUNT);
            if (!this.slots[slot].stack.isEmpty() && this.slots[slot].count != amount) {
                this.slots[slot].count = amount;
                this.crafts = List.of();
            }
        }
    }

    /**
     * Sends the order. Unless partials are allowed, the network has to hold all of it or nothing
     * is sent.
     */
    public void triggerRequest() {
        PackageOrderWithCrafts order = this.getOrder();
        this.lastRequestSucceeded = false;
        if (order.isEmpty()) {
            return;
        }
        InventorySummary wanted = new InventorySummary();
        order.stacks().forEach(wanted::add);
        InventorySummary held = this.getSummary();
        boolean any = false;
        boolean all = true;
        for (BigItemStack entry : wanted.getStacks()) {
            boolean enough = held.getCountOf(entry.stack) >= entry.count;
            any |= enough;
            all &= enough;
        }
        if (all || this.allowPartialRequests) {
            this.lastRequestSucceeded =
                this.broadcastPackageRequest(RequestType.REDSTONE, order, this.address);
        }
        PromptNetwork.sendToClientsTracking(this.world, this.pos,
            new RedstoneRequesterEffectPacket(this.pos, this.lastRequestSucceeded && any));
        this.markDirty();
        this.world.updateComparatorOutputLevel(this.pos, this.getBlockType());
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        NBTTagList list = new NBTTagList();
        for (int slot = 0; slot < ORDER_SIZE; slot++) {
            if (!this.slots[slot].stack.isEmpty()) {
                NBTTagCompound entry = this.slots[slot].write();
                entry.setInteger("Slot", slot);
                list.appendTag(entry);
            }
        }
        tag.setTag("Order", list);
        tag.setTag("Crafts", new PackageOrderWithCrafts(List.of(), this.crafts).write());
        tag.setString("Address", this.address);
        tag.setBoolean("AllowPartial", this.allowPartialRequests);
        tag.setBoolean("LastSucceeded", this.lastRequestSucceeded);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        for (int slot = 0; slot < ORDER_SIZE; slot++) {
            this.slots[slot] = new BigItemStack(ItemStack.EMPTY, 1);
        }
        NBTTagList list = tag.getTagList("Order", 10);
        for (int index = 0; index < list.tagCount(); index++) {
            NBTTagCompound entry = list.getCompoundTagAt(index);
            int slot = entry.hasKey("Slot") ? entry.getInteger("Slot") : index;
            if (slot >= 0 && slot < ORDER_SIZE) {
                this.slots[slot] = BigItemStack.read(entry);
            }
        }
        this.crafts = PackageOrderWithCrafts.read(tag.getCompoundTag("Crafts")).crafts();
        this.address = tag.getString("Address");
        this.allowPartialRequests = tag.getBoolean("AllowPartial");
        this.lastRequestSucceeded = tag.getBoolean("LastSucceeded");
    }
}
