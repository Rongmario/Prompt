/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.mechanicalArm;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;

import zone.rong.prompt.infrastructure.network.BlockEntityConfigurationPacket;

/** The targets picked on the arm's item, sent once the arm stands. */
public class ArmPlacementPacket extends BlockEntityConfigurationPacket<ArmBlockEntity> {

    private static final int MAX_POINTS = 1024;

    private final List<BlockPos> targets = new ArrayList<>();
    private final List<Boolean> deposits = new ArrayList<>();

    public ArmPlacementPacket() {
        super(ArmBlockEntity.class);
    }

    public ArmPlacementPacket(BlockPos pos, List<BlockPos> targets, List<Boolean> deposits) {
        super(ArmBlockEntity.class, pos);
        this.targets.addAll(targets);
        this.deposits.addAll(deposits);
    }

    @Override
    protected void writeSettings(PacketBuffer buffer) {
        int count = Math.min(this.targets.size(), MAX_POINTS);
        buffer.writeVarInt(count);
        for (int index = 0; index < count; index++) {
            buffer.writeBlockPos(this.targets.get(index));
            buffer.writeBoolean(this.deposits.get(index));
        }
    }

    @Override
    protected void readSettings(PacketBuffer buffer) {
        int count = Math.min(buffer.readVarInt(), MAX_POINTS);
        for (int index = 0; index < count; index++) {
            this.targets.add(buffer.readBlockPos());
            this.deposits.add(buffer.readBoolean());
        }
    }

    @Override
    protected void applySettings(EntityPlayer player, ArmBlockEntity arm) {
        arm.setPoints(this.targets, this.deposits);
    }
}
