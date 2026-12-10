/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.client;

import java.io.IOException;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.equipment.zapper.terrainzapper.ConfigureWorldshaperPacket;
import zone.rong.prompt.content.equipment.zapper.terrainzapper.TerrainBrush;
import zone.rong.prompt.content.equipment.zapper.terrainzapper.TerrainTool;
import zone.rong.prompt.content.equipment.zapper.terrainzapper.WorldshaperItem;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * Picks the shaper's brush, its tool and how wide it reaches.
 */
@SideOnly(Side.CLIENT)
public class WorldshaperScreen extends GuiScreen {

    private final EnumHand hand;

    private TerrainBrush brush = TerrainBrush.CUBOID;

    private TerrainTool tool = TerrainTool.FILL;

    private int size = 3;

    public WorldshaperScreen(EnumHand hand) {
        this.hand = hand;
    }

    @Override
    public void initGui() {
        ItemStack shaper = this.mc.player.getHeldItem(this.hand);
        if (shaper.getItem() instanceof WorldshaperItem) {
            this.brush = WorldshaperItem.getBrush(shaper);
            this.tool = WorldshaperItem.getTool(shaper);
            this.size = WorldshaperItem.getSize(shaper);
        }

        int x = this.width / 2 - 70;
        int y = this.height / 2 - 40;
        this.buttonList.add(new GuiButton(0, x, y, 140, 20, ""));
        this.buttonList.add(new GuiButton(1, x, y + 24, 140, 20, ""));
        this.buttonList.add(new GuiButton(2, x, y + 48, 60, 20, "Smaller"));
        this.buttonList.add(new GuiButton(3, x + 80, y + 48, 60, 20, "Bigger"));
        this.buttonList.add(new GuiButton(4, x, y + 76, 140, 20, "Done"));
        this.refresh();
    }

    private void refresh() {
        this.buttonList.get(0).displayString = "Shape: " + this.brush.name().toLowerCase();
        this.buttonList.get(1).displayString = "Tool: " + this.tool.name().toLowerCase();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        switch (button.id) {
            case 0 -> this.brush = TerrainBrush.values()[(this.brush.ordinal() + 1)
                % TerrainBrush.values().length];
            case 1 -> this.tool = TerrainTool.values()[(this.tool.ordinal() + 1)
                % TerrainTool.values().length];
            case 2 -> this.size = Math.max(1, this.size - 2);
            case 3 -> this.size = Math.min(15, this.size + 2);
            default -> {
                PromptNetwork.sendToServer(
                    new ConfigureWorldshaperPacket(this.hand, this.brush, this.tool, this.size));
                this.mc.displayGuiScreen(null);
                return;
            }
        }
        this.refresh();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        this.drawCenteredString(this.fontRenderer, "Handheld Worldshaper", this.width / 2,
            this.height / 2 - 60, 0xFFFFFF);
        this.drawCenteredString(this.fontRenderer, "Width: " + this.size, this.width / 2,
            this.height / 2 + 14, 0xAAAAAA);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
