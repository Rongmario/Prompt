/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.logistics.stockTicker.StockKeeperCategoryContainer;
import zone.rong.prompt.content.logistics.stockTicker.StockKeeperCategoryPacket;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.gui.AllIcons;
import zone.rong.prompt.foundation.gui.menu.AbstractSimiContainerScreen;
import zone.rong.prompt.foundation.gui.widget.IconButton;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/** The list of a ticker's categories, and the editor for one of them. */
@SideOnly(Side.CLIENT)
public class StockKeeperCategoryScreen
    extends AbstractSimiContainerScreen<StockKeeperCategoryContainer> {

    private static final int SLICES = 4;

    private static final int CARD = 20;

    private static final int INK = 0x3D3C48;

    private static final int NEW = -1;

    private IconButton confirm;

    private IconButton editorConfirm;

    private GuiTextField name;

    private boolean editing;

    /** Set until the name field has taken the name of the filter it is editing. */
    private boolean nameFromFilter;

    private int scroll;

    public StockKeeperCategoryScreen(StockKeeperCategoryContainer menu) {
        super(menu);
    }

    @Override
    public void initGui() {
        this.setWindowSize(AllGuiTextures.STOCK_KEEPER_CATEGORY.getWidth(),
            AllGuiTextures.STOCK_KEEPER_CATEGORY.getHeight() * SLICES
                + AllGuiTextures.STOCK_KEEPER_CATEGORY_HEADER.getHeight()
                + AllGuiTextures.STOCK_KEEPER_CATEGORY_FOOTER.getHeight());
        super.initGui();
        Keyboard.enableRepeatEvents(true);
        this.confirm = new IconButton(this.guiLeft + this.xSize - 25,
            this.guiTop + this.ySize - 25, AllIcons.I_CONFIRM);
        this.confirm.withCallback(() -> this.mc.player.closeScreen());
        this.editorConfirm =
            new IconButton(this.guiLeft + 167, this.guiTop + 59, AllIcons.I_CONFIRM);
        this.editorConfirm.withCallback(this::finish);
        this.buttonList.add(this.confirm);
        this.buttonList.add(this.editorConfirm);
        String typed = this.name == null ? "" : this.name.getText();
        this.name = new GuiTextField(0, this.fontRenderer, this.guiLeft + 47, this.guiTop + 28,
            124, 10);
        this.name.setEnableBackgroundDrawing(false);
        this.name.setMaxStringLength(28);
        this.name.setTextColor(0xEEEEEE);
        this.name.setText(typed);
        this.show(this.editing);
    }

    private void show(boolean editor) {
        this.editing = editor;
        this.menu.slotsActive = editor;
        this.confirm.visible = !editor;
        this.editorConfirm.visible = editor;
    }

    private void send(StockKeeperCategoryPacket.Action action, int index, int target,
                      String text) {
        PromptNetwork.sendToServer(new StockKeeperCategoryPacket(this.menu.ticker.getPos(),
            action, index, target, text));
    }

    private void edit(int index) {
        List<ItemStack> categories = this.menu.ticker.getCategories();
        this.name.setText(index == NEW || categories.get(index).isEmpty()
            ? text("gui.stock_ticker.new_category") : categories.get(index).getDisplayName());
        this.name.setFocused(false);
        this.nameFromFilter = index == NEW;
        this.send(StockKeeperCategoryPacket.Action.EDIT, index, 0, "");
        this.show(true);
    }

    private void finish() {
        String typed = this.name.getText();
        // The placeholder is no name, and leaves the filter its own.
        this.send(StockKeeperCategoryPacket.Action.FINISH, 0, 0,
            typed.equals(text("gui.stock_ticker.new_category")) ? "" : typed);
        this.show(false);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        this.name.updateCursorCounter();
        ItemStack filter = this.menu.slot.getStackInSlot(0);
        if (this.editing && this.nameFromFilter && filter.hasDisplayName()) {
            this.name.setText(filter.getDisplayName());
            this.nameFromFilter = false;
        }
    }

    private int maxScroll() {
        return Math.max(0, this.menu.ticker.getCategories().size() * CARD + 24
            + 40 - 3 - AllGuiTextures.STOCK_KEEPER_CATEGORY.getHeight() * SLICES);
    }

    @Override
    protected boolean mouseScrolled(int mouseX, int mouseY, int wheel) {
        if (!this.editing) {
            this.scroll = MathHelper.clamp(this.scroll - wheel * 12, 0, this.maxScroll());
        }
        return true;
    }

    private static String text(String key) {
        return PromptLang.translateDirect(key).getFormattedText();
    }

    private void drawTitle(String title, int y) {
        int center = this.guiLeft + AllGuiTextures.STOCK_KEEPER_CATEGORY.getWidth() / 2;
        this.fontRenderer.drawString(title, center - this.fontRenderer.getStringWidth(title) / 2,
            y, INK);
        GlStateManager.color(1, 1, 1, 1);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.color(1, 1, 1, 1);
        int x = this.guiLeft;
        int y = this.guiTop;
        AllGuiTextures.STOCK_KEEPER_CATEGORY_HEADER.render(x, y);
        y += AllGuiTextures.STOCK_KEEPER_CATEGORY_HEADER.getHeight();
        for (int slice = 0; slice < SLICES; slice++) {
            AllGuiTextures.STOCK_KEEPER_CATEGORY.render(x, y);
            y += AllGuiTextures.STOCK_KEEPER_CATEGORY.getHeight();
        }
        AllGuiTextures.STOCK_KEEPER_CATEGORY_FOOTER.render(x, y);
        AllGuiTextures.STOCK_KEEPER_CATEGORY_SAYS.render(x + this.xSize - 6, y + 7);

        GlStateManager.pushMatrix();
        GlStateManager.translate(x + AllGuiTextures.STOCK_KEEPER_CATEGORY.getWidth() + 12,
            this.guiTop + this.ySize - 39, 0);
        GlStateManager.scale(3, 3, 3);
        RenderHelper.enableGUIStandardItemLighting();
        this.itemRender.renderItemAndEffectIntoGUI(
            new ItemStack(AllBlocks.STOCK_TICKER.asItem()), 0, 0);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
        GlStateManager.color(1, 1, 1, 1);

        this.drawTitle(AllBlocks.STOCK_TICKER.get().getLocalizedName(), this.guiTop + 4);
        if (!this.editing) {
            this.drawCards();
            return;
        }
        this.drawGradientRect(0, 0, this.width, this.height, 0xC0101010, 0xD0101010);
        GlStateManager.color(1, 1, 1, 1);
        y = this.guiTop - 5;
        AllGuiTextures.STOCK_KEEPER_CATEGORY_HEADER.render(x, y);
        y += AllGuiTextures.STOCK_KEEPER_CATEGORY_HEADER.getHeight();
        AllGuiTextures.STOCK_KEEPER_CATEGORY_EDIT.render(x, y);
        y += AllGuiTextures.STOCK_KEEPER_CATEGORY_EDIT.getHeight();
        AllGuiTextures.STOCK_KEEPER_CATEGORY_FOOTER.render(x, y);
        this.renderPlayerInventory(x + 10, this.guiTop + 88);
        this.drawTitle(text("gui.stock_ticker.category_editor"), this.guiTop - 1);
        this.name.drawTextBox();
        GlStateManager.color(1, 1, 1, 1);
    }

    private void drawCards() {
        List<ItemStack> categories = this.menu.ticker.getCategories();
        this.scroll = Math.min(this.scroll, this.maxScroll());
        int scale = new ScaledResolution(this.mc).getScaleFactor();
        int bottom = this.guiTop + 19 + AllGuiTextures.STOCK_KEEPER_CATEGORY.getHeight() * SLICES;
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor((this.guiLeft + 3) * scale, this.mc.displayHeight - bottom * scale,
            184 * scale, (bottom - this.guiTop - 16) * scale);
        int x = this.guiLeft + 7;
        int y = this.guiTop + 25 - this.scroll;
        for (int index = 0; index < categories.size(); index++, y += CARD) {
            GlStateManager.color(1, 1, 1, 1);
            AllGuiTextures.STOCK_KEEPER_CATEGORY_ENTRY.render(x, y);
            if (index > 0) {
                AllGuiTextures.STOCK_KEEPER_CATEGORY_UP.render(x + 172, y + 2);
            }
            if (index < categories.size() - 1) {
                AllGuiTextures.STOCK_KEEPER_CATEGORY_DOWN.render(x + 172, y + 11);
            }
            ItemStack filter = categories.get(index);
            RenderHelper.enableGUIStandardItemLighting();
            this.itemRender.renderItemAndEffectIntoGUI(filter, x + 14, y + 1);
            RenderHelper.disableStandardItemLighting();
            String label = filter.isEmpty()
                ? text("gui.stock_ticker.empty_category_name_placeholder")
                : filter.getDisplayName();
            if (label.length() > 20) {
                label = label.substring(0, 20).trim() + "...";
            }
            this.fontRenderer.drawString(label, x + 35, y + 5, 0x656565);
        }
        GlStateManager.color(1, 1, 1, 1);
        AllGuiTextures.STOCK_KEEPER_CATEGORY_NEW.render(x, y);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    /** What the pointer is over in the list: a category, or the button for a new one. */
    private record Hit(int index, Part part) {}

    private enum Part {
        NAME, DELETE, UP, DOWN, NEW
    }

    private Hit hit(int mouseX, int mouseY) {
        int x = mouseX - this.guiLeft - 7;
        int top = mouseY - this.guiTop;
        if (this.editing || x < 0 || x >= 184 || top < 16
            || top >= 19 + AllGuiTextures.STOCK_KEEPER_CATEGORY.getHeight() * SLICES) {
            return null;
        }
        int y = top - 25 + this.scroll;
        if (y < 0) {
            return null;
        }
        int index = y / CARD;
        int within = y % CARD;
        int size = this.menu.ticker.getCategories().size();
        if (index == size) {
            return x < 27 && within < 18 ? new Hit(NEW, Part.NEW) : null;
        }
        if (index > size) {
            return null;
        }
        if (x >= 170) {
            if (within < 10) {
                return index > 0 ? new Hit(index, Part.UP) : null;
            }
            return index < size - 1 ? new Hit(index, Part.DOWN) : null;
        }
        return new Hit(index, x >= 154 ? Part.DELETE : Part.NAME);
    }

    @Override
    protected void renderForeground(int mouseX, int mouseY, float partialTicks) {
        super.renderForeground(mouseX, mouseY, partialTicks);
        List<String> lines = new ArrayList<>();
        Hit hit = this.hit(mouseX, mouseY);
        if (hit != null) {
            switch (hit.part) {
                case NAME -> {
                    lines.add(this.menu.ticker.getCategories().get(hit.index).getDisplayName());
                    lines.add(TextFormatting.DARK_GRAY + text("gui.schedule.lmb_edit"));
                }
                case DELETE -> lines.add(text("gui.stock_ticker.delete_category"));
                case UP -> {
                    lines.add(text("gui.schedule.move_up"));
                    lines.add(TextFormatting.DARK_GRAY + text("gui.stock_ticker.shift_moves_top"));
                }
                case DOWN -> {
                    lines.add(text("gui.schedule.move_down"));
                    lines.add(
                        TextFormatting.DARK_GRAY + text("gui.stock_ticker.shift_moves_bottom"));
                }
                case NEW -> lines.add(text("gui.stock_ticker.new_category"));
            }
        } else if (this.editing && this.getSlotUnderMouse() == this.menu.inventorySlots.get(0)
            && this.menu.slot.getStackInSlot(0).isEmpty()) {
            lines.add(text("gui.stock_ticker.category_filter"));
            lines.add(TextFormatting.GRAY + text("gui.stock_ticker.category_filter_tip"));
            lines.add(TextFormatting.GRAY + text("gui.stock_ticker.category_filter_tip_1"));
        }
        if (!lines.isEmpty()) {
            this.drawHoveringText(lines, mouseX, mouseY);
        }
    }

    private boolean overName(int mouseX, int mouseY) {
        return mouseX >= this.name.x && mouseX < this.name.x + this.name.width
            && mouseY >= this.name.y - 2 && mouseY < this.name.y + this.name.height;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (this.editing) {
            this.name.setFocused(this.overName(mouseX, mouseY));
            if (this.name.isFocused()) {
                this.name.setCursorPositionEnd();
                this.name.setSelectionPos(0);
                return;
            }
            super.mouseClicked(mouseX, mouseY, button);
            return;
        }
        Hit hit = button == 0 ? this.hit(mouseX, mouseY) : null;
        if (hit == null) {
            super.mouseClicked(mouseX, mouseY, button);
            return;
        }
        int size = this.menu.ticker.getCategories().size();
        switch (hit.part) {
            case NAME, NEW -> this.edit(hit.index);
            case DELETE -> this.send(StockKeeperCategoryPacket.Action.DELETE, hit.index, 0, "");
            case UP -> this.send(StockKeeperCategoryPacket.Action.MOVE, hit.index,
                isShiftKeyDown() ? 0 : hit.index - 1, "");
            case DOWN -> this.send(StockKeeperCategoryPacket.Action.MOVE, hit.index,
                isShiftKeyDown() ? size - 1 : hit.index + 1, "");
        }
        this.mc.getSoundHandler().playSound(
            PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1));
    }

    @Override
    protected void keyTyped(char typed, int keyCode) throws IOException {
        if (!this.editing) {
            super.keyTyped(typed, keyCode);
            return;
        }
        boolean enter = keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER;
        boolean close = !this.name.isFocused()
            && keyCode == this.mc.gameSettings.keyBindInventory.getKeyCode();
        if (enter || close || keyCode == Keyboard.KEY_ESCAPE) {
            this.finish();
            return;
        }
        if (this.name.textboxKeyTyped(typed, keyCode)) {
            this.nameFromFilter = false;
            return;
        }
        super.keyTyped(typed, keyCode);
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        super.onGuiClosed();
    }
}
