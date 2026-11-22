/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.transmission;

import net.minecraft.util.EnumFacing;
import zone.rong.prompt.content.kinetics.base.DirectionalShaftHalvesBlockEntity;

/**
 * A component that can treat its two halves differently, which is how a clutch cuts rotation and a
 * gearshift reverses it.
 */
public abstract class SplitShaftBlockEntity extends DirectionalShaftHalvesBlockEntity {

    /**
     * What happens to the rotation on its way out of the given face. 1 passes it through, -1
     * reverses it, 0 stops it.
     */
    public abstract float getRotationSpeedModifier(EnumFacing face);
}
