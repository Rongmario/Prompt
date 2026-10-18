/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.backport.util;

import com.mojang.serialization.Codec;

/**
 * The single-valued type, for a component whose presence is the whole payload.
 */
public enum Unit {

    INSTANCE;

    public static final Codec<Unit> CODEC = Codec.unit(INSTANCE);

}
