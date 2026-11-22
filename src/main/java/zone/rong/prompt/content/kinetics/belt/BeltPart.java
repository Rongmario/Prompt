/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.belt;

import java.util.Locale;

import net.minecraft.util.IStringSerializable;

/**
 * Where a belt block sits in its run. A pulley is a middle segment with a shaft through it.
 */
public enum BeltPart implements IStringSerializable {
    START, MIDDLE, END, PULLEY;

    private final String name = this.name().toLowerCase(Locale.ROOT);

    @Override
    public String getName() {
        return this.name;
    }
}
