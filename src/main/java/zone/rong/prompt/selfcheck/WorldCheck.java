/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;

/**
 * One area's in-world check. It gets a plot of flat ground to itself, so it can neither read nor
 * overwrite what another check built.
 */
public interface WorldCheck {

    /** A plot runs this far along X and Z from its corner. */
    int PLOT_SIZE = 24;

    /** Puts blocks down. The world then ticks for about seven seconds. */
    void build(WorldServer world, BlockPos plot);

    /** Reads the plot back. Anything wrong goes in the list, and so does anything thrown. */
    void read(WorldServer world, BlockPos plot, List<String> failures);
}
