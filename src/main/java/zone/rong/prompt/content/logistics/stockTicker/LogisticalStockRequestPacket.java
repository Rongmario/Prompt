/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.stockTicker;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** The open stock keeper screen asking for a fresh list of what the network holds. */
public class LogisticalStockRequestPacket extends PromptPacket {

    private BlockPos pos;

    public LogisticalStockRequestPacket() {}

    public LogisticalStockRequestPacket(BlockPos pos) {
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
        if (sender instanceof EntityPlayerMP player
            && player.openContainer instanceof StockKeeperContainer container
            && container.ticker.getPos().equals(this.pos) && container.canInteractWith(player)) {
            container.ticker.sendStockTo(player);
        }
    }
}
