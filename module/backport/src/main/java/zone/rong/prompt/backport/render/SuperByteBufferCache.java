/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.render;

import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;

/**
 * Every {@link SuperByteBuffer} baked since the last resource reload. The lookups are the ones
 * Create's {@code CachedBuffers} offers.
 */
@SideOnly(Side.CLIENT)
public final class SuperByteBufferCache {

    private static final Map<Object, SuperByteBuffer> BUFFERS = new HashMap<>();
    // A block state hashes by walking its properties on every call, and equals only itself.
    private static final Map<IBlockState, SuperByteBuffer> BLOCKS = new Reference2ObjectOpenHashMap<>();

    private SuperByteBufferCache() {}

    /** The model the block draws in the world, with the tint it has outside of any biome. */
    public static SuperByteBuffer block(IBlockState state) {
        SuperByteBuffer buffer = BLOCKS.get(state);
        if (buffer == null) {
            buffer = SuperByteBuffer.bake(
                Minecraft.getMinecraft().getBlockRendererDispatcher().getModelForState(state), state,
                new PoseStack().last());
            BLOCKS.put(state, buffer);
        }
        return buffer;
    }

    static SuperByteBuffer model(IBakedModel model) {
        return BUFFERS.computeIfAbsent(model,
            key -> SuperByteBuffer.bake((IBakedModel) key, null, new PoseStack().last()));
    }

    public static SuperByteBuffer partial(PartialModel partial) {
        return BUFFERS.computeIfAbsent(partial,
            key -> SuperByteBuffer.bake(((PartialModel) key).get(), null, new PoseStack().last()));
    }

    /** A model authored pointing south, turned to point the given way. */
    public static SuperByteBuffer partialFacing(PartialModel partial, EnumFacing facing) {
        return faced(partial, facing, 0.0F);
    }

    /** A model authored pointing up, turned to point the given way. */
    public static SuperByteBuffer partialFacingVertical(PartialModel partial, EnumFacing facing) {
        return faced(partial, facing, 90.0F);
    }

    private static SuperByteBuffer faced(PartialModel partial, EnumFacing facing, float tilt) {
        return BUFFERS.computeIfAbsent(new Faced(partial, facing, tilt), key -> {
            float yaw = facing.getAxis().isVertical() ? 0.0F : -facing.getHorizontalAngle();
            float pitch = -90.0F * facing.getYOffset() + tilt;
            PoseStack pose = new PoseStack();
            pose.rotateAround(new Quaternionf().rotateY((float) Math.toRadians(yaw))
                .rotateX((float) Math.toRadians(pitch)), 0.5F, 0.5F, 0.5F);
            return SuperByteBuffer.bake(partial.get(), null, pose.last());
        });
    }

    /** Call once new models are baked, because a buffer keeps texture coordinates of the old atlas. */
    public static void invalidate() {
        BUFFERS.clear();
        BLOCKS.clear();
        InstancedItems.invalidate();
    }

    private record Faced(PartialModel partial, EnumFacing facing, float tilt) {}
}
