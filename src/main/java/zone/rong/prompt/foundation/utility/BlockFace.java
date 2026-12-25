/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.utility;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;

/** One face of one block: where something is attached, and which way it points. */
public record BlockFace(BlockPos pos, EnumFacing face) {

    public static BlockFace read(NBTTagCompound tag) {
        return new BlockFace(BlockPos.fromLong(tag.getLong("Pos")),
            EnumFacing.byIndex(tag.getInteger("Face")));
    }

    /** The block this face is up against. */
    public BlockPos connectedPos() {
        return this.pos.offset(this.face);
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setLong("Pos", this.pos.toLong());
        tag.setInteger("Face", this.face.getIndex());
        return tag;
    }
}
