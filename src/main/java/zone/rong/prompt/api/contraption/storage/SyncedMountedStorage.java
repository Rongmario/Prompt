/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.api.contraption.storage;

import net.minecraft.tileentity.TileEntity;

/** A storage whose contents can be seen from outside, so clients are told when they change. */
public interface SyncedMountedStorage {

    boolean isDirty();

    void markClean();

    /** Shows the contents on the client's copy of the block. */
    void afterSync(TileEntity blockEntity);
}
