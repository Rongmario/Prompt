/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.backport.util;

import net.minecraft.nbt.NBTTagCompound;
import zone.rong.prompt.backport.codec.NbtCodec;

/**
 * The single-valued type, for a component whose presence is the whole payload.
 */
public enum Unit {

    INSTANCE;

    public static final NbtCodec<Unit> CODEC = NbtCodec.of(unit -> new NBTTagCompound(), tag -> INSTANCE);

}
