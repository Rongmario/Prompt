/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.level;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * A world that answers block state queries through a filter, so a ray trace can pretend a block is
 * not there.
 *
 * <p>Catnip's {@code RayTraceLevel}. It exists because vanilla's ray trace has no notion of
 * ignoring a position, and the caller that needs this is usually asking "what would I have hit if
 * the block I just placed were not in the way".
 */
public class RayTraceWorld extends DelegatingWorld {

    private final StateFilter filter;

    public RayTraceWorld(World world, StateFilter filter) {
        super(world);
        this.filter = filter;
    }

    @Override
    public IBlockState getBlockState(BlockPos pos) {
        return this.filter.filter(pos, this.world.getBlockState(pos));
    }

    @FunctionalInterface
    public interface StateFilter {

        IBlockState filter(BlockPos pos, IBlockState state);
    }
}
