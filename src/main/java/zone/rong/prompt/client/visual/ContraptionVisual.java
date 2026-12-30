/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client.visual;

import dev.engine_room.flywheel.api.material.CardinalLightingMode;
import dev.engine_room.flywheel.api.material.Material;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.api.vertex.MutableVertexList;
import dev.engine_room.flywheel.api.visual.BlockEntityVisual;
import dev.engine_room.flywheel.api.visual.ShaderLightVisual;
import dev.engine_room.flywheel.api.visual.Visual;
import dev.engine_room.flywheel.api.visualization.BlockEntityVisualizer;
import dev.engine_room.flywheel.api.visualization.VisualEmbedding;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.backend.engine.SectionPos;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.material.CutoutShaders;
import dev.engine_room.flywheel.lib.material.LightShaders;
import dev.engine_room.flywheel.lib.material.SimpleMaterial;
import dev.engine_room.flywheel.lib.model.QuadMesh;
import dev.engine_room.flywheel.lib.model.SingleMeshModel;
import dev.engine_room.flywheel.lib.visual.AbstractEntityVisual;
import dev.engine_room.flywheel.lib.visualization.VisualizationHelper;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3i;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.joml.Vector4fc;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.StructureBuffer;
import zone.rong.prompt.client.ContraptionEntityRenderer;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;

/**
 * A contraption's solid blocks as one mesh in an embedding, so moving the structure is one matrix.
 *
 * <p>The mesh is the same bake the renderer draws without a backend, so colours and shading match.
 * Light comes from the world sections around the entity.
 */
@SideOnly(Side.CLIENT)
final class ContraptionVisual<T extends AbstractContraptionEntity> extends AbstractEntityVisual<T>
    implements ShaderLightVisual {

    private static final Material MATERIAL = SimpleMaterial.builder()
        .cutout(CutoutShaders.ONE_TENTH)
        .light(LightShaders.SMOOTH_WHEN_EMBEDDED)
        .texture(TextureMap.LOCATION_BLOCKS_TEXTURE)
        .mipmap(true)
        .cardinalLightingMode(CardinalLightingMode.OFF)
        .ambientOcclusion(false)
        .useOverlay(false)
        .build();

    /** Shrinks everything in an embedding to a point, which draws nothing. */
    private static final Matrix4f NOWHERE = new Matrix4f().scaling(0.0F);
    private static final Matrix3f NOWHERE_NORMAL = new Matrix3f();

    private final VisualEmbedding embedding;
    private final ContraptionEntityRenderer<? super T> renderer;
    private final PoseStack pose = new PoseStack();
    private final List<BlockEntityVisual<?>> carried = new ArrayList<>();

    private SectionCollector sections;
    private AxisAlignedBB sectionBounds;
    private StructureBuffer shown;
    private TransformedInstance structure;
    private boolean deleted;

    ContraptionVisual(VisualizationContext context, T entity, float partialTick,
                      ContraptionEntityRenderer<? super T> renderer) {
        super(context, entity, partialTick);
        this.renderer = renderer;
        // Carried block entities are placed by their position in the structure.
        this.embedding = context.createEmbedding(Vec3i.NULL_VECTOR);
        InstancedRendering.CONTRAPTIONS.add(this);
    }

    /** Render thread only, because baking reads models and the structure's world. */
    synchronized void frame(float partialTick) {
        if (this.deleted || !this.renderer.shouldRender(this.entity)) {
            return;
        }
        TileEntityRendererDispatcher view = TileEntityRendererDispatcher.instance;
        if (!this.entity.isInRangeToRender3d(view.entityX, view.entityY, view.entityZ)) {
            this.embedding.transforms(NOWHERE, NOWHERE_NORMAL);
            return;
        }
        StructureBuffer solid = this.renderer.solidStructure(this.entity);
        if (solid != this.shown) {
            this.show(solid, partialTick);
        }

        var origin = this.renderOrigin();
        this.pose.setIdentity();
        this.pose.translate(
            (float) (this.entity.lastTickPosX + (this.entity.posX - this.entity.lastTickPosX) * partialTick
                - origin.getX()),
            (float) (this.entity.lastTickPosY + (this.entity.posY - this.entity.lastTickPosY) * partialTick
                - origin.getY()),
            (float) (this.entity.lastTickPosZ + (this.entity.posZ - this.entity.lastTickPosZ) * partialTick
                - origin.getZ()));
        this.renderer.applyLocalTransforms(this.entity, this.pose, partialTick);
        this.embedding.transforms(this.pose.last().pose(), this.pose.last().normal());
        this.collectSections();
    }

    private void show(StructureBuffer solid, float partialTick) {
        this.hide();
        this.shown = solid;
        if (!solid.isEmpty()) {
            Model model = new SingleMeshModel(new Mesh(solid.vertexData(), solid.vertexCount()), MATERIAL);
            this.structure = this.embedding.instancerProvider()
                .instancer(InstanceTypes.TRANSFORMED, model)
                .createInstance();
            this.structure.setChanged();
        }
        for (TileEntity blockEntity : this.renderer.carriedBlockEntities(this.entity)) {
            BlockEntityVisualizer<? super TileEntity> visualizer = VisualizationHelper.getVisualizer(blockEntity);
            if (visualizer != null) {
                this.carried.add(visualizer.createVisual(this.embedding, blockEntity, partialTick));
            }
        }
        InstancedRendering.DRAWN.add(solid);
    }

    private void hide() {
        if (this.shown != null) {
            InstancedRendering.DRAWN.remove(this.shown);
        }
        if (this.structure != null) {
            this.structure.delete();
            this.structure = null;
        }
        this.carried.forEach(Visual::delete);
        this.carried.clear();
    }

    @Override
    public void setSectionCollector(SectionCollector collector) {
        this.sections = collector;
        this.sectionBounds = null;
    }

    private void collectSections() {
        AxisAlignedBB bounds = this.entity.getEntityBoundingBox();
        if (this.sections == null || bounds.equals(this.sectionBounds)) {
            return;
        }
        this.sectionBounds = bounds;
        LongSet set = new LongOpenHashSet();
        for (int x = MathHelper.floor(bounds.minX - 1) >> 4; x <= MathHelper.floor(bounds.maxX + 1) >> 4; x++) {
            for (int y = MathHelper.floor(bounds.minY - 1) >> 4; y <= MathHelper.floor(bounds.maxY + 1) >> 4; y++) {
                for (int z = MathHelper.floor(bounds.minZ - 1) >> 4; z <= MathHelper.floor(bounds.maxZ + 1) >> 4; z++) {
                    set.add(SectionPos.asLong(x, y, z));
                }
            }
        }
        this.sections.sections(set);
    }

    @Override
    public void update(float partialTick) {}

    /** CrankShaft may delete a visual from a worker thread. */
    @Override
    protected synchronized void _delete() {
        this.deleted = true;
        InstancedRendering.CONTRAPTIONS.remove(this);
        this.hide();
        this.embedding.delete();
    }

    /** Vertices in {@code DefaultVertexFormats.BLOCK}, lit by the backend and so given no light. */
    private record Mesh(int[] data, int vertexCount) implements QuadMesh {

        private static final int STRIDE = 7;

        @Override
        public void write(MutableVertexList vertices) {
            Vector3f normal = new Vector3f();
            Vector3f edge = new Vector3f();
            for (int i = 0; i < this.vertexCount; i++) {
                if (i % 4 == 0) {
                    this.faceNormal(i, normal, edge);
                }
                int base = i * STRIDE;
                int colour = this.data[base + 3];
                vertices.x(i, Float.intBitsToFloat(this.data[base]));
                vertices.y(i, Float.intBitsToFloat(this.data[base + 1]));
                vertices.z(i, Float.intBitsToFloat(this.data[base + 2]));
                vertices.r(i, (colour & 0xFF) / 255.0F);
                vertices.g(i, (colour >> 8 & 0xFF) / 255.0F);
                vertices.b(i, (colour >> 16 & 0xFF) / 255.0F);
                vertices.a(i, (colour >>> 24) / 255.0F);
                vertices.u(i, Float.intBitsToFloat(this.data[base + 4]));
                vertices.v(i, Float.intBitsToFloat(this.data[base + 5]));
                vertices.overlay(i, 0);
                vertices.light(i, 0);
                vertices.normalX(i, normal.x);
                vertices.normalY(i, normal.y);
                vertices.normalZ(i, normal.z);
            }
        }

        /** The block format stores no normal, so it is taken from the quad's two diagonals. */
        private void faceNormal(int first, Vector3f normal, Vector3f edge) {
            this.position(first + 2, normal).sub(this.position(first, edge));
            Vector3f other = this.position(first + 3, new Vector3f()).sub(this.position(first + 1, edge));
            normal.cross(other);
            if (normal.lengthSquared() > 0.0F) {
                normal.normalize();
            } else {
                normal.set(0.0F, 1.0F, 0.0F);
            }
        }

        private Vector3f position(int vertex, Vector3f into) {
            int base = vertex * STRIDE;
            return into.set(Float.intBitsToFloat(this.data[base]), Float.intBitsToFloat(this.data[base + 1]),
                Float.intBitsToFloat(this.data[base + 2]));
        }

        @Override
        public Vector4fc boundingSphere() {
            Vector3f min = new Vector3f(Float.POSITIVE_INFINITY);
            Vector3f max = new Vector3f(Float.NEGATIVE_INFINITY);
            Vector3f point = new Vector3f();
            for (int i = 0; i < this.vertexCount; i++) {
                this.position(i, point);
                min.min(point);
                max.max(point);
            }
            Vector3f centre = min.add(max, new Vector3f()).mul(0.5F);
            return new Vector4f(centre, centre.distance(max));
        }
    }
}
