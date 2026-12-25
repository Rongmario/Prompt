/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.equipment.blueprint.BlueprintEntity;

/**
 * The sheet on its wall, floor or ceiling and the nine items drawn on it.
 */
@SideOnly(Side.CLIENT)
public class BlueprintRenderer extends Render<BlueprintEntity> {

    private static final ResourceLocation TEXTURE =
        new ResourceLocation(Prompt.ID, "textures/entity/blueprint_small.png");

    public BlueprintRenderer(RenderManager manager) {
        super(manager);
    }

    @Override
    public void doRender(BlueprintEntity entity, double x, double y, double z, float entityYaw,
                         float partialTicks) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(-entity.rotationYaw, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(entity.rotationPitch, 1.0F, 0.0F, 0.0F);
        GlStateManager.translate(0.0D, 0.0D, 0.03125D);

        this.bindTexture(TEXTURE);
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(7, DefaultVertexFormats.POSITION_TEX);
        buffer.pos(-0.5D, -0.5D, 0.0D).tex(0.0D, 1.0D).endVertex();
        buffer.pos(0.5D, -0.5D, 0.0D).tex(1.0D, 1.0D).endVertex();
        buffer.pos(0.5D, 0.5D, 0.0D).tex(1.0D, 0.0D).endVertex();
        buffer.pos(-0.5D, 0.5D, 0.0D).tex(0.0D, 0.0D).endVertex();
        tessellator.draw();

        GlStateManager.translate(0.0D, 0.0D, 0.01D);
        // Squashed flat, so a block's icon does not poke through the sheet.
        GlStateManager.scale(0.25F, 0.25F, 0.0009765625F);
        for (int slot = 0; slot < BlueprintEntity.SLOTS; slot++) {
            ItemStack ghost = entity.getGhost(slot);
            if (ghost.isEmpty()) {
                continue;
            }
            GlStateManager.pushMatrix();
            GlStateManager.translate(slot % 3 - 1.0D, 1.0D - slot / 3, 0.0D);
            Minecraft.getMinecraft().getRenderItem()
                .renderItem(ghost, ItemCameraTransforms.TransformType.GUI);
            GlStateManager.popMatrix();
        }

        GlStateManager.popMatrix();
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    @Override
    protected ResourceLocation getEntityTexture(BlueprintEntity entity) {
        return TEXTURE;
    }
}
