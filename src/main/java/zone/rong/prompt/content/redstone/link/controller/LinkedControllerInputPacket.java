/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.link.controller;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.EnumHand;
import zone.rong.prompt.content.redstone.link.RedstoneLinkNetworkHandler.FrequencyPair;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/**
 * Which of a controller's keys a player is holding, sent every few ticks while any is down.
 */
public class LinkedControllerInputPacket extends PromptPacket {

    private List<Integer> slots = new ArrayList<>();

    private boolean down;

    public LinkedControllerInputPacket() {}

    public LinkedControllerInputPacket(List<Integer> slots, boolean down) {
        this.slots = slots;
        this.down = down;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBoolean(this.down);
        buffer.writeVarInt(this.slots.size());
        for (int slot : this.slots) {
            buffer.writeVarInt(slot);
        }
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.down = buffer.readBoolean();
        int count = buffer.readVarInt();
        this.slots = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            this.slots.add(buffer.readVarInt());
        }
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender == null) {
            return;
        }
        ItemStack held = sender.getHeldItem(EnumHand.MAIN_HAND);
        if (!(held.getItem() instanceof LinkedControllerItem)) {
            held = sender.getHeldItem(EnumHand.OFF_HAND);
        }
        if (!(held.getItem() instanceof LinkedControllerItem)) {
            return;
        }
        List<FrequencyPair> frequencies =
            LinkedControllerItem.getFrequencies(held, this.slots);
        if (frequencies.isEmpty()) {
            return;
        }
        LinkedControllerServerHandler.receivePressed(sender.world,
            sender.getPosition(), sender.getUniqueID(), frequencies, this.down);
    }
}
