/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.goggles;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** A block whose overlay is that of another block, as the parts of a large structure are. */
public interface IProxyHoveringInformation {

    BlockPos getInformationSource(World world, BlockPos pos, IBlockState state);
}
