/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */


package zone.rong.prompt.client;

import java.io.IOException;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import zone.rong.prompt.content.logistics.box.PackageStyles;
import zone.rong.prompt.content.logistics.filter.FilterItem;
import zone.rong.prompt.content.logistics.filter.FilterScreenPacket;
import zone.rong.prompt.content.logistics.filter.PackageFilterContainer;
import zone.rong.prompt.foundation.gui.AllGuiTextures;

/** The package filter, with its one address. */
@SideOnly(Side.CLIENT)
public class PackageFilterScreen extends AbstractFilterScreen<PackageFilterContainer> {

    private AddressEditBox addressBox;

    public PackageFilterScreen(PackageFilterContainer menu) {
        super(menu, AllGuiTextures.PACKAGE_FILTER);
    }

    @Override
    public void initGui() {
        this.setWindowOffset(-11, 7);
        super.initGui();
        Keyboard.enableRepeatEvents(true);
        this.addressBox =
            new AddressEditBox(this.guiLeft + 44, this.guiTop + 28, 129, 9, null);
        this.addressBox.setText(FilterItem.getAddress(this.menu.filter()));
        this.addressBox.setGuiResponder(new AddressResponder());
        this.addressBox.setFocused(true);
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
        Keyboard.enableRepeatEvents(false);
    }

    private void addressEdited(String address) {
        NBTTagCompound data = new NBTTagCompound();
        data.setString("Address", address);
        this.send(FilterScreenPacket.Option.UPDATE_ADDRESS, data);
    }

    @Override
    protected void contentsCleared() {
        this.addressBox.setText("");
    }

    @Override
    protected int titleColor() {
        return 0x3D3C48;
    }

    @Override
    protected void renderForeground(int mouseX, int mouseY, float partialTicks) {
        super.renderForeground(mouseX, mouseY, partialTicks);
        RenderHelper.enableGUIStandardItemLighting();
        this.itemRender.renderItemAndEffectIntoGUI(PackageStyles.getDefaultBox(),
            this.guiLeft + 16, this.guiTop + 23);
        RenderHelper.disableStandardItemLighting();
        this.addressBox.draw(mouseX, mouseY, this.width, this.height);
    }

    @Override
    protected void keyTyped(char character, int key) throws IOException {
        if (!this.addressBox.type(character, key)) {
            super.keyTyped(character, key);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (!this.addressBox.click(mouseX, mouseY, button)) {
            super.mouseClicked(mouseX, mouseY, button);
        }
    }

    @Override
    protected boolean mouseScrolled(int mouseX, int mouseY, int wheel) {
        return this.addressBox.scrollSuggestions(wheel)
            || super.mouseScrolled(mouseX, mouseY, wheel);
    }

    private final class AddressResponder implements net.minecraft.client.gui.GuiPageButtonList.GuiResponder {

        @Override
        public void setEntryValue(int id, boolean value) {}

        @Override
        public void setEntryValue(int id, float value) {}

        @Override
        public void setEntryValue(int id, String value) {
            PackageFilterScreen.this.addressEdited(value);
        }
    }
}
