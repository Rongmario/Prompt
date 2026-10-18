/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.backport.render;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Hands out a {@link VertexConsumer} per {@link RenderType}, as modern Minecraft's
 * {@code MultiBufferSource} does.
 *
 * @see BufferSource for the batching implementation
 */
@SideOnly(Side.CLIENT)
public interface MultiBufferSource {

    VertexConsumer getBuffer(RenderType type);

}
