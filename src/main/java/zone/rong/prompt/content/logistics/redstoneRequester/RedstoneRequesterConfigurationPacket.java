/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.redstoneRequester;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.logistics.packagerLink.GlobalLogisticsManager;
import zone.rong.prompt.infrastructure.network.BlockEntityConfigurationPacket;

/** What the requester screen holds besides its ghost items, sent as it closes. */
public class RedstoneRequesterConfigurationPacket
    extends BlockEntityConfigurationPacket<RedstoneRequesterBlockEntity> {

    private String address;

    private boolean allowPartial;

    private List<Integer> amounts;

    public RedstoneRequesterConfigurationPacket() {
        super(RedstoneRequesterBlockEntity.class);
    }

    public RedstoneRequesterConfigurationPacket(BlockPos pos, String address, boolean allowPartial,
                                                List<Integer> amounts) {
        super(RedstoneRequesterBlockEntity.class, pos);
        this.address = address;
        this.allowPartial = allowPartial;
        this.amounts = amounts;
    }

    @Override
    protected void writeSettings(PacketBuffer buffer) {
        buffer.writeString(this.address);
        buffer.writeBoolean(this.allowPartial);
        buffer.writeVarInt(this.amounts.size());
        this.amounts.forEach(buffer::writeVarInt);
    }

    @Override
    protected void readSettings(PacketBuffer buffer) {
        this.address = buffer.readString(64);
        this.allowPartial = buffer.readBoolean();
        this.amounts = new ArrayList<>();
        int size = buffer.readVarInt();
        for (int slot = 0;
            slot < Math.min(size, RedstoneRequesterBlockEntity.ORDER_SIZE); slot++) {
            this.amounts.add(buffer.readVarInt());
        }
    }

    @Override
    protected void applySettings(EntityPlayer player, RedstoneRequesterBlockEntity requester) {
        if (GlobalLogisticsManager.mayInteract(requester.behaviour.freqId, player)) {
            requester.configure(this.address, this.allowPartial, this.amounts);
        }
    }
}
