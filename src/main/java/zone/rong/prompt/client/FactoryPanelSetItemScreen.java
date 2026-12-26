/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelSetItemContainer;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.gui.AllIcons;
import zone.rong.prompt.foundation.gui.menu.AbstractSimiContainerScreen;
import zone.rong.prompt.foundation.gui.widget.IconButton;
import zone.rong.prompt.foundation.utility.PromptLang;

/** Sets the item of an empty panel. */
@SideOnly(Side.CLIENT)
public class FactoryPanelSetItemScreen
    extends AbstractSimiContainerScreen<FactoryPanelSetItemContainer> {

    public FactoryPanelSetItemScreen(FactoryPanelSetItemContainer menu) {
        super(menu);
    }

    @Override
    public void initGui() {
        int width = AllGuiTextures.FACTORY_GAUGE_SET_ITEM.getWidth();
        int height = AllGuiTextures.FACTORY_GAUGE_SET_ITEM.getHeight();
        this.setWindowSize(width, height + AllGuiTextures.PLAYER_INVENTORY.getHeight() + 6);
        super.initGui();
        IconButton confirm = new IconButton(this.guiLeft + width - 40,
            this.guiTop + height - 25, AllIcons.I_CONFIRM);
        confirm.withCallback(() -> this.mc.player.closeScreen());
        this.buttonList.add(confirm);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.color(1, 1, 1, 1);
        AllGuiTextures.FACTORY_GAUGE_SET_ITEM.render(this.guiLeft, this.guiTop);
        this.renderPlayerInventory(this.guiLeft + 5, this.guiTop + 94);
        String title =
            PromptLang.translateDirect("factory_panel.new_factory_task").getFormattedText();
        this.fontRenderer.drawString(title,
            this.guiLeft + 97 - this.fontRenderer.getStringWidth(title) / 2, this.guiTop + 4,
            0x3D3C48);
    }
}
