/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.factoryBoard;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;

/** One panel, or for a link the block it is on. */
public record FactoryPanelPosition(BlockPos pos, PanelSlot slot) {

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setLong("Pos", this.pos.toLong());
        tag.setByte("Slot", (byte) this.slot.ordinal());
        return tag;
    }

    public static FactoryPanelPosition read(NBTTagCompound tag) {
        return new FactoryPanelPosition(BlockPos.fromLong(tag.getLong("Pos")),
            PanelSlot.byIndex(tag.getByte("Slot")));
    }

    public void write(PacketBuffer buffer) {
        buffer.writeBlockPos(this.pos);
        buffer.writeByte(this.slot.ordinal());
    }

    public static FactoryPanelPosition read(PacketBuffer buffer) {
        return new FactoryPanelPosition(buffer.readBlockPos(),
            PanelSlot.byIndex(buffer.readByte()));
    }
}
