/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.client.config.GuiUtils;
import org.lwjgl.input.Keyboard;
import zone.rong.prompt.content.redstone.displayLink.AllDisplayBehaviours;
import zone.rong.prompt.content.redstone.displayLink.DisplayLinkBlockEntity;
import zone.rong.prompt.content.redstone.displayLink.DisplayLinkConfigurationPacket;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayOption;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplaySource;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTarget;
import zone.rong.prompt.foundation.gui.AbstractSimiScreen;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.gui.AllIcons;
import zone.rong.prompt.foundation.gui.widget.IconButton;
import zone.rong.prompt.foundation.gui.widget.ScrollInput;
import zone.rong.prompt.foundation.gui.widget.SelectionScrollInput;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/** What a link reads, how, and where on the target it writes. Sent on closing. */
public class DisplayLinkScreen extends AbstractSimiScreen {

    private static final int OPTION_X = 61;
    private static final int OPTION_WIDTH = 135;

    private final DisplayLinkBlockEntity link;

    private final List<DisplaySource> sources = new ArrayList<>();

    private DisplayTarget target;

    private SelectionScrollInput sourceInput;

    private ScrollInput lineInput;

    /** The widgets of the chosen source's options, a text field or a selection each. */
    private final List<DisplayOption> options = new ArrayList<>();
    private final List<GuiTextField> fields = new ArrayList<>();
    private final List<SelectionScrollInput> selections = new ArrayList<>();

    private int selected;

    private int line;

    public DisplayLinkScreen(DisplayLinkBlockEntity link) {
        this.link = link;
        this.line = link.getTargetLine();
    }

    @Override
    public void initGui() {
        this.setWindowSize(AllGuiTextures.DATA_GATHERER.getWidth(),
            AllGuiTextures.DATA_GATHERER.getHeight());
        super.initGui();
        Keyboard.enableRepeatEvents(true);
        this.buttonList.clear();
        this.sources.clear();
        this.sources.addAll(AllDisplayBehaviours.sourcesFor(new DisplayLinkContext(this.link)));
        this.selected = Math.max(0, this.sources.indexOf(this.link.getActiveSource()));
        this.target = this.link.getTargetPosition().equals(this.link.getPos()) ? null
            : AllDisplayBehaviours.targetFor(
                this.mc.world.getTileEntity(this.link.getTargetPosition()));

        if (this.sources.size() > 1) {
            this.sourceInput = (SelectionScrollInput) new SelectionScrollInput(
                this.guiLeft + OPTION_X, this.guiTop + 26, OPTION_WIDTH, 16)
                .forOptions(this.sources.stream().map(source ->
                    PromptLang.translateDirect("display_source." + source.getName())).toList())
                .titled(PromptLang.translateDirect("display_link.information_type"))
                .calling(state -> {
                    this.selected = state;
                    this.buildOptions();
                })
                .setState(this.selected);
            this.buttonList.add(this.sourceInput);
        }

        int rows = this.target == null ? 1
            : this.target.provideStats(new DisplayLinkContext(this.link)).maxRows();
        this.line = Math.max(0, Math.min(this.line, rows - 1));
        this.lineInput = null;
        if (rows > 1) {
            this.lineInput = new ScrollInput(this.guiLeft + OPTION_X, this.guiTop + 105,
                OPTION_WIDTH, 16)
                .withRange(0, rows)
                .titled(PromptLang.translateDirect("display_link.display_on"))
                .inverted()
                .calling(state -> this.line = state)
                .setState(this.line);
            this.buttonList.add(this.lineInput);
        }

        IconButton confirm = new IconButton(this.guiLeft + this.windowWidth - 33,
            this.guiTop + this.windowHeight - 24, AllIcons.I_CONFIRM);
        confirm.withCallback(() -> this.mc.displayGuiScreen(null));
        this.buttonList.add(confirm);
        this.buildOptions();
    }

    private void buildOptions() {
        this.buttonList.removeAll(this.selections);
        this.options.clear();
        this.fields.clear();
        this.selections.clear();
        if (this.sources.isEmpty()) {
            return;
        }
        DisplaySource source = this.sources.get(this.selected);
        NBTTagCompound config = source == this.link.getActiveSource()
            ? this.link.getSourceConfig() : new NBTTagCompound();
        this.options.addAll(source.options(new DisplayLinkContext(this.link)));
        for (int index = 0; index < this.options.size(); index++) {
            DisplayOption option = this.options.get(index);
            int y = this.guiTop + 51 + index * 21;
            GuiTextField field = null;
            SelectionScrollInput selection = null;
            if (option.choices().length == 0) {
                field = new GuiTextField(index, this.fontRenderer, this.guiLeft + OPTION_X + 4,
                    y + 5, OPTION_WIDTH - 8, 10);
                field.setEnableBackgroundDrawing(false);
                field.setMaxStringLength(64);
                field.setText(config.getString(option.key()));
            } else {
                selection = (SelectionScrollInput) new SelectionScrollInput(
                    this.guiLeft + OPTION_X, y, OPTION_WIDTH, 16)
                    .forOptions(java.util.Arrays.stream(option.choices())
                        .map(PromptLang::translateDirect).toList())
                    .titled(PromptLang.translateDirect(option.title()))
                    .setState(config.getInteger(option.key()));
                this.buttonList.add(selection);
            }
            this.fields.add(field);
            this.selections.add(selection);
        }
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (!(this.mc.world.getTileEntity(this.link.getPos()) instanceof DisplayLinkBlockEntity)) {
            this.mc.displayGuiScreen(null);
            return;
        }
        for (GuiTextField field : this.fields) {
            if (field != null) {
                field.updateCursorCounter();
            }
        }
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        NBTTagCompound settings = new NBTTagCompound();
        for (int index = 0; index < this.options.size(); index++) {
            String key = this.options.get(index).key();
            if (this.fields.get(index) != null) {
                settings.setString(key, this.fields.get(index).getText());
            } else {
                settings.setInteger(key, this.selections.get(index).getState());
            }
        }
        PromptNetwork.sendToServer(new DisplayLinkConfigurationPacket(this.link.getPos(),
            this.sources.isEmpty() ? "" : this.sources.get(this.selected).getName(), settings,
            this.line));
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        for (GuiTextField field : this.fields) {
            if (field != null && field.isFocused() && keyCode != Keyboard.KEY_ESCAPE) {
                field.textboxKeyTyped(typedChar, keyCode);
                return;
            }
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        super.mouseClicked(mouseX, mouseY, button);
        for (GuiTextField field : this.fields) {
            if (field != null) {
                field.mouseClicked(mouseX, mouseY, button);
            }
        }
    }

    @Override
    protected void renderWindow(int mouseX, int mouseY, float partialTicks) {
        int x = this.guiLeft;
        int y = this.guiTop;
        AllGuiTextures.DATA_GATHERER.render(x, y);
        String title = PromptLang.translateDirect("display_link.title").getString();
        this.fontRenderer.drawString(title,
            x + (this.windowWidth - this.fontRenderer.getStringWidth(title)) / 2, y + 4, 0x592424);

        this.label(this.sources.isEmpty()
            ? PromptLang.translateDirect("display_link.no_source").getString()
            : PromptLang.translateDirect(
                "display_source." + this.sources.get(this.selected).getName()).getString(), y + 30);
        String lineText = this.target == null
            ? PromptLang.translateDirect(this.link.getTargetPosition().equals(this.link.getPos())
                ? "display_link.invalid" : "display_link.no_target").getString()
            : PromptLang.translateDirect(this.target.lineKey(), this.line + 1).getString();
        this.label(lineText, y + 109);

        for (int index = 0; index < this.options.size(); index++) {
            int top = y + 51 + index * 21;
            DisplayOption option = this.options.get(index);
            drawRect(x + OPTION_X, top, x + OPTION_X + OPTION_WIDTH, top + 16, 0x80000000);
            GuiTextField field = this.fields.get(index);
            if (field == null) {
                this.label(PromptLang.translateDirect(
                    option.choices()[this.selections.get(index).getState()]).getString(), top + 4);
            } else {
                field.drawTextBox();
                if (field.getText().isEmpty() && !field.isFocused()) {
                    this.fontRenderer.drawString(
                        PromptLang.translateDirect(option.title()).getString(),
                        x + OPTION_X + 4, top + 5, 0x808080);
                }
            }
        }

        RenderHelper.enableGUIStandardItemLighting();
        this.itemRender.renderItemAndEffectIntoGUI(
            this.icon(this.link.getSourcePosition()), x + 37, y + 26);
        this.itemRender.renderItemAndEffectIntoGUI(
            this.icon(this.link.getTargetPosition()), x + 37, y + 105);
        RenderHelper.disableStandardItemLighting();
    }

    private void label(String text, int y) {
        this.fontRenderer.drawStringWithShadow(
            this.fontRenderer.trimStringToWidth(text, OPTION_WIDTH - 6),
            this.guiLeft + 65, y, 0xFFFFFF);
    }

    private ItemStack icon(BlockPos pos) {
        IBlockState state = this.mc.world.getBlockState(pos);
        ItemStack stack = state.getBlock().getItem(this.mc.world, pos, state);
        return stack.isEmpty() ? new ItemStack(Blocks.BARRIER) : stack;
    }

    @Override
    protected void renderWindowForeground(int mouseX, int mouseY, float partialTicks) {
        for (boolean source : new boolean[] { true, false }) {
            int top = this.guiTop + (source ? 26 : 105);
            if (mouseX < this.guiLeft + 37 || mouseX >= this.guiLeft + 53 || mouseY < top
                || mouseY >= top + 16) {
                continue;
            }
            BlockPos pos = source ? this.link.getSourcePosition() : this.link.getTargetPosition();
            GuiUtils.drawHoveringText(List.of(
                PromptLang.translateDirect(source ? "display_link.reading_from"
                    : "display_link.writing_to").getString(),
                this.mc.world.getBlockState(pos).getBlock().getLocalizedName()),
                mouseX, mouseY, this.width, this.height, -1, this.fontRenderer);
        }
    }
}
