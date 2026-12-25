/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.io.IOException;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.logistics.filter.FilterContainer;
import zone.rong.prompt.content.logistics.filter.FilterItem;
import zone.rong.prompt.content.logistics.filter.FilterSettingsPacket;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * The filter's eighteen slots, with the two switches that say how the list is read.
 */
@SideOnly(Side.CLIENT)
public class FilterScreen extends GuiContainer {

    private static final ResourceLocation TEXTURE =
        new ResourceLocation("textures/gui/container/generic_54.png");

    private final FilterContainer filterContainer;

    public FilterScreen(FilterContainer container) {
        super(container);
        this.filterContainer = container;
        this.xSize = 176;
        this.ySize = 154;
    }

    @Override
    public void initGui() {
        super.initGui();
        this.buttonList.add(new GuiButton(0, this.guiLeft + 8, this.guiTop + 56, 80, 14, ""));
        this.buttonList.add(new GuiButton(1, this.guiLeft + 92, this.guiTop + 56, 76, 14, ""));
        this.refresh();
    }

    private void refresh() {
        ItemStack filter = this.filterContainer.filter();
        this.buttonList.get(0).displayString =
            PromptLang.translate(FilterItem.isBlacklist(filter) ? "gui.filter.deny_list"
                : "gui.filter.allow_list").string();
        this.buttonList.get(1).displayString =
            PromptLang.translate(FilterItem.respectsNbt(filter) ? "gui.filter.respect_data"
                : "gui.filter.ignore_data").string();
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        ItemStack filter = this.filterContainer.filter();
        boolean blacklist = FilterItem.isBlacklist(filter);
        boolean respectNbt = FilterItem.respectsNbt(filter);
        if (button.id == 0) {
            blacklist = !blacklist;
        } else {
            respectNbt = !respectNbt;
        }
        FilterItem.setBlacklist(filter, blacklist);
        FilterItem.setRespectNbt(filter, respectNbt);
        PromptNetwork.sendToServer(new FilterSettingsPacket(blacklist, respectNbt));
        this.refresh();
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(TEXTURE);
        this.drawTexturedModalRect(this.guiLeft, this.guiTop, 0, 0, this.xSize, 54);
        this.drawTexturedModalRect(this.guiLeft, this.guiTop + 70, 0, 126, this.xSize, 96);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        this.fontRenderer.drawString(PromptLang.translate("logistics.filter").string(), 8, 6, 0x404040);
    }
}
