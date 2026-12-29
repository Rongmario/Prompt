/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.tableCloth;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.packager.InventorySummary;
import zone.rong.prompt.content.logistics.stockTicker.StockTickerBlockEntity;
import zone.rong.prompt.infrastructure.network.PromptNetwork;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/**
 * A shopper asks how many more orders a cloth's goods would fill. Only that number is answered,
 * since the stock list is for the keeper's own menu.
 */
public class ClothStockRequestPacket extends PromptPacket {

    private BlockPos pos;

    public ClothStockRequestPacket() {}

    public ClothStockRequestPacket(BlockPos pos) {
        this.pos = pos;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBlockPos(this.pos);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.pos = buffer.readBlockPos();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (!(sender instanceof EntityPlayerMP player) || !player.world.isBlockLoaded(this.pos)
            || player.getDistanceSq(this.pos) > 64
            || !(player.world.getTileEntity(this.pos) instanceof TableClothBlockEntity cloth)
            || !cloth.isShop()) {
            return;
        }
        PromptNetwork.sendToClient(player, new ClothStockPacket(this.pos, orders(player, cloth)));
    }

    /** Orders already on the shopper's list at other cloths are spoken for. */
    private static int orders(EntityPlayer player, TableClothBlockEntity cloth) {
        if (!(player.world.getTileEntity(cloth.getTickerPos()) instanceof StockTickerBlockEntity ticker)) {
            return 0;
        }
        InventorySummary stock = ticker.getSummary();
        ItemStack held = player.getHeldItemMainhand();
        ShoppingList list = held.getItem() instanceof ShoppingListItem ? ShoppingList.read(held) : null;
        InventorySummary taken = list == null
            ? new InventorySummary() : list.bake(player.world, cloth.getPos()).goods();
        int orders = Integer.MAX_VALUE;
        for (BigItemStack entry : cloth.getOrder().stacks()) {
            if (entry.count > 0) {
                orders = Math.min(orders,
                    (stock.getCountOf(entry.stack) - taken.getCountOf(entry.stack)) / entry.count);
            }
        }
        return Math.max(0, orders);
    }
}
