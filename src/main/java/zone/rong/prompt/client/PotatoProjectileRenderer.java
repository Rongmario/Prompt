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
import zone.rong.prompt.content.equipment.potatoCannon.PotatoProjectileEntity;

/**
 * Draws the shot as the item it was fired as, tumbling as it flies.
 */
@SideOnly(Side.CLIENT)
public class PotatoProjectileRenderer extends Render<PotatoProjectileEntity> {

    public PotatoProjectileRenderer(RenderManager manager) {
        super(manager);
    }

    @Override
    public void doRender(PotatoProjectileEntity entity, double x, double y, double z,
                         float entityYaw, float partialTicks) {
        ItemStack ammo = entity.getAmmo();
        if (ammo.isEmpty()) {
            return;
        }

        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.enableRescaleNormal();
        GlStateManager.scale(0.7F, 0.7F, 0.7F);
        GlStateManager.rotate((entity.ticksExisted + partialTicks) * 20.0F, 1.0F, 0.0F, 1.0F);
        this.bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        Minecraft.getMinecraft().getRenderItem()
            .renderItem(ammo, ItemCameraTransforms.TransformType.GROUND);
        GlStateManager.disableRescaleNormal();
        GlStateManager.popMatrix();
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    @Override
    protected ResourceLocation getEntityTexture(PotatoProjectileEntity entity) {
        return TextureMap.LOCATION_BLOCKS_TEXTURE;
    }
}
