/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.stockTicker;

import java.util.List;
import java.util.Map;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.packager.InventorySummary;
import zone.rong.prompt.content.logistics.packager.PackagerBlockEntity;
import zone.rong.prompt.content.logistics.packager.PackagingRequest;
import zone.rong.prompt.content.logistics.packagerLink.LogisticsManager;
import zone.rong.prompt.content.logistics.tableCloth.ShoppingList;
import zone.rong.prompt.content.logistics.tableCloth.ShoppingListItem;
import javax.annotation.Nullable;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.contraptions.actors.seat.SeatEntity;
import zone.rong.prompt.content.logistics.box.PackageEntity;
import zone.rong.prompt.content.logistics.packagerLink.GlobalLogisticsManager;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.gui.PromptGuiHandler;

/**
 * Talking to whoever is seated at a stock ticker opens its ordering screen, or settles the shopping
 * list in hand.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public final class StockTickerInteractionHandler {

    private StockTickerInteractionHandler() {}

    @SubscribeEvent
    public static void onInteractAt(PlayerInteractEvent.EntityInteractSpecific event) {
        BlockPos ticker = getStockTickerPosition(event.getTarget());
        if (ticker == null || event.getEntityPlayer().isSpectator()) {
            return;
        }
        if (!event.getWorld().isRemote) {
            EntityPlayer player = event.getEntityPlayer();
            if (player.getHeldItemMainhand().getItem() instanceof ShoppingListItem) {
                trade(player, event.getWorld(), ticker);
            } else {
                open(player, event.getWorld(), ticker);
            }
        }
        event.setCancellationResult(EnumActionResult.SUCCESS);
        event.setCanceled(true);
    }

    /** Vanilla asks a second time without the hit point, where a villager would start trading. */
    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (getStockTickerPosition(event.getTarget()) != null
            && !event.getEntityPlayer().isSpectator()) {
            event.setCancellationResult(EnumActionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    public static void open(EntityPlayer player, World world, BlockPos pos) {
        if (!(world.getTileEntity(pos) instanceof StockTickerBlockEntity ticker)) {
            return;
        }
        if (!GlobalLogisticsManager.mayInteract(ticker.behaviour.freqId, player)) {
            PromptLang.translate("stock_keeper.locked").sendStatus(player);
            return;
        }
        player.openGui(Prompt.INSTANCE, PromptGuiHandler.STOCK_KEEPER, world,
            pos.getX(), pos.getY(), pos.getZ());
    }

    /**
     * Takes payment for the shopping list in hand and has the goods packed. Anyone may buy, also
     * from a locked network.
     */
    public static void trade(EntityPlayer player, World world, BlockPos pos) {
        ItemStack held = player.getHeldItemMainhand();
        ShoppingList list = ShoppingList.read(held);
        if (list == null
            || !(world.getTileEntity(pos) instanceof StockTickerBlockEntity ticker)) {
            return;
        }
        if (!ticker.behaviour.freqId.equals(list.getNetwork())) {
            deny(player, "stock_keeper.wrong_network");
            return;
        }
        ShoppingList.Trade trade = list.bake(world, null);
        InventorySummary stock = ticker.getSummary();
        List<BigItemStack> goods = trade.goods().getStacksByCount();
        for (BigItemStack entry : goods) {
            if (stock.getCountOf(entry.stack) < entry.count) {
                deny(player, "stock_keeper.stock_level_too_low");
                return;
            }
        }
        int slotsNeeded = 0;
        for (BigItemStack entry : trade.cost().getStacksByCount()) {
            slotsNeeded += MathHelper.ceil(entry.count / (float) entry.stack.getMaxStackSize());
        }
        for (int slot = 0; slot < ticker.payments.getSlots(); slot++) {
            if (ticker.payments.getStackInSlot(slot).isEmpty()) {
                slotsNeeded--;
            }
        }
        if (slotsNeeded > 0) {
            deny(player, "stock_keeper.cash_register_full");
            return;
        }
        String address = ShoppingListItem.getAddress(held);
        Map<PackagerBlockEntity, List<PackagingRequest>> requests = LogisticsManager
            .findPackagersForRequest(ticker.behaviour.freqId,
                PackageOrderWithCrafts.simple(goods), address, null);
        // Checked before any money moves.
        if (!goods.isEmpty() && (requests.isEmpty()
            || LogisticsManager.isTooBusy(requests, LogisticsManager.RequestType.PLAYER))) {
            deny(player, "stock_keeper.stock_level_too_low");
            return;
        }
        if (!pay(player, ticker, trade.cost())) {
            deny(player, "stock_keeper.too_broke");
            return;
        }
        player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        LogisticsManager.performPackageRequests(requests);
        if (!goods.isEmpty()) {
            AllSoundEvents.STOCK_TICKER_TRADE.playOnServer(world, pos);
        }
    }

    /** Moves the whole price into the ticker, or nothing when the player cannot cover it. */
    private static boolean pay(EntityPlayer player, StockTickerBlockEntity ticker,
                               InventorySummary cost) {
        for (boolean simulate : new boolean[] { true, false }) {
            InventorySummary owed = cost.copy();
            int left = owed.getTotalCount();
            for (int slot = 0; slot < player.inventory.mainInventory.size(); slot++) {
                ItemStack stack = player.inventory.mainInventory.get(slot);
                int taken = stack.isEmpty() ? 0
                    : Math.min(stack.getCount(), owed.getCountOf(stack));
                if (taken <= 0) {
                    continue;
                }
                owed.add(stack, -taken);
                left -= taken;
                if (!simulate) {
                    ItemHandlerHelper.insertItemStacked(ticker.payments, stack.splitStack(taken),
                        false);
                }
            }
            if (left > 0) {
                return false;
            }
        }
        return true;
    }

    private static void deny(EntityPlayer player, String key) {
        PromptLang.translate(key).style(TextFormatting.RED).sendStatus(player);
        AllSoundEvents.DENY.playOnServer(player.world, new BlockPos(player), 1.0F, 1.0F);
    }

    /** The one ticker a seated mob works at. A mob beside two tickers works at neither. */
    public static @Nullable BlockPos getStockTickerPosition(Entity entity) {
        Entity seat = entity.getLowestRidingEntity();
        if (!(seat instanceof SeatEntity) || !(entity instanceof EntityLivingBase)
            || entity instanceof PackageEntity) {
            return null;
        }
        BlockPos pos = new BlockPos(seat);
        BlockPos found = null;
        for (EnumFacing side : EnumFacing.HORIZONTALS) {
            for (int above = 0; above <= 1; above++) {
                BlockPos station = pos.offset(side).up(above);
                if (entity.world.getBlockState(station).getBlock() instanceof StockTickerBlock) {
                    if (found != null) {
                        return null;
                    }
                    found = station;
                }
            }
        }
        return found;
    }
}
