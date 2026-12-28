/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.utility;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import org.jspecify.annotations.Nullable;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** The heartbeat {@link ServerSpeedProvider} times. */
public class ServerSpeedPacket extends PromptPacket {

    @Override
    public void write(PacketBuffer buffer) {}

    @Override
    public void read(PacketBuffer buffer) {}

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        ServerSpeedProvider.onSync();
    }
}
