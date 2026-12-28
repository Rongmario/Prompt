/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.entity;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.text.ITextComponent;
import zone.rong.prompt.client.TrainHud;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** A line for the plate above a driver's speed bar. */
public class TrainPromptPacket extends PromptPacket {

    /** How many marks the bar for coming into a station starts with. */
    public static final int BAR = 30;

    /** The line as JSON, unused while the bar shows. */
    private String text = "";

    private int remaining = -1;

    public TrainPromptPacket() {}

    public TrainPromptPacket(ITextComponent text) {
        this.text = ITextComponent.Serializer.componentToJson(text);
    }

    /** The bar that empties as a train is brought into a station, out of {@link #BAR}. */
    public TrainPromptPacket(int remaining) {
        this.remaining = remaining;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeString(this.text);
        buffer.writeByte(this.remaining);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.text = buffer.readString(32767);
        this.remaining = buffer.readByte();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (this.remaining >= 0) {
            TrainHud.approaching(this.remaining);
        } else {
            TrainHud.prompt(ITextComponent.Serializer.jsonToComponent(this.text));
        }
    }
}
