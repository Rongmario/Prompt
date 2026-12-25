/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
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
