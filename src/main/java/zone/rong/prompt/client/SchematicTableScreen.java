/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jetbrains.annotations.Nullable;

import zone.rong.prompt.Prompt;
import zone.rong.prompt.backport.text.Component;
import zone.rong.prompt.content.schematics.SchematicFiles;
import zone.rong.prompt.content.schematics.SchematicTableContainer;
import zone.rong.prompt.content.schematics.SchematicUploadPacket;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.gui.AllIcons;
import zone.rong.prompt.foundation.gui.menu.AbstractSimiContainerScreen;
import zone.rong.prompt.foundation.gui.widget.IconButton;
import zone.rong.prompt.foundation.gui.widget.Label;
import zone.rong.prompt.foundation.gui.widget.ScrollInput;
import zone.rong.prompt.foundation.gui.widget.SelectionScrollInput;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.config.SchematicsConfig;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/** Picks one of the files in the client's schematics folder and writes it onto the paper. */
@SideOnly(Side.CLIENT)
public class SchematicTableScreen extends AbstractSimiContainerScreen<SchematicTableContainer> {

    private List<String> files = List.of();
    private @Nullable ScrollInput picker;
    private IconButton confirm;

    public SchematicTableScreen(SchematicTableContainer menu) {
        super(menu);
    }

    private File folder() {
        return new File(this.mc.gameDir, SchematicFiles.DIRECTORY);
    }

    @Override
    public void initGui() {
        AllGuiTextures background = AllGuiTextures.SCHEMATIC_TABLE;
        this.setWindowSize(background.getWidth(), background.getHeight() + 4 + AllGuiTextures.PLAYER_INVENTORY.getHeight());
        this.setWindowOffset(-11, 8);
        super.initGui();
        this.buttonList.clear();

        File folder = this.folder();
        folder.mkdirs();
        String[] names = folder.list((directory, name) -> SchematicFiles.isFileName(name));
        this.files = names == null ? List.of() : Stream.of(names).sorted().toList();

        int x = this.guiLeft;
        int y = this.guiTop + 2;
        this.picker = null;
        if (!this.files.isEmpty()) {
            Label label = new Label(x + 51, y + 26, Component.literal("")).withShadow();
            this.picker = new SelectionScrollInput(x + 45, y + 21, 139, 18)
                .forOptions(this.files.stream().map(Component::literal).toList())
                .titled(PromptLang.translateDirect("gui.schematicTable.availableSchematics"))
                .writingTo(label);
            this.picker.onChanged();
            this.buttonList.add(this.picker);
            this.buttonList.add(label);
        }

        this.confirm = new IconButton(x + 44, y + 56, AllIcons.I_CONFIRM);
        this.confirm.withCallback(this::upload);
        IconButton open = new IconButton(x + 20, y + 21, AllIcons.I_OPEN_FOLDER);
        open.withCallback(() -> OpenGlHelper.openFile(this.folder()));
        open.setToolTip(PromptLang.translateDirect("gui.schematicTable.open_folder"));
        IconButton refresh = new IconButton(x + 206, y + 21, AllIcons.I_REFRESH);
        refresh.withCallback(this::initGui);
        refresh.setToolTip(PromptLang.translateDirect("gui.schematicTable.refresh"));
        this.buttonList.add(this.confirm);
        this.buttonList.add(open);
        this.buttonList.add(refresh);
    }

    private void upload() {
        if (this.picker == null || !this.menu.table.canWrite()) {
            return;
        }
        String name = this.files.get(this.picker.getState());
        File file = new File(this.folder(), name);
        if (file.length() > SchematicsConfig.MAX_TOTAL_SCHEMATIC_SIZE * 1024L) {
            PromptLang.translate("schematics.uploadTooLarge").sendChat(this.mc.player);
            return;
        }
        try {
            byte[] data = Files.readAllBytes(file.toPath());
            for (int offset = 0; offset < data.length; offset += SchematicUploadPacket.PIECE) {
                PromptNetwork.sendToServer(new SchematicUploadPacket(this.menu.table.getPos(), name, data.length,
                    offset, Arrays.copyOfRange(data, offset,
                    Math.min(data.length, offset + SchematicUploadPacket.PIECE))));
            }
        } catch (IOException e) {
            Prompt.LOGGER.warn("Could not read the schematic {}", file, e);
        }
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        this.confirm.enabled = this.menu.getSlot(0).getHasStack() && !this.menu.getSlot(1).getHasStack();
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.color(1, 1, 1, 1);
        AllGuiTextures background = AllGuiTextures.SCHEMATIC_TABLE;
        this.renderPlayerInventory(this.getLeftOfCentered(AllGuiTextures.PLAYER_INVENTORY.getWidth()),
            this.guiTop + background.getHeight() + 4);
        background.render(this.guiLeft, this.guiTop);
        boolean finished = this.menu.getSlot(1).getHasStack();
        String title = I18n.format(finished ? "prompt.gui.schematicTable.finished" : "prompt.gui.schematicTable.title");
        this.fontRenderer.drawString(title,
            this.guiLeft + (background.getWidth() - 8 - this.fontRenderer.getStringWidth(title)) / 2,
            this.guiTop + 4, 0x505050);
        if (this.picker == null) {
            this.fontRenderer.drawString(I18n.format("prompt.gui.schematicTable.noSchematics"),
                this.guiLeft + 54, this.guiTop + 28, 0xD3D3D3);
        }
        if (finished) {
            AllGuiTextures progress = AllGuiTextures.SCHEMATIC_TABLE_PROGRESS;
            progress.render(this.guiLeft + 70, this.guiTop + 59);
        }
    }
}
