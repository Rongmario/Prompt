/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.client;

import java.util.Map;
import java.util.WeakHashMap;

import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;

import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.level.LightSource;
import zone.rong.prompt.backport.render.EntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.StructureBuffer;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.contraptions.ContraptionWorld;

/**
 * Draws a moving structure: its blocks baked once into two buffers, then re-emitted every frame
 * under the entity's transform.
 *
 * <p>The bake is the expensive half and only reruns when the contraption's revision changes, so a
 * piston extending or a bearing spinning costs one matrix and one buffer walk. The structure is
 * baked at full brightness and lit per frame instead, because light belongs to where the structure
 * is now rather than where it was captured.
 *
 * <p>Create splits the local transform out into {@code ContraptionMatrices}, which exists to feed
 * Flywheel's separate projection stacks. Nothing here has those, so the transform is applied inline
 * and the mover-specific part is a method a subclass overrides. See {@code docs/divergences.md}.
 */
@SideOnly(Side.CLIENT)
public class ContraptionEntityRenderer<T extends AbstractContraptionEntity>
    extends EntityRenderer<T> {

    /** Full sky and block light, so the bake's lightmap carries nothing the probe must undo. */
    private static final int FULL_BRIGHT = 0xF0 << 20 | 0xF0 << 4;

    private static final Map<Contraption, Baked> CACHE = new WeakHashMap<>();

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

        Baked baked = CACHE.get(contraption);
        if (baked == null || baked.revision != contraption.getRevision()) {
            baked = bake(entity.world, contraption);
            CACHE.put(contraption, baked);
        }

        pose.pushPose();
        this.applyLocalTransforms(entity, pose, partialTick);

        LightProbeFor probe = new LightProbeFor(entity, partialTick);
        baked.opaque.emit(pose, buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), probe);
        baked.translucent.emit(pose, buffer.getBuffer(PromptRenderTypes.BLOCK_TRANSLUCENT_LIT), probe);

        pose.popPose();
    }

    /**
     * How far the structure has turned, applied to the pose before its blocks are emitted. The base
     * contraption does not turn, so this does nothing.
     */
    protected void applyLocalTransforms(T entity, PoseStack pose, float partialTick) {}

    private static Baked bake(World world, Contraption contraption) {
        ContraptionWorld structure = new ContraptionWorld(world, contraption);
        structure.setLight(LightSource.constant(FULL_BRIGHT));

        // The three opaque layers share one buffer: they differ only in how vanilla sorts and
        // shades them, and the bake has already done both.
        StructureBuffer opaque = StructureBuffer.bake(structure, contraption.getBlocks().keySet(),
            BlockRenderLayer.SOLID, BlockRenderLayer.CUTOUT_MIPPED, BlockRenderLayer.CUTOUT);
        StructureBuffer translucent = StructureBuffer.bake(structure,
            contraption.getBlocks().keySet(), BlockRenderLayer.TRANSLUCENT);
        return new Baked(opaque, translucent, contraption.getRevision());
    }

    private static final class Baked {

        private final StructureBuffer opaque;
        private final StructureBuffer translucent;
        private final int revision;

        private Baked(StructureBuffer opaque, StructureBuffer translucent, int revision) {
            this.opaque = opaque;
            this.translucent = translucent;
            this.revision = revision;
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
