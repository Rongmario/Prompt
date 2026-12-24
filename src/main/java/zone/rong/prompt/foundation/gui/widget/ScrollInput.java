/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.foundation.gui.widget;

import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.ToIntFunction;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.text.Component;
import zone.rong.prompt.backport.text.MutableComponent;
import zone.rong.prompt.foundation.utility.CreateLang;

/**
 * A number the mouse wheel changes, from the minimum up to but not including the maximum. It draws
 * nothing itself. A {@link Label} shows the value.
 */
@SideOnly(Side.CLIENT)
public class ScrollInput extends AbstractSimiWidget {

    /** Create's scroll click is the note block's hat at this volume. */
    private static final float SCROLL_VOLUME = 0.25F * 0.124F;

    protected MutableComponent title = CreateLang.translateDirect("gui.scrollInput.defaultTitle");

    protected MutableComponent hint;

    protected int state;

    protected int min;

    protected int max = 1;

    protected int shiftStep = 5;

    private Consumer<Integer> onScroll;

    private Label displayLabel;

    private boolean inverted;

    /** One click a tick, however fast the wheel turns. */
    private boolean soundPlayed;

    private IntFunction<? extends MutableComponent> formatter =
        value -> Component.literal(String.valueOf(value));

    private ToIntFunction<StepContext> step = this.standardStep();

    public ScrollInput(int x, int y, int width, int height) {
        super(x, y, width, height);
    }

    public ToIntFunction<StepContext> standardStep() {
        return context -> context.shift() ? this.shiftStep : 1;
    }

    public ScrollInput inverted() {
        this.inverted = true;
        return this;
    }

    public ScrollInput withRange(int min, int max) {
        this.min = min;
        this.max = max;
        return this;
    }

    public ScrollInput calling(Consumer<Integer> onScroll) {
        this.onScroll = onScroll;
        return this;
    }

    public ScrollInput removeCallback() {
        this.onScroll = null;
        return this;
    }

    public ScrollInput format(IntFunction<? extends MutableComponent> formatter) {
        this.formatter = formatter;
        return this;
    }

    /** Null takes the tooltip away. */
    public ScrollInput titled(MutableComponent title) {
        this.title = title;
        this.updateTooltip();
        return this;
    }

    public ScrollInput addHint(MutableComponent hint) {
        this.hint = hint;
        this.updateTooltip();
        return this;
    }

    public ScrollInput withStepFunction(ToIntFunction<StepContext> step) {
        this.step = step;
        return this;
    }

    public ScrollInput withShiftStep(int step) {
        this.shiftStep = step;
        return this;
    }

    public ScrollInput writingTo(Label label) {
        this.displayLabel = label;
        this.writeToLabel();
        return this;
    }

    public int getState() {
        return this.state;
    }

    public ScrollInput setState(int state) {
        this.state = state;
        this.clampState();
        this.updateTooltip();
        this.writeToLabel();
        return this;
    }

    @Override
    public void tick() {
        this.soundPlayed = false;
    }

    @Override
    public boolean mouseScrolled(int wheel) {
        boolean forward = this.inverted ? wheel < 0 : wheel > 0;
        return this.scroll(new StepContext(this.state, forward, GuiScreen.isShiftKeyDown(),
            GuiScreen.isCtrlKeyDown()));
    }

    /** With shift held, the value also lands on a multiple of the shift step. */
    public boolean scroll(StepContext context) {
        int before = this.state;
        int by = this.step.applyAsInt(context);
        this.state += context.forward() ? by : -by;
        if (context.shift()) {
            this.state -= this.state % this.shiftStep;
        }
        this.clampState();
        if (this.state == before) {
            return false;
        }

        if (!this.soundPlayed) {
            float pitch = 1.5F + 0.1F * (this.state - this.min) / (this.max - this.min);
            Minecraft.getMinecraft().getSoundHandler().playSound(
                PositionedSoundRecord.getRecord(SoundEvents.BLOCK_NOTE_HAT, pitch, SCROLL_VOLUME));
            this.soundPlayed = true;
        }
        this.onChanged();
        return true;
    }

    protected void clampState() {
        this.state = Math.max(this.min, Math.min(this.state, this.max - 1));
    }

    public void onChanged() {
        this.writeToLabel();
        if (this.onScroll != null) {
            this.onScroll.accept(this.state);
        }
        this.updateTooltip();
    }

    private void writeToLabel() {
        if (this.displayLabel != null) {
            this.displayLabel.text = this.formatter.apply(this.state);
        }
    }

    protected void updateTooltip() {
        this.toolTip.clear();
        if (this.title == null) {
            return;
        }
        this.toolTip.add(this.title.plainCopy().withStyle(style -> style.withColor(HEADER_RGB)));
        this.addValueLines();
        if (this.hint != null) {
            this.toolTip.add(this.hint.plainCopy().withStyle(style -> style.withColor(HINT_RGB)));
        }
        this.addInstructions();
    }

    /** What stands between the title and the hint. */
    protected void addValueLines() {}

    protected void addInstructions() {
        this.addInstruction("gui.scrollInput.scrollToModify");
        this.addInstruction("gui.scrollInput.shiftScrollsFaster");
    }

    protected void addInstruction(String key) {
        this.toolTip.add(CreateLang.translateDirect(key)
            .withStyle(TextFormatting.ITALIC, TextFormatting.DARK_GRAY));
    }

    @Override
    protected void doRender(int mouseX, int mouseY, float partialTicks) {}

    /** What a step function can go by. */
    public record StepContext(int currentValue, boolean forward, boolean shift, boolean control) {}
}
