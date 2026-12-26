/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.stockTicker;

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

/** Talking to whoever is seated at a stock ticker opens its ordering screen. */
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
            open(event.getEntityPlayer(), event.getWorld(), ticker);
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
