/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.io.IOException;
import java.util.stream.Stream;

import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.text.MutableComponent;
import zone.rong.prompt.content.contraptions.elevator.ElevatorContactBlockEntity;
import zone.rong.prompt.content.contraptions.elevator.ElevatorContactEditPacket;
import zone.rong.prompt.content.decoration.slidingDoor.DoorControl;
import zone.rong.prompt.foundation.gui.AbstractSimiScreen;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.gui.AllIcons;
import zone.rong.prompt.foundation.gui.widget.IconButton;
import zone.rong.prompt.foundation.gui.widget.Label;
import zone.rong.prompt.foundation.gui.widget.ScrollInput;
import zone.rong.prompt.foundation.gui.widget.SelectionScrollInput;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/** Names one floor, with a short name for the console and a longer one under it. */
@SideOnly(Side.CLIENT)
public class ElevatorContactScreen extends AbstractSimiScreen {

    private final BlockPos pos;
    private String shortName;
    private String longName;
    private DoorControl doorControl;

    private GuiTextField shortInput;
    private GuiTextField longInput;

    public ElevatorContactScreen(ElevatorContactBlockEntity contact) {
        this.pos = contact.getPos();
        this.shortName = contact.getShortName();
        this.longName = contact.getLongName();
        this.doorControl = contact.doorControls.mode;
    }

    @Override
    public void initGui() {
        this.setWindowSize(AllGuiTextures.ELEVATOR_CONTACT.getWidth() + 30,
            AllGuiTextures.ELEVATOR_CONTACT.getHeight());
        super.initGui();
        Keyboard.enableRepeatEvents(true);

        this.shortInput = this.input(0, 33, 30, ElevatorContactEditPacket.SHORT_LENGTH, this.shortName);
        this.longInput = this.input(1, 63, 140, ElevatorContactEditPacket.LONG_LENGTH, this.longName);
        this.shortInput.setFocused(true);

        this.buttonList.clear();
        IconButton confirm = new IconButton(this.guiLeft + 200, this.guiTop + 58, AllIcons.I_CONFIRM);
        confirm.withCallback(this::confirm);
        this.buttonList.add(confirm);
        this.addDoorControl();
    }

    private void addDoorControl() {
        DoorControl[] modes = DoorControl.values();
        int x = this.guiLeft + 58;
        int y = this.guiTop + 57;
        Label label = new Label(x + 4, y + 6, this.shortModeName()).withShadow();
        ScrollInput input = new SelectionScrollInput(x, y, 53, 16)
            .forOptions(Stream.of(modes).map(mode -> PromptLang.translateDirect(mode.translationKey())).toList())
            .titled(PromptLang.translateDirect("contraption.door_control"))
            .calling(state -> {
                this.doorControl = modes[state];
                label.text = this.shortModeName();
            })
            .addHint(PromptLang.translateDirect("contraption.door_control.player_facing",
                PromptLang.translateDirect("contraption.door_control."
                    + this.mc.player.getHorizontalFacing().getName() + ".short")))
            .setState(this.doorControl.ordinal());
        this.buttonList.add(input);
        this.buttonList.add(label);
    }

    private MutableComponent shortModeName() {
        return PromptLang.translateDirect(this.doorControl.translationKey() + ".short");
    }

    private GuiTextField input(int id, int x, int width, int length, String value) {
        GuiTextField field = new GuiTextField(id, this.fontRenderer, this.guiLeft + x, this.guiTop + 30,
            width, 10);
        field.setEnableBackgroundDrawing(false);
        field.setMaxStringLength(length);
        field.setText(value);
        return field;
    }

    @Override
    protected void renderWindow(int mouseX, int mouseY, float partialTicks) {
        AllGuiTextures.ELEVATOR_CONTACT.render(this.guiLeft, this.guiTop);
        String title = I18n.format("prompt.elevator_contact.title");
        this.fontRenderer.drawString(title, this.guiLeft
            + (AllGuiTextures.ELEVATOR_CONTACT.getWidth() - 8 - this.fontRenderer.getStringWidth(title)) / 2,
            this.guiTop + 6, 0x2F3738);
        this.shortInput.drawTextBox();
        this.longInput.drawTextBox();

        GlStateManager.pushMatrix();
        GlStateManager.translate(this.guiLeft + AllGuiTextures.ELEVATOR_CONTACT.getWidth() + 6,
            this.guiTop + this.windowHeight - 56, 0);
        GlStateManager.scale(3, 3, 1);
        RenderHelper.enableGUIStandardItemLighting();
        this.itemRender.renderItemAndEffectIntoGUI(
            new ItemStack(AllBlocks.ELEVATOR_CONTACT.get()), 0, 0);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        this.shortInput.updateCursorCounter();
        this.longInput.updateCursorCounter();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        super.mouseClicked(mouseX, mouseY, button);
        this.shortInput.mouseClicked(mouseX, mouseY, button);
        this.longInput.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
            this.confirm();
            return;
        }
        if (this.shortInput.textboxKeyTyped(typedChar, keyCode)
            || this.longInput.textboxKeyTyped(typedChar, keyCode)) {
            this.shortName = this.shortInput.getText();
            this.longName = this.longInput.getText();
            return;
        }
        if (keyCode == Keyboard.KEY_ESCAPE
            || !this.shortInput.isFocused() && !this.longInput.isFocused()) {
            super.keyTyped(typedChar, keyCode);
        }
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    private void confirm() {
        PromptNetwork.sendToServer(new ElevatorContactEditPacket(this.pos, this.shortInput.getText(),
            this.longInput.getText(), this.doorControl));
        this.mc.displayGuiScreen(null);
    }
}
