/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client.visual;

import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.ColoredLitInstance;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.visual.AbstractBlockEntityVisual;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Matrix4f;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.backport.render.SuperByteBuffer;
import zone.rong.prompt.client.KineticBlockEntityRenderer;
import zone.rong.prompt.client.KineticParts;
import zone.rong.prompt.content.contraptions.ContraptionWorld;
import zone.rong.prompt.content.kinetics.base.IRotate;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * A kinetic component the vertex shader turns. Its instances are written only when what it is made
 * of changes, which is looked at once a tick.
 */
@SideOnly(Side.CLIENT)
final class RotatingVisual<T extends KineticBlockEntity> extends AbstractBlockEntityVisual<T> {

    /** A tick turns RPM times this many degrees, and a second is twenty ticks. */
    private static final float DEGREES_A_SECOND = 6.0F;

    private final KineticParts.Source<? super T> source;
    /** Whether the parts show the component's stress. */
    private final boolean tinted;
    private final Collected collected = new Collected();
    private final List<Part> shown = new ArrayList<>();
    private final List<ColoredLitInstance> instances = new ArrayList<>();

    private int tint;
    private int refreshedAt = -1;
    private boolean hidden;
    private boolean deleted;

    RotatingVisual(VisualizationContext context, T blockEntity, float partialTick,
                   KineticParts.Source<? super T> source, boolean tinted) {
        super(context, blockEntity, partialTick);
        this.source = source;
        this.tinted = tinted;
        InstancedRendering.ROTATING.put(blockEntity, this);
    }

    /** Render thread only, because the models are baked and cached there. */
    synchronized void refresh() {
        int now = AnimationTickHolder.getTicks();
        if (this.deleted || now == this.refreshedAt) {
            return;
        }
        this.refreshedAt = now;

        // A carried component goes out of sight with its structure.
        boolean far = !(this.blockEntity.getWorld() instanceof ContraptionWorld)
            && !InstancedRendering.inRange(this.blockEntity);
        if (far != this.hidden) {
            this.hidden = far;
            this.instances.forEach(instance -> instance.setVisible(!far));
        }
        if (far) {
            return;
        }

        List<Part> parts = this.collected.parts;
        parts.clear();
        IBlockState state = this.blockEntity.getBlockState();
        // The block can be gone for a frame before its block entity is.
        if (state.getBlock() instanceof IRotate) {
            this.source.parts(this.blockEntity, state, this.collected);
        }
        int tint = this.tinted ? KineticBlockEntityRenderer.tint(this.blockEntity) : 0xFFFFFF;
        if (tint == this.tint && parts.equals(this.shown)) {
            // A neighbour can lie in a section whose light updates never reach this visual.
            if (parts.stream().anyMatch(part -> part.litFrom != null)) {
                this.updateLight(0);
            }
            return;
        }
        this.tint = tint;
        this.deleteInstances();
        this.shown.addAll(parts);
        for (Part part : parts) {
            this.instances.add(this.create(part, tint, this.light(part)));
        }
    }

    private ColoredLitInstance create(Part part, int tint, int light) {
        MeshModels.Key key = new MeshModels.Key(part.model, null, TextureMap.LOCATION_BLOCKS_TEXTURE, true, false);
        if (part.axis == null) {
            TransformedInstance instance = this.instancerProvider()
                .instancer(InstanceTypes.TRANSFORMED, MeshModels.get(key))
                .createInstance();
            instance.setTransform(new Matrix4f().translation(this.visualPos.getX(), this.visualPos.getY(),
                this.visualPos.getZ()));
            instance.light(light).setChanged();
            return instance;
        }
        RotatingInstance instance = this.instancerProvider()
            .instancer(RotatingInstance.TYPE, MeshModels.get(key))
            .createInstance();
        instance.position(this.visualPos)
            .rotation(part.axis, part.speed * DEGREES_A_SECOND, part.offset)
            .colorRgb(tint)
            .light(light)
            .setChanged();
        return instance;
    }

    /** A carried component is lit by the shader from where the structure is now. */
    private int light(Part part) {
        return this.blockEntity.getWorld() instanceof ContraptionWorld ? 0
            : this.blockEntity.getWorld().getCombinedLight(
                part.litFrom == null ? this.pos : this.pos.offset(part.litFrom), 0);
    }

    @Override
    public synchronized void updateLight(float partialTick) {
        for (int i = 0; i < this.instances.size(); i++) {
            this.instances.get(i).light(this.light(this.shown.get(i))).setChanged();
        }
    }

    @Override
    public synchronized void update(float partialTick) {
        this.refreshedAt = -1;
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        for (ColoredLitInstance instance : this.instances) {
            consumer.accept(instance);
        }
    }

    private void deleteInstances() {
        this.instances.forEach(Instance::delete);
        this.instances.clear();
        this.shown.clear();
    }

    /** CrankShaft may delete a visual from a worker thread. */
    @Override
    protected synchronized void _delete() {
        this.deleted = true;
        InstancedRendering.ROTATING.remove(this.blockEntity, this);
        this.deleteInstances();
    }

    /** A null axis stands for a model that does not turn. */
    private record Part(SuperByteBuffer model, @Nullable EnumFacing.Axis axis, float speed, float offset,
                        @Nullable EnumFacing litFrom) {}

    private static final class Collected implements KineticParts {

        private final List<Part> parts = new ArrayList<>();

        @Override
        public void turning(SuperByteBuffer model, EnumFacing.Axis axis, float speed, float offset) {
            this.parts.add(new Part(model, axis, speed, offset, null));
        }

        @Override
        public void turning(SuperByteBuffer model, EnumFacing.Axis axis, float speed, float offset,
                            EnumFacing litFrom) {
            this.parts.add(new Part(model, axis, speed, offset, litFrom));
        }

        @Override
        public void still(SuperByteBuffer model) {
            this.parts.add(new Part(model, null, 0, 0, null));
        }
    }
}
