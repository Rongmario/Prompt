/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.render;

import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * A block entity renderer with modern Minecraft's signature, so a ported renderer reads unchanged.
 *
 * <p>Register one with {@link BlockEntityRenderers#register}, which wraps it in a 1.12.2
 * {@code TileEntitySpecialRenderer}.
 *
 * <p>The pose is already translated to the block, so geometry is written in block-local
 * coordinates. Nothing here issues a draw call: vertices go into the shared
 * {@link BufferSource} and are drawn once per frame per render type.
 */
@SideOnly(Side.CLIENT)
public abstract class BlockEntityRenderer<T extends TileEntity> {

    public abstract void render(T blockEntity, float partialTick, PoseStack pose,
                               MultiBufferSource buffer, int packedLight, int packedOverlay);

    /**
     * Whether to render even when the block itself is outside the view frustum, for a renderer
     * whose geometry reaches well beyond its own block. 1.12.2 calls this a global renderer.
     */
    public boolean shouldRenderOffScreen(T blockEntity) {
        return false;
    }

    /**
     * How far away this renderer means to draw, in blocks. Nothing reads it yet, so a renderer
     * draws as far as 1.12.2 asks the block entity to.
     */
    public int getViewDistance() {
        return 64;
    }

}
