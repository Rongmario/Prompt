/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.chainConveyor;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.infrastructure.config.KineticsConfig;
import zone.rong.prompt.infrastructure.network.BlockEntityConfigurationPacket;

/** Sent while a player hangs from a chain, so the server neither hurts nor kicks them for it. */
public class ChainConveyorRidingPacket
    extends BlockEntityConfigurationPacket<ChainConveyorBlockEntity> {

    public ChainConveyorRidingPacket() {
        super(ChainConveyorBlockEntity.class);
    }

    public ChainConveyorRidingPacket(BlockPos wheel) {
        super(ChainConveyorBlockEntity.class, wheel);
    }

    @Override
    protected double maxRange() {
        return KineticsConfig.MAX_CHAIN_CONVEYOR_LENGTH * 2;
    }

    @Override
    protected void writeSettings(PacketBuffer buffer) {}

    @Override
    protected void readSettings(PacketBuffer buffer) {}

    @Override
    protected void applySettings(EntityPlayer player, ChainConveyorBlockEntity wheel) {
        player.fallDistance = 0;
        if (player instanceof EntityPlayerMP server) {
            server.connection.floatingTickCount = 0;
        }
    }
}
