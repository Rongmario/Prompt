/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatAllowedCharacters;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.content.equipment.clipboard.ClipboardBlockEntity;
import zone.rong.prompt.content.equipment.clipboard.ClipboardEditPacket;
import zone.rong.prompt.content.equipment.clipboard.ClipboardEntry;
import zone.rong.prompt.foundation.gui.AbstractSimiScreen;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.gui.AllIcons;
import zone.rong.prompt.foundation.gui.widget.IconButton;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * A page of ticked and unticked lines. The clicked line is a small text editor with a cursor and
 * selection, and everything is sent once on close. A line starting with # is drawn as an address.
 */
@SideOnly(Side.CLIENT)
public class ClipboardScreen extends AbstractSimiScreen {

    private static final ResourceLocation BOOK =
        new ResourceLocation("textures/gui/book.png");

    private static final int WINDOW = 256;

    private static final int TEXT_WIDTH = 150;

    /** The height the lines of one page may take. */
    private static final int PAGE_HEIGHT = 185;

    private static final int LINE_HEIGHT = 9;

    private static final int LAST_PAGE = 50;

    private final int hotbarSlot;

    private final @Nullable BlockPos pos;

    private List<List<ClipboardEntry>> pages;

    private List<ClipboardEntry> entries;

    private int currentPage;

    /** The line being typed in, or -1. */
    private int editing = -1;

    private int cursor;

    /** The other end of the selection, equal to the cursor when nothing is selected. */
    private int anchor;

    public ClipboardScreen(int hotbarSlot, @Nullable BlockPos pos) {
        this.hotbarSlot = hotbarSlot;
        this.pos = pos;
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        this.setWindowSize(WINDOW, WINDOW);
        this.setWindowOffset(0, -8);
        super.initGui();

        this.buttonList.clear();
        IconButton clear =
            new IconButton(this.guiLeft + 234, this.guiTop + 153, AllIcons.I_CLEAR_CHECKED);
        clear.setToolTip(PromptLang.translateDirect("gui.clipboard.erase_checked"));
        clear.withCallback(() -> {
            this.editing = -1;
            this.entries.removeIf(entry -> entry.checked);
            if (this.entries.isEmpty()) {
                this.entries.add(new ClipboardEntry(false, ""));
            }
        });
        this.buttonList.add(clear);
        IconButton close =
            new IconButton(this.guiLeft + 234, this.guiTop + 175, AllIcons.I_PRIORITY_VERY_LOW);
        close.setToolTip(PromptLang.translateDirect("station.close"));
        close.withCallback(() -> this.mc.displayGuiScreen(null));
        this.buttonList.add(close);

        if (this.pages == null) {
            NBTTagCompound source = this.source();
            this.pages = ClipboardEntry.readPages(source);
            if (this.pages.isEmpty()) {
                this.pages.add(new ArrayList<>());
            }
            this.currentPage =
                MathHelper.clamp(source.getInteger("Page"), 0, this.pages.size() - 1);
            this.openPage();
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

    /** The lines of the page on show. */
    public List<ClipboardEntry> entries() {
        return this.entries;
    }

    private void openPage() {
        this.entries = this.pages.get(this.currentPage);
        this.editing = -1;
        if (this.entries.isEmpty()) {
            this.entries.add(new ClipboardEntry(false, ""));
            this.edit(0);
        }
    }

    private void edit(int line) {
        this.editing = line;
        this.cursor = this.entries.get(line).text.length();
        this.anchor = this.cursor;
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (this.pos != null && (this.mc.player.getDistanceSqToCenter(this.pos) > 100
            || !(this.mc.world.getTileEntity(this.pos) instanceof ClipboardBlockEntity))) {
            this.mc.displayGuiScreen(null);
        }
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        this.pages.forEach(page -> page.removeIf(entry -> entry.text.trim().isEmpty()));
        this.pages.removeIf(page -> page.isEmpty() && page != this.entries);
        int page = Math.max(0, this.pages.indexOf(this.entries));
        this.pages.removeIf(List::isEmpty);
        NBTTagCompound data = new NBTTagCompound();
        ClipboardEntry.writePages(data, this.pages);
        data.setInteger("Page", page);
        PromptNetwork.sendToServer(new ClipboardEditPacket(this.hotbarSlot, this.pos, data));
    }

    private static boolean isAddress(String text) {
        return text.startsWith("#") && !text.substring(1).trim().isEmpty();
    }

    /** How many characters of an address are its marker, which is not drawn. */
    private static int hidden(String text) {
        if (!isAddress(text)) {
            return 0;
        }
        int hidden = 1;
        while (text.charAt(hidden) == ' ') {
            hidden++;
        }
        return hidden;
    }

    /** The start and end of each drawn line, broken after a space where there is one. */
    private List<int[]> wrap(String text, int width) {
        List<int[]> lines = new ArrayList<>();
        int start = hidden(text);
        while (true) {
            int newline = text.indexOf('\n', start);
            int limit = newline < 0 ? text.length() : newline;
            int end = start + this.fontRenderer
                .trimStringToWidth(text.substring(start, limit), width).length();
            if (end < limit) {
                int space = text.lastIndexOf(' ', end - 1);
                if (space > start) {
                    end = space + 1;
                }
            }
            lines.add(new int[] { start, end });
            if (end == limit) {
                if (newline < 0) {
                    return lines;
                }
                start = newline + 1;
            } else {
                start = end;
            }
        }
    }

    private int textWidth(ClipboardEntry entry) {
        return entry.icon.isEmpty() ? TEXT_WIDTH : TEXT_WIDTH - 20;
    }

    private int heightOf(ClipboardEntry entry) {
        return Math.max(12, this.wrap(entry.text, this.textWidth(entry)).size() * LINE_HEIGHT + 3);
    }

    /** The top of a line's row on screen. */
    private int top(int line) {
        int y = this.guiTop + 50;
        for (int index = 0; index < line; index++) {
            y += this.heightOf(this.entries.get(index));
        }
        return y;
    }

    private int textLeft(ClipboardEntry entry) {
        return this.guiLeft + 58 + (entry.icon.isEmpty() ? 0 : 16);
    }

    /** The row under a point, the number of rows when below them all, or -1. */
    private int rowAt(int mouseX, int mouseY) {
        int x = mouseX - this.guiLeft - 35;
        int y = mouseY - this.guiTop - 49;
        if (x < 0 || x >= 183 || y < 0 || y >= 190) {
            return -1;
        }
        int bottom = 0;
        for (int index = 0; index < this.entries.size(); index++) {
            bottom += this.heightOf(this.entries.get(index));
            if (y < bottom) {
                return index;
            }
        }
        return this.entries.size();
    }

    @Override
    protected void renderWindow(int mouseX, int mouseY, float partialTicks) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        AllGuiTextures.CLIPBOARD.render(this.guiLeft, this.guiTop);
        this.fontRenderer.drawString(
            (this.currentPage + 1) + "/" + this.pages.size(),
            this.guiLeft + 150, this.guiTop + 9, 0x43FFFFFF);

        int y = this.guiTop + 50;
        for (int index = 0; index < this.entries.size(); index++) {
            ClipboardEntry entry = this.entries.get(index);
            if (isAddress(entry.text)) {
                GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
                GlStateManager.enableBlend();
                (entry.checked ? AllGuiTextures.CLIPBOARD_ADDRESS_INACTIVE
                    : AllGuiTextures.CLIPBOARD_ADDRESS).render(this.guiLeft + 44, y);
            } else {
                this.fontRenderer.drawString("\u25A1", this.guiLeft + 45, y + 1,
                    entry.checked ? 0x668D7F6B : 0xFF8D7F6B);
                if (entry.checked) {
                    this.fontRenderer.drawString("\u2714", this.guiLeft + 45, y, 0x31B25D);
                }
            }
            if (!entry.icon.isEmpty()) {
                GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
                RenderHelper.enableGUIStandardItemLighting();
                this.itemRender.renderItemAndEffectIntoGUI(entry.icon, this.guiLeft + 54, y - 3);
                RenderHelper.disableStandardItemLighting();
                GlStateManager.disableLighting();
            }
            int color = entry.checked
                ? isAddress(entry.text) ? 0x668D7F6B : 0x31B25D : 0x311A00;
            int lineY = y;
            for (int[] line : this.wrap(entry.text, this.textWidth(entry))) {
                this.fontRenderer.drawString(entry.text.substring(line[0], line[1]),
                    this.textLeft(entry), lineY, color);
                if (index == this.editing) {
                    this.drawCursorAndSelection(entry, line, lineY);
                }
                lineY += LINE_HEIGHT;
            }
            y += this.heightOf(entry);
        }

        this.drawPageButton(mouseX, mouseY, 176, 192, this.currentPage < LAST_PAGE);
        this.drawPageButton(mouseX, mouseY, 53, 205, this.currentPage > 0);
    }

    private void drawCursorAndSelection(ClipboardEntry entry, int[] line, int y) {
        String text = entry.text;
        int left = this.textLeft(entry);
        int from = MathHelper.clamp(Math.min(this.cursor, this.anchor), line[0], line[1]);
        int to = MathHelper.clamp(Math.max(this.cursor, this.anchor), line[0], line[1]);
        if (from < to) {
            drawRect(left + this.fontRenderer.getStringWidth(text.substring(line[0], from)), y - 1,
                left + this.fontRenderer.getStringWidth(text.substring(line[0], to)), y + 8,
                0x600000FF);
        }
        boolean here = this.cursor >= line[0] && (this.cursor < line[1]
            || this.cursor == line[1] && (line[1] == text.length() || text.charAt(line[1]) == '\n'));
        if (here && System.currentTimeMillis() / 300L % 2L == 0L) {
            int x = left
                + this.fontRenderer.getStringWidth(text.substring(line[0], this.cursor));
            drawRect(x, y - 1, x + 1, y + 8, 0xFF000000);
        }
    }

    private void drawPageButton(int mouseX, int mouseY, int x, int v, boolean shown) {
        if (!shown) {
            return;
        }
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(BOOK);
        this.drawTexturedModalRect(this.guiLeft + x, this.guiTop + 229,
            this.overPageButton(mouseX, mouseY, x) ? 23 : 0, v, 23, 13);
    }

    private boolean overPageButton(int mouseX, int mouseY, int x) {
        int left = mouseX - this.guiLeft - x;
        int top = mouseY - this.guiTop - 229;
        return left >= 0 && left < 23 && top >= 0 && top < 13;
    }

    private void changePage(int by) {
        int target = MathHelper.clamp(this.currentPage + by, 0, LAST_PAGE);
        if (target == this.currentPage) {
            return;
        }
        if (target >= this.pages.size()) {
            this.pages.add(new ArrayList<>());
        }
        this.currentPage = target;
        this.openPage();
        if (by < 0 && this.pages.get(target + 1).stream()
            .allMatch(entry -> entry.text.trim().isEmpty())) {
            this.pages.remove(target + 1);
        }
    }

    /** The index in the edited line nearest a point. */
    private int indexAt(int mouseX, int mouseY) {
        ClipboardEntry entry = this.entries.get(this.editing);
        List<int[]> lines = this.wrap(entry.text, this.textWidth(entry));
        int line = MathHelper.clamp((mouseY - this.top(this.editing)) / LINE_HEIGHT, 0,
            lines.size() - 1);
        return this.indexInLine(entry.text, lines.get(line), mouseX - this.textLeft(entry));
    }

    private int indexInLine(String text, int[] line, int x) {
        return line[0] + this.fontRenderer
            .trimStringToWidth(text.substring(line[0], line[1]), Math.max(0, x)).length();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        if (mouseButton != 0) {
            return;
        }
        if (this.overPageButton(mouseX, mouseY, 176)) {
            this.changePage(1);
            return;
        }
        if (this.overPageButton(mouseX, mouseY, 53)) {
            this.changePage(-1);
            return;
        }
        int row = this.rowAt(mouseX, mouseY);
        if (row < 0) {
            return;
        }
        if (mouseX - this.guiLeft < 55) {
            this.editing = -1;
            if (row < this.entries.size()) {
                ClipboardEntry entry = this.entries.get(row);
                entry.checked = !entry.checked;
                (entry.checked ? AllSoundEvents.CLIPBOARD_CHECKMARK
                    : AllSoundEvents.CLIPBOARD_ERASE)
                    .playAt(this.mc.world, new BlockPos(this.mc.player), 0.6F, 1.0F, false);
            }
            return;
        }
        if (row == this.entries.size()) {
            this.addLine(row);
            return;
        }
        if (row != this.editing) {
            this.edit(row);
        }
        this.cursor = this.indexAt(mouseX, mouseY);
        if (!isShiftKeyDown()) {
            this.anchor = this.cursor;
        }
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int button, long sinceClick) {
        if (button == 0 && this.editing >= 0) {
            this.cursor = this.indexAt(mouseX, mouseY);
        }
    }

    @Override
    protected boolean mouseScrolled(int mouseX, int mouseY, int wheel) {
        this.changePage(-wheel);
        return true;
    }

    /** Puts an empty line at a row and edits it, unless the page has no room. */
    private void addLine(int row) {
        ClipboardEntry line = new ClipboardEntry(false, "");
        this.entries.add(row, line);
        if (this.fits()) {
            this.edit(row);
        } else {
            this.entries.remove(row);
        }
    }

    private boolean fits() {
        return this.entries.stream().mapToInt(this::heightOf).sum() < PAGE_HEIGHT;
    }

    /** Replaces the selection, unless the result would run off the page. */
    private void insert(String added) {
        ClipboardEntry entry = this.entries.get(this.editing);
        String before = entry.text;
        int from = Math.min(this.cursor, this.anchor);
        int to = Math.max(this.cursor, this.anchor);
        entry.text = before.substring(0, from) + added + before.substring(to);
        if (!added.isEmpty() && !this.fits()) {
            entry.text = before;
            return;
        }
        this.cursor = from + added.length();
        this.anchor = this.cursor;
    }

    private String selected() {
        return this.entries.get(this.editing).text
            .substring(Math.min(this.cursor, this.anchor), Math.max(this.cursor, this.anchor));
    }

    /** One character on, or one word with control held. */
    private int step(int by) {
        String text = this.entries.get(this.editing).text;
        int index = MathHelper.clamp(this.cursor + by, 0, text.length());
        while (isCtrlKeyDown() && index > 0 && index < text.length()
            && text.charAt(index - 1) != ' ') {
            index += by;
        }
        return index;
    }

    /** Moves the cursor a drawn line up or down, going on to the neighbouring entry. */
    private void moveLine(int by) {
        ClipboardEntry entry = this.entries.get(this.editing);
        List<int[]> lines = this.wrap(entry.text, this.textWidth(entry));
        int line = this.lineOfCursor(lines);
        int target = line + by;
        if (target < 0 || target >= lines.size()) {
            int next = this.editing + by;
            if (next >= 0 && next < this.entries.size()) {
                this.edit(next);
            }
            return;
        }
        int x = this.fontRenderer.getStringWidth(entry.text.substring(lines.get(line)[0],
            Math.max(lines.get(line)[0], this.cursor)));
        this.cursor = this.indexInLine(entry.text, lines.get(target), x);
    }

    private int lineOfCursor(List<int[]> lines) {
        int line = 0;
        while (line + 1 < lines.size() && lines.get(line + 1)[0] <= this.cursor) {
            line++;
        }
        return line;
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            this.mc.displayGuiScreen(null);
            return;
        }
        if (keyCode == Keyboard.KEY_PRIOR || keyCode == Keyboard.KEY_NEXT) {
            this.changePage(keyCode == Keyboard.KEY_NEXT ? 1 : -1);
            return;
        }
        if (this.editing < 0 || this.editing >= this.entries.size()) {
            return;
        }
        ClipboardEntry entry = this.entries.get(this.editing);
        if (isKeyComboCtrlA(keyCode)) {
            this.anchor = 0;
            this.cursor = entry.text.length();
            return;
        }
        if (isKeyComboCtrlC(keyCode)) {
            setClipboardString(this.selected());
            return;
        }
        if (isKeyComboCtrlX(keyCode)) {
            setClipboardString(this.selected());
            this.insert("");
            return;
        }
        if (isKeyComboCtrlV(keyCode)) {
            this.insert(getClipboardString().replace("\r", "").replace("\u00a7", ""));
            return;
        }
        boolean keepSelection = isShiftKeyDown();
        switch (keyCode) {
            case Keyboard.KEY_RETURN, Keyboard.KEY_NUMPADENTER -> {
                if (isShiftKeyDown()) {
                    this.insert("\n");
                } else if (isCtrlKeyDown()) {
                    this.editing = -1;
                } else {
                    this.addLine(this.editing + 1);
                }
                return;
            }
            case Keyboard.KEY_BACK, Keyboard.KEY_DELETE -> {
                if (entry.text.isEmpty() && this.entries.size() > 1) {
                    this.entries.remove(this.editing);
                    this.edit(Math.max(0, this.editing - 1));
                    return;
                }
                if (this.cursor == this.anchor) {
                    this.anchor = this.step(keyCode == Keyboard.KEY_BACK ? -1 : 1);
                }
                this.insert("");
                return;
            }
            case Keyboard.KEY_LEFT -> this.cursor = this.step(-1);
            case Keyboard.KEY_RIGHT -> this.cursor = this.step(1);
            case Keyboard.KEY_UP -> this.moveLine(-1);
            case Keyboard.KEY_DOWN -> this.moveLine(1);
            case Keyboard.KEY_HOME, Keyboard.KEY_END -> {
                List<int[]> lines = this.wrap(entry.text, this.textWidth(entry));
                this.cursor =
                    lines.get(this.lineOfCursor(lines))[keyCode == Keyboard.KEY_HOME ? 0 : 1];
            }
            default -> {
                if (ChatAllowedCharacters.isAllowedCharacter(typedChar)) {
                    this.insert(String.valueOf(typedChar));
                }
                return;
            }
        }
        if (!keepSelection) {
            this.anchor = this.cursor;
        }
    }
}
