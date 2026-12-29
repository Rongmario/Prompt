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
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.equipment.potatoCannon.AllPotatoProjectileTypes;
import zone.rong.prompt.content.equipment.potatoCannon.PotatoProjectileEntity;
import zone.rong.prompt.content.equipment.potatoCannon.PotatoProjectileType;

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
        orient(entity, x, y, z, partialTicks);
        this.bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        Minecraft.getMinecraft().getRenderItem()
            .renderItem(ammo, ItemCameraTransforms.TransformType.GROUND);
        GlStateManager.disableRescaleNormal();
        GlStateManager.popMatrix();
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    /** Sticks as it hit, flies point first, or tumbles about the line of sight. */
    private void orient(PotatoProjectileEntity entity, double x, double y, double z, float partialTicks) {
        Entity struck = entity.getRidingEntity();
        if (struck != null) {
            GlStateManager.rotate(degrees(MathHelper.atan2(entity.posX - struck.posX, entity.posZ - struck.posZ)),
                0, 1, 0);
            return;
        }
        float ticks = entity.ticksExisted + partialTicks;
        // Each shot gets its own spin, so a spread does not turn as one.
        int random = System.identityHashCode(entity) * 31 & Integer.MAX_VALUE;
        PotatoProjectileType type = AllPotatoProjectileTypes.find(entity.getAmmo());
        int spin = type == null ? 0 : type.getFlightSpin();
        if (spin != 0) {
            double flat = Math.sqrt(entity.motionX * entity.motionX + entity.motionZ * entity.motionZ);
            GlStateManager.rotate(degrees(MathHelper.atan2(entity.motionX, entity.motionZ)), 0, 1, 0);
            GlStateManager.rotate(270 + degrees(MathHelper.atan2(entity.motionY, -flat)), 1, 0, 0);
            GlStateManager.rotate(ticks * 20 * spin + random % 360, 0, 1, 0);
            // The sprites of vanilla food point up and to one side.
            GlStateManager.rotate(-140, 0, 0, 1);
            return;
        }
        Entity viewer = this.renderManager.renderViewEntity;
        double eye = y - (viewer == null ? 0 : viewer.getEyeHeight());
        GlStateManager.rotate(degrees(MathHelper.atan2(x, z)) + 180, 0, 1, 0);
        GlStateManager.rotate(degrees(MathHelper.atan2(eye, Math.sqrt(x * x + z * z))), 1, 0, 0);
        GlStateManager.rotate(ticks * 2 * (random % 16), 0, 0, 1);
        GlStateManager.rotate(ticks * (random % 32), 1, 0, 0);
    }

    private static float degrees(double radians) {
        return (float) Math.toDegrees(radians);
    }

    @Override
    protected ResourceLocation getEntityTexture(PotatoProjectileEntity entity) {
        return TextureMap.LOCATION_BLOCKS_TEXTURE;
    }
}
