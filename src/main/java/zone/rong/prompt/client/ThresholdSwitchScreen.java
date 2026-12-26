/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.client.config.GuiUtils;
import zone.rong.prompt.content.redstone.thresholdSwitch.ConfigureThresholdSwitchPacket;
import zone.rong.prompt.content.redstone.thresholdSwitch.ThresholdSwitchBlockEntity;
import zone.rong.prompt.content.redstone.thresholdSwitch.ThresholdSwitchBlockEntity.Type;
import zone.rong.prompt.foundation.gui.AbstractSimiScreen;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.gui.AllIcons;
import zone.rong.prompt.foundation.gui.element.GuiGameElement;
import zone.rong.prompt.foundation.gui.widget.IconButton;
import zone.rong.prompt.foundation.gui.widget.ScrollInput;
import zone.rong.prompt.foundation.gui.widget.SelectionScrollInput;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/** The two thresholds of a switch. They are sent a second after the last scroll, and on closing. */
public class ThresholdSwitchScreen extends AbstractSimiScreen {

    private final ThresholdSwitchBlockEntity switchEntity;

    private ScrollInput onAbove;

    private ScrollInput offBelow;

    private SelectionScrollInput measure;

    private boolean inverted;

    private int sinceChange = -1;

    public ThresholdSwitchScreen(ThresholdSwitchBlockEntity switchEntity) {
        this.switchEntity = switchEntity;
        this.inverted = switchEntity.isInverted();
    }

    @Override
    public void initGui() {
        this.setWindowSize(AllGuiTextures.THRESHOLD_SWITCH.getWidth(),
            AllGuiTextures.THRESHOLD_SWITCH.getHeight());
        this.setWindowOffset(-20, 0);
        super.initGui();
        this.buttonList.clear();
        int x = this.guiLeft;
        int y = this.guiTop;

        this.measure = (SelectionScrollInput) new SelectionScrollInput(x + 100, y + 23, 52, 42)
            .forOptions(List.of(PromptLang.translateDirect("schedule.condition.threshold.items"),
                PromptLang.translateDirect("schedule.condition.threshold.stacks")))
            .titled(PromptLang.translateDirect("schedule.condition.threshold.item_measure"))
            .setState(this.switchEntity.isInStacks() ? 1 : 0);
        this.offBelow = this.threshold(y + 47, "gui.threshold_switch.lower_threshold")
            .calling(state -> {
                this.sinceChange = 0;
                int step = this.step();
                if (this.onAbove.getState() / step <= state / step && this.onAbove.getState() / step != 0) {
                    this.onAbove.setState((state + step) / step * step);
                }
            })
            .setState(this.switchEntity.getOffWhenBelow());
        this.onAbove = this.threshold(y + 23, "gui.threshold_switch.upper_threshold")
            .calling(state -> {
                this.sinceChange = 0;
                int step = this.step();
                if (this.offBelow.getState() / step >= state / step && state / step != 0) {
                    this.offBelow.setState((state - step) / step * step);
                }
            })
            .setState(this.switchEntity.getOnWhenAbove());
        this.buttonList.add(this.onAbove);
        this.buttonList.add(this.offBelow);
        this.buttonList.add(this.measure);

        IconButton confirm = new IconButton(x + this.windowWidth - 33, y + this.windowHeight - 24,
            AllIcons.I_CONFIRM);
        confirm.withCallback(() -> this.mc.displayGuiScreen(null));
        this.buttonList.add(confirm);
        IconButton flip = new IconButton(x + this.windowWidth - 62, y + this.windowHeight - 24,
            AllIcons.I_FLIP);
        flip.withCallback(() -> {
            this.inverted = !this.inverted;
            this.send();
        });
        flip.setToolTip(PromptLang.translateDirect("gui.threshold_switch.invert_signal"));
        this.buttonList.add(flip);
        this.updateInputs();
    }

    private ScrollInput threshold(int y, String title) {
        return new ScrollInput(this.guiLeft + 48, y, 103, 18)
            .withRange(this.switchEntity.getMinLevel(), this.switchEntity.getMaxLevel() + 1)
            .titled(PromptLang.translateDirect(title))
            .withStepFunction(context -> context.shift() ? 10 * this.step() : this.step());
    }

    private int step() {
        if (this.switchEntity.getTargetType() == Type.FLUID) {
            return 1000;
        }
        return this.measure.getState() == 1 ? 64 : 1;
    }

    /** Follows the range of what is watched, which can change while the window is open. */
    private void updateInputs() {
        Type type = this.switchEntity.getTargetType();
        boolean items = type == Type.ITEM;
        this.measure.visible = this.measure.enabled = items;
        this.onAbove.visible = this.offBelow.visible = type != Type.UNSUPPORTED;
        this.onAbove.width = this.offBelow.width = items ? 48 : 103;
        if (type == Type.UNSUPPORTED) {
            return;
        }
        int step = this.step();
        this.clamp(this.onAbove, this.switchEntity.getMinLevel() + step, this.switchEntity.getMaxLevel(), step);
        this.clamp(this.offBelow, this.switchEntity.getMinLevel(), this.switchEntity.getMaxLevel() - step, step);
    }

    private void clamp(ScrollInput input, int min, int max, int step) {
        input.withRange(min, Math.max(min, max) + 1);
        int clamped = Math.max(min, Math.min(max, input.getState() / step * step));
        if (clamped != input.getState()) {
            input.setState(clamped);
            input.onChanged();
        }
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (this.sinceChange >= 0 && ++this.sinceChange >= 20) {
            this.send();
        }
        this.updateInputs();
    }

    @Override
    public void onGuiClosed() {
        this.send();
    }

    private void send() {
        this.sinceChange = -1;
        PromptNetwork.sendToServer(new ConfigureThresholdSwitchPacket(this.switchEntity.getPos(),
            this.offBelow.getState(), this.onAbove.getState(), this.inverted,
            this.measure.getState() == 1));
    }

    @Override
    protected void renderWindow(int mouseX, int mouseY, float partialTicks) {
        int x = this.guiLeft;
        int y = this.guiTop;
        AllGuiTextures.THRESHOLD_SWITCH.render(x, y);
        String title = PromptLang.translateDirect("gui.threshold_switch.title").getString();
        this.fontRenderer.drawString(title,
            x + (this.windowWidth - this.fontRenderer.getStringWidth(title)) / 2, y + 4, 0x592424);

        Type type = this.switchEntity.getTargetType();
        AllGuiTextures inputs = type == Type.ITEM ? AllGuiTextures.THRESHOLD_SWITCH_ITEMCOUNT_INPUTS
            : AllGuiTextures.THRESHOLD_SWITCH_MISC_INPUTS;
        inputs.render(x + 44, y + 21);
        inputs.render(x + 44, y + 45);
        this.row("\u2265 ", this.onAbove, y + 28);
        this.row("\u2264 ", this.offBelow, y + 52);

        boolean powered = this.switchEntity.isPowered();
        AllGuiTextures.THRESHOLD_SWITCH_CURRENT_STATE.render(x + 20,
            y + 20 + (this.inverted ^ powered ? 0 : 24));

        RenderHelper.enableGUIStandardItemLighting();
        ItemStack watched = this.watched();
        this.itemRender.renderItemAndEffectIntoGUI(
            watched.isEmpty() ? new ItemStack(Blocks.BARRIER) : watched, x + 13, y + 80);
        for (int row = 0; row < 2; row++) {
            boolean lit = this.inverted ^ row == 0;
            this.itemRender.renderItemAndEffectIntoGUI(
                new ItemStack(lit ? Blocks.REDSTONE_TORCH : Blocks.UNLIT_REDSTONE_TORCH),
                x + 23, y + 24 + row * 26);
        }
        RenderHelper.disableStandardItemLighting();

        GuiGameElement.of(new ItemStack(zone.rong.prompt.AllBlocks.THRESHOLD_SWITCH.get()))
            .at(x + this.windowWidth + 6, y + this.windowHeight - 56, -200)
            .scale(5)
            .render();
    }

    private void row(String sign, ScrollInput input, int y) {
        Type type = this.switchEntity.getTargetType();
        String value = "";
        if (type != Type.UNSUPPORTED) {
            int shown = input.getState() / this.step();
            value = type == Type.ITEM ? Integer.toString(shown)
                : this.switchEntity.format(shown).getString();
        }
        this.fontRenderer.drawStringWithShadow(sign + value, this.guiLeft + 53, y, 0xFFFFFF);
        if (type == Type.ITEM) {
            this.fontRenderer.drawStringWithShadow(PromptLang.translateDirect(
                "schedule.condition.threshold." + (this.measure.getState() == 1 ? "stacks" : "items"))
                .getString(), this.guiLeft + 105, y, 0xFFFFFF);
        }
    }

    private ItemStack watched() {
        net.minecraft.util.math.BlockPos target = this.switchEntity.getTargetPos();
        net.minecraft.block.state.IBlockState state = this.mc.world.getBlockState(target);
        return state.getBlock().getItem(this.mc.world, target, state);
    }

    @Override
    protected void renderWindowForeground(int mouseX, int mouseY, float partialTicks) {
        if (mouseX < this.guiLeft + 13 || mouseX >= this.guiLeft + 29
            || mouseY < this.guiTop + 80 || mouseY >= this.guiTop + 96) {
            return;
        }
        List<String> lines = new ArrayList<>();
        ItemStack watched = this.watched();
        if (watched.isEmpty()) {
            lines.add(PromptLang.translateDirect("gui.threshold_switch.not_attached").getString());
        } else {
            lines.add(watched.getDisplayName());
            Type type = this.switchEntity.getTargetType();
            if (type == Type.UNSUPPORTED) {
                lines.add(PromptLang.translateDirect("gui.threshold_switch.incompatible").getString());
            } else {
                int step = this.step();
                lines.add(PromptLang.translateDirect("gui.threshold_switch.currently",
                    this.switchEntity.format(this.switchEntity.getStockLevel() / step)).getString());
                lines.add(PromptLang.translateDirect("gui.threshold_switch.range_max",
                    this.switchEntity.format(this.switchEntity.getMaxLevel() / step)).getString());
            }
        }
        GuiUtils.drawHoveringText(lines, mouseX, mouseY, this.width, this.height, -1,
            this.fontRenderer);
    }
}
