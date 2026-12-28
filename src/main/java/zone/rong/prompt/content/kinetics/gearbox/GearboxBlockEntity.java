/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.gearbox;

import net.minecraft.util.EnumFacing;
import zone.rong.prompt.content.kinetics.base.DirectionalShaftHalvesBlockEntity;

/**
 * Redirects rotation between the four faces around its axis.
 */
public class GearboxBlockEntity extends DirectionalShaftHalvesBlockEntity {

    /**
     * What the gearbox does to rotation leaving {@code out}, given which face it came in on.
     *
     * <p>Static and free of world access so the rule can be checked on its own, which is worth it
     * because the parity case is not obvious.
     *
     * @return 1 to pass the rotation through, -1 to reverse it
     */
    public static float modifierFor(EnumFacing source, EnumFacing out) {
        if (out.getAxis() == source.getAxis()) {
            // Straight through on the far side, reversed on the near side.
            return out == source ? 1 : -1;
        }
        // Turning a corner reverses it, unless the two faces point the same way along their own
        // axes, which puts them on the same side of the central gear.
        return out.getAxisDirection() == source.getAxisDirection() ? -1 : 1;
    }

    @Override
    protected boolean isNoisy() {
        return false;
    }
}
