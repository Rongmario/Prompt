/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.content.equipment.zapper.terrainzapper.WorldshaperItem;

/**
 * The worldshaper, whose core flares and accelerator whirls as it fires. In an inventory slot it
 * shows the block it places.
 */
@SideOnly(Side.CLIENT)
public final class WorldshaperItemRenderer extends CustomItemRenderer {

    private static float flare;
    private static float lastFlare;

    public static void tick() {
        lastFlare = flare;
        flare *= 0.8F;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player != null && mc.player.isSwingInProgress && mc.player.swingProgressInt == 0) {
            flare = 1;
        }
    }

    @Override
    public void renderByItem(ItemStack stack, float partialTicks) {
        Minecraft mc = Minecraft.getMinecraft();
        boolean held = mc.player != null
            && (mc.player.getHeldItem(EnumHand.MAIN_HAND) == stack || mc.player.getHeldItem(EnumHand.OFF_HAND) == stack);
        float seconds = (float) AnimationTickHolder.getRenderTime(partialTicks) / 20;
        float fired = held ? lastFlare + (flare - lastFlare) * partialTicks : 0;

        quads(this.base);
        float light = 15 * MathHelper.clamp(held ? fired : MathHelper.sin(seconds * 5), 0, 1);
        glow(AllPartialModels.WORLDSHAPER_CORE.get(), light);
        glow(AllPartialModels.WORLDSHAPER_CORE_GLOW.get(), light);

        GlStateManager.pushMatrix();
        GlStateManager.translate(0.5F, 0.345F, 0);
        GlStateManager.rotate((seconds * -25 + 360 * fired) % 360, 0, 0, 1);
        GlStateManager.translate(-0.5F, -0.345F, 0);
        quads(AllPartialModels.WORLDSHAPER_ACCELERATOR.get());
        GlStateManager.popMatrix();

        if (this.transform == TransformType.GUI && mc.world != null && WorldshaperItem.hasBlock(stack)) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(0.2F, 0.2F, 1.5F);
            GlStateManager.scale(0.4F, 0.4F, 0.4F);
            mc.getRenderItem().renderItem(new ItemStack(WorldshaperItem.getBlock(stack, mc.world).getBlock()),
                TransformType.GUI);
            GlStateManager.popMatrix();
        }
    }
}
