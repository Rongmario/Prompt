/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.BufferUtils;
import java.nio.FloatBuffer;
import java.util.Collection;
import java.util.HashMap;
import org.joml.Matrix4f;
import zone.rong.prompt.backport.render.InstancedModels;
import java.util.Map;
import java.util.WeakHashMap;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import zone.rong.prompt.client.visual.InstancedRendering;

import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.level.LightSource;
import zone.rong.prompt.content.contraptions.storage.MountedStorageManager;
import zone.rong.prompt.api.behaviour.MovementBehaviour;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.BlockEntityRenderers;
import zone.rong.prompt.backport.render.EntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.OverlayTexture;
import zone.rong.prompt.backport.render.StructureBuffer;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.contraptions.ContraptionWorld;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;

/**
 * Draws a moving structure: its blocks baked once into two buffers, then re-emitted every frame
 * under the entity's transform.
 *
 * <p>The bake is the expensive half and only reruns when the contraption's revision changes, so a
 * piston extending or a bearing spinning costs one matrix and one buffer walk. The structure is
 * baked at full brightness and lit per frame instead, because light belongs to where the structure
 * is now rather than where it was captured.
 *
 * <p>The block entities inside the structure are built alongside the bake and drawn under the same
 * transform. An actor can turn its block entity off and draw itself from its {@link MovementContext}
 * instead, which knows how fast it is going.
 *
 * <p>Create splits the local transform out into {@code ContraptionMatrices}, which exists to feed
 * Flywheel's separate projection stacks. Nothing here has those, so the transform is applied inline
 * and the mover-specific part is a method a subclass overrides.
 */
@SideOnly(Side.CLIENT)
public class ContraptionEntityRenderer<T extends AbstractContraptionEntity>
    extends EntityRenderer<T> {

    /** Full sky and block light, so the bake's lightmap carries nothing the probe must undo. */
    private static final int FULL_BRIGHT = 0xF0 << 20 | 0xF0 << 4;

    private static final Map<Contraption, Baked> CACHE = new WeakHashMap<>();

    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);

    @Override
    public boolean shouldRender(T entity) {
        return entity.getContraption() != null && entity.isReadyForRender();
    }

    @Override
    public void render(T entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight) {
        Contraption contraption = entity.getContraption();
        if (contraption == null) {
            return;
        }

        Baked baked = baked(entity.world, contraption);

        pose.pushPose();
        this.applyLocalTransforms(entity, pose, partialTick);

        LightProbeFor probe = new LightProbeFor(entity, partialTick);
        if (!VisualizationManager.supportsVisualization(entity.world) || !InstancedRendering.draws(baked.opaque)) {
            baked.opaque.emit(pose, buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), probe);
        }
        baked.translucent.emit(pose, buffer.getBuffer(PromptRenderTypes.BLOCK_TRANSLUCENT_LIT), probe);
        baked.showStorage(contraption.getStorage());
        this.renderBlockEntities(entity, baked, partialTick, pose, buffer, probe);
        renderActors(contraption, baked, partialTick, pose, buffer, probe);

        pose.popPose();
    }

    /** The solid geometry of a contraption's structure, as last baked. */
    public StructureBuffer solidStructure(T entity) {
        return baked(entity.world, entity.getContraption()).opaque;
    }

    /** The block entities the last bake built, keyed by where they sit in the structure. */
    public Collection<TileEntity> carriedBlockEntities(T entity) {
        return baked(entity.world, entity.getContraption()).blockEntities.values();
    }

    private static Baked baked(World world, Contraption contraption) {
        Baked baked = CACHE.get(contraption);
        if (baked == null || baked.revision != contraption.getRevision()) {
            baked = bake(world, contraption);
            CACHE.put(contraption, baked);
        }
        return baked;
    }

    /**
     * How far the structure has turned, applied to the pose before its blocks are emitted. The base
     * contraption does not turn, so this does nothing.
     */
    public void applyLocalTransforms(T entity, PoseStack pose, float partialTick) {}

    /** Lets a structure move one of its block entities just before it is drawn. */
    protected void poseBlockEntity(T entity, BlockPos local, TileEntity blockEntity,
                                   PoseStack pose, float partialTick) {}

    /**
     * Draws the block entities inside the structure, each under the structure's own transform.
     *
     * <p>They are built once out of the stored update tags and hosted in the structure's own world,
     * so a renderer that asks its block entity where it is gets the position it has inside the
     * structure. They never tick, which is enough for a renderer that animates off world time and
     * the component's own speed, and wrong for one that animates off a counter the block entity
     * advances itself.
     */
    private void renderBlockEntities(T entity, Baked baked, float partialTick, PoseStack pose,
                                     MultiBufferSource buffer, LightProbeFor probe) {
        Matrix4f structure = new Matrix4f(pose.last().pose());
        for (Map.Entry<BlockPos, TileEntity> entry : baked.blockEntities.entrySet()) {
            TileEntity blockEntity = entry.getValue();
            BlockEntityRenderer<TileEntity> renderer = BlockEntityRenderers.rendererFor(blockEntity);
            TileEntitySpecialRenderer<TileEntity> special = renderer != null ? null
                : TileEntityRendererDispatcher.instance.getRenderer(blockEntity);
            if (renderer == null && special == null) {
                continue;
            }

            BlockPos local = entry.getKey();
            int light = probe.light(local.getX(), local.getY(), local.getZ(), 0);

            if (InstancedRendering.draws(blockEntity)) {
                continue;
            }
            pose.pushPose();
            pose.translate(local.getX(), local.getY(), local.getZ());
            this.poseBlockEntity(entity, local, blockEntity, pose, partialTick);
            if (renderer != null) {
                InstancedModels.beginCarried(blockEntity, structure, local);
                renderer.render(blockEntity, partialTick, pose, buffer, light,
                    OverlayTexture.NO_OVERLAY);
                InstancedModels.end();
            } else {
                renderImmediately(special, blockEntity, partialTick, pose, light);
            }
            pose.popPose();
        }
    }

    /** Chests, signs, banners and the like draw with their own game renderers, under the same pose. */
    private static void renderImmediately(TileEntitySpecialRenderer<TileEntity> renderer,
                                          TileEntity blockEntity, float partialTick, PoseStack pose, int light) {
        MATRIX.clear();
        pose.last().pose().get(MATRIX);

        GlStateManager.pushMatrix();
        GlStateManager.multMatrix(MATRIX);
        RenderHelper.enableStandardItemLighting();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light % 65536, light / 65536);
        GlStateManager.color(1, 1, 1, 1);
        renderer.render(blockEntity, 0, 0, 0, partialTick, -1, 1);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
    }

    private static void renderActors(Contraption contraption, Baked baked, float partialTick,
                                     PoseStack pose, MultiBufferSource buffer, LightProbeFor probe) {
        contraption.forEachActor((behaviour, context) -> {
            BlockPos local = context.localPos;
            pose.pushPose();
            pose.translate(local.getX(), local.getY(), local.getZ());
            behaviour.renderInContraption(context, baked.structure, pose, buffer, partialTick,
                probe.light(local.getX(), local.getY(), local.getZ(), 0));
            pose.popPose();
        });
    }

    private static Map<BlockPos, TileEntity> buildBlockEntities(ContraptionWorld structure,
                                                                Contraption contraption) {
        Map<BlockPos, TileEntity> blockEntities = new HashMap<>();
        for (Map.Entry<BlockPos, NBTTagCompound> entry : contraption.getUpdateTags().entrySet()) {
            BlockPos local = entry.getKey();
            MovementBehaviour behaviour = MovementBehaviour.get(structure.getBlockState(local));
            if (behaviour != null && behaviour.disableBlockEntityRendering()) {
                continue;
            }
            NBTTagCompound tag = entry.getValue().copy();
            tag.setInteger("x", local.getX());
            tag.setInteger("y", local.getY());
            tag.setInteger("z", local.getZ());

            TileEntity blockEntity = TileEntity.create(structure, tag);
            if (blockEntity != null) {
                blockEntity.setWorld(structure);
                // A carried component is cut off from the network that turned it.
                if (blockEntity instanceof KineticBlockEntity kinetic) {
                    kinetic.setSpeed(0);
                }
                blockEntities.put(local, blockEntity);
            }
        }
        return blockEntities;
    }

    private static Baked bake(World world, Contraption contraption) {
        ContraptionWorld structure = new ContraptionWorld(world, contraption);
        structure.setLight(LightSource.constant(FULL_BRIGHT));

        // The three opaque layers share one buffer: they differ only in how vanilla sorts and
        // shades them, and the bake has already done both.
        StructureBuffer opaque = StructureBuffer.bake(structure, contraption.getBlocks().keySet(),
            BlockRenderLayer.SOLID, BlockRenderLayer.CUTOUT_MIPPED, BlockRenderLayer.CUTOUT);
        StructureBuffer translucent = StructureBuffer.bake(structure,
            contraption.getBlocks().keySet(), BlockRenderLayer.TRANSLUCENT);
        return new Baked(structure, opaque, translucent, buildBlockEntities(structure, contraption),
            contraption.getRevision());
    }

    private static final class Baked {

        private final ContraptionWorld structure;
        private final StructureBuffer opaque;
        private final StructureBuffer translucent;
        private final Map<BlockPos, TileEntity> blockEntities;
        private final int revision;
        private int storageRevision = -1;

        private Baked(ContraptionWorld structure, StructureBuffer opaque,
                      StructureBuffer translucent, Map<BlockPos, TileEntity> blockEntities,
                      int revision) {
            this.structure = structure;
            this.opaque = opaque;
            this.translucent = translucent;
            this.blockEntities = blockEntities;
            this.revision = revision;
        }

        /** Brings the block entities up to what the storages carried now hold. */
        private void showStorage(MountedStorageManager storage) {
            if (this.storageRevision == storage.getSyncRevision()) {
                return;
            }
            this.storageRevision = storage.getSyncRevision();
            storage.forEachSynced((pos, synced) -> {
                TileEntity blockEntity = this.blockEntities.get(pos);
                if (blockEntity != null) {
                    synced.afterSync(blockEntity);
                }
            });
        }
    }

    /**
     * Light sampled from the real world at wherever each block of the structure currently is.
     *
     * <p>One sample per block rather than per vertex: a lookup needs the local position rotated
     * into the world and then a chunk read, and every vertex of a block lands in the same one.
     */
    private static final class LightProbeFor implements StructureBuffer.LightProbe {

        private final AbstractContraptionEntity entity;
        private final float partialTick;
        private final Long2IntMap cache = new Long2IntOpenHashMap();

        private LightProbeFor(AbstractContraptionEntity entity, float partialTick) {
            this.entity = entity;
            this.partialTick = partialTick;
            this.cache.defaultReturnValue(-1);
        }

        @Override
        public int light(float x, float y, float z, int baked) {
            BlockPos local = new BlockPos(x, y, z);
            long key = local.toLong();
            int cached = this.cache.get(key);
            if (cached != -1) {
                return cached;
            }

            Vec3d global = this.entity.toGlobalVector(
                new Vec3d(local.getX() + 0.5D, local.getY() + 0.5D, local.getZ() + 0.5D),
                this.partialTick);
            int light = this.entity.world.getCombinedLight(new BlockPos(global), 0);
            this.cache.put(key, light);
            return light;
        }
    }
}
