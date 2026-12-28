/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.List;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import zone.rong.prompt.backport.render.PartialModel;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.backport.render.VertexConsumer;
import zone.rong.prompt.content.logistics.chainConveyor.ChainConveyorBlockEntity;
import zone.rong.prompt.content.logistics.chainConveyor.ChainConveyorPackage;
import zone.rong.prompt.foundation.utility.AngleHelper;
import zone.rong.prompt.foundation.utility.VecHelper;

/** The turning wheel, the chains leaving it, and the packages hanging from both. */
@SideOnly(Side.CLIENT)
public final class ChainConveyorRenderer
    extends KineticBlockEntityRenderer<ChainConveyorBlockEntity> {

    private static final ResourceLocation CHAIN =
        new ResourceLocation("minecraft", "textures/block/chain.png");

    private static final java.nio.FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);

    private static final float RADIUS = 1.5F / 16;

    @Override
    protected void renderSafe(ChainConveyorBlockEntity wheel, IBlockState state, float partialTick,
                              PoseStack pose, VertexConsumer consumer, int packedLight) {
        float angle = angle(wheel, partialTick, wheel.getSpeed());
        for (PartialModel part : new PartialModel[] {
            AllPartialModels.CHAIN_CONVEYOR_SHAFT, AllPartialModels.CHAIN_CONVEYOR_WHEEL }) {
            renderRotating(SuperByteBufferCache.partial(part), wheel, EnumFacing.Axis.Y, angle,
                pose, consumer, packedLight);
        }

        for (BlockPos connection : wheel.getConnections()) {
            SuperByteBufferCache.partial(AllPartialModels.CHAIN_CONVEYOR_GUARD)
                .rotateCentered((float) Math.atan2(connection.getX(), connection.getZ()),
                    EnumFacing.Axis.Y)
                .light(packedLight)
                .renderInto(pose, consumer);
        }
        if (!wheel.getConnections().isEmpty()) {
            this.renderChains(wheel, partialTick, pose);
        }

        for (ChainConveyorPackage box : wheel.getLoopingPackages()) {
            renderBox(wheel, box, partialTick, pose, consumer);
        }
        for (List<ChainConveyorPackage> travelling : wheel.getTravellingPackages().values()) {
            for (ChainConveyorPackage box : travelling) {
                renderBox(wheel, box, partialTick, pose, consumer);
            }
        }
    }

    private void renderChains(ChainConveyorBlockEntity wheel, float partialTick, PoseStack pose) {
        float speed = Math.abs(wheel.getSpeed());
        float time = speed == 0 ? 0
            : (wheel.getWorld().getTotalWorldTime() % 24000 + partialTick) / (360 / speed) % 1;
        float scroll = time - 0.5F;
        BlockPos pos = wheel.getPos();

        MATRIX.clear();
        pose.last().pose().get(MATRIX);
        GlStateManager.pushMatrix();
        GlStateManager.multMatrix(MATRIX);
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        Minecraft.getMinecraft().getTextureManager().bindTexture(CHAIN);

        BufferBuilder builder = Tessellator.getInstance().getBuffer();
        builder.begin(GL11.GL_QUADS, DefaultVertexFormats.BLOCK);
        for (BlockPos connection : wheel.getConnections()) {
            ChainConveyorBlockEntity.ConnectionStats stats = wheel.getStats(connection);
            if (stats == null) {
                continue;
            }
            Vec3d origin = new Vec3d(pos);
            Vec3d start = stats.start().subtract(origin);
            Vec3d end = stats.end().subtract(origin);
            Vec3d along = end.subtract(start).normalize();
            Vec3d side = along.crossProduct(new Vec3d(0, 1, 0)).normalize();
            Vec3d up = side.crossProduct(along);
            int startLight = wheel.getWorld().getCombinedLight(pos, 0);
            int endLight = wheel.getWorld().getCombinedLight(pos.add(connection), 0);

            // Two strips crossed along the run, so the chain reads from every angle.
            for (int strip = 0; strip < 2; strip++) {
                Vec3d across = side.add(up.scale(strip == 0 ? 1 : -1)).normalize().scale(RADIUS);
                float u = strip * 3 / 16.0F;
                float length = stats.chainLength();
                vertex(builder, end.add(across), u + 3 / 16.0F, scroll, endLight);
                vertex(builder, start.add(across), u + 3 / 16.0F, scroll + length, startLight);
                vertex(builder, start.subtract(across), u, scroll + length, startLight);
                vertex(builder, end.subtract(across), u, scroll, endLight);
            }
        }
        Tessellator.getInstance().draw();

        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        Minecraft.getMinecraft().getTextureManager()
            .bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        GlStateManager.popMatrix();
    }

    private static void vertex(BufferBuilder builder, Vec3d at, float u, float v, int light) {
        builder.pos(at.x, at.y, at.z).color(255, 255, 255, 255).tex(u, v)
            .lightmap(light >> 16 & 0xFFFF, light & 0xFFFF).endVertex();
    }

    private static void renderBox(ChainConveyorBlockEntity wheel, ChainConveyorPackage box,
                                  float partialTick, PoseStack pose, VertexConsumer consumer) {
        ChainConveyorPackage.Swing swing = box.swing();
        if (swing == null || box.item.isEmpty()) {
            return;
        }
        Vec3d position = lerp(swing.prevPos, swing.pos, partialTick);
        Vec3d target = lerp(swing.prevTarget, swing.target, partialTick);
        float yaw = AngleHelper.angleLerp(partialTick, swing.prevYaw, swing.yaw);

        // The box leans towards where it lags behind the chain.
        Vec3d dangle = VecHelper.rotate(target.add(0, 0.5D, 0).subtract(position), -yaw,
            EnumFacing.Axis.Y);
        float roll = lean(Math.atan2(-dangle.x, dangle.y));
        float pitch = lean(Math.atan2(dangle.z, dangle.y));
        BlockPos pos = wheel.getPos();
        int light = wheel.getWorld().getCombinedLight(new BlockPos(position), 0);

        pose.pushPose();
        pose.translate(target.x - pos.getX(), target.y - pos.getY() + 10 / 16.0D,
            target.z - pos.getZ());
        pose.mulPose(new org.joml.Quaternionf()
            .rotationY((float) Math.toRadians(yaw))
            .rotateZ((float) Math.toRadians(roll))
            .rotateX((float) Math.toRadians(pitch)));

        float drop = 7 / 16.0F - HangingPackages.hookDistance(box.item);
        pose.pushPose();
        if (swing.flipped) {
            pose.mulPose(new org.joml.Quaternionf().rotationY((float) Math.PI));
        }
        pose.translate(-0.5F, -0.5F + drop, -0.5F);
        HangingPackages.rigging(box.item, pose, consumer, light);
        pose.popPose();

        pose.translate(-0.5F, -0.5F + drop, -0.5F);
        HangingPackages.box(box.item, pose, light);
        pose.popPose();
    }

    private static Vec3d lerp(Vec3d from, Vec3d to, float progress) {
        return from.add(to.subtract(from).scale(progress));
    }

    private static float lean(double radians) {
        return MathHelper.clamp((float) Math.toDegrees(radians) / 2, -25, 25);
    }

    /** The chains leave the wheel's own chunk section, which may be out of sight. */
    @Override
    public boolean shouldRenderOffScreen(ChainConveyorBlockEntity wheel) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 256;
    }
}
