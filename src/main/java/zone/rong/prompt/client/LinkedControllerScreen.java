/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import zone.rong.prompt.content.redstone.link.controller.LinkedControllerClientHandler;
import zone.rong.prompt.content.redstone.link.controller.LinkedControllerContainer;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.gui.AllIcons;
import zone.rong.prompt.foundation.gui.element.GuiGameElement;
import zone.rong.prompt.foundation.gui.menu.AbstractSimiContainerScreen;
import zone.rong.prompt.foundation.gui.widget.IconButton;
import zone.rong.prompt.foundation.utility.PromptLang;

public class LinkedControllerScreen extends AbstractSimiContainerScreen<LinkedControllerContainer> {

    public LinkedControllerScreen(LinkedControllerContainer menu) {
        super(menu);
    }

    @Override
    public void initGui() {
        AllGuiTextures background = AllGuiTextures.LINKED_CONTROLLER;
        this.setWindowSize(background.getWidth(),
            background.getHeight() + 4 + AllGuiTextures.PLAYER_INVENTORY.getHeight());
        this.setWindowOffset(1, 0);
        super.initGui();
        this.buttonList.clear();
        int y = this.guiTop + background.getHeight() - 24;
        IconButton reset =
            new IconButton(this.guiLeft + background.getWidth() - 62, y, AllIcons.I_TRASH);
        reset.withCallback(() -> this.mc.playerController.sendEnchantPacket(
            this.menu.windowId, LinkedControllerContainer.CLEAR));
        this.buttonList.add(reset);
        IconButton confirm =
            new IconButton(this.guiLeft + background.getWidth() - 33, y, AllIcons.I_CONFIRM);
        confirm.withCallback(() -> this.mc.player.closeScreen());
        this.buttonList.add(confirm);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        AllGuiTextures background = AllGuiTextures.LINKED_CONTROLLER;
        this.renderPlayerInventory(
            this.getLeftOfCentered(AllGuiTextures.PLAYER_INVENTORY.getWidth()),
            this.guiTop + background.getHeight() + 4);
        background.render(this.guiLeft, this.guiTop);
        this.fontRenderer.drawString(this.menu.controller.getDisplayName(), this.guiLeft + 15,
            this.guiTop + 4, 0x592424);
        RenderHelper.enableGUIStandardItemLighting();
        GuiGameElement.of(this.menu.controller)
            .at(this.guiLeft + background.getWidth() - 4,
                this.guiTop + background.getHeight() - 56, -200)
            .scale(5)
            .render();
    }

    /** A frequency slot says which key it belongs to. */
    @Override
    protected void renderToolTip(ItemStack stack, int x, int y) {
        Slot slot = this.getSlotUnderMouse();
        List<String> lines = new ArrayList<>(this.getItemToolTip(stack));
        this.addKeyLine(lines, slot);
        this.drawHoveringText(lines, x, y);
    }

    @Override
    protected void renderForeground(int mouseX, int mouseY, float partialTicks) {
        super.renderForeground(mouseX, mouseY, partialTicks);
        Slot slot = this.getSlotUnderMouse();
        if (slot != null && !slot.getHasStack()) {
            List<String> lines = new ArrayList<>();
            this.addKeyLine(lines, slot);
            if (!lines.isEmpty()) {
                this.drawHoveringText(lines, mouseX, mouseY);
            }
        }
    }

    private void addKeyLine(List<String> lines, Slot slot) {
        if (slot == null || slot.slotNumber >= this.menu.ghostSlots()) {
            return;
        }
        KeyBinding key = LinkedControllerClientHandler.keys()[slot.slotNumber / 2];
        lines.add(PromptLang.translateDirect("linked_controller.frequency_slot_"
            + (slot.slotNumber % 2 + 1), key.getDisplayName()).getString());
    }

    @Override
    public List<Rectangle> getExtraAreas() {
        return List.of(new Rectangle(this.guiLeft + this.xSize - 4, this.guiTop + AllGuiTextures.LINKED_CONTROLLER.getHeight() - 56, 80, 80));
    }
}
