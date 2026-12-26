/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.packagePort;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.content.logistics.chainConveyor.ChainConveyorBlockEntity;
import zone.rong.prompt.content.logistics.packagePort.frogport.FrogportBlockEntity;
import zone.rong.prompt.infrastructure.config.LogisticsConfig;
import zone.rong.prompt.infrastructure.network.BlockEntityConfigurationPacket;

/** Aims a freshly placed frogport at the spot picked before placing it. */
public class PackagePortPlacementPacket
    extends BlockEntityConfigurationPacket<FrogportBlockEntity> {

    private BlockPos relativePos;

    private float chainPos;

    private BlockPos connection;

    public PackagePortPlacementPacket() {
        super(FrogportBlockEntity.class);
    }

    public PackagePortPlacementPacket(BlockPos pos, BlockPos relativePos, float chainPos,
                                      BlockPos connection) {
        super(FrogportBlockEntity.class, pos);
        this.relativePos = relativePos;
        this.chainPos = chainPos;
        this.connection = connection;
    }

    @Override
    protected void writeSettings(PacketBuffer buffer) {
        buffer.writeBlockPos(this.relativePos);
        buffer.writeFloat(this.chainPos);
        buffer.writeBlockPos(this.connection);
    }

    @Override
    protected void readSettings(PacketBuffer buffer) {
        this.relativePos = buffer.readBlockPos();
        this.chainPos = buffer.readFloat();
        this.connection = buffer.readBlockPos();
    }

    @Override
    protected void applySettings(EntityPlayer player, FrogportBlockEntity port) {
        PackagePortTarget.Chain target = new PackagePortTarget.Chain(this.relativePos,
            this.chainPos, this.connection, false);
        Vec3d location = target.getExactTargetLocation(player.world, port.getPos());
        Vec3d from = new Vec3d(port.getPos()).add(0.5D, 0, 0.5D);
        if (location == null
            || location.distanceTo(from) > LogisticsConfig.PACKAGE_PORT_RANGE + 2) {
            return;
        }
        // Or the port would take the chain to have turned round since it was aimed.
        if (player.world.getTileEntity(port.getPos().add(this.relativePos))
            instanceof ChainConveyorBlockEntity wheel) {
            target.flipped = wheel.getSpeed() < 0;
        }
        port.setTarget(target);
        port.use(player);
    }
}
