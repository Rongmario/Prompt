/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.equipment.sandPaper.SandPaperItem;

/** Sand paper, with whatever it is polishing rubbing against it. */
@SideOnly(Side.CLIENT)
public final class SandPaperItemRenderer extends CustomItemRenderer {

    @Override
    public void renderByItem(ItemStack stack, float partialTicks) {
        ItemStack polished = SandPaperItem.polishing(stack);
        if (!polished.isEmpty()) {
            Minecraft mc = Minecraft.getMinecraft();
            EntityPlayerSP player = mc.player;
            float left = player == null ? 0 : player.getItemInUseCount() - partialTicks + 1;
            float bob = left / stack.getMaxItemUseDuration() < 0.8F
                ? -Math.abs(MathHelper.cos(left / 4 * (float) Math.PI) * 0.1F) : 0;
            GlStateManager.pushMatrix();
            // Raised and brought forward in a slot, crossing the paper anywhere else.
            if (this.transform == TransformType.GUI) {
                GlStateManager.translate(0.5F + bob, 0.7F + bob, 1.5F);
                GlStateManager.scale(0.75F, 0.75F, 0.75F);
            } else {
                GlStateManager.translate(0.5F, 0.5F + bob, 0.5F);
                GlStateManager.rotate(this.transform == TransformType.FIRST_PERSON_LEFT_HAND ? -40 : 40, 0, 1, 0);
            }
            mc.getRenderItem().renderItem(polished, TransformType.GUI);
            GlStateManager.popMatrix();
        }
        quads(this.base);
    }
}
