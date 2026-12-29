/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.io.IOException;

import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.foundation.blockEntity.behaviour.INamedIconOptions;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueSettings;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueSettingsBoard;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueSettingsPacket;
import zone.rong.prompt.foundation.gui.AbstractSimiScreen;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.gui.AllIcons;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * The board a value is dragged across while the use button is held. Letting go picks what is under
 * the cursor, shift snaps to the milestones and control applies to a whole group.
 */
@SideOnly(Side.CLIENT)
public class ValueSettingsScreen extends AbstractSimiScreen {

    private static final int ROW_HEIGHT = 11;

    private final BlockPos pos;
    private final int netId;
    private final EnumFacing side;
    private final ValueSettingsBoard board;
    private final ValueSettings initial;
    private final int scale;
    private final int milestoneSize;

    private ValueSettings lastHovered;
    private int labelWidth;
    private int barWidth;
    private int ticksOpen;
    private int soundCooldown;

    ValueSettingsScreen(BlockPos pos, int netId, EnumFacing side, ValueSettingsBoard board,
                        ValueSettings initial) {
        this.pos = pos;
        this.netId = netId;
        this.side = side;
        this.board = board;
        this.initial = initial;
        this.lastHovered = initial;
        this.scale = board.maxValue() > 128 ? 1 : 2;
        this.milestoneSize = board.options() != null ? 8 : 4;
    }

    @Override
    public void initGui() {
        this.labelWidth = 0;
        for (String row : this.board.rows()) {
            this.labelWidth = Math.max(this.labelWidth,
                this.fontRenderer.getStringWidth(I18n.format(row)));
        }
        if (this.board.options() != null) {
            this.labelWidth = -18;
        }
        int milestones = this.board.maxValue() / this.board.milestoneInterval() + 1;
        this.barWidth = (this.board.maxValue() + 1) * this.scale + 1 + milestones * this.milestoneSize;
        this.setWindowSize(this.labelWidth + 14 + this.barWidth + 10,
            this.board.rows().size() * ROW_HEIGHT);
        super.initGui();
        this.setCursor(this.initial);
    }

    private float columnX(int column) {
        float x = this.guiLeft
            + (Math.max(1, column) - 1) / this.board.milestoneInterval() * this.milestoneSize
            + column * this.scale + 1.5F + this.labelWidth + 18;
        if (column % this.board.milestoneInterval() == 0) {
            x += this.milestoneSize / 2;
        }
        return column > 0 ? x + this.milestoneSize : x;
    }

    private float rowY(int row) {
        return this.guiTop + (row + 0.5F) * ROW_HEIGHT - 0.5F;
    }

    private void setCursor(ValueSettings settings) {
        Mouse.setCursorPosition(
            (int) (this.columnX(settings.value()) * this.mc.displayWidth / this.width),
            (int) ((this.height - this.rowY(settings.row())) * this.mc.displayHeight / this.height));
    }

    private ValueSettings closest(int mouseX, int mouseY) {
        int row = MathHelper.clamp((mouseY - this.guiTop) / ROW_HEIGHT, 0,
            this.board.rows().size() - 1);
        int step = isShiftKeyDown() ? this.board.milestoneInterval() : 1;
        int best = 0;
        for (int column = 0; column <= this.board.maxValue() + step - 1; column += step) {
            int value = Math.min(column, this.board.maxValue());
            if (Math.abs(this.columnX(value) - mouseX) < Math.abs(this.columnX(best) - mouseX)) {
                best = value;
            }
        }
        return new ValueSettings(row, best);
    }

    private String label(ValueSettings settings) {
        return I18n.format(this.board.label().apply(settings));
    }

    @Override
    protected void renderWindowBackground(int mouseX, int mouseY, float partialTicks) {
        int alpha = (int) (0x50 * Math.min(1, (this.ticksOpen + partialTicks) / 20.0F)) << 24;
        this.drawGradientRect(0, 0, this.width, this.height, 0x101010 | alpha, 0x101010 | alpha);
    }

    @Override
    protected void renderWindow(int mouseX, int mouseY, float partialTicks) {
        int x = this.guiLeft;
        int y = this.guiTop;
        int rows = this.board.rows().size();
        boolean icons = this.board.options() != null;
        String title = I18n.format(this.board.title());
        String release = I18n.format("prompt.gui.value_settings.release_to_confirm",
            this.mc.gameSettings.keyBindUseItem.getDisplayName());

        int fattest = Math.max(this.fontRenderer.getStringWidth(release),
            this.fontRenderer.getStringWidth(title));
        if (icons) {
            for (int i = 0; i <= this.board.maxValue(); i++) {
                fattest = Math.max(fattest,
                    this.fontRenderer.getStringWidth(this.label(new ValueSettings(0, i))));
            }
        }
        int tipOffset = Math.max(0, fattest + 10 - (this.windowWidth + 13)) / 2;
        int background = Math.max(this.windowWidth + 13, fattest + 10);
        int fade = (int) (background * MathHelper.clamp((this.ticksOpen + partialTicks) / 4.0F, 0, 1));
        int start = (background - fade) / 2 - tipOffset;
        int extra = icons ? 46 : 33;

        stretched(x - 11 + start, y - 17, fade, this.windowHeight + extra,
            AllGuiTextures.VALUE_SETTINGS_OUTER_BG);
        stretched(x - 10 + start, y - 18, fade - 2, 1, AllGuiTextures.VALUE_SETTINGS_OUTER_BG);
        stretched(x - 10 + start, y - 17 + this.windowHeight + extra, fade - 2, 1,
            AllGuiTextures.VALUE_SETTINGS_OUTER_BG);
        if (fade > fattest) {
            int centre = x - 11 - tipOffset + background / 2;
            this.fontRenderer.drawString(title,
                centre - this.fontRenderer.getStringWidth(title) / 2, y - 14, 0xDDDDDD);
            this.fontRenderer.drawString(release,
                centre - this.fontRenderer.getStringWidth(release) / 2,
                y + this.windowHeight + extra - 27, 0xDDDDDD);
        }

        frame(x + this.labelWidth + 14, y - 3, this.barWidth + 8, rows * ROW_HEIGHT + 5);
        stretched(x + this.labelWidth + 17, y, this.barWidth + 2, rows * ROW_HEIGHT - 1,
            AllGuiTextures.VALUE_SETTINGS_BAR_BG);
        int barX = x + this.labelWidth + 18;
        int rowY = y;
        for (String row : this.board.rows()) {
            if (!icons) {
                cropped(x - 4, rowY, this.labelWidth + 8, 11,
                    AllGuiTextures.VALUE_SETTINGS_LABEL_BG);
                int segment = AllGuiTextures.VALUE_SETTINGS_BAR.getWidth() - 1;
                for (int drawn = 0; drawn < this.barWidth; drawn += segment) {
                    cropped(barX + drawn, rowY + 1, Math.min(segment, this.barWidth - drawn), 8,
                        AllGuiTextures.VALUE_SETTINGS_BAR);
                }
                this.fontRenderer.drawString(I18n.format(row), x, rowY + 1, 0x442000);
            }
            int milestoneX = barX;
            for (int i = 0; i <= this.board.maxValue() / this.board.milestoneInterval(); i++) {
                GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
                (icons ? AllGuiTextures.VALUE_SETTINGS_WIDE_MILESTONE
                    : AllGuiTextures.VALUE_SETTINGS_MILESTONE).render(milestoneX, rowY + 1);
                milestoneX += this.milestoneSize + this.board.milestoneInterval() * this.scale;
            }
            rowY += ROW_HEIGHT;
        }
        if (!icons) {
            frame(x - 7, y - 3, this.labelWidth + 14, rows * ROW_HEIGHT + 5);
        }
        if (this.ticksOpen < 1) {
            return;
        }

        ValueSettings closest = this.closest(mouseX, mouseY);
        if (!closest.equals(this.lastHovered) && this.soundCooldown == 0) {
            WrenchItemRenderer.bump((this.lastHovered.value() - closest.value()) * 3);
            float pitch = 1.15F + closest.value() / (float) this.board.maxValue() * 0.35F;
            this.mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(
                AllSoundEvents.SCROLL_VALUE.getMainEvent(), pitch));
            this.soundCooldown = 1;
        }
        this.lastHovered = closest;

        String text = this.label(closest);
        int cursorWidth = (icons ? 16 : this.fontRenderer.getStringWidth(text)) / 2 * 2 + 3;
        int cursorX = (int) this.columnX(closest.value()) - cursorWidth / 2;
        int cursorY = (int) this.rowY(closest.row()) - 7;
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        if (icons) {
            INamedIconOptions option = this.board.options()[closest.value()];
            AllGuiTextures.VALUE_SETTINGS_CURSOR_ICON.render(cursorX - 2, cursorY - 3);
            AllIcons.at(option.iconColumn(), option.iconRow()).render(cursorX + 1, cursorY - 1);
            if (fade > fattest) {
                this.fontRenderer.drawString(text, x - 11 - tipOffset
                    + (background - this.fontRenderer.getStringWidth(text)) / 2,
                    y + this.windowHeight + extra - 40, 0xFBDC7D);
            }
            return;
        }
        AllGuiTextures.VALUE_SETTINGS_CURSOR_LEFT.render(cursorX - 3, cursorY);
        cropped(cursorX, cursorY, cursorWidth, 14, AllGuiTextures.VALUE_SETTINGS_CURSOR);
        AllGuiTextures.VALUE_SETTINGS_CURSOR_RIGHT.render(cursorX + cursorWidth, cursorY);
        this.fontRenderer.drawString(text, cursorX + 2, cursorY + 3, 0x442000);
    }

    private static void frame(int x, int y, int width, int height) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        AllGuiTextures.BRASS_FRAME_TL.render(x, y);
        AllGuiTextures.BRASS_FRAME_TR.render(x + width - 4, y);
        AllGuiTextures.BRASS_FRAME_BL.render(x, y + height - 4);
        AllGuiTextures.BRASS_FRAME_BR.render(x + width - 4, y + height - 4);
        if (height > 8) {
            stretched(x, y + 4, 3, height - 8, AllGuiTextures.BRASS_FRAME_LEFT);
            stretched(x + width - 3, y + 4, 3, height - 8, AllGuiTextures.BRASS_FRAME_RIGHT);
        }
        if (width > 8) {
            cropped(x + 4, y, width - 8, 3, AllGuiTextures.BRASS_FRAME_TOP);
            cropped(x + 4, y + height - 3, width - 8, 3, AllGuiTextures.BRASS_FRAME_BOTTOM);
        }
    }

    private static void stretched(int x, int y, int width, int height, AllGuiTextures texture) {
        bind(texture);
        Gui.drawScaledCustomSizeModalRect(x, y, texture.getStartX(), texture.getStartY(),
            texture.getWidth(), texture.getHeight(), width, height, 256, 256);
    }

    private static void cropped(int x, int y, int width, int height, AllGuiTextures texture) {
        bind(texture);
        Gui.drawModalRectWithCustomSizedTexture(x, y, texture.getStartX(), texture.getStartY(),
            width, height, 256, 256);
    }

    private static void bind(AllGuiTextures texture) {
        net.minecraft.client.Minecraft.getMinecraft().getTextureManager()
            .bindTexture(texture.location);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    @Override
    public void updateScreen() {
        this.ticksOpen++;
        this.soundCooldown = Math.max(0, this.soundCooldown - 1);
        super.updateScreen();
    }

    @Override
    protected boolean mouseScrolled(int mouseX, int mouseY, int wheel) {
        ValueSettings closest = this.closest(mouseX, mouseY);
        int step = isShiftKeyDown() ? this.board.milestoneInterval() : 1;
        int value = MathHelper.clamp(closest.value() + wheel * step, 0, this.board.maxValue());
        if (value == closest.value()) {
            return false;
        }
        this.setCursor(new ValueSettings(closest.row(), value));
        return true;
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int button) {
        if (this.mc.gameSettings.keyBindUseItem.getKeyCode() == button - 100) {
            this.confirm(mouseX, mouseY);
            return;
        }
        super.mouseReleased(mouseX, mouseY, button);
    }

    /** A use key on the keyboard is let go of here, since screens only hear presses. */
    @Override
    public void handleKeyboardInput() throws IOException {
        if (!Keyboard.getEventKeyState()
            && Keyboard.getEventKey() == this.mc.gameSettings.keyBindUseItem.getKeyCode()) {
            this.confirm(Mouse.getX() * this.width / this.mc.displayWidth,
                this.height - Mouse.getY() * this.height / this.mc.displayHeight - 1);
            return;
        }
        super.handleKeyboardInput();
    }

    private void confirm(int mouseX, int mouseY) {
        PromptNetwork.sendToServer(ValueSettingsPacket.set(this.pos, this.netId, this.side,
            this.closest(mouseX, mouseY), isCtrlKeyDown()));
        this.mc.displayGuiScreen(null);
    }
}
