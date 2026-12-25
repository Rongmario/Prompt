/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.blockentity;

import net.minecraft.util.math.BlockPos;

/**
 * What a block tells its block entity about the world around it.
 */
public interface BlockEntityHooks {

    /** The block was broken or replaced. A contraption picking it up does not count. */
    void destroy();

    void onNeighborChanged(BlockPos neighborPos);
}
