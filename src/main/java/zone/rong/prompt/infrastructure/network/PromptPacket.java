/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.infrastructure.network;

import javax.annotation.Nullable;

import io.netty.buffer.ByteBuf;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;

/**
 * One of Prompt's own packets.
 *
 * <p>{@link IMessage}'s raw {@link ByteBuf} is wrapped in a {@link PacketBuffer} here, so a
 * subclass gets the var-int, block position and item stack helpers rather than raw bytes.
 */
public abstract class PromptPacket implements IMessage {

    public abstract void write(PacketBuffer buffer);

    public abstract void read(PacketBuffer buffer);

    /**
     * Runs on the receiving side's main thread.
     *
     * @param sender the player who sent it, server side. Null on the client, where the sender is
     *               always the server
     */
    public abstract void handle(@Nullable EntityPlayer sender);

    @Override
    public final void toBytes(ByteBuf buffer) {
        this.write(new PacketBuffer(buffer));
    }

    @Override
    public final void fromBytes(ByteBuf buffer) {
        this.read(new PacketBuffer(buffer));
    }
}
