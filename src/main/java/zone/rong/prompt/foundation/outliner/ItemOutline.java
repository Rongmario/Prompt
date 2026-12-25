/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.outliner;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;

@SideOnly(Side.CLIENT)
class ItemOutline extends Outline {

    private final Vec3d pos;
    private final ItemStack stack;

    ItemOutline(Vec3d pos, ItemStack stack) {
        this.pos = pos;
        this.stack = stack;
    }

    /** Drawn at once, since item models go through vanilla's renderer. */
    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, Vec3d camera, Vec3d eye,
                       float partialTicks) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(this.pos.x - camera.x, this.pos.y - camera.y,
            this.pos.z - camera.z);
        GlStateManager.scale(this.params.alpha, this.params.alpha, this.params.alpha);
        RenderHelper.enableStandardItemLighting();
        Minecraft.getMinecraft().getRenderItem().renderItem(this.stack,
            ItemCameraTransforms.TransformType.FIXED);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
    }
}
