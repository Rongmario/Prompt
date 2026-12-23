/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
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
