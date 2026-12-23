/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.logistics.depot;

import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/**
 * A player stepped on an ejector. Their own client throws them, so the server only has to fire the
 * ejector under them.
 */
public class EjectorTriggerPacket extends PromptPacket {

    private static final double MAX_RANGE = 20;

    private BlockPos pos;

    public EjectorTriggerPacket() {}

    public EjectorTriggerPacket(BlockPos pos) {
        this.pos = pos;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBlockPos(this.pos);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.pos = buffer.readBlockPos();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender == null || sender.isSpectator()
            || sender.getDistanceSq(this.pos) > MAX_RANGE * MAX_RANGE) {
            return;
        }
        if (sender.world.getTileEntity(this.pos) instanceof EjectorBlockEntity ejector) {
            ejector.activate();
        }
    }
}
