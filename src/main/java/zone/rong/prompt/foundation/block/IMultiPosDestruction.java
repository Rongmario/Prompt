/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.block;

import java.util.Collection;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** A block that shows the cracks of one of its cells on others too. */
public interface IMultiPosDestruction {

    Collection<BlockPos> getExtraDestructionPositions(World world, BlockPos pos, IBlockState state);
}
