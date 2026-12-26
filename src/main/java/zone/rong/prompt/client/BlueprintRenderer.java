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

/** The sheet on its wall, floor or ceiling and what each of its sections makes. */
@SideOnly(Side.CLIENT)
public class BlueprintRenderer extends Render<BlueprintEntity> {

    private static final ResourceLocation[] TEXTURES = { texture("small"), texture("medium"),
        texture("large") };

    public BlueprintRenderer(RenderManager manager) {
        super(manager);
    }

    private static ResourceLocation texture(String size) {
        return new ResourceLocation(Prompt.ID, "textures/entity/blueprint_" + size + ".png");
    }

    @Override
    public void doRender(BlueprintEntity entity, double x, double y, double z, float entityYaw,
                         float partialTicks) {
        int size = entity.size();
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(-entity.rotationYaw, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(entity.rotationPitch, 1.0F, 0.0F, 0.0F);
        GlStateManager.translate(0.0D, 0.0D, 0.03125D);

        this.bindTexture(this.getEntityTexture(entity));
        double half = size / 2.0;
        // The large sheet only takes up the top left of its texture.
        double edge = size == 3 ? 0.75 : 1;
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(7, DefaultVertexFormats.POSITION_TEX);
        buffer.pos(-half, -half, 0.0D).tex(0.0D, edge).endVertex();
        buffer.pos(half, -half, 0.0D).tex(edge, edge).endVertex();
        buffer.pos(half, half, 0.0D).tex(edge, 0.0D).endVertex();
        buffer.pos(-half, half, 0.0D).tex(0.0D, 0.0D).endVertex();
        tessellator.draw();

        GlStateManager.translate(0.0D, 0.0D, 0.01D);
        for (int section = 0; section < size * size; section++) {
            double column = section % size - (size - 1) / 2.0;
            double row = section / size - (size - 1) / 2.0;
            this.draw(entity.getStack(section, BlueprintEntity.DISPLAY), column, row, 0, 0.5F);
            this.draw(entity.getStack(section, BlueprintEntity.SECONDARY), column + 0.1625,
                row - 0.1625, 0.002, 0.3125F);
        }
        GlStateManager.popMatrix();
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    private void draw(ItemStack stack, double x, double y, double z, float scale) {
        if (stack.isEmpty()) {
            return;
        }
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        // Squashed flat, so a block's icon does not poke through the sheet.
        GlStateManager.scale(scale, scale, 0.0009765625F);
        Minecraft.getMinecraft().getRenderItem()
            .renderItem(stack, ItemCameraTransforms.TransformType.GUI);
        GlStateManager.popMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(BlueprintEntity entity) {
        return TEXTURES[entity.size() - 1];
    }
}
