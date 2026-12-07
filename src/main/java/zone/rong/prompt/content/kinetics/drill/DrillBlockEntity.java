/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.drill;

import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.kinetics.base.BlockBreakingKineticBlockEntity;

/**
 * All the behaviour is in {@link BlockBreakingKineticBlockEntity}. The drill only says where.
 *
 * <p>Create also has a cobblestone generator fast path that hands drops straight to a belt, a
 * hopper or a chute below. None of those are ported, so it is left out.
 */
public class DrillBlockEntity extends BlockBreakingKineticBlockEntity {

    @Override
    protected BlockPos getBreakingPos() {
        return this.pos.offset(this.getBlockState().getValue(DrillBlock.FACING));
    }
}
