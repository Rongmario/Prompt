/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */


package zone.rong.prompt.client;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.client.config.GuiUtils;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.equipment.clipboard.ClipboardBlockEntity;
import zone.rong.prompt.content.equipment.clipboard.ClipboardEntry;
import zone.rong.prompt.foundation.utility.PromptLang;

/**
 * An address field that completes from lines starting with '#' on clipboards, whether carried or
 * standing nearby.
 */
@SideOnly(Side.CLIENT)
public class AddressEditBox extends GuiTextField {

    private static final int NEARBY = 32;

    private static final int ROW = 12;

    private static final int ROWS = 5;

    private final List<String> options;

    private int selected;

    private int scroll;

    private boolean upward;

    public AddressEditBox(int x, int y, int width, int height, @Nullable String localAddress) {
        super(0, Minecraft.getMinecraft().fontRenderer, x, y, width, height);
        this.options = collect(localAddress);
        this.setEnableBackgroundDrawing(false);
        this.setMaxStringLength(25);
        this.setTextColor(0xFFFFFF);
    }

    /** Lists suggestions above the field, for one at the bottom of a window. */
    public AddressEditBox openUpward() {
        this.upward = true;
        return this;
    }

    private int suggestionsTop(int size) {
        return this.upward ? this.y - 2 - Math.min(ROWS, size - this.scroll) * ROW
            : this.y + this.height + 2;
    }

    private static List<String> collect(@Nullable String localAddress) {
        Set<String> found = new LinkedHashSet<>();
        if (localAddress != null && !localAddress.isEmpty()) {
            found.add(localAddress);
        }
        Minecraft mc = Minecraft.getMinecraft();
        for (ItemStack stack : mc.player.inventory.mainInventory) {
            if (stack.getItem() == AllBlocks.CLIPBOARD.asItem()) {
                append(found, ClipboardEntry.readPages(stack));
            }
        }
        for (TileEntity blockEntity : mc.world.loadedTileEntityList) {
            if (blockEntity instanceof ClipboardBlockEntity clipboard
                && clipboard.getPos().distanceSq(mc.player.getPosition()) <= NEARBY * NEARBY) {
                append(found, ClipboardEntry.readPages(clipboard.getData()));
            }
        }
        return new ArrayList<>(found);
    }

    private static void append(Set<String> found, List<List<ClipboardEntry>> pages) {
        for (List<ClipboardEntry> page : pages) {
            for (ClipboardEntry entry : page) {
                if (!entry.checked && entry.text.startsWith("#")
                    && !entry.text.substring(1).trim().isEmpty()) {
                    found.add(entry.text.substring(1).trim());
                }
            }
        }
    }

    private List<String> matches() {
        if (!this.isFocused()) {
            return List.of();
        }
        String typed = this.getText().toLowerCase();
        return this.options.stream()
            .filter(option -> option.toLowerCase().startsWith(typed) && !option.equalsIgnoreCase(typed))
            .toList();
    }

    /** @return whether the key was taken, so the screen should not act on it */
    public boolean type(char character, int key) {
        if (!this.isFocused()) {
            return false;
        }
        List<String> matches = this.matches();
        if (!matches.isEmpty() && (key == Keyboard.KEY_UP || key == Keyboard.KEY_DOWN)) {
            this.selected = Math.floorMod(
                this.selected + (key == Keyboard.KEY_UP ? -1 : 1), matches.size());
            this.scroll = Math.max(Math.min(this.scroll, this.selected), this.selected - ROWS + 1);
            return true;
        }
        if (!matches.isEmpty() && key == Keyboard.KEY_TAB) {
            this.accept(matches.get(Math.min(this.selected, matches.size() - 1)));
            return true;
        }
        if (key == Keyboard.KEY_RETURN) {
            this.setFocused(false);
            return true;
        }
        if (key == Keyboard.KEY_ESCAPE) {
            return false;
        }
        if (this.textboxKeyTyped(character, key)) {
            this.selected = 0;
            this.scroll = 0;
        }
        return true;
    }

    private void accept(String address) {
        this.setText(address);
        this.setResponderValue();
        this.selected = 0;
        this.scroll = 0;
    }

    private void setResponderValue() {
        // setText does not notify, writing nothing does
        this.setCursorPositionEnd();
        this.writeText("");
    }

    /** @return whether the click was on the field or its suggestions */
    public boolean click(int mouseX, int mouseY, int button) {
        List<String> matches = this.matches();
        int row = this.rowAt(mouseX, mouseY, matches.size());
        if (row != -1) {
            this.accept(matches.get(row));
            return true;
        }
        boolean over = mouseX >= this.x && mouseX < this.x + this.width && mouseY >= this.y
            && mouseY < this.y + this.height;
        if (over && button == 1) {
            this.accept("");
        }
        this.setFocused(over);
        return over;
    }

    public boolean scrollSuggestions(int wheel) {
        int size = this.matches().size();
        if (size <= ROWS) {
            return false;
        }
        this.scroll = Math.max(0, Math.min(size - ROWS, this.scroll - wheel));
        return true;
    }

    private int rowAt(int mouseX, int mouseY, int size) {
        int top = this.suggestionsTop(size);
        if (mouseX < this.x || mouseX >= this.x + this.width || mouseY < top) {
            return -1;
        }
        int row = (mouseY - top) / ROW;
        return row < Math.min(ROWS, size - this.scroll) ? row + this.scroll : -1;
    }

    /** Draws the field, its suggestions or the clipboard hint. Call after the rest of the screen. */
    public void draw(int mouseX, int mouseY, int screenWidth, int screenHeight) {
        this.drawTextBox();
        Minecraft mc = Minecraft.getMinecraft();
        List<String> matches = this.matches();
        if (!matches.isEmpty()) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(0, 0, 500);
            int top = this.suggestionsTop(matches.size());
            for (int row = 0; row < Math.min(ROWS, matches.size() - this.scroll); row++) {
                int index = row + this.scroll;
                Gui.drawRect(this.x, top + row * ROW, this.x + this.width, top + (row + 1) * ROW,
                    0xF0000000);
                mc.fontRenderer.drawStringWithShadow(matches.get(index), this.x + 2,
                    top + row * ROW + 2, index == this.selected ? 0xFFFF00 : 0xAAAAAA);
            }
            GlStateManager.popMatrix();
            return;
        }
        int itemX = this.x + this.width + 4;
        int itemY = this.y - 4;
        RenderHelper.enableGUIStandardItemLighting();
        mc.getRenderItem().renderItemAndEffectIntoGUI(new ItemStack(AllBlocks.CLIPBOARD.asItem()),
            itemX, itemY);
        RenderHelper.disableStandardItemLighting();
        if (mouseX >= itemX && mouseX < itemX + 16 && mouseY >= itemY && mouseY < itemY + 16) {
            List<String> tip = new ArrayList<>();
            tip.add(TextFormatting.GOLD
                + PromptLang.translateDirect("gui.address_box.clipboard_tip").getFormattedText());
            for (int line = 1; line <= 4; line++) {
                tip.add((line == 4 ? TextFormatting.DARK_GRAY : TextFormatting.GRAY)
                    + PromptLang.translateDirect("gui.address_box.clipboard_tip_" + line)
                        .getFormattedText());
            }
            GuiUtils.drawHoveringText(tip, mouseX, mouseY, screenWidth, screenHeight, -1,
                mc.fontRenderer);
            GlStateManager.disableLighting();
        }
    }
}
