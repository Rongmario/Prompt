/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.stockTicker;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.infrastructure.network.BlockEntityConfigurationPacket;

/** One thing the category screen did. The server owns the list and the filters in it. */
public class StockKeeperCategoryPacket
    extends BlockEntityConfigurationPacket<StockTickerBlockEntity> {

    public enum Action {
        EDIT, FINISH, DELETE, MOVE
    }

    private static final int NAME_LENGTH = 28;

    private Action action;

    private int index;

    private int target;

    private String name;

    public StockKeeperCategoryPacket() {
        super(StockTickerBlockEntity.class);
    }

    public StockKeeperCategoryPacket(BlockPos pos, Action action, int index, int target,
                                     String name) {
        super(StockTickerBlockEntity.class, pos);
        this.action = action;
        this.index = index;
        this.target = target;
        this.name = name;
    }

    @Override
    protected void writeSettings(PacketBuffer buffer) {
        buffer.writeEnumValue(this.action);
        buffer.writeInt(this.index);
        buffer.writeInt(this.target);
        buffer.writeString(this.name);
    }

    @Override
    protected void readSettings(PacketBuffer buffer) {
        this.action = buffer.readEnumValue(Action.class);
        this.index = buffer.readInt();
        this.target = buffer.readInt();
        this.name = buffer.readString(NAME_LENGTH);
    }

    @Override
    protected void applySettings(EntityPlayer player, StockTickerBlockEntity ticker) {
        if (!(player.openContainer instanceof StockKeeperCategoryContainer menu)
            || menu.ticker != ticker) {
            return;
        }
        switch (this.action) {
            case EDIT -> menu.startEditing(this.index);
            case FINISH -> menu.finishEditing(this.name);
            case DELETE -> menu.delete(this.index);
            case MOVE -> menu.move(this.index, this.target);
        }
    }
}
