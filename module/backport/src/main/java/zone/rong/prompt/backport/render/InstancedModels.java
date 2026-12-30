/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.render;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Matrix4f;

/**
 * The models one block entity's renderer drew last, kept for an instancing backend to draw instead.
 *
 * <p>The renderer runs as usual and stays the only description of what a block looks like. While it
 * runs, each cutout model is recorded here, and once the backend has taken the recording over, the
 * model is no longer written vertex by vertex. Items, fluids and translucent
 * geometry are drawn as before. Nothing here depends on a particular backend.
 */
@SideOnly(Side.CLIENT)
public final class InstancedModels {

    /** One model, placed relative to the block's own corner. */
    public record Part(SuperByteBuffer model, @Nullable ModelBuffer.UvShift uvShift, ResourceLocation texture,
                       boolean diffuse, boolean item, Matrix4f transform, int red, int green, int blue, int alpha,
                       int light) {}

    private static final Map<TileEntity, InstancedModels> ALL = new ConcurrentHashMap<>();

    private static InstancedModels recording;
    /** Takes what a renderer draws into its block's own space. */
    private static final Matrix4f TO_LOCAL = new Matrix4f();

    private final List<Part> parts = new ArrayList<>();
    private boolean dirty;
    private boolean taken;

    private InstancedModels() {}

    public static InstancedModels register(TileEntity blockEntity) {
        InstancedModels models = new InstancedModels();
        ALL.put(blockEntity, models);
        return models;
    }

    public static void unregister(TileEntity blockEntity, InstancedModels models) {
        ALL.remove(blockEntity, models);
    }

    /**
     * @return what was recorded since the last call, or null when the renderer has not run since
     */
    public @Nullable List<Part> take() {
        if (!this.dirty) {
            return null;
        }
        this.dirty = false;
        this.taken = true;
        return this.parts;
    }

    static void begin(TileEntity blockEntity, double x, double y, double z) {
        start(blockEntity);
        TO_LOCAL.translation((float) -x, (float) -y, (float) -z);
    }

    /**
     * Records a block entity whose block sits at {@code corner} inside a structure drawn under
     * {@code structure}. Call {@link #end} once its renderer has run.
     */
    public static void beginCarried(TileEntity blockEntity, Matrix4f structure, BlockPos corner) {
        start(blockEntity);
        if (recording != null) {
            structure.invert(TO_LOCAL).translateLocal(-corner.getX(), -corner.getY(), -corner.getZ());
        }
    }

    private static void start(TileEntity blockEntity) {
        recording = ALL.get(blockEntity);
        if (recording != null) {
            recording.parts.clear();
            recording.dirty = true;
        }
    }

    public static void end() {
        recording = null;
    }

    static boolean isRecording() {
        return recording != null;
    }

    /**
     * @param transform from model space to the space the renderer draws in
     * @return whether the backend draws this model, so the caller must not
     */
    static boolean record(SuperByteBuffer model, @Nullable ModelBuffer.UvShift uvShift, ResourceLocation texture,
                          boolean diffuse, boolean item, Matrix4f transform, int red, int green, int blue,
                          int alpha, int light) {
        Matrix4f local = TO_LOCAL.mul(transform, new Matrix4f());
        recording.parts.add(new Part(model, uvShift, texture, diffuse, item, local, red, green, blue, alpha, light));
        return recording.taken;
    }
}
