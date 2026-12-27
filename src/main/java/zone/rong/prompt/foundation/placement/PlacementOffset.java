/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.placement;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.function.Consumer;

/** Where a helper would put the held block, and what runs once it is there. */
public record PlacementOffset(BlockPos pos, IBlockState state, Consumer<World> after) {

    public PlacementOffset(BlockPos pos, IBlockState state) {
        this(pos, state, world -> {});
    }
}
