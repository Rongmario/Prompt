/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions;

import net.minecraft.block.state.IBlockState;

/**
 * A block that knows how to turn its own state about an axis other than Y, which vanilla's
 * {@code withRotation} cannot do.
 */
public interface TransformableBlock {

    IBlockState transform(IBlockState state, StructureTransform transform);
}
