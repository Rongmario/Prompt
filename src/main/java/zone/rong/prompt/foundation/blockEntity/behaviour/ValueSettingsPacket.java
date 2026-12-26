/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.infrastructure.network.BlockEntityConfigurationPacket;

/** A click on a value box, or the value picked on its board. */
public class ValueSettingsPacket extends BlockEntityConfigurationPacket<SmartBlockEntity> {

    private int netId;
    /** Null for a value picked on the board. */
    private EnumHand hand;
    private EnumFacing side;
    private int row;
    private int value;
    private boolean ctrlDown;

    public ValueSettingsPacket() {
        super(SmartBlockEntity.class);
    }

    private ValueSettingsPacket(BlockPos pos, int netId, EnumHand hand, EnumFacing side, int row,
                                int value, boolean ctrlDown) {
        super(SmartBlockEntity.class, pos);
        this.netId = netId;
        this.hand = hand;
        this.side = side;
        this.row = row;
        this.value = value;
        this.ctrlDown = ctrlDown;
    }

    public static ValueSettingsPacket click(BlockPos pos, int netId, EnumHand hand,
                                            EnumFacing side) {
        return new ValueSettingsPacket(pos, netId, hand, side, 0, 0, false);
    }

    public static ValueSettingsPacket set(BlockPos pos, int netId, EnumFacing side,
                                          ValueSettings settings, boolean ctrlDown) {
        return new ValueSettingsPacket(pos, netId, null, side, settings.row(), settings.value(),
            ctrlDown);
    }

    @Override
    protected void writeSettings(PacketBuffer buffer) {
        buffer.writeByte(this.netId);
        buffer.writeByte(this.hand == null ? -1 : this.hand.ordinal());
        buffer.writeByte(this.side.getIndex());
        buffer.writeVarInt(this.row);
        buffer.writeVarInt(this.value);
        buffer.writeBoolean(this.ctrlDown);
    }

    @Override
    protected void readSettings(PacketBuffer buffer) {
        this.netId = buffer.readByte();
        int hand = buffer.readByte();
        this.hand = hand == 0 ? EnumHand.MAIN_HAND : hand == 1 ? EnumHand.OFF_HAND : null;
        this.side = EnumFacing.byIndex(buffer.readByte());
        this.row = buffer.readVarInt();
        this.value = buffer.readVarInt();
        this.ctrlDown = buffer.readBoolean();
    }

    @Override
    protected void applySettings(EntityPlayer player, SmartBlockEntity blockEntity) {
        for (BlockEntityBehaviour behaviour : blockEntity.getAllBehaviours()) {
            if (!(behaviour instanceof ValueSettingsBehaviour settings)
                || settings.netId() != this.netId || !settings.isActive()
                || !settings.mayInteract(player)) {
                continue;
            }
            if (this.hand != null) {
                settings.onShortInteract(player, this.hand, this.side);
            } else if (settings.acceptsValueSettings()) {
                settings.setValueSettings(player, new ValueSettings(this.row, this.value),
                    this.ctrlDown);
            }
            return;
        }
    }
}
