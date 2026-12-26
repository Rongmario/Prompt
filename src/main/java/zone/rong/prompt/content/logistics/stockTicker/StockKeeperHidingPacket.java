/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.stockTicker;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.infrastructure.network.BlockEntityConfigurationPacket;

/** Which categories the sender keeps folded away. */
public class StockKeeperHidingPacket
    extends BlockEntityConfigurationPacket<StockTickerBlockEntity> {

    private static final int LIMIT = 256;

    private List<Integer> hidden;

    public StockKeeperHidingPacket() {
        super(StockTickerBlockEntity.class);
    }

    public StockKeeperHidingPacket(BlockPos pos, List<Integer> hidden) {
        super(StockTickerBlockEntity.class, pos);
        this.hidden = hidden;
    }

    @Override
    protected double maxRange() {
        return 12;
    }

    @Override
    protected void writeSettings(PacketBuffer buffer) {
        buffer.writeVarInt(this.hidden.size());
        this.hidden.forEach(buffer::writeInt);
    }

    @Override
    protected void readSettings(PacketBuffer buffer) {
        this.hidden = new ArrayList<>();
        for (int left = Math.min(buffer.readVarInt(), LIMIT); left > 0; left--) {
            this.hidden.add(buffer.readInt());
        }
    }

    @Override
    protected void applySettings(EntityPlayer player, StockTickerBlockEntity ticker) {
        ticker.setHiddenCategories(player.getUniqueID(), this.hidden);
    }
}
