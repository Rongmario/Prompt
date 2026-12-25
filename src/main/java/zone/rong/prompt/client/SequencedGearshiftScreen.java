/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;

import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.text.MutableComponent;
import zone.rong.prompt.content.kinetics.transmission.sequencer.ConfigureSequencedGearshiftPacket;
import zone.rong.prompt.content.kinetics.transmission.sequencer.Instruction;
import zone.rong.prompt.content.kinetics.transmission.sequencer.InstructionSpeedModifiers;
import zone.rong.prompt.content.kinetics.transmission.sequencer.SequencedGearshiftBlockEntity;
import zone.rong.prompt.content.kinetics.transmission.sequencer.SequencerInstructions;
import zone.rong.prompt.foundation.gui.AbstractSimiScreen;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.gui.AllIcons;
import zone.rong.prompt.foundation.gui.widget.IconButton;
import zone.rong.prompt.foundation.gui.widget.ScrollInput;
import zone.rong.prompt.foundation.gui.widget.SelectionScrollInput;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/** Five rows of instruction, value and speed. The program is sent when the window closes. */
public class SequencedGearshiftScreen extends AbstractSimiScreen {

    private static final int ROWS = SequencedGearshiftBlockEntity.MAX_INSTRUCTIONS;
    private static final int ROW_HEIGHT = 22;
    private static final String[] ARROWS = {"\u00bb", "->", "<-", "\u00ab"};

    private final SequencedGearshiftBlockEntity gearshift;
    private final List<Instruction> instructions = new ArrayList<>(ROWS);

    public SequencedGearshiftScreen(SequencedGearshiftBlockEntity gearshift) {
        this.gearshift = gearshift;
        gearshift.getInstructions().stream().limit(ROWS).forEach(step -> this.instructions.add(
            new Instruction(step.instruction, step.speedModifier, step.value)));
    }

    @Override
    public void initGui() {
        this.setWindowSize(AllGuiTextures.SEQUENCER.getWidth(), AllGuiTextures.SEQUENCER.getHeight());
        this.setWindowOffset(-20, 0);
        super.initGui();
        this.buildWidgets();
    }

    private void buildWidgets() {
        this.buttonList.clear();
        for (int row = 0; row < this.instructions.size(); row++) {
            this.addRow(row);
        }
        IconButton confirm = new IconButton(this.guiLeft + this.windowWidth - 33,
            this.guiTop + this.windowHeight - 24, AllIcons.I_CONFIRM);
        confirm.withCallback(() -> this.mc.displayGuiScreen(null));
        this.buttonList.add(confirm);
    }

    private void addRow(int row) {
        Instruction instruction = this.instructions.get(row);
        SequencerInstructions type = instruction.instruction;
        int x = this.guiLeft + 30;
        int y = this.guiTop + 20 + ROW_HEIGHT * row;

        ScrollInput kind = new SelectionScrollInput(x, y, 50, 18)
            .forOptions(Stream.of(SequencerInstructions.values())
                .map(option -> PromptLang.translateDirect(option.translationKey() + ".descriptive"))
                .toList())
            .calling(state -> this.changeType(row, state))
            .setState(type.ordinal())
            .titled(PromptLang.translateDirect("gui.sequenced_gearshift.instruction"));
        this.buttonList.add(kind);

        if (type.hasValueParameter) {
            ScrollInput value = new ScrollInput(x + 58, y, 28, 18)
                .withRange(1, type.maxValue + 1)
                .titled(PromptLang.translateDirect(type.translationKey() + "." + parameter(type)))
                .withShiftStep(type.shiftStep)
                .setState(instruction.value)
                .calling(state -> instruction.value = state);
            if (type == SequencerInstructions.DELAY) {
                // Ticks up to a second, then whole seconds.
                value.withStepFunction(context -> {
                    int current = context.forward() ? context.currentValue() : context.currentValue() - 1;
                    if (current < 20) {
                        return context.shift() ? 20 : 1;
                    }
                    return context.shift() ? 100 : 20;
                });
            }
            this.buttonList.add(value);
        }

        if (type.hasSpeedParameter) {
            this.buttonList.add(new SelectionScrollInput(x + 88, y, 28, 18)
                .forOptions(Stream.of(InstructionSpeedModifiers.values())
                    .map(option -> PromptLang.translateDirect("gui.sequenced_gearshift.speed."
                        + option.name().toLowerCase(Locale.ROOT)))
                    .toList())
                .calling(state -> instruction.speedModifier = InstructionSpeedModifiers.values()[state])
                .setState(instruction.speedModifier.ordinal())
                .titled(PromptLang.translateDirect("gui.sequenced_gearshift.speed")));
        }
    }

    /** END closes the program, and anything else makes room for one more row after it. */
    private void changeType(int row, int state) {
        SequencerInstructions type = SequencerInstructions.values()[state];
        Instruction instruction = this.instructions.get(row);
        instruction.instruction = type;
        instruction.value = type.defaultValue;
        if (type == SequencerInstructions.END) {
            this.instructions.subList(row + 1, this.instructions.size()).clear();
        } else if (row + 1 == this.instructions.size() && this.instructions.size() < ROWS) {
            this.instructions.add(new Instruction(SequencerInstructions.END));
        }
        this.buildWidgets();
    }

    private static String parameter(SequencerInstructions type) {
        return switch (type) {
            case TURN_ANGLE -> "angle";
            case TURN_DISTANCE -> "distance";
            default -> "duration";
        };
    }

    private static String format(SequencerInstructions type, int value) {
        return switch (type) {
            case TURN_ANGLE -> value + "\u00b0";
            case TURN_DISTANCE -> value + "m";
            case DELAY -> value >= 20 ? value / 20 + "s" : value + "t";
            default -> "";
        };
    }

    @Override
    protected void renderWindow(int mouseX, int mouseY, float partialTicks) {
        int x = this.guiLeft;
        int y = this.guiTop;
        AllGuiTextures.SEQUENCER.render(x, y);

        for (int row = 0; row < ROWS; row++) {
            int rowY = y + 16 + ROW_HEIGHT * row;
            if (row >= this.instructions.size()) {
                AllGuiTextures.SEQUENCER_EMPTY.render(x, rowY);
                continue;
            }
            Instruction instruction = this.instructions.get(row);
            SequencerInstructions type = instruction.instruction;
            background(type).render(x, rowY);

            this.label(36, rowY + 6, PromptLang.translateDirect(type.translationKey()));
            if (type.hasValueParameter) {
                String text = format(type, instruction.value);
                this.fontRenderer.drawStringWithShadow(text,
                    x + 102 - this.fontRenderer.getStringWidth(text) / 2.0F, rowY + 6, 0xFFFFEE);
            }
            if (type.hasSpeedParameter) {
                this.fontRenderer.drawStringWithShadow(ARROWS[instruction.speedModifier.ordinal()],
                    x + 127, rowY + 6, 0xFFFFEE);
            }
        }

        String title = PromptLang.translate("gui.sequenced_gearshift.title").string();
        this.fontRenderer.drawString(title,
            x + (this.windowWidth - 8) / 2 - this.fontRenderer.getStringWidth(title) / 2, y + 4,
            0x592424);

        GlStateManager.pushMatrix();
        GlStateManager.translate(x + this.windowWidth + 6, y + this.windowHeight - 72, 0);
        GlStateManager.scale(5, 5, 1);
        RenderHelper.enableGUIStandardItemLighting();
        this.itemRender.renderItemIntoGUI(new ItemStack(AllBlocks.SEQUENCED_GEARSHIFT.get()), 0, 0);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
    }

    private void label(int x, int y, MutableComponent text) {
        this.fontRenderer.drawStringWithShadow(text.getString(), this.guiLeft + x, y, 0xFFFFEE);
    }

    private static AllGuiTextures background(SequencerInstructions type) {
        return switch (type) {
            case TURN_ANGLE, TURN_DISTANCE -> AllGuiTextures.SEQUENCER_INSTRUCTION;
            case DELAY -> AllGuiTextures.SEQUENCER_DELAY;
            case AWAIT -> AllGuiTextures.SEQUENCER_AWAIT;
            case END -> AllGuiTextures.SEQUENCER_END;
        };
    }

    @Override
    public void onGuiClosed() {
        PromptNetwork.sendToServer(
            new ConfigureSequencedGearshiftPacket(this.gearshift.getPos(), this.instructions));
    }
}
