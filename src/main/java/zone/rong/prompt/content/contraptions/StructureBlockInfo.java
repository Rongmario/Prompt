/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;

/**
 * One captured block: where it sits, what it is, and its block entity's data.
 *
 * <p>Modern Minecraft's {@code StructureTemplate.StructureBlockInfo}. 1.12.2 has
 * {@code Template.BlockInfo}, but its fields are not accessible and it carries a mutable position,
 * so a record of our own is both smaller and safer.
 *
 * @param pos   relative to the contraption's anchor once captured, absolute before that
 * @param nbt   the block entity's full data, or null when the block has none
 */
public record StructureBlockInfo(BlockPos pos, IBlockState state, @Nullable NBTTagCompound nbt) {

    public StructureBlockInfo at(BlockPos pos) {
        return new StructureBlockInfo(pos, this.state, this.nbt);
    }
}
