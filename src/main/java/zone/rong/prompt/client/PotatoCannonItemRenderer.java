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
import zone.rong.prompt.content.equipment.potatoCannon.PotatoCannonItem;

/**
 * The potato cannon, whose cog turns and whirls as it fires. The held one kicks back, and the one in
 * an inventory slot shows what it will fire next.
 */
@SideOnly(Side.CLIENT)
public final class PotatoCannonItemRenderer extends CustomItemRenderer {

    /** How far the cannon in each hand has yet to come forward again. */
    private static final float[] recoil = new float[2];
    private static final float[] lastRecoil = new float[2];

    public static void tick() {
        for (int hand = 0; hand < recoil.length; hand++) {
            lastRecoil[hand] = recoil[hand];
            recoil[hand] *= 0.8F;
        }
    }

    public static void shoot(EnumHand hand) {
        recoil[hand.ordinal()] = 0.2F;
    }

    @Override
    public void renderByItem(ItemStack stack, float partialTicks) {
        Minecraft mc = Minecraft.getMinecraft();
        float kick = 0;
        if (mc.player != null) {
            for (EnumHand hand : EnumHand.values()) {
                if (mc.player.getHeldItem(hand) == stack) {
                    int side = hand.ordinal();
                    kick = lastRecoil[side] + (recoil[side] - lastRecoil[side]) * partialTicks;
                }
            }
        }

        GlStateManager.pushMatrix();
        if (this.firstPerson()) {
            GlStateManager.translate(0, 0, kick);
            GlStateManager.rotate(kick * 80, 1, 0, 0);
        }
        quads(this.base);
        float angle = (float) AnimationTickHolder.getRenderTime(partialTicks) * -2.5F
            + 360 * MathHelper.clamp(kick * 5, 0, 1);
        GlStateManager.translate(0.5F, 17 / 32.0F, 0);
        GlStateManager.rotate(angle % 360, 0, 0, 1);
        GlStateManager.translate(-0.5F, -17 / 32.0F, 0);
        quads(AllPartialModels.POTATO_CANNON_COG.get());
        GlStateManager.popMatrix();

        if (this.transform == TransformType.GUI && mc.player != null) {
            ItemStack ammo = PotatoCannonItem.findAmmo(mc.player);
            if (ammo != null) {
                GlStateManager.pushMatrix();
                GlStateManager.translate(0.25F, 0.25F, 1.5F);
                GlStateManager.scale(0.5F, 0.5F, 0.5F);
                mc.getRenderItem().renderItem(ammo, TransformType.GUI);
                GlStateManager.popMatrix();
            }
        }
    }
}
