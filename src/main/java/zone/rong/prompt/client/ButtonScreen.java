/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiTextField;

import org.lwjgl.input.Keyboard;

import zone.rong.prompt.foundation.gui.AbstractSimiScreen;

/** A panel of plain buttons and text fields, rebuilt after every change. */
public abstract class ButtonScreen extends AbstractSimiScreen {

    private final List<GuiTextField> fields = new ArrayList<>();
    private final List<Consumer<String>> listeners = new ArrayList<>();

    /** Run once the click is over, so a new button under the mouse is not clicked too. */
    private Runnable clicked;

    @Override
    public void initGui() {
        super.initGui();
        Keyboard.enableRepeatEvents(true);
        this.buttonList.clear();
        this.fields.clear();
        this.listeners.clear();
        this.build();
    }

    /** Adds the buttons and fields for how things stand. */
    protected abstract void build();

    protected GuiButton button(int x, int y, int width, String label, Runnable action) {
        Action button = new Action(this.buttonList.size(), this.guiLeft + x, this.guiTop + y,
            width, label, action);
        this.buttonList.add(button);
        return button;
    }

    protected GuiTextField field(int x, int y, int width, String value, Consumer<String> listener) {
        GuiTextField field = new GuiTextField(this.fields.size(), this.fontRenderer,
            this.guiLeft + x + 1, this.guiTop + y + 1, width - 2, 12);
        field.setMaxStringLength(64);
        field.setText(value);
        this.fields.add(field);
        this.listeners.add(listener);
        return field;
    }

    protected void text(String text, int x, int y) {
        this.fontRenderer.drawString(text, this.guiLeft + x, this.guiTop + y, 0x404040);
    }

    @Override
    protected void renderWindow(int mouseX, int mouseY, float partialTicks) {
        drawRect(this.guiLeft - 4, this.guiTop - 4, this.guiLeft + this.windowWidth + 4,
            this.guiTop + this.windowHeight + 4, 0xFF373737);
        drawRect(this.guiLeft - 3, this.guiTop - 3, this.guiLeft + this.windowWidth + 3,
            this.guiTop + this.windowHeight + 3, 0xFFC6C6C6);
    }

    @Override
    protected void renderWindowForeground(int mouseX, int mouseY, float partialTicks) {
        this.fields.forEach(GuiTextField::drawTextBox);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        this.fields.forEach(GuiTextField::updateCursorCounter);
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button instanceof Action action) {
            this.clicked = action.action;
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        super.mouseClicked(mouseX, mouseY, button);
        this.fields.forEach(field -> field.mouseClicked(mouseX, mouseY, button));
        if (this.clicked != null) {
            Runnable action = this.clicked;
            this.clicked = null;
            action.run();
            if (this.mc.currentScreen == this) {
                this.initGui();
            }
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        for (int i = 0; i < this.fields.size(); i++) {
            GuiTextField field = this.fields.get(i);
            if (field.isFocused() && keyCode != Keyboard.KEY_ESCAPE) {
                if (field.textboxKeyTyped(typedChar, keyCode)) {
                    this.listeners.get(i).accept(field.getText());
                } else if (keyCode == Keyboard.KEY_TAB) {
                    this.complete(field, this.listeners.get(i));
                }
                return;
            }
        }
        super.keyTyped(typedChar, keyCode);
    }

    /** Tab was pressed in a field. */
    protected void complete(GuiTextField field, Consumer<String> listener) {}

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    private static final class Action extends GuiButton {

        private final Runnable action;

        private Action(int id, int x, int y, int width, String label, Runnable action) {
            super(id, x, y, width, 14, label);
            this.action = action;
        }
    }
}
