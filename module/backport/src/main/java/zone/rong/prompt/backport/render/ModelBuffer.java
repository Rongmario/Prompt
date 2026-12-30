/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.render;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.pipeline.LightUtil;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Vector3f;

/**
 * Re-emits a baked model's quads through a transform, which is what Create's {@code
 * SuperByteBuffer} does.
 *
 * <p>A quad's vertex data is seven ints per vertex in the item format: three for the position,
 * one packed colour, two for the texture coordinates and one packed normal. Reading it directly
 * avoids rebuilding the model every frame, which is the whole point of baking it once.
 *
 * <p>A baked quad carries no shading, since Forge leaves that to whoever draws it. Each vertex is
 * shaded here by the way its normal faces once transformed, with the factors chunk blocks use.
 */
@SideOnly(Side.CLIENT)
public final class ModelBuffer {

    /** Ints per vertex in {@code DefaultVertexFormats.ITEM}. */
    private static final int STRIDE = 7;

    private static final int VERTICES = 4;

    private ModelBuffer() {}

    public static void emit(IBakedModel model, PoseStack pose, VertexConsumer consumer, int packedLight,
                            int packedOverlay) {
        emit(model, pose, consumer, packedLight, packedOverlay, 0xFFFFFFFF, null);
    }

    public static void emit(IBakedModel model, PoseStack pose, VertexConsumer consumer, int packedLight,
                            int packedOverlay, int tint) {
        emit(model, pose, consumer, packedLight, packedOverlay, tint, null);
    }

    /**
     * Rewrites a vertex's texture coordinates, which is how a scrolling surface is drawn from a
     * still model. See {@link SpriteShift}.
     */
    public interface UvShift {

        /**
         * @param out receives the replacement u in slot 0 and v in slot 1
         */
        void shift(float u, float v, float[] out);

        /**
         * The nearest of a few fixed shifts, each of which an instancing backend keeps as a model
         * of its own, or null for a shift it cannot keep. Snapped shifts must be equal when they
         * move the texture the same way.
         */
        default @Nullable UvShift snapped() {
            return null;
        }
    }

    /**
     * @param tint multiplied into every vertex colour, as packed ARGB
     */
    public static void emit(IBakedModel model, PoseStack pose, VertexConsumer consumer, int packedLight,
                            int packedOverlay, int tint, UvShift uvShift) {
        if (model == null) {
            return;
        }
        UvShift snapped = uvShift == null ? null : uvShift.snapped();
        ResourceLocation texture = InstancedModels.isRecording() && (uvShift == null || snapped != null)
            ? consumer.instancingTexture() : null;
        if (texture != null && InstancedModels.record(SuperByteBufferCache.model(model), snapped, texture, true,
            false, pose.last().pose(), tint >> 16 & 0xFF, tint >> 8 & 0xFF, tint & 0xFF, tint >>> 24, packedLight)) {
            return;
        }

        VertexConsumer transformed = VertexConsumer.transformed(consumer, pose.last());
        Vector3f normal = new Vector3f();
        Vector3f facing = new Vector3f();
        float[] uv = new float[2];

        for (BakedQuad quad : quadsOf(model)) {
            int[] data = quad.getVertexData();
            if (data.length < STRIDE * VERTICES) {
                continue;
            }
            for (int i = 0; i < VERTICES; i++) {
                int base = i * STRIDE;
                float x = Float.intBitsToFloat(data[base]);
                float y = Float.intBitsToFloat(data[base + 1]);
                float z = Float.intBitsToFloat(data[base + 2]);
                int colour = data[base + 3];
                float u = Float.intBitsToFloat(data[base + 4]);
                float v = Float.intBitsToFloat(data[base + 5]);
                int packedNormal = data[base + 6];

                if (uvShift != null) {
                    uvShift.shift(u, v, uv);
                    u = uv[0];
                    v = uv[1];
                }

                normal.set((byte) (packedNormal & 0xFF) / 127.0F,
                    (byte) (packedNormal >> 8 & 0xFF) / 127.0F,
                    (byte) (packedNormal >> 16 & 0xFF) / 127.0F);

                float shade = 1.0F;
                if (quad.shouldApplyDiffuseLighting()) {
                    pose.last().normal().transform(normal, facing).normalize();
                    shade = LightUtil.diffuseLight(facing.x, facing.y, facing.z);
                }

                // The packed colour is little endian ABGR, which is not the order a consumer wants.
                int red = (int) (multiply(colour & 0xFF, tint >> 16 & 0xFF) * shade);
                int green = (int) (multiply(colour >> 8 & 0xFF, tint >> 8 & 0xFF) * shade);
                int blue = (int) (multiply(colour >> 16 & 0xFF, tint & 0xFF) * shade);
                int alpha = multiply(colour >> 24 & 0xFF, tint >> 24 & 0xFF);

                transformed.addVertex(x, y, z)
                    .setColor(red, green, blue, alpha)
                    .setUv(u, v)
                    .setOverlay(packedOverlay)
                    .setLight(packedLight)
                    .setNormal(normal.x, normal.y, normal.z);
            }
        }
    }

    private static List<BakedQuad> quadsOf(IBakedModel model) {
        List<BakedQuad> quads = new ArrayList<>(model.getQuads(null, null, 0L));
        for (EnumFacing side : EnumFacing.values()) {
            quads.addAll(model.getQuads(null, side, 0L));
        }
        return quads.isEmpty() ? Collections.emptyList() : quads;
    }

    private static int multiply(int component, int factor) {
        return component * factor / 0xFF;
    }
}
