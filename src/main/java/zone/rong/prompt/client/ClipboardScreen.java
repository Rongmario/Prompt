/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatAllowedCharacters;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.equipment.clipboard.ClipboardBlockEntity;
import zone.rong.prompt.content.equipment.clipboard.ClipboardEditPacket;
import zone.rong.prompt.content.equipment.clipboard.ClipboardEntry;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * The clipboard's page of ticked and unticked lines. Typing edits the line that was clicked, and
 * everything is sent once on close.
 */
@SideOnly(Side.CLIENT)
public class ClipboardScreen extends GuiScreen {

    private static final ResourceLocation TEXTURE =
        new ResourceLocation(Prompt.ID, "textures/gui/clipboard.png");

    private static final int WINDOW = 256;

    /** Where the first line sits inside the texture. */
    private static final int LIST_X = 45;

    private static final int LIST_Y = 50;

    private static final int LINE_HEIGHT = 12;

    private static final int TEXT_WIDTH = 150;

    private final int hotbarSlot;

    @Nullable
    private final BlockPos pos;

    private List<List<ClipboardEntry>> pages;

    private List<ClipboardEntry> entries;

    private int currentPage;

    private int editing = -1;

    private int guiLeft;

    private int guiTop;

    public ClipboardScreen(int hotbarSlot, @Nullable BlockPos pos) {
        this.hotbarSlot = hotbarSlot;
        this.pos = pos;
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        this.guiLeft = (this.width - WINDOW) / 2;
        this.guiTop = (this.height - WINDOW) / 2;

        if (this.pages == null) {
            this.pages = ClipboardEntry.readPages(this.source());
            if (this.pages.isEmpty()) {
                this.pages.add(new ArrayList<>());
            }
            this.entries = this.pages.get(0);
            if (this.entries.isEmpty()) {
                this.entries.add(new ClipboardEntry(false, ""));
                this.editing = 0;
            }
        }
    }

    /** What the window opens on, be it the held item or the board on the wall. */
    private NBTTagCompound source() {
        if (this.pos != null) {
            return this.mc.world.getTileEntity(this.pos) instanceof ClipboardBlockEntity board
                ? board.getData() : new NBTTagCompound();
        }
        ItemStack held = this.mc.player.inventory.getStackInSlot(this.hotbarSlot);
        return held.hasTagCompound() ? held.getTagCompound() : new NBTTagCompound();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        this.send();
    }

    private void send() {
        this.pages.removeIf(page -> page.stream().allMatch(entry -> entry.text.trim().isEmpty()));
        NBTTagCompound data = new NBTTagCompound();
        ClipboardEntry.writePages(data, this.pages);
        PromptNetwork.sendToServer(new ClipboardEditPacket(this.hotbarSlot, this.pos, data));
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(TEXTURE);
        this.drawTexturedModalRect(this.guiLeft, this.guiTop, 0, 0, WINDOW, WINDOW);

        this.drawString(this.fontRenderer, (this.currentPage + 1) + "/" + this.pages.size(),
            this.guiLeft + 150, this.guiTop + 9, 0x43FFFFFF);

        int y = this.guiTop + LIST_Y;
        for (int index = 0; index < this.entries.size(); index++) {
            ClipboardEntry entry = this.entries.get(index);
            int x = this.guiLeft + LIST_X;

            this.drawString(this.fontRenderer, "□", x, y + 1,
                entry.checked ? 0x668D7F6B : 0xFF8D7F6B);
            if (entry.checked) {
                this.drawString(this.fontRenderer, "✔", x, y, 0x31B25D);
            }

            int iconOffset = 0;
            if (!entry.icon.isEmpty()) {
                RenderHelper.enableGUIStandardItemLighting();
                this.itemRender.renderItemAndEffectIntoGUI(entry.icon, x + 9, y - 1);
                RenderHelper.disableStandardItemLighting();
                GlStateManager.disableLighting();
                iconOffset = 16;
            }

            String text = this.fontRenderer.trimStringToWidth(entry.text, TEXT_WIDTH - iconOffset);
            if (index == this.editing) {
                text = text + ((System.currentTimeMillis() / 400L) % 2L == 0L ? "_" : "");
            }
            this.drawString(this.fontRenderer, text, x + 13 + iconOffset, y,
                entry.checked ? 0x31B25D : 0x311A00);
            y += LINE_HEIGHT;
        }

        this.drawString(this.fontRenderer, "<", this.guiLeft + 45, this.guiTop + 205, 0xFF8D7F6B);
        this.drawString(this.fontRenderer, ">", this.guiLeft + 195, this.guiTop + 205, 0xFF8D7F6B);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        int x = mouseX - this.guiLeft;
        int y = mouseY - this.guiTop;

        if (y >= 203 && y <= 215) {
            if (x >= 43 && x <= 55) {
                this.turnPage(-1);
                return;
            }
            if (x >= 193 && x <= 205) {
                this.turnPage(1);
                return;
            }
        }

        int line = (y - LIST_Y) / LINE_HEIGHT;
        if (y < LIST_Y || line >= this.entries.size() || x < LIST_X || x > LIST_X + TEXT_WIDTH + 20) {
            return;
        }
        if (x < LIST_X + 9) {
            this.entries.get(line).checked = !this.entries.get(line).checked;
            return;
        }
        this.editing = line;
    }

    private void turnPage(int by) {
        int target = this.currentPage + by;
        if (target < 0) {
            return;
        }
        if (target >= this.pages.size()) {
            if (this.entries.stream().allMatch(entry -> entry.text.trim().isEmpty())) {
                return;
            }
            this.pages.add(new ArrayList<>());
        }
        this.currentPage = target;
        this.entries = this.pages.get(target);
        if (this.entries.isEmpty()) {
            this.entries.add(new ClipboardEntry(false, ""));
        }
        this.editing = -1;
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            this.mc.displayGuiScreen(null);
            return;
        }
        if (this.editing < 0 || this.editing >= this.entries.size()) {
            super.keyTyped(typedChar, keyCode);
            return;
        }

        ClipboardEntry entry = this.entries.get(this.editing);
        switch (keyCode) {
            case Keyboard.KEY_RETURN, Keyboard.KEY_NUMPADENTER -> {
                this.entries.add(this.editing + 1, new ClipboardEntry(false, ""));
                this.editing++;
            }
            case Keyboard.KEY_BACK -> {
                if (!entry.text.isEmpty()) {
                    entry.text = entry.text.substring(0, entry.text.length() - 1);
                } else if (this.entries.size() > 1) {
                    this.entries.remove(this.editing);
                    this.editing = Math.max(0, this.editing - 1);
                }
            }
            case Keyboard.KEY_UP -> this.editing = Math.max(0, this.editing - 1);
            case Keyboard.KEY_DOWN -> this.editing =
                Math.min(this.entries.size() - 1, this.editing + 1);
            default -> {
                // A page holds what fits on it, so lines stop where the list reaches the bottom.
                if (ChatAllowedCharacters.isAllowedCharacter(typedChar)
                    && this.fontRenderer.getStringWidth(entry.text + typedChar) < TEXT_WIDTH) {
                    entry.text += typedChar;
                }
            }
        }
    }
}
