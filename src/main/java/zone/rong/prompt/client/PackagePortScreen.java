/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.Block;
import zone.rong.prompt.content.logistics.packagePort.PackagePortTarget;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.logistics.packagePort.PackagePortConfigurationPacket;
import zone.rong.prompt.content.logistics.packagePort.PackagePortContainer;
import zone.rong.prompt.content.logistics.packagePort.frogport.FrogportBlockEntity;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.gui.AllIcons;
import zone.rong.prompt.foundation.gui.menu.AbstractSimiContainerScreen;
import zone.rong.prompt.foundation.gui.widget.IconButton;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/** A port's slots, its address along the header, and whether it receives. */
@SideOnly(Side.CLIENT)
public class PackagePortScreen extends AbstractSimiContainerScreen<PackagePortContainer> {

    private static final int INK = 0x3D3C48;

    private final boolean frog;

    private final ItemStack icon;

    private GuiTextField address;

    private IconButton send;

    private IconButton sendAndReceive;

    public PackagePortScreen(PackagePortContainer menu) {
        super(menu);
        this.frog = menu.port instanceof FrogportBlockEntity;
        this.icon = new ItemStack(Item.getItemFromBlock(menu.port.getBlockState().getBlock()));
    }

    @Override
    public void initGui() {
        AllGuiTextures background = AllGuiTextures.FROGPORT_BG;
        this.setWindowSize(background.getWidth(),
            background.getHeight() + AllGuiTextures.PLAYER_INVENTORY.getHeight());
        super.initGui();
        Keyboard.enableRepeatEvents(true);

        this.address = new GuiTextField(0, this.fontRenderer, this.guiLeft + 23,
            this.guiTop - 11, background.getWidth() - 20, 10);
        this.address.setEnableBackgroundDrawing(false);
        this.address.setMaxStringLength(PackagePortConfigurationPacket.MAX_ADDRESS);
        this.address.setTextColor(INK);
        this.address.setText(this.menu.port.addressFilter);

        int y = this.guiTop + background.getHeight() - 24;
        IconButton confirm = new IconButton(this.guiLeft + background.getWidth() - 33, y,
            AllIcons.I_CONFIRM);
        confirm.withCallback(() -> this.mc.player.closeScreen());
        this.sendAndReceive = new IconButton(this.guiLeft + 37, y, AllIcons.I_SEND_AND_RECEIVE);
        this.send = new IconButton(this.guiLeft + 55, y, AllIcons.I_SEND_ONLY);
        this.sendAndReceive.withCallback(() -> this.receive(true));
        this.send.withCallback(() -> this.receive(false));
        this.sendAndReceive.setToolTip(
            PromptLang.translateDirect("gui.package_port.send_and_receive"));
        this.send.setToolTip(PromptLang.translateDirect("gui.package_port.send_only"));
        this.receive(this.menu.port.acceptsPackages);

        this.buttonList.add(confirm);
        this.buttonList.add(this.sendAndReceive);
        this.buttonList.add(this.send);
        this.updateScreen();
    }

    private void receive(boolean receives) {
        this.sendAndReceive.green = receives;
        this.send.green = !receives;
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        this.address.updateCursorCounter();
        // A port aimed at nothing only ever receives.
        this.sendAndReceive.visible = this.menu.port.target != null;
        this.send.visible = this.menu.port.target != null;
    }

    private String shownName() {
        return this.address.getText().isEmpty() && !this.address.isFocused()
            ? this.icon.getDisplayName() : this.address.getText();
    }

    private int nameX(String name) {
        return this.guiLeft + this.xSize / 2
            - (Math.min(this.fontRenderer.getStringWidth(name), this.address.width) + 10) / 2;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.color(1, 1, 1, 1);
        AllGuiTextures background = AllGuiTextures.FROGPORT_BG;
        AllGuiTextures header =
            this.frog ? AllGuiTextures.FROGPORT_HEADER : AllGuiTextures.POSTBOX_HEADER;
        header.render(this.guiLeft, this.guiTop - header.getHeight());
        background.render(this.guiLeft, this.guiTop);

        String name = this.shownName();
        this.address.x = this.nameX(name);
        if (this.address.getText().isEmpty() && !this.address.isFocused()) {
            this.fontRenderer.drawString(name, this.address.x, this.guiTop - 11, INK);
        } else {
            this.address.drawTextBox();
        }
        if (!this.address.isFocused()) {
            GlStateManager.color(1, 1, 1, 1);
            AllGuiTextures.FROGPORT_EDIT_NAME.render(
                this.address.x + this.fontRenderer.getStringWidth(name) + 5, this.guiTop - 14);
        }
        GlStateManager.color(1, 1, 1, 1);
        this.renderPlayerInventory(this.guiLeft + 30, this.guiTop + background.getHeight() + 8);

        this.drawItem(this.icon, this.guiLeft + background.getWidth() + 6,
            this.guiTop + background.getHeight() - 56, 4);
        if (this.menu.port.target != null) {
            AllGuiTextures.FROGPORT_SLOT.render(this.guiLeft + 13, this.guiTop + 58);
            Block aim = this.menu.port.target instanceof PackagePortTarget.Station
                ? AllBlocks.TRACK_STATION.get() : AllBlocks.CHAIN_CONVEYOR.get();
            this.drawItem(new ItemStack(Item.getItemFromBlock(aim)),
                this.guiLeft + 14, this.guiTop + 59, 1);
        }
    }

    private void drawItem(ItemStack stack, int x, int y, int scale) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(scale, scale, 1);
        RenderHelper.enableGUIStandardItemLighting();
        this.itemRender.renderItemAndEffectIntoGUI(stack, 0, 0);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
        GlStateManager.color(1, 1, 1, 1);
    }

    private boolean overAddress(int mouseX, int mouseY) {
        return mouseY >= this.guiTop - 14 && mouseY < this.guiTop - 1
            && mouseX >= this.address.x
            && mouseX < this.address.x + this.fontRenderer.getStringWidth(this.shownName()) + 18;
    }

    @Override
    protected void renderForeground(int mouseX, int mouseY, float partialTicks) {
        super.renderForeground(mouseX, mouseY, partialTicks);
        if (this.menu.port.target != null && this.overAddress(mouseX, mouseY)) {
            List<String> lines = new ArrayList<>();
            lines.add(PromptLang.translateDirect("gui.package_port.catch_packages")
                .getFormattedText());
            for (String key : new String[] { "catch_packages_empty", "catch_packages_wildcard" }) {
                lines.add(TextFormatting.GRAY + PromptLang
                    .translateDirect("gui.package_port." + key).getFormattedText());
            }
            this.drawHoveringText(lines, mouseX, mouseY);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        this.address.setFocused(this.overAddress(mouseX, mouseY));
        if (this.address.isFocused()) {
            this.address.setCursorPositionEnd();
            return;
        }
        super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void keyTyped(char typed, int keyCode) throws IOException {
        if (!this.address.isFocused()) {
            super.keyTyped(typed, keyCode);
            return;
        }
        if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER
            || keyCode == Keyboard.KEY_ESCAPE) {
            this.address.setFocused(false);
            return;
        }
        this.address.textboxKeyTyped(typed, keyCode);
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        PromptNetwork.sendToServer(new PackagePortConfigurationPacket(this.menu.port.getPos(),
            this.address.getText(), this.sendAndReceive.green));
        super.onGuiClosed();
    }
}
