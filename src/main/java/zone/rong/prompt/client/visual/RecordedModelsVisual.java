/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client.visual;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.visual.AbstractBlockEntityVisual;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Matrix4f;
import zone.rong.prompt.backport.render.InstancedModels;
import zone.rong.prompt.content.contraptions.ContraptionWorld;

/** One instance for each model the block entity's renderer drew last. */
@SideOnly(Side.CLIENT)
final class RecordedModelsVisual<T extends TileEntity> extends AbstractBlockEntityVisual<T> {

    private final InstancedModels models;
    private final List<Slot> slots = new ArrayList<>();
    private final Matrix4f pose = new Matrix4f();
    /** Items go out of sight with their renderer, where models that are part of the block stay. */
    private boolean itemsHidden;

    RecordedModelsVisual(VisualizationContext context, T blockEntity, float partialTick) {
        super(context, blockEntity, partialTick);
        this.models = InstancedModels.register(blockEntity);
        InstancedRendering.VISUALS.add(this);
    }

    /** CrankShaft may delete a visual from a worker thread. */
    synchronized void apply() {
        boolean far = !(this.blockEntity.getWorld() instanceof ContraptionWorld)
            && !InstancedRendering.inRange(this.blockEntity);
        if (far != this.itemsHidden) {
            this.itemsHidden = far;
            for (Slot slot : this.slots) {
                if (slot.key.item()) {
                    slot.instance.setVisible(!far);
                }
            }
        }
        List<InstancedModels.Part> parts = this.models.take();
        if (parts == null) {
            return;
        }
        for (int i = 0; i < parts.size(); i++) {
            InstancedModels.Part part = parts.get(i);
            Slot slot = i < this.slots.size() ? this.slots.get(i) : null;
            if (slot == null || !slot.matches(part)) {
                Slot created = this.createSlot(part);
                if (slot == null) {
                    this.slots.add(created);
                } else {
                    slot.instance.delete();
                    this.slots.set(i, created);
                }
                slot = created;
            }
            this.pose.translation(this.visualPos.getX(), this.visualPos.getY(), this.visualPos.getZ())
                .mul(part.transform());
            TransformedInstance instance = slot.instance;
            instance.setTransform(this.pose);
            instance.color(part.red(), part.green(), part.blue(), part.alpha())
                .light(part.light())
                .setChanged();
        }
        while (this.slots.size() > parts.size()) {
            this.slots.remove(this.slots.size() - 1).instance.delete();
        }
    }

    private Slot createSlot(InstancedModels.Part part) {
        MeshModels.Key key = new MeshModels.Key(part.model(), part.uvShift(), part.texture(),
            part.diffuse(), part.item());
        return new Slot(key, this.instancerProvider()
            .instancer(InstanceTypes.TRANSFORMED, MeshModels.get(key))
            .createInstance());
    }

    /** Every recording carries its own light. */
    @Override
    public void updateLight(float partialTick) {}

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        for (Slot slot : this.slots) {
            consumer.accept(slot.instance);
        }
    }

    @Override
    protected synchronized void _delete() {
        InstancedRendering.VISUALS.remove(this);
        InstancedModels.unregister(this.blockEntity, this.models);
        for (Slot slot : this.slots) {
            slot.instance.delete();
        }
        this.slots.clear();
    }

    private record Slot(MeshModels.Key key, TransformedInstance instance) {

        boolean matches(InstancedModels.Part part) {
            return this.key.model() == part.model() && this.key.diffuse() == part.diffuse()
                && this.key.item() == part.item()
                && Objects.equals(this.key.uvShift(), part.uvShift())
                && this.key.texture().equals(part.texture());
        }
    }
}
