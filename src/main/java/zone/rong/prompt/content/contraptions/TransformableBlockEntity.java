/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions;

import net.minecraft.tileentity.TileEntity;

/**
 * A block entity whose own data has a direction in it, so moving the structure has to rewrite it.
 */
public interface TransformableBlockEntity {

    void transform(TileEntity blockEntity, StructureTransform transform);
}
