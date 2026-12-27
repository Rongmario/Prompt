/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;
import zone.rong.prompt.foundation.placement.PlacementHelpers;
import zone.rong.prompt.foundation.placement.PlacementOffset;

/** Previews what a placement helper would do, with an arrow at the crosshair pointing to it. */
@SideOnly(Side.CLIENT)
public final class PlacementClient {

    private static final int FADE_TICKS = 10;

    private static final Object SLOT = new Object();

    private static BlockPos target;
    private static int animation;

    private PlacementClient() {}

    public static void tick() {
        PlacementOffset offset = offset();
        if (offset == null) {
            animation = Math.max(animation - 2, 0);
            return;
        }
        target = offset.pos();
        animation = Math.min(animation + 1, FADE_TICKS);
        GhostBlocks.show(SLOT, offset.state(), target, animation / (float) FADE_TICKS);
    }

    private static PlacementOffset offset() {
        Minecraft client = Minecraft.getMinecraft();
        RayTraceResult ray = client.objectMouseOver;
        if (client.player == null || ray == null || ray.typeOfHit != RayTraceResult.Type.BLOCK) {
            return null;
        }
        for (EnumHand hand : EnumHand.values()) {
            PlacementOffset offset = PlacementHelpers.find(client.player, client.world,
                client.player.getHeldItem(hand), ray.getBlockPos(), ray.sideHit, ray.hitVec);
            if (offset != null) {
                return offset;
            }
        }
        return null;
    }

    public static void renderOverlay(ScaledResolution resolution, float partialTicks) {
        Entity viewer = Minecraft.getMinecraft().getRenderViewEntity();
        if (viewer == null || animation <= 0) {
            return;
        }
        Vec3d to = new Vec3d(target).add(0.5, 0.5, 0.5).subtract(viewer.getPositionEyes(partialTicks));
        Vec3d look = viewer.getLook(partialTicks);
        Vec3d right = look.crossProduct(new Vec3d(0, 1, 0)).normalize();
        Vec3d up = right.crossProduct(look);
        float angle = (float) Math.toDegrees(MathHelper.atan2(to.dotProduct(right), to.dotProduct(up)));
        float alpha = animation / (float) FADE_TICKS;
        alpha *= alpha;

        GlStateManager.pushMatrix();
        GlStateManager.translate(resolution.getScaledWidth() / 2.0F, resolution.getScaledHeight() / 2.0F, 0.0F);
        GlStateManager.rotate(angle, 0.0F, 0.0F, 1.0F);
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.disableCull();
        GlStateManager.shadeModel(GL11.GL_SMOOTH);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION_COLOR);
        buffer.pos(0, -20, 0).color(0.8F, 0.8F, 0.8F, alpha).endVertex();
        for (int[] point : new int[][] { { -9, -3 }, { -6, -6 }, { -3, -8 }, { 0, -9 }, { 3, -8 }, { 6, -6 },
            { 9, -3 } }) {
            buffer.pos(point[0], point[1], 0).color(0.8F, 0.8F, 0.8F, 0.0F).endVertex();
        }
        tessellator.draw();

        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }
}
