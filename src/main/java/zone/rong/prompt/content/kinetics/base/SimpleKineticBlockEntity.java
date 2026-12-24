/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.base;

import net.minecraft.util.math.AxisAlignedBB;

/**
 * The block entity for a component that only passes rotation along and holds nothing else.
 */
public class SimpleKineticBlockEntity extends KineticBlockEntity {

    /** A large cogwheel reaches half a block past its own. */
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.pos).grow(1.0D);
    }
}
