/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import com.google.gson.JsonParseException;
import java.io.IOException;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Items;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import zone.rong.prompt.content.redstone.lectern.LecternBlockEntity;
import zone.rong.prompt.content.redstone.lectern.LecternPacket;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/** The lectern's open page. Turning it turns it for everyone. */
public class LecternScreen extends GuiScreen {

    private static final ResourceLocation TEXTURE =
        new ResourceLocation("textures/gui/book.png");

    private final LecternBlockEntity lectern;

    public LecternScreen(LecternBlockEntity lectern) {
        this.lectern = lectern;
    }

    @Override
    public void initGui() {
        this.buttonList.add(new GuiButton(0, this.width / 2 - 100, 196, 64, 20, "<"));
        this.buttonList.add(new GuiButton(1, this.width / 2 - 32, 196, 64, 20,
            I18n.format("prompt.lectern.take")));
        this.buttonList.add(new GuiButton(2, this.width / 2 + 36, 196, 64, 20, ">"));
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void updateScreen() {
        if (this.lectern.isInvalid() || this.lectern.getBook().isEmpty()) {
            this.mc.displayGuiScreen(null);
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        int page = button.id == 1 ? LecternPacket.TAKE
            : this.lectern.getPage() + (button.id == 0 ? -1 : 1);
        if (button.id == 1 || (page >= 0 && page < this.lectern.pageCount())) {
            PromptNetwork.sendToServer(new LecternPacket(this.lectern.getPos(), page));
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(TEXTURE);
        int left = (this.width - 192) / 2;
        this.drawTexturedModalRect(left, 2, 0, 0, 192, 192);
        String indicator = I18n.format("book.pageIndicator", this.lectern.getPage() + 1,
            Math.max(1, this.lectern.pageCount()));
        this.fontRenderer.drawString(indicator,
            left + 148 - this.fontRenderer.getStringWidth(indicator), 18, 0);
        String text = this.lectern.pageText(this.lectern.getPage());
        if (this.lectern.getBook().getItem() == Items.WRITTEN_BOOK) {
            try {
                ITextComponent component = ITextComponent.Serializer.jsonToComponent(text);
                text = component == null ? "" : component.getFormattedText();
            } catch (JsonParseException ignored) {
                // A page written as plain text is shown as it is.
            }
        }
        this.fontRenderer.drawSplitString(text, left + 36, 34, 116, 0);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
