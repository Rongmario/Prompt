/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.render;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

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

    /** {@code DefaultVertexFormats.BLOCK}: 3 floats, 4 bytes, 2 floats, 2 shorts. */
    private static final int STRIDE = 28;
    private static final int COLOUR_OFFSET = 12;
    private static final int UV_OFFSET = 16;
    private static final int LIGHT_OFFSET = 24;

    private final byte[] data;
    private final int vertexCount;

    private StructureBuffer(byte[] data, int vertexCount) {
        this.data = data;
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
        byte[] data = new byte[vertexCount * STRIDE];
        ByteBuffer bytes = builder.getByteBuffer();
        bytes.position(0);
        bytes.limit(data.length);
        bytes.get(data);
        bytes.clear();

        return new StructureBuffer(data, vertexCount);
    }

    public boolean isEmpty() {
        return this.vertexCount == 0;
    }

    public int vertexCount() {
        return this.vertexCount;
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

        ByteBuffer bytes = ByteBuffer.wrap(this.data).order(ByteOrder.nativeOrder());
        VertexConsumer transformed = VertexConsumer.transformed(out, pose.last());

        for (int vertex = 0; vertex < this.vertexCount; vertex++) {
            int base = vertex * STRIDE;
            float x = bytes.getFloat(base);
            float y = bytes.getFloat(base + 4);
            float z = bytes.getFloat(base + 8);

            // Vanilla writes the colour as little endian RGBA bytes.
            int red = bytes.get(base + COLOUR_OFFSET) & 0xFF;
            int green = bytes.get(base + COLOUR_OFFSET + 1) & 0xFF;
            int blue = bytes.get(base + COLOUR_OFFSET + 2) & 0xFF;
            int alpha = bytes.get(base + COLOUR_OFFSET + 3) & 0xFF;

            float u = bytes.getFloat(base + UV_OFFSET);
            float v = bytes.getFloat(base + UV_OFFSET + 4);

            // The lightmap element is two shorts, which recombine into the packing a consumer
            // takes.
            int baked = (bytes.getShort(base + LIGHT_OFFSET) & 0xFFFF) << 16
                | bytes.getShort(base + LIGHT_OFFSET + 2) & 0xFFFF;

            // No normal: DefaultVertexFormats.BLOCK declares none, and the shading is already in
            // the colour the bake wrote.
            transformed.addVertex(x, y, z)
                .setColor(red, green, blue, alpha)
                .setUv(u, v)
                .setLight(probe.light(x, y, z, baked));
        }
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
