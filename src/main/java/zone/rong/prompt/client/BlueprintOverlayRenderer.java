/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.RenderItem;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.fml.client.config.GuiUtils;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.equipment.blueprint.BlueprintEntity;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.tableCloth.ShoppingList;
import zone.rong.prompt.foundation.gui.AllGuiTextures;

/**
 * The row of slots above the hotbar, saying what a looked-at blueprint would craft, or what the
 * track or chain about to be laid costs.
 */
@SideOnly(Side.CLIENT)
public final class BlueprintOverlayRenderer {

    private static final List<Entry> INGREDIENTS = new ArrayList<>();

    /** What something else asked to have shown, and when it last did. */
    private static Row shown;
    private static int shownAt;

    private static boolean crafting;
    private static boolean craftable;
    private static ItemStack result = ItemStack.EMPTY;

    private static BlueprintEntity lookedAt;
    private static int lookedSection;
    private static boolean lookedSneaking;

    private BlueprintOverlayRenderer() {}

    public static void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP player = mc.player;
        RayTraceResult hit = mc.objectMouseOver;
        if (player == null || player.isSpectator() || hit == null || !(hit.entityHit instanceof BlueprintEntity blueprint)) {
            crafting = false;
            lookedAt = null;
            return;
        }
        int section = blueprint.sectionAt(hit.hitVec.subtract(blueprint.posX, blueprint.posY, blueprint.posZ));
        if (blueprint == lookedAt && section == lookedSection && player.isSneaking() == lookedSneaking
            && player.ticksExisted % 10 != 0) {
            return;
        }
        lookedAt = blueprint;
        lookedSection = section;
        lookedSneaking = player.isSneaking();
        rebuild(player, blueprint, section);
    }

    /** Shows what is about to be spent, for as long as this is called each tick. */
    public static void showCost(ItemStack item, int count, boolean affordable) {
        List<Entry> cost = new ArrayList<>();
        for (int left = count; left > 0; left -= 64) {
            cost.add(new Entry(ItemHandlerHelper.copyStackWithSize(item, Math.min(64, left)), affordable));
        }
        show(new Row(cost, List.of(), null));
    }

    /**
     * Shows what one order at a cloth costs and brings, for as long as this is called each tick.
     *
     * @param stock     how many more orders the network could fill, or -1 while that is unknown
     * @param purchases how many the shopping list already holds
     */
    static void showShop(ItemStack price, int amount, List<BigItemStack> goods, int stock,
                         int purchases) {
        show(new Row(price.isEmpty() ? List.of()
            : List.of(new Entry(ItemHandlerHelper.copyStackWithSize(price, amount), stock > purchases)),
            goods.stream().map(entry -> ItemHandlerHelper.copyStackWithSize(entry.stack, entry.count))
                .toList(),
            new Shop(false, stock, purchases)));
    }

    /** Shows a whole shopping list at its stock keeper, for as long as this is called each tick. */
    static void showList(EntityPlayer player, ShoppingList.Trade trade) {
        show(new Row(trade.cost().getStacksByCount().stream()
            .map(entry -> new Entry(ItemHandlerHelper.copyStackWithSize(entry.stack, entry.count),
                held(player, entry.stack) >= entry.count))
            .toList(),
            trade.goods().getStacksByCount().stream()
                .map(entry -> ItemHandlerHelper.copyStackWithSize(entry.stack, entry.count))
                .toList(),
            new Shop(true, 1, 0)));
    }

    private static void show(Row row) {
        shown = row;
        shownAt = Minecraft.getMinecraft().player.ticksExisted;
    }

    private static int held(EntityPlayer player, ItemStack wanted) {
        return player.inventory.mainInventory.stream()
            .filter(stack -> ItemHandlerHelper.canItemStacksStack(stack, wanted))
            .mapToInt(ItemStack::getCount)
            .sum();
    }

    /** Crafts on paper as often as a click would, which is once, or up to a stack while sneaking. */
    private static void rebuild(EntityPlayer player, BlueprintEntity blueprint, int section) {
        INGREDIENTS.clear();
        List<Entry> missing = new ArrayList<>();
        result = ItemStack.EMPTY;
        crafting = false;
        craftable = false;
        int[] taken = new int[player.inventory.getSizeInventory()];
        int made = 0;
        do {
            InventoryCrafting grid = new InventoryCrafting(new Container() {
                @Override
                public boolean canInteractWith(EntityPlayer target) {
                    return true;
                }
            }, 3, 3);
            int[] round = taken.clone();
            List<ItemStack> found = new ArrayList<>();
            List<ItemStack> lacking = new ArrayList<>();
            for (int slot = 0; slot < BlueprintEntity.DISPLAY; slot++) {
                ItemStack needed = blueprint.getStack(section, slot);
                if (needed.isEmpty()) {
                    continue;
                }
                crafting = true;
                int source = BlueprintEntity.findIngredient(player, needed, round);
                if (source == -1) {
                    lacking.add(needed);
                    continue;
                }
                round[source]++;
                ItemStack one = ItemHandlerHelper.copyStackWithSize(player.inventory.getStackInSlot(source), 1);
                grid.setInventorySlotContents(slot, one);
                found.add(one);
            }
            ItemStack output = ItemStack.EMPTY;
            if (crafting && lacking.isEmpty()) {
                ForgeHooks.setCraftingPlayer(player);
                output = CraftingManager.findMatchingResult(grid, player.world);
                ForgeHooks.setCraftingPlayer(null);
            }
            boolean success = !output.isEmpty() && made + output.getCount() <= 64;
            if (success || made == 0) {
                found.forEach(stack -> add(INGREDIENTS, stack, true));
                lacking.forEach(stack -> add(missing, stack, false));
            }
            if (!success) {
                break;
            }
            made += output.getCount();
            taken = round;
            result = ItemHandlerHelper.copyStackWithSize(output, made);
            craftable = true;
        } while (player.isSneaking());
        INGREDIENTS.addAll(missing);
        if (!craftable) {
            result = blueprint.getStack(section, BlueprintEntity.DISPLAY);
        }
    }

    private static void add(List<Entry> entries, ItemStack stack, boolean have) {
        for (Entry entry : entries) {
            if (ItemHandlerHelper.canItemStacksStack(entry.stack, stack)) {
                entry.stack.grow(1);
                return;
            }
        }
        entries.add(new Entry(ItemHandlerHelper.copyStackWithSize(stack, 1), have));
    }

    public static void render(RenderGameOverlayEvent.Post event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL || mc.player == null || mc.currentScreen != null) {
            return;
        }
        Row row;
        if (crafting) {
            row = new Row(INGREDIENTS,
                List.of(result.isEmpty() ? new ItemStack(Blocks.BARRIER) : result), null);
        } else if (shown != null && mc.player.ticksExisted - shownAt <= 1) {
            row = shown;
        } else {
            return;
        }
        Shop shop = row.shop;
        boolean outputs = !row.results.isEmpty();
        ScaledResolution screen = event.getResolution();
        int width = 21 * row.ingredients.size() + (outputs ? 21 * row.results.size() + 30 : 0);
        int x = (screen.getScaledWidth() - width) / 2;
        int y = screen.getScaledHeight() - 100;

        GlStateManager.enableBlend();
        if (shop != null) {
            int middle = screen.getScaledWidth() / 2;
            Gui.drawRect(x - 2, y + 1, x + width + 2, y + 20, 0x55000000);
            GlStateManager.enableBlend();
            GlStateManager.color(1, 1, 1, 1);
            AllGuiTextures.TRADE_OVERLAY.render(middle - 48, y - 19);
            if (shop.purchases > 0) {
                item(new ItemStack(AllItems.SHOPPING_LIST.get()), middle + 20, y - 20, null);
                mc.fontRenderer.drawStringWithShadow("x" + shop.purchases, middle + 36, y - 16, 0xEEEEEE);
            }
        }
        for (Entry entry : row.ingredients) {
            GlStateManager.enableBlend();
            GlStateManager.color(1, 1, 1, 1);
            (entry.have ? AllGuiTextures.HOTSLOT_ACTIVE : AllGuiTextures.HOTSLOT).render(x, y);
            item(entry.stack, x + 3, y + 3, entry.have || shop != null && !shop.checkout
                ? null : TextFormatting.GOLD.toString() + entry.stack.getCount());
            x += 21;
        }
        if (!outputs) {
            return;
        }
        x += 5;
        GlStateManager.enableBlend();
        GlStateManager.color(1, 1, 1, 1);
        boolean invalid = shop != null && (row.ingredients.isEmpty() || shop.stock == 0);
        (invalid ? AllGuiTextures.HOTSLOT_ARROW_BAD : AllGuiTextures.HOTSLOT_ARROW).render(x, y + 4);
        x += 25;
        for (ItemStack output : row.results) {
            GlStateManager.enableBlend();
            GlStateManager.color(1, 1, 1, 1);
            if (shop == null && craftable) {
                AllGuiTextures.HOTSLOT_SUPER_ACTIVE.render(x - 1, y - 1);
            } else if (shop != null && !invalid && shop.stock > shop.purchases) {
                AllGuiTextures.HOTSLOT_ACTIVE.render(x, y);
            } else {
                AllGuiTextures.HOTSLOT.render(x, y);
            }
            item(output, x + 3, y + 3, null);
            x += 21;
        }
        if (shop != null && !shop.checkout) {
            describe(mc, screen, row.results);
        }
    }

    /** Goods that say more than their name take turns at having their tooltip shown. */
    private static void describe(Minecraft mc, ScaledResolution screen, List<ItemStack> goods) {
        List<List<String>> tooltips = goods.stream()
            .map(stack -> stack.getTooltip(mc.player, ITooltipFlag.TooltipFlags.NORMAL))
            .filter(lines -> lines.size() > 1)
            .toList();
        if (tooltips.isEmpty()) {
            return;
        }
        GuiUtils.drawHoveringText(tooltips.get(mc.player.ticksExisted / 40 % tooltips.size()),
            screen.getScaledWidth(), screen.getScaledHeight(), screen.getScaledWidth(),
            screen.getScaledHeight(), -1, mc.fontRenderer);
        GlStateManager.disableLighting();
    }

    private static void item(ItemStack stack, int x, int y, String count) {
        Minecraft mc = Minecraft.getMinecraft();
        RenderItem items = mc.getRenderItem();
        RenderHelper.enableGUIStandardItemLighting();
        items.renderItemAndEffectIntoGUI(stack, x, y);
        items.renderItemOverlayIntoGUI(mc.fontRenderer, stack, x, y, count);
        RenderHelper.disableStandardItemLighting();
    }

    private record Entry(ItemStack stack, boolean have) {}

    private record Row(List<Entry> ingredients, List<ItemStack> results, @Nullable Shop shop) {}

    private record Shop(boolean checkout, int stock, int purchases) {}
}
