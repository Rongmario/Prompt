/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.io.IOException;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.equipment.toolbox.ToolboxBlockEntity;
import zone.rong.prompt.content.equipment.toolbox.ToolboxContainer;
import zone.rong.prompt.content.equipment.toolbox.ToolboxInventory;
import zone.rong.prompt.foundation.utility.PromptLang;

/**
 * The toolbox window: the box itself above, the player's inventory below.
 */
@SideOnly(Side.CLIENT)
public class ToolboxScreen extends GuiContainer {

    private static final ResourceLocation BACKGROUND =
        new ResourceLocation(Prompt.ID, "textures/gui/toolbox.png");

    private static final ResourceLocation PLAYER_INVENTORY =
        new ResourceLocation(Prompt.ID, "textures/gui/player_inventory.png");

    private static final int BOX_WIDTH = 188;

    private static final int BOX_HEIGHT = 171;

    private static final int PLAYER_WIDTH = 176;

    private static final int PLAYER_HEIGHT = 108;

    private final ToolboxContainer toolboxContainer;

    private final ToolboxBlockEntity toolbox;

    public ToolboxScreen(ToolboxContainer container, ToolboxBlockEntity toolbox) {
        super(container);
        this.toolboxContainer = container;
        this.toolbox = toolbox;
        this.xSize = BOX_WIDTH;
        this.ySize = BOX_HEIGHT + PLAYER_HEIGHT - 24;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);

        this.mc.getTextureManager().bindTexture(BACKGROUND);
        this.drawTexturedModalRect(this.guiLeft, this.guiTop, 0, 0, BOX_WIDTH, BOX_HEIGHT);

        this.mc.getTextureManager().bindTexture(PLAYER_INVENTORY);
        this.drawTexturedModalRect(this.guiLeft + (BOX_WIDTH - PLAYER_WIDTH) / 2,
            this.guiTop + this.ySize - PLAYER_HEIGHT, 0, 0, PLAYER_WIDTH, PLAYER_HEIGHT);
    }

    /**
     * A compartment holds more than the stack its slot shows, so the total is written under it.
     */
    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        this.fontRenderer.drawString(PromptLang.translate("gui.toolbox.title").string(), 15, 6, 0x592424);

        for (int compartment = 0; compartment < ToolboxInventory.COMPARTMENTS; compartment++) {
            int count = this.toolboxContainer.compartmentCount(compartment);
            if (count <= 1) {
                continue;
            }
            net.minecraft.inventory.Slot slot = this.inventorySlots.inventorySlots
                .get(compartment * ToolboxInventory.STACKS_PER_COMPARTMENT);
            String label = String.valueOf(count);
            GlStateManager.disableDepth();
            this.fontRenderer.drawStringWithShadow(label,
                slot.xPos + 17 - this.fontRenderer.getStringWidth(label), slot.yPos + 9, 0xFFFFFF);
            GlStateManager.enableDepth();
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        super.keyTyped(typedChar, keyCode);
    }
}
