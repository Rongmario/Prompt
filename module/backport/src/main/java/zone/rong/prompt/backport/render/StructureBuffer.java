/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.render;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * A whole structure's chunk geometry, baked once and re-emitted under one transform. What
 * {@link ModelBuffer} does for a single model, this does for a map of blocks.
 *
 * <p>The bake runs the blocks through vanilla's own block renderer, which is the only way to get
 * ambient occlusion, biome tint and per-block light without reimplementing them. Vanilla writes
 * into a {@link BufferBuilder}, so the bake takes the bytes it produced and keeps them.
 *
 * <p>Re-emission transforms each position and asks a {@link LightProbe} for the light, because a
 * structure that is moving is lit by where it is now rather than where it was baked. Nothing else
 * about a vertex changes, so a structure that does not change is never rebaked.
 */
@SideOnly(Side.CLIENT)
public final class StructureBuffer {

    /** Ints per vertex in {@code DefaultVertexFormats.BLOCK}: position, colour, uv and lightmap. */
    private static final int STRIDE = 7;
    private static final int COLOUR = 3;
    private static final int U = 4;
    private static final int V = 5;
    private static final int LIGHT = 6;

    private final int[] data;
    /** A copy of {@link #data} whose positions and light each emit overwrites. */
    private final int[] moved;
    private final int vertexCount;

    private StructureBuffer(int[] data, int vertexCount) {
        this.data = data;
        this.moved = data.clone();
        this.vertexCount = vertexCount;
    }

    /**
     * Bakes every block the source offers into one buffer.
     *
     * @param world     what the blocks are read through, and what lighting and tint are sampled
     *                  from. A virtual world holding only the structure.
     * @param positions every position to bake, in whatever order; vanilla does not care
     * @param layers    the chunk layers to bake into this one buffer. Each block is asked whether
     *                  it draws in each of them, which is how a cutout block joins solid geometry
     */
    public static StructureBuffer bake(IBlockAccess world, Iterable<BlockPos> positions,
                                       BlockRenderLayer... layers) {
        BlockRendererDispatcher dispatcher = Minecraft.getMinecraft().getBlockRendererDispatcher();
        BufferBuilder builder = new BufferBuilder(0x200);
        builder.begin(7, DefaultVertexFormats.BLOCK);

        // Forge reads the layer from a thread local rather than from an argument, so a block's
        // canRenderInLayer sees nothing unless it is set here.
        BlockRenderLayer previous = MinecraftForgeClient.getRenderLayer();
        try {
            for (BlockRenderLayer layer : layers) {
                ForgeHooksClient.setRenderLayer(layer);
                for (BlockPos pos : positions) {
                    IBlockState state = world.getBlockState(pos);
                    if (state.getBlock().getRenderType(state) != EnumBlockRenderType.MODEL) {
                        continue;
                    }
                    if (!state.getBlock().canRenderInLayer(state, layer)) {
                        continue;
                    }
                    dispatcher.renderBlock(state, pos, world, builder);
                }
            }
        } finally {
            ForgeHooksClient.setRenderLayer(previous);
        }

        builder.finishDrawing();

        int vertexCount = builder.getVertexCount();
        int[] data = new int[vertexCount * STRIDE];
        builder.getByteBuffer().asIntBuffer().get(data);

        return new StructureBuffer(data, vertexCount);
    }

    public boolean isEmpty() {
        return this.vertexCount == 0;
    }

    public int vertexCount() {
        return this.vertexCount;
    }

    /** Seven ints a vertex in the block format. Not to be written to. */
    public int[] vertexData() {
        return this.data;
    }

    /**
     * Writes every baked vertex through the transform.
     *
     * @param probe asked for each vertex's light. Pass {@link LightProbe#BAKED} to keep the light
     *              the bake captured.
     */
    public void emit(PoseStack pose, VertexConsumer out, LightProbe probe) {
        if (this.isEmpty()) {
            return;
        }
        if (out instanceof BufferBuilderConsumer buffer && this.append(pose.last().pose(), buffer, probe)) {
            return;
        }

        VertexConsumer transformed = VertexConsumer.transformed(out, pose.last());

        for (int base = 0; base < this.data.length; base += STRIDE) {
            float x = Float.intBitsToFloat(this.data[base]);
            float y = Float.intBitsToFloat(this.data[base + 1]);
            float z = Float.intBitsToFloat(this.data[base + 2]);
            // Vanilla writes the colour as little endian RGBA bytes.
            int colour = this.data[base + COLOUR];

            // No normal: DefaultVertexFormats.BLOCK declares none, and the shading is already in
            // the colour the bake wrote.
            transformed.addVertex(x, y, z)
                .setColor(colour & 0xFF, colour >> 8 & 0xFF, colour >> 16 & 0xFF, colour >>> 24)
                .setUv(Float.intBitsToFloat(this.data[base + U]), Float.intBitsToFloat(this.data[base + V]))
                .setLight(probe.light(x, y, z, this.bakedLight(base)));
        }
    }

    /** The same vertices written as one block, for a buffer that takes this layout as it stands. */
    private boolean append(Matrix4f transform, BufferBuilderConsumer out, LightProbe probe) {
        Vector3f position = new Vector3f();
        for (int base = 0; base < this.data.length; base += STRIDE) {
            float x = Float.intBitsToFloat(this.data[base]);
            float y = Float.intBitsToFloat(this.data[base + 1]);
            float z = Float.intBitsToFloat(this.data[base + 2]);
            transform.transformPosition(x, y, z, position);
            this.moved[base] = Float.floatToRawIntBits(position.x);
            this.moved[base + 1] = Float.floatToRawIntBits(position.y);
            this.moved[base + 2] = Float.floatToRawIntBits(position.z);
            this.moved[base + LIGHT] = probe.light(x, y, z, this.bakedLight(base));
        }
        return out.append(DefaultVertexFormats.BLOCK, this.moved);
    }

    /** The lightmap element's two shorts, recombined in the order a probe has always been given. */
    private int bakedLight(int base) {
        return Integer.rotateLeft(this.data[base + LIGHT], 16);
    }

    /**
     * Where a vertex's light comes from, given its position in the structure's own coordinates and
     * the light the bake captured there.
     */
    @FunctionalInterface
    public interface LightProbe {

        /** Keeps what the bake captured, which is right for a structure that is standing still. */
        LightProbe BAKED = (x, y, z, baked) -> baked;

        int light(float x, float y, float z, int baked);

        static LightProbe constant(int packedLight) {
            return (x, y, z, baked) -> packedLight;
        }
    }
}
