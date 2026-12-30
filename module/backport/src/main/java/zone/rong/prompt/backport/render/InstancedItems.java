/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.render;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntLinkedOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.client.model.BakedItemModel;
import net.minecraftforge.client.model.PerspectiveMapWrapper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.commons.lang3.tuple.Pair;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Item models recorded for the instancing backend, placed as {@code RenderItem} places them.
 *
 * <p>An item the backend cannot draw as vanilla would is left to the caller: one with its own
 * renderer, a glint or a vertex format that carries its own light.
 */
@SideOnly(Side.CLIENT)
public final class InstancedItems {

    /** A model that hands out a new override per call would otherwise grow the caches forever. */
    private static final int LIMIT = 4096;

    private static final Map<IBakedModel, Info> INFO = new IdentityHashMap<>();
    private static final Map<Key, SuperByteBuffer> BUFFERS = new HashMap<>();
    /**
     * The display transform of each model that always answers with the same one, which Forge's two
     * standard item models do. Any other model is asked every time.
     */
    private static final Map<IBakedModel, Matrix4f> DISPLAY = new IdentityHashMap<>();

    private static final Matrix4f TRANSFORM = new Matrix4f();
    private static final Matrix4f PERSPECTIVE = new Matrix4f();

    private InstancedItems() {}

    /**
     * Records a stack shown as {@code TransformType.FIXED} shows it.
     *
     * @return whether the backend draws this stack, so the caller must not
     */
    public static boolean record(ItemStack stack, PoseStack pose, int packedLight) {
        if (!InstancedModels.isRecording() || stack.isEmpty() || stack.hasEffect()) {
            return false;
        }
        IBakedModel model = Minecraft.getMinecraft().getRenderItem()
            .getItemModelWithOverrides(stack, null, null);
        IBakedModel drawn = model;
        Matrix4f display = DISPLAY.get(model);
        if (display == null) {
            Pair<? extends IBakedModel, javax.vecmath.Matrix4f> perspective =
                model.handlePerspective(ItemCameraTransforms.TransformType.FIXED);
            drawn = perspective.getLeft();
            display = convert(perspective.getRight());
            if ((model.getClass() == BakedItemModel.class || model.getClass() == PerspectiveMapWrapper.class)
                && DISPLAY.size() < LIMIT) {
                DISPLAY.put(model, new Matrix4f(display));
            }
        }
        Info info = INFO.get(drawn);
        if (info == null) {
            if (INFO.size() >= LIMIT) {
                return false;
            }
            info = Info.of(drawn);
            INFO.put(drawn, info);
        }
        if (!info.instanceable) {
            return false;
        }
        SuperByteBuffer buffer = buffer(stack, drawn, info.tintIndices);
        if (buffer == null) {
            return false;
        }

        TRANSFORM.set(pose.last().pose()).mul(display).translate(-0.5F, -0.5F, -0.5F);
        return InstancedModels.record(buffer, null, TextureMap.LOCATION_BLOCKS_TEXTURE, true, true, TRANSFORM,
            0xFF, 0xFF, 0xFF, 0xFF, packedLight);
    }

    /** Call once new models are baked. */
    static void invalidate() {
        INFO.clear();
        BUFFERS.clear();
        DISPLAY.clear();
    }

    /** Into a shared matrix, which the next call overwrites. */
    private static Matrix4f convert(@Nullable javax.vecmath.Matrix4f m) {
        return m == null ? PERSPECTIVE.identity()
            : PERSPECTIVE.set(m.m00, m.m10, m.m20, m.m30, m.m01, m.m11, m.m21, m.m31,
                m.m02, m.m12, m.m22, m.m32, m.m03, m.m13, m.m23, m.m33);
    }

    private static SuperByteBuffer buffer(ItemStack stack, IBakedModel model, int[] tintIndices) {
        int[] colours = new int[tintIndices.length];
        for (int i = 0; i < colours.length; i++) {
            colours[i] = Minecraft.getMinecraft().getItemColors().colorMultiplier(stack, tintIndices[i]);
        }
        Key key = new Key(model, IntArrayList.wrap(colours));
        SuperByteBuffer buffer = BUFFERS.get(key);
        if (buffer == null && BUFFERS.size() < LIMIT) {
            buffer = SuperByteBuffer.bake(model, null, index -> {
                for (int i = 0; i < tintIndices.length; i++) {
                    if (tintIndices[i] == index) {
                        return colours[i];
                    }
                }
                return -1;
            }, new PoseStack().last());
            BUFFERS.put(key, buffer);
        }
        return buffer;
    }

    /** Baked models compare by identity. */
    private record Key(IBakedModel model, IntArrayList colours) {}

    private record Info(boolean instanceable, int[] tintIndices) {

        static Info of(IBakedModel model) {
            if (model.isBuiltInRenderer()) {
                return new Info(false, new int[0]);
            }
            List<BakedQuad> quads = new ArrayList<>(model.getQuads(null, null, 0L));
            for (EnumFacing side : EnumFacing.values()) {
                quads.addAll(model.getQuads(null, side, 0L));
            }
            IntSet tints = new IntLinkedOpenHashSet();
            for (BakedQuad quad : quads) {
                if (quad.getFormat() != DefaultVertexFormats.ITEM) {
                    return new Info(false, new int[0]);
                }
                if (quad.hasTintIndex()) {
                    tints.add(quad.getTintIndex());
                }
            }
            return new Info(true, tints.toIntArray());
        }
    }
}
