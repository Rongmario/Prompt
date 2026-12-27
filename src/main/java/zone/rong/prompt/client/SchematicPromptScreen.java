/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.io.IOException;

import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.foundation.gui.AbstractSimiScreen;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.gui.AllIcons;
import zone.rong.prompt.foundation.gui.widget.IconButton;
import zone.rong.prompt.foundation.utility.PromptLang;

/** Asks what to call the marked box, and whether to make a schematic of it at once. */
@SideOnly(Side.CLIENT)
public class SchematicPromptScreen extends AbstractSimiScreen {

    private GuiTextField name;

    @Override
    public void initGui() {
        AllGuiTextures background = AllGuiTextures.SCHEMATIC_PROMPT;
        this.setWindowSize(background.getWidth(), background.getHeight());
        super.initGui();
        Keyboard.enableRepeatEvents(true);

        int x = this.guiLeft;
        int y = this.guiTop + 2;
        String typed = this.name == null ? "" : this.name.getText();
        this.name = new GuiTextField(0, this.fontRenderer, x + 49, y + 26, 131, 10);
        this.name.setEnableBackgroundDrawing(false);
        this.name.setMaxStringLength(35);
        this.name.setText(typed);
        this.name.setFocused(true);

        this.buttonList.clear();
        this.add(x + 7, y + 53, AllIcons.I_TRASH, "action.discard", () -> {
            SchematicQuillHandler.discard();
            this.mc.displayGuiScreen(null);
        });
        this.add(x + 158, y + 53, AllIcons.I_CONFIRM, "action.saveToFile", () -> this.confirm(false));
        this.add(x + 180, y + 53, AllIcons.I_SCHEMATIC, "schematicAndQuill.convert", () -> this.confirm(true));
    }

    private void add(int x, int y, AllIcons icon, String tooltip, Runnable action) {
        IconButton button = new IconButton(x, y, icon);
        button.withCallback(action);
        button.setToolTip(PromptLang.translateDirect(tooltip));
        this.buttonList.add(button);
    }

    private void confirm(boolean convert) {
        SchematicQuillHandler.save(this.name.getText(), convert);
        this.mc.displayGuiScreen(null);
    }

    @Override
    protected void renderWindow(int mouseX, int mouseY, float partialTicks) {
        AllGuiTextures background = AllGuiTextures.SCHEMATIC_PROMPT;
        GlStateManager.color(1, 1, 1, 1);
        background.render(this.guiLeft, this.guiTop);
        String title = I18n.format("prompt.schematicAndQuill.title");
        this.fontRenderer.drawString(title,
            this.guiLeft + (background.getWidth() - 8 - this.fontRenderer.getStringWidth(title)) / 2,
            this.guiTop + 4, 0x505050);
        RenderHelper.enableGUIStandardItemLighting();
        this.itemRender.renderItemAndEffectIntoGUI(AllItems.SCHEMATIC.asStack(), this.guiLeft + 22, this.guiTop + 24);
        RenderHelper.disableStandardItemLighting();
        this.name.drawTextBox();
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        this.name.updateCursorCounter();
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
            this.confirm(false);
        } else if (keyCode == Keyboard.KEY_ESCAPE) {
            this.mc.displayGuiScreen(null);
        } else {
            this.name.textboxKeyTyped(typedChar, keyCode);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        super.mouseClicked(mouseX, mouseY, button);
        this.name.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }
}
