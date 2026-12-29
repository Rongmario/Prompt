/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.RenderItem;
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
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.content.equipment.blueprint.BlueprintEntity;
import zone.rong.prompt.foundation.gui.AllGuiTextures;

/**
 * The row of slots above the hotbar, saying what a looked-at blueprint would craft, or what the
 * track or chain about to be laid costs.
 */
@SideOnly(Side.CLIENT)
public final class BlueprintOverlayRenderer {

    private static final List<Entry> INGREDIENTS = new ArrayList<>();

    private static final List<Entry> COST = new ArrayList<>();
    private static int costAt;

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
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        COST.clear();
        costAt = player.ticksExisted;
        for (int left = count; left > 0; left -= 64) {
            ItemStack stack = item.copy();
            stack.setCount(Math.min(64, left));
            COST.add(new Entry(stack, affordable));
        }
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
        boolean cost = !crafting && !COST.isEmpty() && mc.player.ticksExisted - costAt <= 1;
        if (!crafting && !cost) {
            return;
        }
        List<Entry> entries = cost ? COST : INGREDIENTS;
        ScaledResolution screen = event.getResolution();
        int width = 21 * entries.size() + (cost ? 0 : 51);
        int x = (screen.getScaledWidth() - width) / 2;
        int y = screen.getScaledHeight() - 100;

        GlStateManager.enableBlend();
        for (Entry entry : entries) {
            (entry.have ? AllGuiTextures.HOTSLOT_ACTIVE : AllGuiTextures.HOTSLOT).render(x, y);
            item(entry.stack, x + 3, y + 3,
                entry.have ? null : TextFormatting.GOLD.toString() + entry.stack.getCount());
            x += 21;
        }
        if (cost) {
            return;
        }
        x += 5;
        GlStateManager.enableBlend();
        AllGuiTextures.HOTSLOT_ARROW.render(x, y + 4);
        x += 25;
        if (craftable) {
            AllGuiTextures.HOTSLOT_SUPER_ACTIVE.render(x - 1, y - 1);
        } else {
            AllGuiTextures.HOTSLOT.render(x, y);
        }
        item(result.isEmpty() ? new ItemStack(Blocks.BARRIER) : result, x + 3, y + 3, null);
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
}
