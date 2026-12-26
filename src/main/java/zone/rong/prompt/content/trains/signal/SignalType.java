/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.signal;

import java.util.Locale;

import net.minecraft.util.IStringSerializable;

/**
 * An entry signal guards the block behind it. A cross signal holds a train until everything up to
 * the next entry signal is free, so it never stops in between.
 */
public enum SignalType implements IStringSerializable {

    ENTRY_SIGNAL, CROSS_SIGNAL;

    @Override
    public String getName() {
        return this.name().toLowerCase(Locale.ROOT);
    }
}
