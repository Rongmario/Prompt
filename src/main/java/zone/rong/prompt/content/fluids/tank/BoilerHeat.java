/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.tank;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;

import zone.rong.prompt.content.processing.burner.BlazeBurnerBlock;
import zone.rong.prompt.content.processing.burner.HeatLevel;

/** What the block under a boiler gives: nothing, passive heat or one or two levels. */
public final class BoilerHeat {

    public static final int NONE = -1;
    public static final int PASSIVE = 0;

    private BoilerHeat() {}

    public static int of(IBlockState state) {
        Block block = state.getBlock();
        if (block instanceof BlazeBurnerBlock) {
            HeatLevel heat = state.getValue(BlazeBurnerBlock.HEAT_LEVEL);
            if (heat == HeatLevel.NONE) {
                return NONE;
            }
            if (heat.isAtLeast(HeatLevel.SEETHING)) {
                return 2;
            }
            return heat.isAtLeast(HeatLevel.FADING) ? 1 : PASSIVE;
        }
        return block == Blocks.MAGMA || block == Blocks.FIRE || block == Blocks.LAVA
            || block == Blocks.FLOWING_LAVA ? PASSIVE : NONE;
    }
}
