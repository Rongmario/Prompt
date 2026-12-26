/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.tableCloth;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.packager.InventorySummary;

/** The purchases a customer has picked at one owner's shops, all served by one network. */
public final class ShoppingList {

    private static final String TAG = "ShoppingList";

    /** How often each cloth's order was picked. */
    private final Map<BlockPos, Integer> purchases = new LinkedHashMap<>();

    private final UUID owner;

    private final UUID network;

    public ShoppingList(UUID owner, UUID network) {
        this.owner = owner;
        this.network = network;
    }

    public UUID getNetwork() {
        return this.network;
    }

    public boolean isFrom(UUID owner, UUID network) {
        return this.owner.equals(owner) && this.network.equals(network);
    }

    public int getPurchases(BlockPos cloth) {
        return this.purchases.getOrDefault(cloth, 0);
    }

    public void setPurchases(BlockPos cloth, int count) {
        this.purchases.put(cloth.toImmutable(), count);
    }

    /** What the customer gets and what it costs them. */
    public record Trade(InventorySummary goods, InventorySummary cost) {}

    /**
     * Prices the list against the cloths as they stand. A cloth that is gone, or has changed hands,
     * counts for nothing.
     */
    public Trade bake(World world, @Nullable BlockPos ignored) {
        Trade trade = new Trade(new InventorySummary(), new InventorySummary());
        this.purchases.forEach((pos, count) -> {
            if (!pos.equals(ignored) && world.isBlockLoaded(pos)
                && world.getTileEntity(pos) instanceof TableClothBlockEntity cloth
                && this.owner.equals(cloth.getOwner()) && !cloth.getPrice().isEmpty()) {
                trade.cost.add(cloth.getPrice().getFilter(), cloth.getPrice().getAmount() * count);
                for (BigItemStack entry : cloth.getOrder().stacks()) {
                    trade.goods.add(entry.stack, entry.count * count);
                }
            }
        });
        return trade;
    }

    public void write(ItemStack stack) {
        NBTTagCompound tag = new NBTTagCompound();
        NBTTagList entries = new NBTTagList();
        this.purchases.forEach((pos, count) -> {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setLong("Pos", pos.toLong());
            entry.setInteger("Count", count);
            entries.appendTag(entry);
        });
        tag.setTag("Purchases", entries);
        tag.setUniqueId("Owner", this.owner);
        tag.setUniqueId("Network", this.network);
        stack.setTagInfo(TAG, tag);
    }

    public static @Nullable ShoppingList read(ItemStack stack) {
        NBTTagCompound tag = stack.getSubCompound(TAG);
        if (tag == null) {
            return null;
        }
        ShoppingList list =
            new ShoppingList(tag.getUniqueId("Owner"), tag.getUniqueId("Network"));
        NBTTagList entries = tag.getTagList("Purchases", 10);
        for (int index = 0; index < entries.tagCount(); index++) {
            NBTTagCompound entry = entries.getCompoundTagAt(index);
            list.purchases.put(BlockPos.fromLong(entry.getLong("Pos")),
                entry.getInteger("Count"));
        }
        return list;
    }
}
