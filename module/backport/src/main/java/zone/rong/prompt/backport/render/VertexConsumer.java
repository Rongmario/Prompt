/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.render;

import javax.annotation.Nullable;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * A sink for vertices, with modern Minecraft's method names so ported render code reads unchanged.
 *
 * <p>A vertex starts at {@link #addVertex(float, float, float)} and is finished by the next one, or
 * by the end of the batch. That is 1.21's contract, which dropped the explicit {@code endVertex}.
 *
 * <p>Attributes a vertex never sets keep their default: white, fully opaque, zero UV, zero light.
 * Zero light is black, the same as on modern versions, so a type that declares a lightmap has to
 * be given one.
 */
@SideOnly(Side.CLIENT)
public interface VertexConsumer {

    /**
     * Wraps a consumer so every vertex and normal is transformed as it is written. Worth reaching
     * for when many vertices share one transform, which is what re-emitting a captured model does.
     */
    /**
     * @return the texture to instance a model with, or null when what is written here has to be
     *         drawn as written
     */
    default @Nullable ResourceLocation instancingTexture() {
        return null;
    }

    static VertexConsumer transformed(VertexConsumer delegate, PoseStack.Pose pose) {
        return new VertexConsumer() {

            private final Vector3f scratch = new Vector3f();

            @Override
            public VertexConsumer addVertex(float x, float y, float z) {
                pose.pose().transformPosition(x, y, z, this.scratch);
                delegate.addVertex(this.scratch.x, this.scratch.y, this.scratch.z);
                return this;
            }

            @Override
            public VertexConsumer setColor(int red, int green, int blue, int alpha) {
                delegate.setColor(red, green, blue, alpha);
                return this;
            }

            @Override
            public VertexConsumer setUv(float u, float v) {
                delegate.setUv(u, v);
                return this;
            }

            @Override
            public VertexConsumer setOverlay(int packedOverlay) {
                delegate.setOverlay(packedOverlay);
                return this;
            }

            @Override
            public VertexConsumer setLight(int packedLight) {
                delegate.setLight(packedLight);
                return this;
            }

            @Override
            public VertexConsumer setNormal(float x, float y, float z) {
                pose.normal().transform(x, y, z, this.scratch);
                delegate.setNormal(this.scratch.x, this.scratch.y, this.scratch.z);
                return this;
            }
        };
    }

    VertexConsumer addVertex(float x, float y, float z);

    VertexConsumer setColor(int red, int green, int blue, int alpha);

    VertexConsumer setUv(float u, float v);

    /**
     * The breaking and hurt overlay. 1.12.2's default vertex formats carry no overlay element, so
     * this is ignored unless the render type declares one. Block breaking is a separate pass on
     * 1.12.2 rather than a per-vertex attribute.
     */
    VertexConsumer setOverlay(int packedOverlay);

    /**
     * Packed sky and block light, {@code sky << 20 | block << 4}. The same packing 1.12.2's
     * {@code getPackedLightmapCoords} returns, so a value read from the world goes straight in.
     */
    VertexConsumer setLight(int packedLight);

    VertexConsumer setNormal(float x, float y, float z);

    default VertexConsumer addVertex(Matrix4f pose, float x, float y, float z) {
        Vector3f transformed = pose.transformPosition(x, y, z, new Vector3f());
        return this.addVertex(transformed.x, transformed.y, transformed.z);
    }

    default VertexConsumer addVertex(PoseStack.Pose pose, float x, float y, float z) {
        return this.addVertex(pose.pose(), x, y, z);
    }

    default VertexConsumer addVertex(PoseStack pose, float x, float y, float z) {
        return this.addVertex(pose.last(), x, y, z);
    }

    default VertexConsumer setColor(float red, float green, float blue, float alpha) {
        return this.setColor((int) (red * 255.0F), (int) (green * 255.0F),
            (int) (blue * 255.0F), (int) (alpha * 255.0F));
    }

    default VertexConsumer setColor(int argb) {
        return this.setColor(argb >> 16 & 0xFF, argb >> 8 & 0xFF, argb & 0xFF, argb >>> 24);
    }

    /**
     * An RGB colour with the alpha given separately, which is how a tint plus a fade is usually
     * expressed.
     */
    default VertexConsumer setWhiteAlpha(int alpha) {
        return this.setColor(0xFF, 0xFF, 0xFF, alpha);
    }

    default VertexConsumer setUv1(int u, int v) {
        return this.setOverlay(u | v << 16);
    }

    default VertexConsumer setUv2(int u, int v) {
        return this.setLight(u | v << 16);
    }

    default VertexConsumer setNormal(Matrix3f normal, float x, float y, float z) {
        Vector3f transformed = normal.transform(x, y, z, new Vector3f());
        return this.setNormal(transformed.x, transformed.y, transformed.z);
    }

    default VertexConsumer setNormal(PoseStack.Pose pose, float x, float y, float z) {
        return this.setNormal(pose.normal(), x, y, z);
    }

}
