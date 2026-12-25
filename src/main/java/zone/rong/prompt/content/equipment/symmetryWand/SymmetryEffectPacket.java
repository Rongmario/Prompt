/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.symmetryWand;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.client.SymmetryPacketHandlers;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** A wand mirrored something, so a line of dust runs from its mirror to each of the blocks. */
public class SymmetryEffectPacket extends PromptPacket {

    private BlockPos mirror;
    private List<BlockPos> positions;

    public SymmetryEffectPacket() {}

    public SymmetryEffectPacket(BlockPos mirror, List<BlockPos> positions) {
        this.mirror = mirror;
        this.positions = positions;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBlockPos(this.mirror);
        buffer.writeVarInt(this.positions.size());
        this.positions.forEach(buffer::writeBlockPos);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.mirror = buffer.readBlockPos();
        int count = buffer.readVarInt();
        this.positions = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            this.positions.add(buffer.readBlockPos());
        }
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        SymmetryPacketHandlers.drawEffects(this.mirror, this.positions);
    }
}
