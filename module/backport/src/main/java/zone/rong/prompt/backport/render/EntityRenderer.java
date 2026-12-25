/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.render;

import net.minecraft.entity.Entity;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * An entity renderer with modern Minecraft's signature, the counterpart to
 * {@link BlockEntityRenderer}.
 *
 * <p>The pose is already translated to the entity, so geometry is written in entity-local
 * coordinates. Vertices go into the shared {@link BufferSource} rather than being drawn at once.
 */
@SideOnly(Side.CLIENT)
public abstract class EntityRenderer<T extends Entity> {

    public abstract void render(T entity, float yaw, float partialTick, PoseStack pose,
                                MultiBufferSource buffer, int packedLight);

    /**
     * Whether to draw the entity at all this frame. Checked before the pose is pushed, so a
     * renderer that has nothing ready can say so cheaply.
     */
    public boolean shouldRender(T entity) {
        return true;
    }
}
