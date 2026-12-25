/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.logistics.box.PackageEntity;

/**
 * Draws a package as the box item it holds, standing on the ground and turned to its own yaw.
 */
@SideOnly(Side.CLIENT)
public class PackageRenderer extends Render<PackageEntity> {

    public PackageRenderer(RenderManager manager) {
        super(manager);
        this.shadowSize = 0.5F;
    }

    @Override
    public void doRender(PackageEntity entity, double x, double y, double z, float entityYaw,
                         float partialTicks) {
        ItemStack box = entity.getBox();
        if (box.isEmpty()) {
            return;
        }
        float yaw = entity.prevRotationYaw
            + (entity.rotationYaw - entity.prevRotationYaw) * partialTicks;

        GlStateManager.pushMatrix();
        // The item renderer centres the model, and the box stands on the model's floor.
        GlStateManager.translate(x, y + 0.5D, z);
        GlStateManager.rotate(-(yaw + 90.0F), 0.0F, 1.0F, 0.0F);
        GlStateManager.enableRescaleNormal();
        this.bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        Minecraft.getMinecraft().getRenderItem()
            .renderItem(box, ItemCameraTransforms.TransformType.NONE);
        GlStateManager.disableRescaleNormal();
        GlStateManager.popMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(PackageEntity entity) {
        return TextureMap.LOCATION_BLOCKS_TEXTURE;
    }
}
