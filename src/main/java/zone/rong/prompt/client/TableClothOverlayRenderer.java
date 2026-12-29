/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.logistics.stockTicker.StockTickerBlockEntity;
import zone.rong.prompt.content.logistics.stockTicker.StockTickerInteractionHandler;
import zone.rong.prompt.content.logistics.tableCloth.ClothStockRequestPacket;
import zone.rong.prompt.content.logistics.tableCloth.ShoppingList;
import zone.rong.prompt.content.logistics.tableCloth.ShoppingListItem;
import zone.rong.prompt.content.logistics.tableCloth.TableClothBlockEntity;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * What a shop under the crosshair sells and for how much, or the whole shopping list when looking
 * at a stock keeper.
 */
@SideOnly(Side.CLIENT)
public final class TableClothOverlayRenderer {

    private static BlockPos asked;
    private static int askedAt;
    private static int stock = -1;

    private TableClothOverlayRenderer() {}

    public static void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        RayTraceResult hit = mc.objectMouseOver;
        if (mc.world == null || mc.player == null || mc.player.isSpectator() || hit == null) {
            return;
        }
        ItemStack held = mc.player.getHeldItemMainhand();
        ShoppingList list = held.getItem() instanceof ShoppingListItem
            ? ShoppingList.read(held) : null;
        if (hit.typeOfHit == RayTraceResult.Type.BLOCK) {
            if (!(mc.world.getTileEntity(hit.getBlockPos()) instanceof TableClothBlockEntity cloth)
                || !cloth.isShop() || held.getItem() == Item.getItemFromBlock(AllBlocks.CLIPBOARD.get())
                || cloth.getPrice().testHit(cloth.getPrice(), hit.hitVec, hit.sideHit)) {
                return;
            }
            if (!cloth.getPos().equals(asked)) {
                stock = -1;
            }
            if (!cloth.getPos().equals(asked) || mc.player.ticksExisted - askedAt > 15) {
                asked = cloth.getPos();
                askedAt = mc.player.ticksExisted;
                PromptNetwork.sendToServer(new ClothStockRequestPacket(asked));
            }
            BlueprintOverlayRenderer.showShop(cloth.getPrice().getFilter(), cloth.getPrice().getAmount(),
                cloth.getOrder().stacks(), stock, list == null ? 0 : list.getPurchases(cloth.getPos()));
            return;
        }
        if (list != null && hit.entityHit != null) {
            BlockPos ticker = StockTickerInteractionHandler.getStockTickerPosition(hit.entityHit);
            if (ticker != null && mc.world.getTileEntity(ticker) instanceof StockTickerBlockEntity keeper
                && keeper.behaviour.freqId.equals(list.getNetwork())) {
                BlueprintOverlayRenderer.showList(mc.player, list.bake(mc.world, null));
            }
        }
    }

    public static void stock(BlockPos pos, int level) {
        if (pos.equals(asked)) {
            stock = level;
        }
    }
}
