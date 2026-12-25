/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.base;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;

/**
 * A component made of two shaft halves that are driven independently, so which side the rotation
 * came in on changes what comes out.
 */
public class DirectionalShaftHalvesBlockEntity extends KineticBlockEntity {

    /**
     * Which face the source sits on.
     *
     * @throws NullPointerException when there is no source, so check {@link #hasSource()} first
     */
    public EnumFacing getSourceFacing() {
        BlockPos localSource = this.source.subtract(this.pos);
        return EnumFacing.getFacingFromVector(localSource.getX(), localSource.getY(), localSource.getZ());
    }
}
