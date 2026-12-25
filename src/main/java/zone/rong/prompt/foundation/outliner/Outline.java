/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.outliner;

import javax.annotation.Nullable;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.RenderType;
import zone.rong.prompt.backport.render.VertexConsumer;

@SideOnly(Side.CLIENT)
public abstract class Outline {

    private static final RenderType SOLID = RenderType.builder("prompt:outline_solid")
        .format(DefaultVertexFormats.POSITION_TEX_COLOR)
        .blend(RenderType.Blend.TRANSLUCENT)
        .extraState(GlStateManager::disableTexture2D, GlStateManager::enableTexture2D)
        .order(100)
        .build();

    protected final Params params = new Params();

    public abstract void render(PoseStack pose, MultiBufferSource buffers, Vec3d camera, Vec3d eye,
                                float partialTicks);

    public void tick() {}

    protected static VertexConsumer solid(MultiBufferSource buffers) {
        return buffers.getBuffer(SOLID);
    }

    protected static VertexConsumer translucent(MultiBufferSource buffers,
                                                ResourceLocation texture, boolean cull) {
        RenderType.Builder type = RenderType
            .builder("prompt:outline_translucent/" + texture + "/" + cull)
            .format(DefaultVertexFormats.POSITION_TEX_COLOR)
            .texture(texture)
            .blend(RenderType.Blend.TRANSLUCENT)
            .noDepthWrite()
            .sortOnUpload()
            .order(101);
        if (!cull) {
            type.noCull();
        }
        return buffers.getBuffer(type.build());
    }

    /** A square-section line from {@code start} to {@code end}, both in world space. */
    protected void line(PoseStack pose, VertexConsumer consumer, Vec3d camera, Vec3d start,
                        Vec3d end, float width) {
        Vec3d diff = end.subtract(start);
        double horizontal = Math.sqrt(diff.x * diff.x + diff.z * diff.z);
        pose.pushPose();
        pose.translate(start.x - camera.x, start.y - camera.y, start.z - camera.z);
        pose.mulPose(new Quaternionf()
            .rotateY((float) Math.atan2(diff.x, diff.z))
            .rotateX((float) (Math.atan2(horizontal, diff.y) - Math.PI / 2)));
        float half = width / 2;
        this.cuboid(pose.last(), consumer, -half, -half, -half, half, half,
            (float) diff.length() + half);
        pose.popPose();
    }

    protected void cuboid(PoseStack.Pose pose, VertexConsumer consumer, float x0, float y0,
                          float z0, float x1, float y1, float z1) {
        for (EnumFacing face : EnumFacing.values()) {
            this.face(pose, consumer, face, x0, y0, z0, x1, y1, z1, 1, 1, this.params.alpha);
        }
    }

    /**
     * One face of a box, wound to face outwards.
     *
     * @param u how far the texture repeats along the face
     * @param v how far the texture repeats up the face
     */
    protected void face(PoseStack.Pose pose, VertexConsumer consumer, EnumFacing face, float x0,
                        float y0, float z0, float x1, float y1, float z1, float u, float v,
                        float alpha) {
        switch (face) {
            case DOWN -> this.quad(pose, consumer, u, v, alpha, x0, y0, z1, x0, y0, z0,
                x1, y0, z0, x1, y0, z1);
            case UP -> this.quad(pose, consumer, u, v, alpha, x0, y1, z0, x0, y1, z1,
                x1, y1, z1, x1, y1, z0);
            case NORTH -> this.quad(pose, consumer, u, v, alpha, x1, y1, z0, x1, y0, z0,
                x0, y0, z0, x0, y1, z0);
            case SOUTH -> this.quad(pose, consumer, u, v, alpha, x0, y1, z1, x0, y0, z1,
                x1, y0, z1, x1, y1, z1);
            case WEST -> this.quad(pose, consumer, u, v, alpha, x0, y1, z0, x0, y0, z0,
                x0, y0, z1, x0, y1, z1);
            case EAST -> this.quad(pose, consumer, u, v, alpha, x1, y1, z1, x1, y0, z1,
                x1, y0, z0, x1, y1, z0);
        }
    }

    private void quad(PoseStack.Pose pose, VertexConsumer consumer, float u, float v, float alpha,
                      float ax, float ay, float az, float bx, float by, float bz, float cx,
                      float cy, float cz, float dx, float dy, float dz) {
        this.vertex(pose, consumer, ax, ay, az, 0, 0, alpha);
        this.vertex(pose, consumer, bx, by, bz, 0, v, alpha);
        this.vertex(pose, consumer, cx, cy, cz, u, v, alpha);
        this.vertex(pose, consumer, dx, dy, dz, u, 0, alpha);
    }

    private void vertex(PoseStack.Pose pose, VertexConsumer consumer, float x, float y, float z,
                        float u, float v, float alpha) {
        int rgb = this.params.color;
        consumer.addVertex(pose, x, y, z)
            .setUv(u, v)
            .setColor(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, (int) (alpha * 255));
    }

    public static final class Params {

        @Nullable ResourceLocation faceTexture;
        @Nullable EnumFacing highlightedFace;
        int color = 0xFFFFFF;
        float alpha = 1.0F;
        boolean disableCull;
        private float lineWidth = 1 / 32.0F;

        public Params colored(int rgb) {
            this.color = rgb;
            return this;
        }

        public Params lineWidth(float width) {
            this.lineWidth = width;
            return this;
        }

        public Params withFaceTexture(@Nullable ResourceLocation texture) {
            this.faceTexture = texture;
            return this;
        }

        public Params highlightFace(@Nullable EnumFacing face) {
            this.highlightedFace = face;
            return this;
        }

        public Params disableCull() {
            this.disableCull = true;
            return this;
        }

        float width() {
            return this.alpha * this.lineWidth;
        }
    }
}
