/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.ITextComponent;

import zone.rong.prompt.content.trains.station.StationActionPacket;
import zone.rong.prompt.content.trains.station.StationActionPacket.Action;
import zone.rong.prompt.content.trains.station.StationScreenPacket;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/** Names a station, builds and takes apart trains there, and labels the one standing. */
public class StationScreen extends ButtonScreen {

    private static final String[] ICONS = { "traditional", "electric", "modern" };

    /** How often an open screen asks again, so bogeys placed or trains arriving show up. */
    private static final int REFRESH = 20;

    private StationScreenPacket state;
    private String name;
    private String trainName;
    private int ticks;

    public StationScreen(StationScreenPacket state) {
        this.state = state;
        this.name = state.name;
        this.trainName = state.trainName;
    }

    /** Takes the station's answer, keeping whatever is half typed. */
    public void update(StationScreenPacket answer) {
        if (!answer.pos.equals(this.state.pos)) {
            return;
        }
        if (this.name.equals(this.state.name)) {
            this.name = answer.name;
        }
        if (this.trainName.equals(this.state.trainName)) {
            this.trainName = answer.trainName;
        }
        boolean changed = this.state.assembling != answer.assembling
            || this.state.trainPresent != answer.trainPresent
            || !this.state.trainIcon.equals(answer.trainIcon)
            || this.state.autoSchedule != answer.autoSchedule
            || this.state.trainColor != answer.trainColor
            || this.state.doorControl != answer.doorControl;
        this.state = answer;
        if (changed) {
            this.initGui();
        }
    }

    @Override
    public void initGui() {
        this.setWindowSize(200, 148);
        super.initGui();
    }

    @Override
    protected void build() {
        this.field(0, 14, 150, this.name, value -> this.name = value);
        this.button(154, 14, 46, I18n.format("gui.done"),
            () -> this.send(Action.RENAME, this.name));

        if (this.state.assembling) {
            this.button(0, 70, 96, I18n.format("prompt.station.assemble_train"),
                () -> this.send(Action.ASSEMBLE, ""));
            this.button(104, 70, 96, I18n.format("prompt.station.cancel"),
                () -> this.send(Action.STOP_ASSEMBLY, ""));
        } else if (this.state.trainPresent) {
            this.field(0, 48, 150, this.trainName, value -> this.trainName = value);
            this.button(154, 48, 46, I18n.format("gui.done"),
                () -> this.send(Action.NAME_TRAIN, this.trainName));
            String icon = this.state.trainIcon.substring(this.state.trainIcon.indexOf(':') + 1);
            this.button(0, 66, 96, I18n.format("prompt.station.icon_type") + ": " + icon,
                () -> this.send(Action.TRAIN_ICON, "prompt:" + next(icon)));
            this.button(104, 66, 96, I18n.format("prompt.station.train_map_color") + ": " + this.state.trainColor,
                () -> this.send(Action.TRAIN_COLOR, ""));
            this.button(0, 90, 200, I18n.format("prompt.station.disassemble_train"),
                () -> this.send(Action.DISASSEMBLE, ""));
        } else {
            this.button(0, 70, 200, I18n.format("prompt.station.create_train"),
                () -> this.send(Action.START_ASSEMBLY, ""));
            this.button(0, 88, 200, I18n.format("prompt.station.flip"),
                () -> this.send(Action.FLIP, ""));
        }
        if (!this.state.assembling) {
            boolean waiting = this.state.autoSchedule;
            this.button(0, 112, 200,
                I18n.format(waiting ? "prompt.station.remove_schedule"
                    : "prompt.station.leave_schedule"),
                () -> this.send(waiting ? Action.TAKE_SCHEDULE : Action.LEAVE_SCHEDULE, ""));
        }
        this.button(0, 130, 120, I18n.format("prompt.contraption.door_control") + ": "
                + I18n.format("prompt." + this.state.doorControl.translationKey() + ".short"),
            () -> this.send(Action.DOOR_CONTROL, ""));
        this.button(124, 130, 76, I18n.format("prompt.station.close"),
            () -> this.mc.displayGuiScreen(null));
    }

    private static String next(String icon) {
        for (int i = 0; i < ICONS.length; i++) {
            if (ICONS[i].equals(icon)) {
                return ICONS[(i + 1) % ICONS.length];
            }
        }
        return ICONS[0];
    }

    private void send(Action action, String text) {
        PromptNetwork.sendToServer(new StationActionPacket(this.state.pos, action, text));
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (++this.ticks % REFRESH == 0) {
            this.send(Action.REFRESH, "");
        }
    }

    @Override
    protected void renderWindow(int mouseX, int mouseY, float partialTicks) {
        super.renderWindow(mouseX, mouseY, partialTicks);
        this.text(I18n.format(this.state.assembling ? "prompt.station.assembly_title"
            : "block.prompt.track_station"), 0, 2);
        if (this.state.assembling) {
            this.text(I18n.format("prompt.station.more_bogeys", this.state.bogeys)
                + ", " + this.state.length + " m", 0, 34);
            if (!this.state.error.isEmpty()) {
                ITextComponent error =
                    ITextComponent.Serializer.jsonToComponent(this.state.error);
                this.fontRenderer.drawSplitString(error.getFormattedText(), this.guiLeft,
                    this.guiTop + 90, 200, 0x902020);
            }
        } else if (!this.state.trainPresent) {
            this.text(I18n.format("prompt.station.idle"), 0, 40);
        }
    }
}
