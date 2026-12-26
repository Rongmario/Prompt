/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import zone.rong.prompt.backport.text.Component;
import zone.rong.prompt.content.equipment.zapper.terrainzapper.ConfigureWorldshaperPacket;
import zone.rong.prompt.content.equipment.zapper.terrainzapper.PlacementOption;
import zone.rong.prompt.content.equipment.zapper.terrainzapper.PlacementPattern;
import zone.rong.prompt.content.equipment.zapper.terrainzapper.TerrainBrush;
import zone.rong.prompt.content.equipment.zapper.terrainzapper.TerrainTool;
import zone.rong.prompt.content.equipment.zapper.terrainzapper.WorldshaperItem;
import zone.rong.prompt.foundation.gui.AbstractSimiScreen;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.gui.AllIcons;
import zone.rong.prompt.foundation.gui.element.GuiGameElement;
import zone.rong.prompt.foundation.gui.widget.IconButton;
import zone.rong.prompt.foundation.gui.widget.Indicator;
import zone.rong.prompt.foundation.gui.widget.Label;
import zone.rong.prompt.foundation.gui.widget.ScrollInput;
import zone.rong.prompt.foundation.gui.widget.SelectionScrollInput;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/** The worldshaper's brush, its sizes, tool, placement and pattern. Sent when the screen closes. */
public class WorldshaperScreen extends AbstractSimiScreen {

    private static final int FONT_COLOR = 0x767676;

    private final EnumHand hand;

    private ItemStack shaper;

    private TerrainBrush brush;

    private TerrainTool tool;

    private PlacementOption placement;

    private PlacementPattern pattern;

    private final int[] params = new int[3];

    private boolean diagonals;

    private boolean anyBlock;

    public WorldshaperScreen(EnumHand hand) {
        this.hand = hand;
    }

    @Override
    public void initGui() {
        if (this.shaper == null) {
            this.shaper = this.mc.player.getHeldItem(this.hand);
            this.brush = WorldshaperItem.getBrush(this.shaper);
            this.tool = WorldshaperItem.getTool(this.shaper);
            this.placement = WorldshaperItem.getPlacement(this.shaper);
            this.pattern = WorldshaperItem.getPattern(this.shaper);
            int[] saved = WorldshaperItem.getParams(this.shaper);
            System.arraycopy(saved, 0, this.params, 0, 3);
            this.diagonals = this.brush.followsTerrain() && saved[1] == 0;
            this.anyBlock = this.brush.followsTerrain() && saved[2] == 0;
        }
        this.setWindowSize(AllGuiTextures.TERRAINZAPPER.getWidth(),
            AllGuiTextures.TERRAINZAPPER.getHeight());
        this.setWindowOffset(-10, 0);
        super.initGui();
        this.rebuild();
    }

    /** The widgets depend on the brush, so they are made again when it changes. */
    private void rebuild() {
        this.buttonList.clear();
        int x = this.guiLeft;
        int y = this.guiTop;

        IconButton confirm = new IconButton(x + this.windowWidth - 33, y + this.windowHeight - 24,
            AllIcons.I_CONFIRM);
        confirm.withCallback(() -> this.mc.displayGuiScreen(null));
        this.buttonList.add(confirm);

        AllIcons[] patternIcons = { AllIcons.I_PATTERN_SOLID, AllIcons.I_PATTERN_CHECKERED,
            AllIcons.I_PATTERN_CHECKERED_INVERSED, AllIcons.I_PATTERN_CHANCE_25,
            AllIcons.I_PATTERN_CHANCE_50, AllIcons.I_PATTERN_CHANCE_75 };
        List<IconButton> patterns = new ArrayList<>();
        for (PlacementPattern option : PlacementPattern.values()) {
            int index = option.ordinal();
            this.choice(patterns, x + this.windowWidth - 76 + index % 3 * 18,
                y + 21 + index / 3 * 18, patternIcons[index], option == this.pattern,
                "gui.terrainzapper.pattern." + key(option), () -> this.pattern = option);
        }

        Label brushLabel = new Label(x + 61, y + 25, Component.empty()).withShadow();
        ScrollInput brushInput = new SelectionScrollInput(x + 56, y + 20, 77, 18)
            .forOptions(PromptLang.translatedOptions("gui.terrainzapper.brush", "cuboid", "sphere",
                "cylinder", "surface", "cluster"))
            .titled(PromptLang.translateDirect("gui.terrainzapper.brush"))
            .writingTo(brushLabel);
        brushInput.setState(this.brush.ordinal());
        brushInput.calling(index -> {
            this.brush = TerrainBrush.values()[index];
            for (int param = 0; param < 3; param++) {
                this.params[param] = Math.max(this.brush.min(param),
                    Math.min(this.params[param], this.brush.max(param)));
            }
            this.rebuild();
        });
        this.buttonList.add(brushInput);
        this.buttonList.add(brushLabel);

        for (int index = 0; index < this.brush.params(); index++) {
            int param = index;
            Label label = new Label(x + 65 + 20 * index, y + 45, Component.empty())
                .withShadow();
            ScrollInput input = new ScrollInput(x + 56 + 20 * index, y + 40, 18, 18)
                .withRange(this.brush.min(index), this.brush.max(index) + 1)
                .writingTo(label)
                .titled(PromptLang.translateDirect(this.brush.label(index)));
            input.calling(value -> {
                this.params[param] = value;
                label.x = x + 65 + 20 * param
                    - this.fontRenderer.getStringWidth(String.valueOf(value)) / 2;
            });
            input.setState(this.params[index]);
            input.onChanged();
            this.buttonList.add(input);
            this.buttonList.add(label);
        }

        if (this.brush.followsTerrain()) {
            this.flag(x + 79, y + 79, AllIcons.I_FOLLOW_DIAGONAL, this.diagonals,
                "gui.terrainzapper.searchDiagonal", () -> this.diagonals = !this.diagonals);
            this.flag(x + 97, y + 79, AllIcons.I_FOLLOW_MATERIAL, this.anyBlock,
                "gui.terrainzapper.searchFuzzy", () -> this.anyBlock = !this.anyBlock);
        }

        AllIcons[] toolIcons = { AllIcons.I_FILL, AllIcons.I_PLACE, AllIcons.I_REPLACE,
            AllIcons.I_CLEAR, AllIcons.I_FLATTEN, AllIcons.I_OVERLAY };
        List<TerrainTool> supported = Arrays.stream(TerrainTool.values())
            .filter(this.brush::supports)
            .toList();
        if (!supported.contains(this.tool)) {
            this.tool = supported.get(0);
        }
        List<IconButton> tools = new ArrayList<>();
        for (int index = 0; index < supported.size(); index++) {
            TerrainTool option = supported.get(index);
            this.choice(tools, x + 7 + index * 18, y + 79, toolIcons[option.ordinal()],
                option == this.tool, "gui.terrainzapper.tool." + key(option),
                () -> this.tool = option);
        }

        if (!this.brush.followsTerrain()) {
            AllIcons[] placementIcons =
                { AllIcons.I_CENTERED, AllIcons.I_ATTACHED, AllIcons.I_INSERTED };
            List<IconButton> placements = new ArrayList<>();
            for (PlacementOption option : PlacementOption.values()) {
                this.choice(placements, x + 136 + option.ordinal() * 18, y + 79,
                    placementIcons[option.ordinal()], option == this.placement,
                    "gui.terrainzapper.placement." + key(option), () -> this.placement = option);
            }
        }
    }

    private static String key(Enum<?> option) {
        String name = option.name().toLowerCase(Locale.ROOT);
        return switch (name) {
            case "inverse_checkered" -> "inversecheckered";
            case "chance_25" -> "chance25";
            case "chance_50" -> "chance50";
            case "chance_75" -> "chance75";
            default -> name;
        };
    }

    /** A button of a group, of which the chosen one is green. */
    private void choice(List<IconButton> group, int x, int y, AllIcons icon, boolean chosen,
                        String tooltip, Runnable choose) {
        IconButton button = new IconButton(x, y, icon);
        button.green = chosen;
        button.setToolTip(PromptLang.translateDirect(tooltip));
        button.withCallback(() -> {
            group.forEach(other -> other.green = false);
            button.green = true;
            choose.run();
        });
        group.add(button);
        this.buttonList.add(button);
    }

    private void flag(int x, int y, AllIcons icon, boolean on, String tooltip, Runnable toggle) {
        Indicator indicator = new Indicator(x, y - 6);
        indicator.state = on ? Indicator.State.ON : Indicator.State.OFF;
        IconButton button = new IconButton(x, y, icon);
        button.setToolTip(PromptLang.translateDirect(tooltip));
        button.withCallback(() -> {
            toggle.run();
            indicator.state = indicator.state == Indicator.State.ON
                ? Indicator.State.OFF : Indicator.State.ON;
        });
        this.buttonList.add(button);
        this.buttonList.add(indicator);
    }

    @Override
    public void onGuiClosed() {
        int[] sent = this.params.clone();
        if (this.brush.followsTerrain()) {
            sent[1] = this.diagonals ? 0 : 1;
            sent[2] = this.anyBlock ? 0 : 1;
        }
        PromptNetwork.sendToServer(new ConfigureWorldshaperPacket(this.hand, this.brush, this.tool,
            this.placement, this.pattern, sent));
    }

    @Override
    protected void renderWindow(int mouseX, int mouseY, float partialTicks) {
        int x = this.guiLeft;
        int y = this.guiTop;
        AllGuiTextures.TERRAINZAPPER.render(x, y);
        String title = this.shaper.getDisplayName();
        this.fontRenderer.drawString(title,
            x + (this.windowWidth - this.fontRenderer.getStringWidth(title)) / 2, y + 4, 0x54214F);
        for (int index = 2; index >= this.brush.params(); index--) {
            AllGuiTextures.TERRAINZAPPER_INACTIVE_PARAM.render(x + 56 + 20 * index, y + 40);
        }
        this.fontRenderer.drawString(
            PromptLang.translateDirect("gui.terrainzapper.tool").getFormattedText(), x + 7, y + 69,
            FONT_COLOR);
        if (!this.brush.followsTerrain()) {
            this.fontRenderer.drawString(
                PromptLang.translateDirect("gui.terrainzapper.placement").getFormattedText(),
                x + 136, y + 69, FONT_COLOR);
        }

        RenderHelper.enableGUIStandardItemLighting();
        Item placed = Item.getItemFromBlock(WorldshaperItem.getBlock(this.shaper, this.mc.world)
            .getBlock());
        GuiGameElement.of(new ItemStack(placed)).at(x + 20, y + 30, 0).scale(1.5F).render();
        GuiGameElement.of(this.shaper)
            .at(x + this.windowWidth, y + this.windowHeight - 48, -200)
            .scale(4)
            .render();
    }
}
