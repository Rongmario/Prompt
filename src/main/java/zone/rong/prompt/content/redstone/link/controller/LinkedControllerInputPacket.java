/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.link.controller;

import net.minecraft.util.math.BlockPos;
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

    /** Set while the controller is used from a lectern. */
    private @Nullable BlockPos lectern;

    public LinkedControllerInputPacket() {}

    public LinkedControllerInputPacket(List<Integer> slots, boolean down,
                                       @Nullable BlockPos lectern) {
        this.slots = slots;
        this.down = down;
        this.lectern = lectern;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBoolean(this.down);
        buffer.writeBoolean(this.lectern != null);
        if (this.lectern != null) {
            buffer.writeBlockPos(this.lectern);
        }
        buffer.writeVarInt(this.slots.size());
        for (int slot : this.slots) {
            buffer.writeVarInt(slot);
        }
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.down = buffer.readBoolean();
        this.lectern = buffer.readBoolean() ? buffer.readBlockPos() : null;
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
        ItemStack held = this.controller(sender);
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

    private ItemStack controller(EntityPlayer sender) {
        if (this.lectern != null) {
            return sender.world.isBlockLoaded(this.lectern) && sender.world
                .getTileEntity(this.lectern) instanceof LecternControllerBlockEntity stand
                && stand.isUsedBy(sender) ? stand.getController() : ItemStack.EMPTY;
        }
        ItemStack held = sender.getHeldItem(EnumHand.MAIN_HAND);
        return held.getItem() instanceof LinkedControllerItem
            ? held : sender.getHeldItem(EnumHand.OFF_HAND);
    }
}
