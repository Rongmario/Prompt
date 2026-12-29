/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.backport.render.PartialModel;

/** The extendo grip's scissor linkage, which shoots out as the holder swings, and its cog and hand. */
@SideOnly(Side.CLIENT)
public final class ExtendoGripItemRenderer extends CustomItemRenderer {

    private static float reach;
    private static float lastReach;

    public static void tick() {
        lastReach = reach;
        reach *= MathHelper.clamp(reach, 0.8F, 0.99F);
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || !holdsGrip(mc)) {
            return;
        }
        float swing = mc.player.getSwingProgress(1);
        if (swing > 0 && 1 - swing > reach) {
            reach = 0.95F;
        }
    }

    private static boolean holdsGrip(Minecraft mc) {
        return mc.player.getHeldItemMainhand().getItem() == AllItems.EXTENDO_GRIP.get()
            || mc.player.getHeldItemOffhand().getItem() == AllItems.EXTENDO_GRIP.get();
    }

    @Override
    public void renderByItem(ItemStack stack, float partialTicks) {
        boolean held = this.firstPerson();
        // At rest in a slot or a frame, the grip sits a quarter of the way out.
        float out = held ? lastReach + (reach - lastReach) * partialTicks : 0.25F;
        out = out * out * out;
        float extension = 24 + (156 - 24) * out;
        float half = extension / 2;
        float opposite = 180 - extension;

        quads(this.base);
        GlStateManager.pushMatrix();
        GlStateManager.translate(0.5F, 9 / 16.0F, 1 / 16.0F);
        GlStateManager.scale(1, 1, 1 + out);

        GlStateManager.pushMatrix();
        link(AllPartialModels.EXTENDO_THIN_SHORT, -half, 0);
        GlStateManager.translate(0, 5.5F / 16, 0);
        link(AllPartialModels.EXTENDO_WIDE_LONG, -opposite, 0);
        GlStateManager.translate(0, 11 / 16.0F, 0);
        link(AllPartialModels.EXTENDO_THIN_SHORT, opposite, 0.5F / 16);
        GlStateManager.popMatrix();

        link(AllPartialModels.EXTENDO_WIDE_SHORT, half - 180, 0);
        GlStateManager.translate(0, 5.5F / 16, 0);
        link(AllPartialModels.EXTENDO_THIN_LONG, opposite, 0);
        GlStateManager.translate(0, 11 / 16.0F, 0);
        link(AllPartialModels.EXTENDO_WIDE_SHORT, -opposite, 0.5F / 16);

        GlStateManager.translate(0, 5.5F / 16, 0);
        GlStateManager.rotate(180 - half, 1, 0, 0);
        GlStateManager.rotate(180, 0, 1, 0);
        GlStateManager.translate(0, 0, -4 / 16.0F);
        GlStateManager.scale(1, 1, 1 / (1 + out));
        GlStateManager.translate(-0.5F, -0.5F, -0.5F);
        quads(hand(held).get());
        GlStateManager.popMatrix();

        float angle = (float) AnimationTickHolder.getRenderTime(partialTicks) * -2 + (held ? 360 * out : 0);
        GlStateManager.pushMatrix();
        GlStateManager.translate(0.5F, 9 / 16.0F, 0.5F);
        GlStateManager.rotate(angle % 360, 0, 0, 1);
        GlStateManager.translate(-0.5F, -9 / 16.0F, -0.5F);
        quads(AllPartialModels.EXTENDO_COG.get());
        GlStateManager.popMatrix();
    }

    /** Turns to the next link and draws it. The turn stays, and {@code gap} moves what follows too. */
    private static void link(PartialModel model, float degrees, float gap) {
        GlStateManager.rotate(degrees, 1, 0, 0);
        GlStateManager.translate(0, gap, 0);
        GlStateManager.pushMatrix();
        GlStateManager.translate(-0.5F, 0, 0);
        quads(model.get());
        GlStateManager.popMatrix();
    }

    /** An open hand at rest, a fist once held, and one gripping a block the other hand carries. */
    private static PartialModel hand(boolean held) {
        if (!held) {
            return AllPartialModels.DEPLOYER_HAND_POINTING;
        }
        Minecraft mc = Minecraft.getMinecraft();
        ItemStack main = mc.player.getHeldItemMainhand();
        if (mc.player.getHeldItemOffhand().getItem() == AllItems.EXTENDO_GRIP.get()
            && main.getItem() instanceof ItemBlock) {
            IBakedModel model = mc.getRenderItem().getItemModelWithOverrides(main, null, null);
            if (model.isGui3d()) {
                return AllPartialModels.DEPLOYER_HAND_HOLDING;
            }
        }
        return AllPartialModels.DEPLOYER_HAND_PUNCHING;
    }
}
