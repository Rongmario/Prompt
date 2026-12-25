/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.filter;

import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.EnumHand;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/**
 * The two switches on a filter, on their way to the item the player is holding.
 */
public class FilterSettingsPacket extends PromptPacket {

    private boolean blacklist;

    private boolean respectNbt;

    public FilterSettingsPacket() {}

    public FilterSettingsPacket(boolean blacklist, boolean respectNbt) {
        this.blacklist = blacklist;
        this.respectNbt = respectNbt;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBoolean(this.blacklist);
        buffer.writeBoolean(this.respectNbt);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.blacklist = buffer.readBoolean();
        this.respectNbt = buffer.readBoolean();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender == null) {
            return;
        }
        for (EnumHand hand : EnumHand.values()) {
            ItemStack held = sender.getHeldItem(hand);
            if (FilterItem.isFilter(held)) {
                FilterItem.setBlacklist(held, this.blacklist);
                FilterItem.setRespectNbt(held, this.respectNbt);
                return;
            }
        }
    }
}
