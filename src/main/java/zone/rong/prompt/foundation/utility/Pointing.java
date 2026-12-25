/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.utility;

import net.minecraft.util.IStringSerializable;

/**
 * Which way a block's face points once the block itself has been turned, used by the mechanical
 * crafters to say where they pass their items.
 */
public enum Pointing implements IStringSerializable {

    UP(0),
    LEFT(90),
    DOWN(180),
    RIGHT(270);

    private final int xRotation;

    Pointing(int xRotation) {
        this.xRotation = xRotation;
    }

    public int getXRotation() {
        return this.xRotation;
    }

    @Override
    public String getName() {
        return this.name().toLowerCase(java.util.Locale.ROOT);
    }
}
