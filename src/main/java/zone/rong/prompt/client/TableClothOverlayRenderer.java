/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.stockTicker.StockTickerInteractionHandler;
import zone.rong.prompt.content.logistics.tableCloth.ShoppingList;
import zone.rong.prompt.content.logistics.tableCloth.ShoppingListItem;
import zone.rong.prompt.content.logistics.tableCloth.TableClothBlockEntity;

/**
 * What a shop under the crosshair sells and for how much, or the whole shopping list when looking
 * at a stock keeper.
 */
@SideOnly(Side.CLIENT)
public final class TableClothOverlayRenderer {

    private static final int CELL = 20;

    private TableClothOverlayRenderer() {}

    public static void render(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        RayTraceResult hit = mc.objectMouseOver;
        if (mc.world == null || mc.player == null || mc.gameSettings.hideGUI
            || mc.player.isSpectator() || mc.currentScreen != null || hit == null) {
            return;
        }
        ItemStack held = mc.player.getHeldItemMainhand();
        ShoppingList list = held.getItem() instanceof ShoppingListItem
            ? ShoppingList.read(held) : null;
        if (hit.typeOfHit == RayTraceResult.Type.BLOCK) {
            TileEntity blockEntity = mc.world.getTileEntity(hit.getBlockPos());
            if (blockEntity instanceof TableClothBlockEntity cloth && cloth.isShop()
                && !cloth.getPrice().isEmpty()) {
                int picked = list == null ? 0 : list.getPurchases(cloth.getPos());
                draw(mc, cloth.getOrder().stacks(), List.of(new BigItemStack(
                    cloth.getPrice().getFilter(), cloth.getPrice().getAmount())));
                if (picked > 0) {
                    ScaledResolution screen = new ScaledResolution(mc);
                    mc.fontRenderer.drawStringWithShadow("x" + picked,
                        screen.getScaledWidth() / 2F + 8, screen.getScaledHeight() / 2F + 4,
                        0xF8F8EC);
                }
            }
            return;
        }
        if (list != null && hit.entityHit != null) {
            BlockPos ticker = StockTickerInteractionHandler.getStockTickerPosition(hit.entityHit);
            if (ticker != null) {
                ShoppingList.Trade trade = list.bake(mc.world, null);
                draw(mc, trade.goods().getStacksByCount(), trade.cost().getStacksByCount());
            }
        }
    }

    /** Goods, an arrow, then the price, centred under the crosshair. */
    private static void draw(Minecraft mc, List<BigItemStack> goods, List<BigItemStack> cost) {
        ScaledResolution screen = new ScaledResolution(mc);
        int width = (goods.size() + cost.size() + 1) * CELL;
        int x = (screen.getScaledWidth() - width) / 2;
        int y = screen.getScaledHeight() / 2 + 18;
        x = draw(mc, goods, x, y);
        mc.fontRenderer.drawStringWithShadow("->", x + 5, y + 4, 0xF8F8EC);
        draw(mc, cost, x + CELL, y);
        GlStateManager.disableBlend();
    }

    private static int draw(Minecraft mc, List<BigItemStack> entries, int x, int y) {
        for (BigItemStack entry : entries) {
            GlStateManager.color(1, 1, 1, 1);
            RenderHelper.enableGUIStandardItemLighting();
            mc.getRenderItem().renderItemAndEffectIntoGUI(entry.stack, x + 2, y);
            mc.getRenderItem().renderItemOverlayIntoGUI(mc.fontRenderer, entry.stack, x + 2, y,
                entry.count > 1 ? Integer.toString(entry.count) : "");
            RenderHelper.disableStandardItemLighting();
            x += CELL;
        }
        return x;
    }
}
