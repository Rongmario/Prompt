/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.link.controller;

import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.redstone.link.RedstoneLinkBlockEntity;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** Gives one key the pair a link is tuned to. */
public class LinkedControllerBindPacket extends PromptPacket {

    private int key;

    private BlockPos link;

    public LinkedControllerBindPacket() {}

    public LinkedControllerBindPacket(int key, BlockPos link) {
        this.key = key;
        this.link = link;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeVarInt(this.key);
        buffer.writeBlockPos(this.link);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.key = buffer.readVarInt();
        this.link = buffer.readBlockPos();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender == null || sender.isSpectator() || !sender.isAllowEdit() || this.key < 0
            || this.key >= LinkedControllerItem.SLOTS || !sender.world.isBlockLoaded(this.link)
            || sender.getDistanceSqToCenter(this.link) > 100) {
            return;
        }
        ItemStack held = sender.getHeldItem(EnumHand.MAIN_HAND);
        if (!(held.getItem() instanceof LinkedControllerItem)) {
            held = sender.getHeldItem(EnumHand.OFF_HAND);
        }
        TileEntity blockEntity = sender.world.getTileEntity(this.link);
        if (held.getItem() instanceof LinkedControllerItem
            && blockEntity instanceof RedstoneLinkBlockEntity tuned) {
            LinkedControllerItem.setFrequencyItem(held, this.key * 2, tuned.getFirstFrequency());
            LinkedControllerItem.setFrequencyItem(held, this.key * 2 + 1,
                tuned.getSecondFrequency());
        }
    }
}
