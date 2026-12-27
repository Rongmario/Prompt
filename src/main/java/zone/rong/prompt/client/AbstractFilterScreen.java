/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.awt.Rectangle;
import java.util.List;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.text.Component;
import zone.rong.prompt.backport.text.MutableComponent;
import zone.rong.prompt.content.logistics.filter.AbstractFilterContainer;
import zone.rong.prompt.content.logistics.filter.FilterScreenPacket;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.gui.AllIcons;
import zone.rong.prompt.foundation.gui.menu.AbstractSimiContainerScreen;
import zone.rong.prompt.foundation.gui.widget.IconButton;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/** A filter's window over the player's inventory, with the clear and confirm buttons. */
@SideOnly(Side.CLIENT)
public abstract class AbstractFilterScreen<T extends AbstractFilterContainer>
    extends AbstractSimiContainerScreen<T> {

    private final AllGuiTextures background;

    protected AbstractFilterScreen(T menu, AllGuiTextures background) {
        super(menu);
        this.background = background;
    }

    @Override
    public void initGui() {
        this.setWindowSize(Math.max(this.background.getWidth(), AllGuiTextures.PLAYER_INVENTORY.getWidth()),
            this.background.getHeight() + 4 + AllGuiTextures.PLAYER_INVENTORY.getHeight());
        super.initGui();
        int x = this.guiLeft + this.background.getWidth();
        int y = this.guiTop + this.background.getHeight() - 24;
        IconButton reset = new IconButton(x - 62, y, AllIcons.I_TRASH);
        reset.withCallback(() -> {
            this.send(FilterScreenPacket.Option.CLEAR);
            this.contentsCleared();
        });
        IconButton confirm = new IconButton(x - 33, y, AllIcons.I_CONFIRM);
        confirm.withCallback(() -> this.mc.player.closeScreen());
        this.buttonList.add(reset);
        this.buttonList.add(confirm);
    }

    protected void send(FilterScreenPacket.Option option) {
        this.send(option, new NBTTagCompound());
    }

    protected void send(FilterScreenPacket.Option option, NBTTagCompound data) {
        this.menu.configure(option, data);
        PromptNetwork.sendToServer(new FilterScreenPacket(option, data));
    }

    protected void contentsCleared() {}

    /** A button's name, then what it does while shift is held. */
    protected void describe(IconButton button, boolean chosen, String key) {
        button.green = chosen;
        List<MutableComponent> tooltip = button.getToolTip();
        tooltip.clear();
        tooltip.add(PromptLang.translateDirect(key));
        if (!isShiftKeyDown()) {
            tooltip.add(PromptLang.translateDirect("tooltip.holdForDescription",
                PromptLang.translateDirect("tooltip.keyShift")).withStyle(TextFormatting.DARK_GRAY));
            return;
        }
        String description = PromptLang.translateDirect(key + ".description").getString();
        for (String line : this.fontRenderer.listFormattedStringToWidth(description, 200)) {
            tooltip.add(Component.literal(line).withStyle(TextFormatting.GRAY));
        }
    }

    protected int titleColor() {
        return 0x592424;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.color(1, 1, 1, 1);
        this.renderPlayerInventory(this.getLeftOfCentered(AllGuiTextures.PLAYER_INVENTORY.getWidth()),
            this.guiTop + this.background.getHeight() + 4);
        GlStateManager.color(1, 1, 1, 1);
        this.background.render(this.guiLeft, this.guiTop);
        String title = this.menu.filter().getDisplayName();
        this.fontRenderer.drawString(title,
            this.guiLeft + (this.background.getWidth() - 8 - this.fontRenderer.getStringWidth(title)) / 2,
            this.guiTop + 4, this.titleColor());

        GlStateManager.pushMatrix();
        GlStateManager.translate(this.itemArea().x, this.itemArea().y, 0);
        GlStateManager.scale(4, 4, 1);
        RenderHelper.enableGUIStandardItemLighting();
        this.itemRender.renderItemAndEffectIntoGUI(this.menu.filter(), 0, 0);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
    }

    /** Where the large filter stands beside the window. */
    public Rectangle itemArea() {
        return new Rectangle(this.guiLeft + this.background.getWidth() + 8,
            this.guiTop + this.background.getHeight() - 52, 64, 64);
    }

    @Override
    public List<Rectangle> getExtraAreas() {
        return List.of(this.itemArea());
    }
}
