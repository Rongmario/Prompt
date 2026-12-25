/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.io.IOException;
import java.util.List;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.equipment.toolbox.ToolboxBlockEntity;
import zone.rong.prompt.content.equipment.toolbox.ToolboxEquipPacket;
import zone.rong.prompt.content.equipment.toolbox.ToolboxHandler;
import zone.rong.prompt.content.equipment.toolbox.ToolboxInventory;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * The ring of compartments the nearest toolbox offers. Clicking one lends it to the selected
 * hotbar slot; the middle hands the slot back.
 */
@SideOnly(Side.CLIENT)
public class ToolboxMenuScreen extends GuiScreen {

    private static final int RADIUS = 50;

    private static final int ICON = 16;

    private final ToolboxBlockEntity toolbox;

    private int hovered = -1;

    public ToolboxMenuScreen(ToolboxBlockEntity toolbox) {
        this.toolbox = toolbox;
    }

    /** Opens on the nearest toolbox in range, or not at all. */
    public static void open() {
        List<ToolboxBlockEntity> nearby = ToolboxHandler.getNearest(
            net.minecraft.client.Minecraft.getMinecraft().world,
            net.minecraft.client.Minecraft.getMinecraft().player, 1);
        if (nearby.isEmpty()) {
            return;
        }
        net.minecraft.client.Minecraft.getMinecraft().displayGuiScreen(
            new ToolboxMenuScreen(nearby.get(0)));
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        int centerX = this.width / 2;
        int centerY = this.height / 2;
        this.hovered = -1;

        for (int compartment = 0; compartment < ToolboxInventory.COMPARTMENTS; compartment++) {
            int x = centerX + (int) (RADIUS * Math.sin(compartment * Math.PI / 4.0D)) - ICON / 2;
            int y = centerY - (int) (RADIUS * Math.cos(compartment * Math.PI / 4.0D)) - ICON / 2;
            boolean over = mouseX >= x && mouseX < x + ICON && mouseY >= y && mouseY < y + ICON;
            if (over) {
                this.hovered = compartment;
            }

            drawRect(x - 2, y - 2, x + ICON + 2, y + ICON + 2, over ? 0xCC6688FF : 0x88000000);
            ItemStack filter = this.toolbox.inventory.filters.get(compartment);
            if (filter.isEmpty()) {
                continue;
            }

            RenderHelper.enableGUIStandardItemLighting();
            this.itemRender.renderItemAndEffectIntoGUI(filter, x, y);
            RenderHelper.disableStandardItemLighting();
            GlStateManager.disableLighting();
        }

        String middle = PromptLang.translate("toolbox.give_back").string();
        boolean overMiddle = Math.abs(mouseX - centerX) < 24 && Math.abs(mouseY - centerY) < 8;
        this.drawCenteredString(this.fontRenderer, middle, centerX, centerY - 4,
            overMiddle ? 0xFFFF88 : 0xAAAAAA);
        if (overMiddle) {
            this.hovered = ToolboxInventory.COMPARTMENTS;
        }

        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        if (this.hovered < 0) {
            return;
        }

        int compartment = this.hovered == ToolboxInventory.COMPARTMENTS ? -1 : this.hovered;
        PromptNetwork.sendToServer(new ToolboxEquipPacket(this.toolbox.getPos(), compartment,
            this.mc.player.inventory.currentItem));
        this.mc.displayGuiScreen(null);
    }
}
