/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client.visual;

import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.visual.AbstractBlockEntityVisual;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Matrix4f;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBuffer;
import zone.rong.prompt.client.TrackRenderer;
import zone.rong.prompt.content.trains.track.BezierConnection;
import zone.rong.prompt.content.trains.track.TrackBlockEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Curved track, whose pieces are placed once each time the curves change. */
@SideOnly(Side.CLIENT)
final class TrackVisual extends AbstractBlockEntityVisual<TrackBlockEntity> {

    private final List<BezierConnection> shown = new ArrayList<>();
    private final List<TransformedInstance> instances = new ArrayList<>();
    /** The block each instance takes its light from. */
    private final List<BlockPos> lit = new ArrayList<>();

    private int refreshedAt = -1;
    private boolean hidden;
    private boolean deleted;

    TrackVisual(VisualizationContext context, TrackBlockEntity track, float partialTick) {
        super(context, track, partialTick);
        InstancedRendering.TRACKS.add(this);
    }

    /** Render thread only, because the models are baked and cached there. */
    synchronized void refresh() {
        int now = AnimationTickHolder.getTicks();
        if (this.deleted || now == this.refreshedAt) {
            return;
        }
        this.refreshedAt = now;
        boolean far = !InstancedRendering.inRange(this.blockEntity);
        if (far != this.hidden) {
            this.hidden = far;
            this.instances.forEach(instance -> instance.setVisible(!far));
        }
        if (far || this.matches()) {
            return;
        }

        this.deleteInstances();
        PoseStack pose = new PoseStack();
        for (BezierConnection curve : this.blockEntity.getConnections().values()) {
            this.shown.add(curve);
            TrackRenderer.curve(curve, pose, (model, block) -> this.place(model, pose, block));
        }
    }

    /** A packet replaces the connections, so the same objects mean the same curves. */
    private boolean matches() {
        int i = 0;
        for (BezierConnection curve : this.blockEntity.getConnections().values()) {
            if (i >= this.shown.size() || this.shown.get(i++) != curve) {
                return false;
            }
        }
        return i == this.shown.size();
    }

    private void place(SuperByteBuffer model, PoseStack pose, BlockPos block) {
        TransformedInstance instance = this.instancerProvider()
            .instancer(InstanceTypes.TRANSFORMED, MeshModels.get(new MeshModels.Key(model, null,
                TextureMap.LOCATION_BLOCKS_TEXTURE, true, false)))
            .createInstance();
        instance.setTransform(new Matrix4f().translation(this.visualPos.getX(), this.visualPos.getY(),
            this.visualPos.getZ()).mul(pose.last().pose()));
        instance.light(this.level.getCombinedLight(block, 0)).setChanged();
        this.instances.add(instance);
        this.lit.add(block);
    }

    @Override
    public synchronized void updateLight(float partialTick) {
        for (int i = 0; i < this.instances.size(); i++) {
            this.instances.get(i).light(this.level.getCombinedLight(this.lit.get(i), 0)).setChanged();
        }
    }

    @Override
    public synchronized void update(float partialTick) {
        this.refreshedAt = -1;
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        this.instances.forEach(consumer);
    }

    private void deleteInstances() {
        this.instances.forEach(Instance::delete);
        this.instances.clear();
        this.lit.clear();
        this.shown.clear();
    }

    /** CrankShaft may delete a visual from a worker thread. */
    @Override
    protected synchronized void _delete() {
        this.deleted = true;
        InstancedRendering.TRACKS.remove(this);
        this.deleteInstances();
    }
}
