/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.packagePort;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.infrastructure.network.BlockEntityConfigurationPacket;

/** The address and the send-only toggle, sent when the port's screen closes. */
public class PackagePortConfigurationPacket
    extends BlockEntityConfigurationPacket<PackagePortBlockEntity> {

    public static final int MAX_ADDRESS = 25;

    private String address;

    private boolean acceptsPackages;

    public PackagePortConfigurationPacket() {
        super(PackagePortBlockEntity.class);
    }

    public PackagePortConfigurationPacket(BlockPos pos, String address, boolean acceptsPackages) {
        super(PackagePortBlockEntity.class, pos);
        this.address = address;
        this.acceptsPackages = acceptsPackages;
    }

    @Override
    protected void writeSettings(PacketBuffer buffer) {
        buffer.writeString(this.address);
        buffer.writeBoolean(this.acceptsPackages);
    }

    @Override
    protected void readSettings(PacketBuffer buffer) {
        this.address = buffer.readString(MAX_ADDRESS);
        this.acceptsPackages = buffer.readBoolean();
    }

    @Override
    protected void applySettings(EntityPlayer player, PackagePortBlockEntity port) {
        port.configure(this.address, this.acceptsPackages);
    }
}
