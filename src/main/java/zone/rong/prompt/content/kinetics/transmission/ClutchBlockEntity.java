/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.transmission;

import net.minecraft.util.EnumFacing;

/**
 * Cuts rotation on the far side while powered.
 */
public class ClutchBlockEntity extends SplitShaftBlockEntity {

    @Override
    public float getRotationSpeedModifier(EnumFacing face) {
        if (this.hasSource() && face != this.getSourceFacing()
            && this.getBlockState().getValue(GearshiftBlock.POWERED)) {
            return 0;
        }
        return 1;
    }
}
