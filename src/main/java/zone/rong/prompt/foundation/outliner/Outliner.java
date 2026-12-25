/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.outliner;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;

/**
 * Catnip's outliner. An outline lives for as long as something keeps showing it under the same slot,
 * then fades out.
 */
@SideOnly(Side.CLIENT)
public final class Outliner {

    private static final int FADE_TICKS = 8;
    private static final Outliner INSTANCE = new Outliner();

    private final Map<Object, Entry> outlines = new LinkedHashMap<>();

    private Outliner() {}

    public static Outliner getInstance() {
        return INSTANCE;
    }

    public Outline.Params showAABB(Object slot, AxisAlignedBB box) {
        return this.showAABB(slot, box, 1);
    }

    public Outline.Params showAABB(Object slot, AxisAlignedBB box, int ticks) {
        AABBOutline outline = this.box(slot, box, ticks);
        outline.set(box);
        return outline.params;
    }

    /** As {@link #showAABB}, but the box glides to its new bounds. */
    public Outline.Params chaseAABB(Object slot, AxisAlignedBB box) {
        AABBOutline outline = this.box(slot, box, 1);
        outline.chase(box);
        return outline.params;
    }

    public Outline.Params showLine(Object slot, Vec3d start, Vec3d end) {
        LineOutline outline = this.line(slot);
        outline.set(start, end);
        return outline.params;
    }

    /** A line that shrinks towards one of its ends as {@code progress} reaches 1. */
    public Outline.Params endChasingLine(Object slot, Vec3d start, Vec3d end, float progress,
                                         boolean lockStart) {
        LineOutline outline = this.line(slot);
        outline.set(start, end);
        outline.chase(progress, lockStart);
        return outline.params;
    }

    public Outline.Params showCluster(Object slot, Iterable<BlockPos> positions) {
        return this.put(slot, new BlockClusterOutline(positions));
    }

    public Outline.Params showItem(Object slot, Vec3d pos, ItemStack stack) {
        return this.put(slot, new ItemOutline(pos, stack));
    }

    public void keep(Object slot) {
        Entry entry = this.outlines.get(slot);
        if (entry != null) {
            entry.ticksLeft = 1;
        }
    }

    public void remove(Object slot) {
        this.outlines.remove(slot);
    }

    public void clear() {
        this.outlines.clear();
    }

    public void tick() {
        this.outlines.values().removeIf(entry -> {
            entry.ticksLeft--;
            entry.outline.tick();
            return entry.ticksLeft < -FADE_TICKS;
        });
    }

    /**
     * @param camera the point the world is drawn relative to
     * @param eye    where the viewer is, which decides the faces a box shows from inside
     */
    public void render(PoseStack pose, MultiBufferSource buffers, Vec3d camera, Vec3d eye,
                       float partialTicks) {
        for (Entry entry : this.outlines.values()) {
            float alpha = 1.0F;
            if (entry.ticksLeft < 0) {
                int previousTicks = entry.ticksLeft + 1;
                float previous = previousTicks >= 0 ? 1.0F
                    : 1.0F + previousTicks / (float) FADE_TICKS;
                float current = 1.0F + entry.ticksLeft / (float) FADE_TICKS;
                alpha = previous + (current - previous) * MathHelper.clamp(partialTicks, 0, 1);
                alpha = alpha * alpha * alpha;
                if (alpha < 0.125F) {
                    continue;
                }
            }
            entry.outline.params.alpha = alpha;
            entry.outline.render(pose, buffers, camera, eye, partialTicks);
        }
    }

    private AABBOutline box(Object slot, AxisAlignedBB box, int ticks) {
        Entry entry = this.outlines.get(slot);
        if (entry == null || !(entry.outline instanceof AABBOutline)) {
            entry = new Entry(new AABBOutline(box));
            this.outlines.put(slot, entry);
        }
        entry.ticksLeft = ticks;
        return (AABBOutline) entry.outline;
    }

    private LineOutline line(Object slot) {
        Entry entry = this.outlines.get(slot);
        if (entry == null || !(entry.outline instanceof LineOutline)) {
            entry = new Entry(new LineOutline());
            this.outlines.put(slot, entry);
        }
        entry.ticksLeft = 1;
        return (LineOutline) entry.outline;
    }

    private Outline.Params put(Object slot, Outline outline) {
        this.outlines.put(slot, new Entry(outline));
        return outline.params;
    }

    private static final class Entry {

        private final Outline outline;
        private int ticksLeft = 1;

        private Entry(Outline outline) {
            this.outline = outline;
        }
    }
}
