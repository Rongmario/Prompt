/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions;

import net.minecraft.tileentity.TileEntity;

/**
 * A block entity whose own data has a direction in it, so moving the structure has to rewrite it.
 */
public interface TransformableBlockEntity {

    void transform(TileEntity blockEntity, StructureTransform transform);
}
