/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.level;

import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * What a {@link VirtualWorld} answers when its store holds nothing at a position.
 */
@FunctionalInterface
public interface ReadThrough {

    /** Nothing outside the store exists. A captured structure floating in the void. */
    ReadThrough AIR = (world, pos) -> Blocks.AIR.getDefaultState();

    /** The store is an overlay on the real world. A simulated block placement. */
    ReadThrough DELEGATE = World::getBlockState;

    IBlockState miss(World delegate, BlockPos pos);

    /** Everything outside the store is one block. A schematic over a flat plane. */
    static ReadThrough constant(IBlockState state) {
        return (world, pos) -> state;
    }
}
