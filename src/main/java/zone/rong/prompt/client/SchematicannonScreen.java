/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.schematics.cannon.ConfigureSchematicannonPacket;
import zone.rong.prompt.content.schematics.cannon.ConfigureSchematicannonPacket.Option;
import zone.rong.prompt.content.schematics.cannon.SchematicannonBlockEntity;
import zone.rong.prompt.content.schematics.cannon.SchematicannonContainer;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.gui.AllIcons;
import zone.rong.prompt.foundation.gui.menu.AbstractSimiContainerScreen;
import zone.rong.prompt.foundation.gui.widget.IconButton;
import zone.rong.prompt.foundation.gui.widget.Indicator;
import zone.rong.prompt.foundation.utility.FontHelper;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

@SideOnly(Side.CLIENT)
public class SchematicannonScreen extends AbstractSimiContainerScreen<SchematicannonContainer> {

    private static final AllGuiTextures TOP = AllGuiTextures.SCHEMATICANNON_TOP;
    private static final AllGuiTextures BOTTOM = AllGuiTextures.SCHEMATICANNON_BOTTOM;

    private final SchematicannonBlockEntity cannon;
    private final List<IconButton> settings = new ArrayList<>();
    private IconButton play;
    private IconButton pause;
    private IconButton stop;
    private Indicator playIndicator;
    private Indicator pauseIndicator;
    private Indicator stopIndicator;
    private boolean showSettings;

    public SchematicannonScreen(SchematicannonContainer menu) {
        super(menu);
        this.cannon = menu.cannon;
    }

    @Override
    public void initGui() {
        this.setWindowSize(TOP.getWidth(),
            TOP.getHeight() + BOTTOM.getHeight() + 2 + AllGuiTextures.PLAYER_INVENTORY.getHeight());
        this.setWindowOffset(-11, 0);
        super.initGui();
        this.buttonList.clear();
        this.settings.clear();
        int x = this.guiLeft;
        int y = this.guiTop;

        this.play = this.button(x + 75, y + 85, AllIcons.I_PLAY, () -> this.send(Option.PLAY, true));
        this.pause = this.button(x + 93, y + 85, AllIcons.I_PAUSE, () -> this.send(Option.PAUSE, true));
        this.stop = this.button(x + 111, y + 85, AllIcons.I_STOP, () -> this.send(Option.STOP, true));
        this.playIndicator = new Indicator(x + 75, y + 79);
        this.pauseIndicator = new Indicator(x + 93, y + 79);
        this.stopIndicator = new Indicator(x + 111, y + 79);
        this.buttonList.add(this.playIndicator);
        this.buttonList.add(this.pauseIndicator);
        this.buttonList.add(this.stopIndicator);
        this.button(x + 180, y + 111, AllIcons.I_CONFIRM, () -> this.mc.player.closeScreen());
        this.button(x + 8, y + 111, AllIcons.I_PLACEMENT_SETTINGS, () -> {
            this.showSettings = !this.showSettings;
            this.initGui();
        }).setToolTip(PromptLang.translateDirect("gui.schematicannon.showOptions"));

        if (this.showSettings) {
            AllIcons[] icons = { AllIcons.I_DONT_REPLACE, AllIcons.I_REPLACE_SOLID, AllIcons.I_REPLACE_ANY,
                AllIcons.I_REPLACE_EMPTY };
            for (int mode = 0; mode < icons.length; mode++) {
                Option option = Option.values()[mode];
                this.settings.add(this.button(x + 33 + mode * 18, y + 111, icons[mode], () -> this.send(option, true)));
            }
            this.settings.add(this.button(x + 111, y + 111, AllIcons.I_SKIP_MISSING,
                () -> this.send(Option.SKIP_MISSING, !this.cannon.skipMissing)));
            this.settings.add(this.button(x + 135, y + 111, AllIcons.I_SKIP_BLOCK_ENTITIES,
                () -> this.send(Option.SKIP_BLOCK_ENTITIES, !this.cannon.replaceBlockEntities)));
        }
        this.updateScreen();
    }

    private IconButton button(int x, int y, AllIcons icon, Runnable action) {
        IconButton button = new IconButton(x, y, icon);
        button.withCallback(action);
        this.buttonList.add(button);
        return button;
    }

    private void send(Option option, boolean set) {
        PromptNetwork.sendToServer(new ConfigureSchematicannonPacket(option, set));
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        SchematicannonBlockEntity.State state = this.cannon.state;
        this.playIndicator.state = state == SchematicannonBlockEntity.State.RUNNING ? Indicator.State.GREEN
            : Indicator.State.OFF;
        this.pauseIndicator.state = state == SchematicannonBlockEntity.State.PAUSED ? Indicator.State.YELLOW
            : Indicator.State.OFF;
        this.stopIndicator.state = state == SchematicannonBlockEntity.State.STOPPED ? Indicator.State.RED
            : Indicator.State.OFF;
        this.play.enabled = state != SchematicannonBlockEntity.State.RUNNING;
        this.pause.enabled = state == SchematicannonBlockEntity.State.RUNNING;
        this.stop.enabled = state != SchematicannonBlockEntity.State.STOPPED;

        if (this.settings.isEmpty()) {
            return;
        }
        String[] keys = { "dontReplaceSolid", "replaceWithSolid", "replaceWithAny", "replaceWithEmpty",
            "skipMissing", "skipBlockEntities" };
        for (int i = 0; i < keys.length; i++) {
            IconButton button = this.settings.get(i);
            button.green = i < 4 ? i == this.cannon.replaceMode
                : i == 4 ? this.cannon.skipMissing : !this.cannon.replaceBlockEntities;
            button.setToolTip(PromptLang.translateDirect("gui.schematicannon.option." + keys[i]));
            if (GuiScreen.isShiftKeyDown()) {
                button.getToolTip().add(PromptLang.translate(button.green
                        ? "gui.schematicannon.optionEnabled" : "gui.schematicannon.optionDisabled")
                    .style(button.green ? TextFormatting.DARK_GREEN : TextFormatting.RED).component());
                button.getToolTip().addAll(FontHelper.cutTextComponent(
                    PromptLang.translateDirect("gui.schematicannon.option." + keys[i] + ".description"),
                    FontHelper.Palette.ALL_GRAY));
            }
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.color(1, 1, 1, 1);
        int x = this.guiLeft;
        int y = this.guiTop;
        this.renderPlayerInventory(this.getLeftOfCentered(AllGuiTextures.PLAYER_INVENTORY.getWidth()),
            y + TOP.getHeight() + BOTTOM.getHeight() + 2);
        TOP.render(x, y);
        BOTTOM.render(x, y + TOP.getHeight());
        AllGuiTextures.SCHEMATIC_TITLE.render(x, y - 2);

        part(AllGuiTextures.SCHEMATICANNON_PROGRESS, x + 44, y + 64, this.cannon.schematicProgress);
        if (this.cannon.hasCreativeCrate) {
            AllGuiTextures.SCHEMATICANNON_FUEL_CREATIVE.render(x + 36, y + 19);
        } else {
            part(AllGuiTextures.SCHEMATICANNON_FUEL, x + 36, y + 19,
                this.cannon.remainingFuel / (float) this.cannon.shotsPerGunpowder());
        }
        part(AllGuiTextures.SCHEMATICANNON_CHECKLIST_PROGRESS, x + 154, y + 20, this.cannon.bookPrintingProgress);
        if (!this.cannon.inventory.getStackInSlot(SchematicannonBlockEntity.BLUEPRINT).isEmpty()) {
            AllGuiTextures.SCHEMATICANNON_HIGHLIGHT.render(x + 10, y + 60);
        }

        RenderHelper.enableGUIStandardItemLighting();
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + TOP.getWidth(), y + TOP.getHeight() + BOTTOM.getHeight() - 48, 0);
        GlStateManager.scale(5, 5, 1);
        this.itemRender.renderItemAndEffectIntoGUI(new ItemStack(AllBlocks.SCHEMATICANNON.get()), 0, 0);
        GlStateManager.popMatrix();
        if (this.cannon.missingItem != null) {
            this.itemRender.renderItemAndEffectIntoGUI(this.cannon.missingItem, x + 128, y + 49);
        }
        RenderHelper.disableStandardItemLighting();

        String title = I18n.format("prompt.gui.schematicannon.title");
        this.fontRenderer.drawString(title,
            x + (TOP.getWidth() - 8 - this.fontRenderer.getStringWidth(title)) / 2, y + 2, 0x505050);
        String status = I18n.format("prompt.schematicannon.status." + this.cannon.statusMsg);
        int width = this.fontRenderer.getStringWidth(status) + (this.cannon.missingItem != null ? 16 : 0);
        this.fontRenderer.drawStringWithShadow(status, x + 103 - width / 2, y + 53, 0xDDEEFF);
    }

    /** Fills a bar from the left as far as the progress goes. */
    private static void part(AllGuiTextures texture, int x, int y, float progress) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(texture.location);
        GlStateManager.color(1, 1, 1, 1);
        Gui.drawModalRectWithCustomSizedTexture(x, y, texture.getStartX(), texture.getStartY(),
            (int) (texture.getWidth() * MathHelper.clamp(progress, 0, 1)), texture.getHeight(), 256, 256);
    }

    @Override
    protected void renderForeground(int mouseX, int mouseY, float partialTicks) {
        int x = this.guiLeft;
        int y = this.guiTop;
        if (this.isPointInRegion(36, 19, 47, 16, mouseX, mouseY)) {
            this.drawHoveringText(this.fuelTooltip(), mouseX, mouseY);
        }
        Slot hovered = this.getSlotUnderMouse();
        if (hovered != null && !hovered.getHasStack()) {
            String key = switch (hovered.slotNumber) {
                case SchematicannonBlockEntity.BLUEPRINT -> "schematic";
                case SchematicannonBlockEntity.BOOK -> "listPrinter";
                case SchematicannonBlockEntity.GUNPOWDER -> "gunpowder";
                default -> null;
            };
            if (key != null) {
                this.drawHoveringText(I18n.format("prompt.gui.schematicannon.slot." + key), mouseX, mouseY);
            }
        }
        if (this.cannon.missingItem != null && this.isPointInRegion(128, 49, 16, 16, mouseX, mouseY)) {
            this.renderToolTip(this.cannon.missingItem, mouseX, mouseY);
        }
        if (mouseX >= x + 112 && mouseY >= y + 19 && mouseX <= x + 128 && mouseY <= y + 35) {
            this.drawHoveringText(I18n.format("prompt.gui.schematicannon.listPrinter"), mouseX, mouseY);
        }
        super.renderForeground(mouseX, mouseY, partialTicks);
    }

    private List<String> fuelTooltip() {
        List<String> tooltip = new ArrayList<>();
        if (this.cannon.hasCreativeCrate) {
            tooltip.add(I18n.format("prompt.gui.schematicannon.gunpowderLevel", "100"));
            tooltip.add(TextFormatting.DARK_PURPLE + "("
                + new ItemStack(AllBlocks.CREATIVE_CRATE.get()).getDisplayName() + ")");
            return tooltip;
        }
        int shots = this.cannon.remainingFuel;
        int perItem = this.cannon.shotsPerGunpowder();
        int backed = shots + this.cannon.inventory.getStackInSlot(SchematicannonBlockEntity.GUNPOWDER).getCount()
            * perItem;
        tooltip.add(I18n.format("prompt.gui.schematicannon.gunpowderLevel", (int) (shots * 100L / perItem)));
        tooltip.add(TextFormatting.GRAY + I18n.format("prompt.gui.schematicannon.shotsRemaining",
            TextFormatting.BLUE + String.valueOf(shots) + TextFormatting.GRAY));
        if (backed != shots) {
            tooltip.add(TextFormatting.GRAY + I18n.format("prompt.gui.schematicannon.shotsRemainingWithBackup",
                TextFormatting.BLUE + String.valueOf(backed) + TextFormatting.GRAY));
        }
        return tooltip;
    }

    @Override
    public List<Rectangle> getExtraAreas() {
        return List.of(new Rectangle(this.guiLeft + TOP.getWidth(), this.guiTop + TOP.getHeight() + BOTTOM.getHeight() - 62, 84, 92));
    }
}
