/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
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
