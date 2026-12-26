/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink;

import net.minecraft.util.EnumFacing;

/** A link with a bulb that lights when it is used. */
public interface LinkBulb {

    float getGlow(float partialTicks);

    /** The way the link faces away from what it is stuck to, or null when it is gone. */
    EnumFacing bulbFacing();
}
