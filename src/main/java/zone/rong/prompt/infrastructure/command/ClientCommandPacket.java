/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.infrastructure.command;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import zone.rong.prompt.client.ClientCommands;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** The part of a command that only the player's own game can carry out. */
public class ClientCommandPacket extends PromptPacket {

    public enum Action {
        OVERLAY_SCREEN,
        OVERLAY_RESET,
        CLEAR_BUFFERS,
        HIGHLIGHT,
        DEBUG_INFO
    }

    public Action action = Action.OVERLAY_SCREEN;
    public BlockPos pos = BlockPos.ORIGIN;
    public String text = "";

    public ClientCommandPacket() {}

    public ClientCommandPacket(Action action) {
        this.action = action;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeEnumValue(this.action);
        buffer.writeBlockPos(this.pos);
        ByteBufUtils.writeUTF8String(buffer, this.text);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.action = buffer.readEnumValue(Action.class);
        this.pos = buffer.readBlockPos();
        this.text = ByteBufUtils.readUTF8String(buffer);
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        ClientCommands.run(this);
    }
}
