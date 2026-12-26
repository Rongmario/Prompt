/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.infrastructure.network;

import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.foundation.blockEntity.SyncedBlockEntity;

/**
 * A player changing something on a block entity. The client only says which one, so whether the
 * player may touch it is decided here for every such packet.
 */
public abstract class BlockEntityConfigurationPacket<T extends SyncedBlockEntity>
    extends PromptPacket {

    /** How much further than their reach a player may be from the block. */
    private static final double SLACK = 20.0D;

    private final Class<T> type;

    private BlockPos pos;

    protected BlockEntityConfigurationPacket(Class<T> type) {
        this.type = type;
    }

    protected BlockEntityConfigurationPacket(Class<T> type, BlockPos pos) {
        this.type = type;
        this.pos = pos;
    }

    @Override
    public final void write(PacketBuffer buffer) {
        buffer.writeBlockPos(this.pos);
        this.writeSettings(buffer);
    }

    @Override
    public final void read(PacketBuffer buffer) {
        this.pos = buffer.readBlockPos();
        this.readSettings(buffer);
    }

    /** How far past the player's reach the block may be. */
    protected double maxRange() {
        return SLACK;
    }

    protected void writeSettings(PacketBuffer buffer) {}

    protected void readSettings(PacketBuffer buffer) {}

    protected abstract void applySettings(EntityPlayer player, T blockEntity);

    @Override
    public final void handle(@Nullable EntityPlayer sender) {
        if (sender == null || sender.isSpectator() || !sender.isAllowEdit()
            || !sender.world.isBlockLoaded(this.pos)) {
            return;
        }
        double range = this.maxRange()
            + sender.getEntityAttribute(EntityPlayer.REACH_DISTANCE).getAttributeValue();
        if (sender.getDistanceSqToCenter(this.pos) > range * range) {
            return;
        }
        TileEntity blockEntity = sender.world.getTileEntity(this.pos);
        if (this.type.isInstance(blockEntity)) {
            T target = this.type.cast(blockEntity);
            this.applySettings(sender, target);
            target.notifyUpdate();
        }
    }
}
