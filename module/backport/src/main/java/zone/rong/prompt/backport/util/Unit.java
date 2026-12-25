/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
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
