/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.render;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import javax.annotation.Nullable;

import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.client.model.pipeline.LightUtil;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A model's geometry, read once and drawn under transforms chained onto it.
 *
 * <p>{@link SuperByteBufferCache} hands the same buffer to everyone who asks for that model, and
 * {@link #renderInto} clears whatever was chained. So finish one use before asking for the model
 * again, and use a buffer on the client thread only.
 */
@SideOnly(Side.CLIENT)
public final class SuperByteBuffer {

    /** Position, packed colour, texture coordinates and packed normal, as in a baked quad. */
    private static final int STRIDE = 7;

    private static final int VERTICES = 4;

    private static final Long2IntMap WORLD_LIGHT = new Long2IntOpenHashMap();

    private final int[] vertices;
    private final boolean[] shaded;

    private final PoseStack transforms = new PoseStack();

    private int red;
    private int green;
    private int blue;
    private int alpha;
    private boolean disableDiffuse;
    private ModelBuffer.UvShift uvShift;
    private int overlay;
    private int packedLight;
    private IBlockAccess lightWorld;
    private Matrix4f lightTransform;

    private final Matrix4f positionMatrix = new Matrix4f();
    private final Matrix3f normalMatrix = new Matrix3f();
    private final Vector3f position = new Vector3f();
    private final Vector3f normal = new Vector3f();
    private final Vector3f facing = new Vector3f();
    private final float[] uv = new float[2];

    private SuperByteBuffer(int[] vertices, boolean[] shaded) {
        this.vertices = vertices;
        this.shaded = shaded;
        this.reset();
    }

    /**
     * @param state     the block the model belongs to, whose tint is baked in. Null for a partial
     *                  model.
     * @param transform baked into the vertices
     */
    static SuperByteBuffer bake(IBakedModel model, @Nullable IBlockState state, PoseStack.Pose transform) {
        return bake(model, state, state == null ? index -> -1 : index -> Minecraft.getMinecraft().getBlockColors()
            .colorMultiplier(state, null, null, index), transform);
    }

    /**
     * @param tints the colour for a quad's tint index, as RGB
     */
    static SuperByteBuffer bake(IBakedModel model, @Nullable IBlockState state, IntUnaryOperator tints,
                                PoseStack.Pose transform) {
        List<BakedQuad> quads = new ArrayList<>(model.getQuads(state, null, 0L));
        for (EnumFacing side : EnumFacing.values()) {
            quads.addAll(model.getQuads(state, side, 0L));
        }

        int[] vertices = new int[quads.size() * VERTICES * STRIDE];
        boolean[] shaded = new boolean[quads.size()];
        Vector3f scratch = new Vector3f();
        for (int i = 0; i < shaded.length; i++) {
            BakedQuad quad = quads.get(i);
            shaded[i] = quad.shouldApplyDiffuseLighting();
            int tint = quad.hasTintIndex() ? tints.applyAsInt(quad.getTintIndex()) : -1;

            int start = i * VERTICES * STRIDE;
            System.arraycopy(quad.getVertexData(), 0, vertices, start, VERTICES * STRIDE);
            for (int base = start; base < start + VERTICES * STRIDE; base += STRIDE) {
                transform.pose().transformPosition(Float.intBitsToFloat(vertices[base]),
                    Float.intBitsToFloat(vertices[base + 1]), Float.intBitsToFloat(vertices[base + 2]), scratch);
                vertices[base] = Float.floatToRawIntBits(scratch.x);
                vertices[base + 1] = Float.floatToRawIntBits(scratch.y);
                vertices[base + 2] = Float.floatToRawIntBits(scratch.z);

                int colour = vertices[base + 3];
                vertices[base + 3] = colour & 0xFF000000
                    | multiply(colour >> 16 & 0xFF, tint & 0xFF) << 16
                    | multiply(colour >> 8 & 0xFF, tint >> 8 & 0xFF) << 8
                    | multiply(colour & 0xFF, tint >> 16 & 0xFF);

                unpackNormal(vertices[base + 6], scratch);
                transform.normal().transform(scratch);
                vertices[base + 6] = Math.round(scratch.x * 127.0F) & 0xFF
                    | (Math.round(scratch.y * 127.0F) & 0xFF) << 8
                    | (Math.round(scratch.z * 127.0F) & 0xFF) << 16;
            }
        }
        return new SuperByteBuffer(vertices, shaded);
    }

    /** Writes every vertex out under the pose and what was chained, then clears the chain. */
    /** Seven ints a vertex, four vertices a quad, in the baked quad layout. */
    public int[] vertices() {
        return this.vertices;
    }

    public boolean shaded(int quad) {
        return this.shaded[quad];
    }

    public void renderInto(PoseStack pose, VertexConsumer consumer) {
        Matrix4f local = this.transforms.last().pose();
        this.positionMatrix.set(pose.last().pose()).mul(local);
        this.normalMatrix.set(pose.last().normal()).mul(this.transforms.last().normal());

        ModelBuffer.UvShift snapped = this.uvShift == null ? null : this.uvShift.snapped();
        ResourceLocation texture = InstancedModels.isRecording() && this.lightWorld == null
            && (this.uvShift == null || snapped != null) ? consumer.instancingTexture() : null;
        if (texture != null && InstancedModels.record(this, snapped, texture, !this.disableDiffuse, false, this.positionMatrix,
            this.red, this.green, this.blue, this.alpha, this.packedLight)) {
            this.reset();
            return;
        }
        WORLD_LIGHT.clear();

        for (int base = 0; base < this.vertices.length; base += STRIDE) {
            float x = Float.intBitsToFloat(this.vertices[base]);
            float y = Float.intBitsToFloat(this.vertices[base + 1]);
            float z = Float.intBitsToFloat(this.vertices[base + 2]);
            int colour = this.vertices[base + 3];
            float u = Float.intBitsToFloat(this.vertices[base + 4]);
            float v = Float.intBitsToFloat(this.vertices[base + 5]);
            unpackNormal(this.vertices[base + 6], this.normal);
            this.normalMatrix.transform(this.normal);

            if (this.uvShift != null) {
                this.uvShift.shift(u, v, this.uv);
                u = this.uv[0];
                v = this.uv[1];
            }

            float shade = 1.0F;
            if (!this.disableDiffuse && this.shaded[base / (STRIDE * VERTICES)]) {
                this.normal.normalize(this.facing);
                shade = LightUtil.diffuseLight(this.facing.x, this.facing.y, this.facing.z);
            }

            int light = this.lightWorld == null ? this.packedLight
                : maxLight(this.packedLight, this.worldLight(local, x, y, z));

            this.positionMatrix.transformPosition(x, y, z, this.position);
            consumer.addVertex(this.position.x, this.position.y, this.position.z)
                .setColor((int) (multiply(colour & 0xFF, this.red) * shade),
                    (int) (multiply(colour >> 8 & 0xFF, this.green) * shade),
                    (int) (multiply(colour >> 16 & 0xFF, this.blue) * shade),
                    multiply(colour >>> 24, this.alpha))
                .setUv(u, v)
                .setOverlay(this.overlay)
                .setLight(light)
                .setNormal(this.normal.x, this.normal.y, this.normal.z);
        }

        this.reset();
    }

    private void reset() {
        this.transforms.setIdentity();
        this.color(0xFF, 0xFF, 0xFF, 0xFF);
        this.disableDiffuse = false;
        this.uvShift = null;
        this.overlay = OverlayTexture.NO_OVERLAY;
        this.packedLight = 0;
        this.lightWorld = null;
        this.lightTransform = null;
    }

    public SuperByteBuffer translate(float x, float y, float z) {
        this.transforms.translate(x, y, z);
        return this;
    }

    public SuperByteBuffer scale(float x, float y, float z) {
        this.transforms.scale(x, y, z);
        return this;
    }

    public SuperByteBuffer rotate(Quaternionf rotation) {
        this.transforms.mulPose(rotation);
        return this;
    }

    public SuperByteBuffer rotate(float radians, EnumFacing.Axis axis) {
        return this.rotate(about(radians, axis));
    }

    /** Turns the model about the middle of its block. */
    public SuperByteBuffer rotateCentered(Quaternionf rotation) {
        this.transforms.rotateAround(rotation, 0.5F, 0.5F, 0.5F);
        return this;
    }

    public SuperByteBuffer rotateCentered(float radians, EnumFacing.Axis axis) {
        return this.rotateCentered(about(radians, axis));
    }

    public SuperByteBuffer transform(PoseStack pose) {
        this.transforms.last().pose().mul(pose.last().pose());
        this.transforms.last().normal().mul(pose.last().normal());
        return this;
    }

    public SuperByteBuffer color(int rgb) {
        return this.color(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, 0xFF);
    }

    /** Multiplied into the model's own colour. */
    public SuperByteBuffer color(int red, int green, int blue, int alpha) {
        this.red = red;
        this.green = green;
        this.blue = blue;
        this.alpha = alpha;
        return this;
    }

    public SuperByteBuffer disableDiffuse() {
        this.disableDiffuse = true;
        return this;
    }

    /** See {@link SpriteShift#scrolling}. */
    public SuperByteBuffer shiftUV(ModelBuffer.UvShift shift) {
        this.uvShift = shift;
        return this;
    }

    public SuperByteBuffer overlay(int packedOverlay) {
        this.overlay = packedOverlay;
        return this;
    }

    public SuperByteBuffer light(int packedLight) {
        this.packedLight = packedLight;
        return this;
    }

    /**
     * Lights each vertex by the block it stands in. A vertex also given {@link #light} takes the
     * brighter of the two.
     *
     * @param toWorld takes the model, with its chained transforms applied, to a position in the world
     */
    public SuperByteBuffer useLevelLight(IBlockAccess world, Matrix4f toWorld) {
        this.lightWorld = world;
        this.lightTransform = toWorld;
        return this;
    }

    /** The vertex is pulled in towards the middle, so a face on a block's edge reads that block. */
    private int worldLight(Matrix4f local, float x, float y, float z) {
        local.transformPosition((x - 0.5F) * 15 / 16 + 0.5F, (y - 0.5F) * 15 / 16 + 0.5F,
            (z - 0.5F) * 15 / 16 + 0.5F, this.position);
        this.lightTransform.transformPosition(this.position);
        BlockPos pos = new BlockPos(this.position.x, this.position.y, this.position.z);
        return WORLD_LIGHT.computeIfAbsent(pos.toLong(),
            key -> this.lightWorld.getBlockState(pos).getPackedLightmapCoords(this.lightWorld, pos));
    }

    private static int maxLight(int first, int second) {
        return Math.max(first & 0xFFFF0000, second & 0xFFFF0000) | Math.max(first & 0xFFFF, second & 0xFFFF);
    }

    private static Quaternionf about(float radians, EnumFacing.Axis axis) {
        return new Quaternionf().rotationAxis(radians, axis == EnumFacing.Axis.X ? 1 : 0,
            axis == EnumFacing.Axis.Y ? 1 : 0, axis == EnumFacing.Axis.Z ? 1 : 0);
    }

    private static void unpackNormal(int packed, Vector3f into) {
        into.set((byte) packed / 127.0F, (byte) (packed >> 8) / 127.0F, (byte) (packed >> 16) / 127.0F);
    }

    private static int multiply(int component, int factor) {
        return component * factor / 0xFF;
    }
}
