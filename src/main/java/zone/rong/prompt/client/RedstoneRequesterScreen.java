/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.awt.Rectangle;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.logistics.redstoneRequester.RedstoneRequesterBlockEntity;
import zone.rong.prompt.content.logistics.redstoneRequester.RedstoneRequesterConfigurationPacket;
import zone.rong.prompt.content.logistics.redstoneRequester.RedstoneRequesterContainer;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.gui.AllIcons;
import zone.rong.prompt.foundation.gui.menu.AbstractSimiContainerScreen;
import zone.rong.prompt.foundation.gui.widget.IconButton;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/** The requester's order, its amounts, address and whether part of an order will do. */
@SideOnly(Side.CLIENT)
public class RedstoneRequesterScreen
    extends AbstractSimiContainerScreen<RedstoneRequesterContainer> {

    private final RedstoneRequesterBlockEntity requester;

    private final int[] amounts = new int[RedstoneRequesterBlockEntity.ORDER_SIZE];

    private boolean allowPartial;

    private AddressEditBox address;

    public RedstoneRequesterScreen(RedstoneRequesterContainer menu) {
        super(menu);
        this.requester = menu.requester;
        this.allowPartial = this.requester.allowPartialRequests;
        for (int slot = 0; slot < this.amounts.length; slot++) {
            this.amounts[slot] = this.requester.getAmount(slot);
        }
    }

    @Override
    public void initGui() {
        int width = AllGuiTextures.REDSTONE_REQUESTER.getWidth();
        int height = AllGuiTextures.REDSTONE_REQUESTER.getHeight();
        this.setWindowSize(width, height + AllGuiTextures.PLAYER_INVENTORY.getHeight());
        super.initGui();
        Keyboard.enableRepeatEvents(true);

        String typed = this.address == null ? this.requester.getAddress() : this.address.getText();
        this.address =
            new AddressEditBox(this.guiLeft + 55, this.guiTop + 68, 110, 10, null);
        this.address.setTextColor(0x555555);
        this.address.setText(typed);

        int y = this.guiTop + height - 25;
        IconButton confirm = new IconButton(this.guiLeft + width - 30, y, AllIcons.I_CONFIRM);
        confirm.withCallback(() -> this.mc.player.closeScreen());
        IconButton partial =
            new IconButton(this.guiLeft + 12, y, AllIcons.I_PARTIAL_REQUESTS);
        IconButton full = new IconButton(this.guiLeft + 30, y, AllIcons.I_FULL_REQUESTS);
        partial.green = this.allowPartial;
        full.green = !this.allowPartial;
        partial.setToolTip(PromptLang.translateDirect("gui.redstone_requester.allow_partial"));
        full.setToolTip(PromptLang.translateDirect("gui.redstone_requester.dont_allow_partial"));
        partial.withCallback(() -> {
            this.allowPartial = true;
            partial.green = true;
            full.green = false;
        });
        full.withCallback(() -> {
            this.allowPartial = false;
            partial.green = false;
            full.green = true;
        });
        this.buttonList.add(confirm);
        this.buttonList.add(partial);
        this.buttonList.add(full);
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
        Keyboard.enableRepeatEvents(false);
        List<Integer> sent = new ArrayList<>();
        for (int amount : this.amounts) {
            sent.add(amount);
        }
        PromptNetwork.sendToServer(new RedstoneRequesterConfigurationPacket(
            this.requester.getPos(), this.address.getText(), this.allowPartial, sent));
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        this.address.updateCursorCounter();
        for (int slot = 0; slot < this.amounts.length; slot++) {
            if (!this.menu.getSlot(slot).getHasStack()) {
                this.amounts[slot] = 1;
            }
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.color(1, 1, 1, 1);
        AllGuiTextures.REDSTONE_REQUESTER.render(this.guiLeft + 3, this.guiTop);
        this.renderPlayerInventory(this.guiLeft - 3, this.guiTop + 124);
        ItemStack icon = new ItemStack(AllBlocks.REDSTONE_REQUESTER.asItem());
        String title = icon.getDisplayName();
        this.fontRenderer.drawString(title,
            this.guiLeft + 117 - this.fontRenderer.getStringWidth(title) / 2, this.guiTop + 4,
            0x3D3C48);
        GlStateManager.pushMatrix();
        GlStateManager.translate(this.guiLeft + 245, this.guiTop + 80, 0);
        GlStateManager.scale(3, 3, 3);
        RenderHelper.enableGUIStandardItemLighting();
        this.itemRender.renderItemAndEffectIntoGUI(icon, 0, 0);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
    }

    @Override
    protected void renderForeground(int mouseX, int mouseY, float partialTicks) {
        for (int slot = 0; slot < this.amounts.length; slot++) {
            Slot ghost = this.menu.getSlot(slot);
            if (ghost.getHasStack()) {
                this.itemRender.renderItemOverlayIntoGUI(this.fontRenderer, ghost.getStack(),
                    this.guiLeft + ghost.xPos, this.guiTop + ghost.yPos,
                    Integer.toString(this.amounts[slot]));
            }
        }
        GlStateManager.disableDepth();
        this.address.draw(mouseX, mouseY, this.width, this.height);
        GlStateManager.enableDepth();
        super.renderForeground(mouseX, mouseY, partialTicks);
    }

    /** A ghost slot's tooltip says what will be asked for and how to change the amount. */
    @Override
    protected void renderToolTip(ItemStack stack, int mouseX, int mouseY) {
        Slot slot = this.getSlotUnderMouse();
        if (slot == null || slot.slotNumber >= this.amounts.length) {
            super.renderToolTip(stack, mouseX, mouseY);
            return;
        }
        this.drawHoveringText(List.of(
            TextFormatting.GOLD + PromptLang.translateDirect("gui.factory_panel.send_item",
                stack.getDisplayName() + " x" + this.amounts[slot.slotNumber]).getFormattedText(),
            TextFormatting.DARK_GRAY + PromptLang.translateDirect(
                "gui.factory_panel.scroll_to_change_amount").getFormattedText(),
            TextFormatting.DARK_GRAY + PromptLang.translateDirect(
                "gui.scrollInput.shiftScrollsFaster").getFormattedText()), mouseX, mouseY);
    }

    @Override
    protected boolean mouseScrolled(int mouseX, int mouseY, int wheel) {
        if (this.address.scrollSuggestions(wheel)) {
            return true;
        }
        Slot slot = this.getSlotUnderMouse();
        if (slot != null && slot.slotNumber < this.amounts.length) {
            if (slot.getHasStack()) {
                this.amounts[slot.slotNumber] = MathHelper.clamp(
                    this.amounts[slot.slotNumber] + wheel * (isShiftKeyDown() ? 10 : 1), 1,
                    RedstoneRequesterBlockEntity.MAX_AMOUNT);
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, wheel);
    }

    @Override
    protected void keyTyped(char character, int key) throws IOException {
        if (!this.address.type(character, key)) {
            super.keyTyped(character, key);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (!this.address.click(mouseX, mouseY, button)) {
            super.mouseClicked(mouseX, mouseY, button);
        }
    }

    @Override
    public List<Rectangle> getExtraAreas() {
        return List.of(new Rectangle(this.guiLeft + 245, this.guiTop + 80, 48, 48));
    }
}
