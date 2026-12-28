/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.client.event.RenderSpecificHandEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import zone.rong.prompt.AllItems;
import zone.rong.prompt.Prompt;

/** A netherite tank's wearer sees the suit's sleeve on their bare arm. */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = Prompt.ID, value = Side.CLIENT)
public final class NetheriteBacktankFirstPersonRenderer {

    private static final ResourceLocation SLEEVE =
        new ResourceLocation(Prompt.ID, "textures/models/armor/netherite_diving_arm.png");

    private NetheriteBacktankFirstPersonRenderer() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void renderArm(RenderSpecificHandEvent event) {
        Minecraft client = Minecraft.getMinecraft();
        EntityPlayerSP player = client.player;
        if (event.getHand() != EnumHand.MAIN_HAND || !event.getItemStack().isEmpty() || player.isInvisible()
            || player.getItemStackFromSlot(EntityEquipmentSlot.CHEST).getItem() != AllItems.NETHERITE_BACKTANK.get()) {
            return;
        }
        event.setCanceled(true);
        RenderPlayer renderer = client.getRenderManager().getSkinMap().get(player.getSkinType());
        ModelPlayer model = renderer.getMainModel();
        boolean right = player.getPrimaryHand() == EnumHandSide.RIGHT;
        float side = right ? 1.0F : -1.0F;
        float swing = event.getSwingProgress();
        float root = MathHelper.sqrt(swing);

        GlStateManager.pushMatrix();
        // The same path the game swings a bare arm along.
        GlStateManager.translate(side * (-0.3F * MathHelper.sin(root * (float) Math.PI) + 0.64000005F),
            0.4F * MathHelper.sin(root * (float) Math.PI * 2) - 0.6F - event.getEquipProgress() * 0.6F,
            -0.4F * MathHelper.sin(swing * (float) Math.PI) - 0.71999997F);
        GlStateManager.rotate(side * 45.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(side * MathHelper.sin(root * (float) Math.PI) * 70.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(side * MathHelper.sin(swing * swing * (float) Math.PI) * -20.0F, 0.0F, 0.0F, 1.0F);
        GlStateManager.translate(side * -1.0F, 3.6F, 3.5F);
        GlStateManager.rotate(side * 120.0F, 0.0F, 0.0F, 1.0F);
        GlStateManager.rotate(200.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.rotate(side * -135.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.translate(side * 5.6F, 0.0F, 0.0F);

        client.getTextureManager().bindTexture(SLEEVE);
        model.swingProgress = 0.0F;
        model.isSneak = false;
        model.setRotationAngles(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0625F, player);
        ModelRenderer arm = right ? model.bipedRightArmwear : model.bipedLeftArmwear;
        arm.rotateAngleX = 0.0F;
        float lightX = OpenGlHelper.lastBrightnessX;
        float lightY = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
        GlStateManager.disableCull();
        arm.render(0.0625F);
        GlStateManager.enableCull();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightX, lightY);
        GlStateManager.popMatrix();
    }
}
