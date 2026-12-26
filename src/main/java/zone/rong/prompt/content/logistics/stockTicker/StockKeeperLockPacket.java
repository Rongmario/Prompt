/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.stockTicker;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.logistics.packagerLink.GlobalLogisticsManager;
import zone.rong.prompt.infrastructure.network.BlockEntityConfigurationPacket;

/** The owner of a network opening it to others or closing it. */
public class StockKeeperLockPacket
    extends BlockEntityConfigurationPacket<StockTickerBlockEntity> {

    private boolean lock;

    public StockKeeperLockPacket() {
        super(StockTickerBlockEntity.class);
    }

    public StockKeeperLockPacket(BlockPos pos, boolean lock) {
        super(StockTickerBlockEntity.class, pos);
        this.lock = lock;
    }

    @Override
    protected double maxRange() {
        return 12;
    }

    @Override
    protected void writeSettings(PacketBuffer buffer) {
        buffer.writeBoolean(this.lock);
    }

    @Override
    protected void readSettings(PacketBuffer buffer) {
        this.lock = buffer.readBoolean();
    }

    @Override
    protected void applySettings(EntityPlayer player, StockTickerBlockEntity ticker) {
        GlobalLogisticsManager.setLocked(ticker.behaviour.freqId, player, this.lock);
    }
}
