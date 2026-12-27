/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.equipment.blueprint.BlueprintContainer;
import zone.rong.prompt.content.equipment.blueprint.BlueprintEntity;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.gui.AllIcons;
import zone.rong.prompt.foundation.gui.element.GuiGameElement;
import zone.rong.prompt.foundation.gui.menu.AbstractSimiContainerScreen;
import zone.rong.prompt.foundation.gui.menu.GhostItemSubmitPacket;
import zone.rong.prompt.foundation.gui.widget.IconButton;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

public class BlueprintScreen extends AbstractSimiContainerScreen<BlueprintContainer> {

    public BlueprintScreen(BlueprintContainer menu) {
        super(menu);
    }

    @Override
    public void initGui() {
        AllGuiTextures background = AllGuiTextures.BLUEPRINT;
        this.setWindowSize(background.getWidth(),
            background.getHeight() + 4 + AllGuiTextures.PLAYER_INVENTORY.getHeight());
        this.setWindowOffset(1, 0);
        super.initGui();
        int y = this.guiTop + background.getHeight() - 24;
        IconButton reset = new IconButton(this.guiLeft + background.getWidth() - 62, y,
            AllIcons.I_TRASH);
        reset.withCallback(() -> {
            for (int slot = 0; slot < BlueprintEntity.SLOTS; slot++) {
                this.menu.setGhost(slot, ItemStack.EMPTY);
                PromptNetwork.sendToServer(new GhostItemSubmitPacket(slot, ItemStack.EMPTY));
            }
        });
        IconButton confirm = new IconButton(this.guiLeft + background.getWidth() - 33, y,
            AllIcons.I_CONFIRM);
        confirm.withCallback(() -> this.mc.player.closeScreen());
        this.buttonList.add(reset);
        this.buttonList.add(confirm);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (!this.menu.blueprint().isEntityAlive()) {
            this.mc.player.closeScreen();
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        AllGuiTextures background = AllGuiTextures.BLUEPRINT;
        GlStateManager.color(1, 1, 1, 1);
        this.renderPlayerInventory(this.getLeftOfCentered(AllGuiTextures.PLAYER_INVENTORY.getWidth()),
            this.guiTop + background.getHeight() + 4);
        GlStateManager.color(1, 1, 1, 1);
        background.render(this.guiLeft, this.guiTop);
        this.fontRenderer.drawString(
            new ItemStack(AllItems.CRAFTING_BLUEPRINT.get()).getDisplayName(), this.guiLeft + 15,
            this.guiTop + 4, 0xFFFFFF);

        RenderHelper.enableGUIStandardItemLighting();
        GuiGameElement.of(new ItemStack(AllItems.CRAFTING_BLUEPRINT.get()))
            .at(this.guiLeft + background.getWidth() + 4,
                this.guiTop + background.getHeight() - 48, 0)
            .scale(3)
            .render();
        RenderHelper.disableStandardItemLighting();
    }

    @Override
    protected void renderHoveredToolTip(int mouseX, int mouseY) {
        Slot slot = this.getSlotUnderMouse();
        if (!this.mc.player.inventory.getItemStack().isEmpty() || slot == null
            || slot.slotNumber >= BlueprintEntity.SLOTS) {
            super.renderHoveredToolTip(mouseX, mouseY);
            return;
        }
        boolean filled = slot.getHasStack();
        List<String> lines = new ArrayList<>(
            filled ? this.getItemToolTip(slot.getStack()) : List.of());
        if (slot.slotNumber < BlueprintEntity.DISPLAY) {
            this.describe(lines, TextFormatting.GOLD, "crafting_blueprint.crafting_slot");
            if (!filled) {
                this.describe(lines, TextFormatting.GRAY, "crafting_blueprint.filter_items_viable");
            }
        } else if (slot.slotNumber == BlueprintEntity.DISPLAY) {
            this.describe(lines, TextFormatting.GOLD, "crafting_blueprint.display_slot");
            if (filled) {
                this.describe(lines, TextFormatting.GRAY, this.menu.isInferred()
                    ? "crafting_blueprint.inferred" : "crafting_blueprint.manually_assigned");
            }
        } else {
            this.describe(lines, TextFormatting.GOLD, "crafting_blueprint.secondary_display_slot");
            if (!filled) {
                this.describe(lines, TextFormatting.GRAY, "crafting_blueprint.optional");
            }
        }
        this.drawHoveringText(lines, mouseX, mouseY);
    }

    private void describe(List<String> lines, TextFormatting colour, String key) {
        lines.add(colour + PromptLang.translateDirect(key).getString());
    }

    @Override
    public List<Rectangle> getExtraAreas() {
        return List.of(new Rectangle(this.guiLeft + this.xSize + 4, this.guiTop + AllGuiTextures.BLUEPRINT.getHeight() - 48, 48, 48));
    }
}
