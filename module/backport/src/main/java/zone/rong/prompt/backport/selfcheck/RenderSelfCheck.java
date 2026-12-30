/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.selfcheck;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.vertex.VertexFormat;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import zone.rong.prompt.backport.render.BufferBuilderConsumer;
import zone.rong.prompt.backport.render.OverlayTexture;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.RenderType;
import zone.rong.prompt.backport.render.VertexConsumer;

/**
 * Covers everything in the render layer that does not need a GL context, which is all of it bar
 * the draw call itself: {@code BufferBuilder} is plain memory, so a written vertex can be read
 * straight back out of its byte buffer and checked.
 */
public final class RenderSelfCheck {

    private static final float EPSILON = 1.0E-5F;

    /** Pos 3f, colour 4ub, tex 2f, lightmap 2s. */
    private static final int BLOCK_STRIDE = 28;

    private RenderSelfCheck() {}

    static void run() {
        poseStackIsolation();
        poseStackTransforms();
        poseStackScaleNormals();
        blockFormatVertex();
        attributeOrderDoesNotMatter();
        declaredOrderIsFollowed();
        lightPacking();
        colourHelpers();
        itemFormatNormals();
        transformedConsumer();
        renderTypeIdentity();
        overlayPacking();
    }

    private static void poseStackIsolation() {
        PoseStack pose = new PoseStack();
        assert pose.clear() : "a fresh stack is at its base";
        assert pose.depth() == 1;

        pose.translate(1, 2, 3);
        pose.pushPose();
        pose.translate(10, 0, 0);
        assert position(pose, 0, 0, 0).x == 11.0F : "the pushed pose builds on the one below";
        pose.popPose();
        assert position(pose, 0, 0, 0).x == 1.0F : "popping has to undo the child's transform";
        assert pose.clear();

        pose.pushPose();
        assert pose.depth() == 2;
        assert position(pose, 0, 0, 0).x == 1.0F : "a push after a pop must not see what the popped pose held";
        pose.popPose();

        boolean threw = false;
        try {
            pose.popPose();
        } catch (IllegalStateException expected) {
            threw = true;
        }
        assert threw : "popping the base pose is a bug, not a no-op";
    }

    private static void poseStackTransforms() {
        PoseStack pose = new PoseStack();
        pose.translate(1, 0, 0);
        pose.scale(2, 2, 2);
        // Scale applies in the local frame, so the translate is not scaled.
        Vector3f point = position(pose, 1, 0, 0);
        assert Math.abs(point.x - 3.0F) < EPSILON : point.toString();

        PoseStack rotated = new PoseStack();
        rotated.mulPose(new Quaternionf().rotateY((float) Math.PI / 2.0F));
        Vector3f turned = position(rotated, 1, 0, 0);
        assert Math.abs(turned.x) < EPSILON && Math.abs(turned.z + 1.0F) < EPSILON : turned.toString();

        // rotateAround spins about a point, which is the common case for a model pivot.
        PoseStack around = new PoseStack();
        around.rotateAround(new Quaternionf().rotateY((float) Math.PI), 0.5F, 0.0F, 0.5F);
        Vector3f spun = position(around, 0, 0, 0);
        assert Math.abs(spun.x - 1.0F) < EPSILON && Math.abs(spun.z - 1.0F) < EPSILON : spun.toString();

        around.setIdentity();
        assert position(around, 1, 2, 3).equals(new Vector3f(1, 2, 3), EPSILON);
    }

    private static void poseStackScaleNormals() {
        PoseStack pose = new PoseStack();
        pose.scale(2, 2, 2);
        Vector3f normal = pose.last().transformNormal(0, 1, 0, new Vector3f());
        assert Math.abs(normal.length() - 1.0F) < EPSILON : "a uniform scale must not stretch normals";

        // A mirror has to flip them, or the lighting on a mirrored model is inside out.
        PoseStack mirrored = new PoseStack();
        mirrored.scale(-1, -1, -1);
        Vector3f flipped = mirrored.last().transformNormal(0, 1, 0, new Vector3f());
        assert Math.abs(flipped.y + 1.0F) < EPSILON : flipped.toString();

        // A non-uniform scale transforms a normal by the inverse scale, so the direction survives
        // but the length does not. Vanilla normalises the determinant instead, which keeps overall
        // brightness, and leaves the renormalising to GL_RESCALE_NORMAL. See PoseStack#scale.
        PoseStack stretched = new PoseStack();
        stretched.scale(1, 4, 1);
        Vector3f stretchedNormal = stretched.last().transformNormal(0, 1, 0, new Vector3f());
        assert stretchedNormal.x == 0.0F && stretchedNormal.z == 0.0F && stretchedNormal.y > 0.0F
            : "the direction has to survive: " + stretchedNormal;
        assert Math.abs(stretched.last().normal().determinant() - 1.0F) < 0.01F
            : "the normal matrix has to stay volume preserving, else the lighting changes brightness";
    }

    private static void blockFormatVertex() {
        BufferBuilder builder = begin(DefaultVertexFormats.BLOCK);
        BufferBuilderConsumer consumer = new BufferBuilderConsumer(builder);

        consumer.addVertex(1.5F, 2.5F, 3.5F)
            .setColor(10, 20, 30, 40)
            .setUv(0.25F, 0.75F)
            .setLight(packLight(15, 7));
        consumer.flush();

        assert builder.getVertexCount() == 1 : "flush has to end the vertex";
        ByteBuffer bytes = finish(builder);

        assert Math.abs(bytes.getFloat(0) - 1.5F) < EPSILON;
        assert Math.abs(bytes.getFloat(4) - 2.5F) < EPSILON;
        assert Math.abs(bytes.getFloat(8) - 3.5F) < EPSILON;
        assertColor(bytes, 12, 10, 20, 30, 40);
        assert Math.abs(bytes.getFloat(16) - 0.25F) < EPSILON;
        assert Math.abs(bytes.getFloat(20) - 0.75F) < EPSILON;
        // Lightmap is written block first, then sky, as a pair of shorts.
        assert (bytes.getShort(24) & 0xFFFF) == 7 << 4 : "block light";
        assert (bytes.getShort(26) & 0xFFFF) == 15 << 4 : "sky light";
    }

    /**
     * The reason the consumer stages a vertex at all. {@code BufferBuilder} advances one element
     * per call, so calling the setters in any other order would silently write the wrong bytes.
     */
    private static void attributeOrderDoesNotMatter() {
        BufferBuilder builder = begin(DefaultVertexFormats.BLOCK);
        BufferBuilderConsumer consumer = new BufferBuilderConsumer(builder);

        consumer.addVertex(1.0F, 0.0F, 0.0F)
            .setLight(packLight(15, 15))
            .setUv(0.5F, 0.5F)
            .setColor(1, 2, 3, 4);
        consumer.flush();

        ByteBuffer bytes = finish(builder);
        assert Math.abs(bytes.getFloat(0) - 1.0F) < EPSILON;
        assertColor(bytes, 12, 1, 2, 3, 4);
        assert Math.abs(bytes.getFloat(16) - 0.5F) < EPSILON;
        assert (bytes.getShort(24) & 0xFFFF) == 15 << 4;
    }

    /**
     * A format that declares its elements in a different order has to be written in that order,
     * not in the order the setters were called.
     */
    private static void declaredOrderIsFollowed() {
        VertexFormat format = DefaultVertexFormats.PARTICLE_POSITION_TEX_COLOR_LMAP;
        BufferBuilder builder = begin(format);
        BufferBuilderConsumer consumer = new BufferBuilderConsumer(builder);

        consumer.addVertex(0.0F, 0.0F, 0.0F)
            .setColor(9, 8, 7, 6)
            .setUv(0.125F, 0.25F)
            .setLight(packLight(1, 2));
        consumer.flush();

        ByteBuffer bytes = finish(builder);
        // Position, then tex, then colour, then lightmap.
        assert Math.abs(bytes.getFloat(12) - 0.125F) < EPSILON : "tex is the second element here";
        assertColor(bytes, 20, 9, 8, 7, 6);
        assert (bytes.getShort(24) & 0xFFFF) == 2 << 4 : "block light";
    }

    private static void lightPacking() {
        BufferBuilder builder = begin(DefaultVertexFormats.BLOCK);
        BufferBuilderConsumer consumer = new BufferBuilderConsumer(builder);
        // setUv2 is the modern spelling, and has to agree with setLight.
        consumer.addVertex(0, 0, 0).setUv2(4 << 4, 11 << 4);
        consumer.flush();
        ByteBuffer bytes = finish(builder);
        assert (bytes.getShort(24) & 0xFFFF) == 4 << 4 : "block light from setUv2";
        assert (bytes.getShort(26) & 0xFFFF) == 11 << 4 : "sky light from setUv2";
    }

    private static void colourHelpers() {
        BufferBuilder builder = begin(DefaultVertexFormats.BLOCK);
        BufferBuilderConsumer consumer = new BufferBuilderConsumer(builder);

        consumer.addVertex(0, 0, 0).setColor(0x80204060);
        consumer.addVertex(0, 0, 0).setWhiteAlpha(0x7F);
        consumer.addVertex(0, 0, 0).setColor(1.0F, 0.0F, 0.0F, 1.0F);
        consumer.flush();

        ByteBuffer bytes = finish(builder);
        assertColor(bytes, 12, 0x20, 0x40, 0x60, 0x80);
        assertColor(bytes, BLOCK_STRIDE + 12, 0xFF, 0xFF, 0xFF, 0x7F);
        assertColor(bytes, BLOCK_STRIDE * 2 + 12, 0xFF, 0, 0, 0xFF);

        // A vertex that sets no colour is opaque white, not transparent black.
        BufferBuilder plain = begin(DefaultVertexFormats.BLOCK);
        BufferBuilderConsumer plainConsumer = new BufferBuilderConsumer(plain);
        plainConsumer.addVertex(0, 0, 0);
        plainConsumer.flush();
        assertColor(finish(plain), 12, 0xFF, 0xFF, 0xFF, 0xFF);
    }

    private static void itemFormatNormals() {
        BufferBuilder builder = begin(DefaultVertexFormats.ITEM);
        BufferBuilderConsumer consumer = new BufferBuilderConsumer(builder);

        consumer.addVertex(0, 0, 0).setColor(255, 255, 255, 255).setUv(0, 0).setNormal(0, 1, 0);
        consumer.flush();

        // Position 12, colour 4, tex 8, normal 3, padding 1.
        assert builder.getVertexFormat().getSize() == 28 : builder.getVertexFormat().getSize() + "";
        ByteBuffer bytes = finish(builder);
        assert bytes.get(24) == 0 : "normal x";
        assert bytes.get(25) == 127 : "normal y, as a signed byte";
        assert bytes.get(26) == 0 : "normal z";
    }

    private static void transformedConsumer() {
        BufferBuilder builder = begin(DefaultVertexFormats.ITEM);
        BufferBuilderConsumer sink = new BufferBuilderConsumer(builder);

        PoseStack pose = new PoseStack();
        pose.translate(5, 0, 0);
        pose.mulPose(new Quaternionf().rotateZ((float) Math.PI / 2.0F));

        VertexConsumer transformed = VertexConsumer.transformed(sink, pose.last());
        transformed.addVertex(1.0F, 0.0F, 0.0F).setColor(255, 255, 255, 255).setUv(0, 0).setNormal(1, 0, 0);
        sink.flush();

        ByteBuffer bytes = finish(builder);
        // Rotated a quarter turn about z, then translated: (1,0,0) becomes (5,1,0).
        assert Math.abs(bytes.getFloat(0) - 5.0F) < EPSILON : bytes.getFloat(0) + "";
        assert Math.abs(bytes.getFloat(4) - 1.0F) < EPSILON : bytes.getFloat(4) + "";
        // The normal is rotated but not translated. Quantised to a signed byte, and the rotation
        // leaves a float a hair under 1, so 126 and 127 are both correct.
        assert Math.abs(bytes.get(24)) <= 1 : "normal x after rotation was " + bytes.get(24);
        assert bytes.get(25) >= 126 : "normal y after rotation was " + bytes.get(25);
    }

    private static void renderTypeIdentity() {
        RenderType first = RenderType.builder("prompt:test").order(5).build();
        RenderType same = RenderType.builder("prompt:test").order(99).lightmap().build();
        RenderType other = RenderType.builder("prompt:other").build();

        // Identity is the name, so two declarations of one type share a batch.
        assert first.equals(same) && first.hashCode() == same.hashCode();
        assert !first.equals(other);

        assert first.format() == DefaultVertexFormats.BLOCK : "the default format is BLOCK";
        assert first.mode() == GL11.GL_QUADS;
        assert first.order() == 5;
        assert !first.lightmap() && same.lightmap();
        assert other.depthTest() && other.depthWrite() && other.cull() : "the defaults are opaque geometry";
        assert other.blend() == RenderType.Blend.OFF;
        assert !other.sortOnUpload();
    }

    private static void overlayPacking() {
        assert OverlayTexture.u(OverlayTexture.NO_OVERLAY) == 0;
        assert OverlayTexture.v(OverlayTexture.NO_OVERLAY) == 10;
        int packed = OverlayTexture.pack(3, 7);
        assert OverlayTexture.u(packed) == 3 && OverlayTexture.v(packed) == 7;
    }

    private static int packLight(int sky, int block) {
        return sky << 20 | block << 4;
    }

    private static Vector3f position(PoseStack pose, float x, float y, float z) {
        return pose.last().pose().transformPosition(x, y, z, new Vector3f());
    }

    private static BufferBuilder begin(VertexFormat format) {
        BufferBuilder builder = new BufferBuilder(format.getSize() * 16);
        builder.begin(GL11.GL_QUADS, format);
        return builder;
    }

    private static ByteBuffer finish(BufferBuilder builder) {
        builder.finishDrawing();
        return builder.getByteBuffer();
    }

    /**
     * 1.12.2 writes a packed colour in native byte order, so the bytes land reversed on a
     * big-endian machine.
     */
    private static void assertColor(ByteBuffer bytes, int offset, int red, int green, int blue, int alpha) {
        int[] expected = ByteOrder.nativeOrder() == ByteOrder.LITTLE_ENDIAN
            ? new int[] { red, green, blue, alpha }
            : new int[] { alpha, blue, green, red };
        for (int i = 0; i < 4; i++) {
            int actual = bytes.get(offset + i) & 0xFF;
            assert actual == expected[i] : "colour byte " + i + " was " + actual + ", expected " + expected[i];
        }
    }
}
