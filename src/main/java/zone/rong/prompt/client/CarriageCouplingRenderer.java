/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import zone.rong.prompt.content.contraptions.StructureBlockInfo;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jspecify.annotations.Nullable;
import zone.rong.prompt.backport.render.BlockEntityRenderers;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.backport.render.VertexConsumer;
import zone.rong.prompt.content.trains.bogey.AbstractBogeyBlock;
import zone.rong.prompt.content.trains.entity.CarriageContraption;
import zone.rong.prompt.content.trains.entity.CarriageContraptionEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/** The coupling head at each end of the gap between two carriages, and the cable across it. */
@SideOnly(Side.CLIENT)
public final class CarriageCouplingRenderer {

    /** How far into each head the cable starts. */
    private static final float MARGIN = 3 / 16.0F;

    private static final double VIEW_DISTANCE = 64;

    private CarriageCouplingRenderer() {}

    /** Draws into the batched buffers, which the caller flushes. */
    public static void render(Vec3d camera, float partialTick) {
        World world = Minecraft.getMinecraft().world;
        if (world == null) {
            return;
        }
        for (Entity entity : world.loadedEntityList) {
            if (entity instanceof CarriageContraptionEntity carriage && carriage.trainId != null
                && carriage.carriageIndex == 0) {
                List<CarriageContraptionEntity> train = CarriageSounds.carriagesOf(world, carriage.trainId);
                for (int i = 1; i < train.size(); i++) {
                    couple(world, train.get(i - 1), train.get(i), camera, partialTick);
                }
            }
        }
    }

    private static void couple(World world, CarriageContraptionEntity ahead,
                               CarriageContraptionEntity behind, Vec3d camera, float partialTick) {
        // A carriage out of sight leaves a gap in the list, and its neighbours are not neighbours.
        if (behind.carriageIndex != ahead.carriageIndex + 1) {
            return;
        }
        Vec3d from = anchor(ahead, false, partialTick);
        Vec3d to = anchor(behind, true, partialTick);
        if (from == null || to == null || from.squareDistanceTo(camera) > VIEW_DISTANCE * VIEW_DISTANCE) {
            return;
        }
        Vec3d span = to.subtract(from);
        float yaw = (float) Math.atan2(span.z, span.x) + (float) Math.PI / 2;
        float pitch = (float) Math.atan2(span.y, Math.sqrt(span.x * span.x + span.z * span.z));
        int light = world.getCombinedLight(new BlockPos(from), 0);
        int farLight = world.getCombinedLight(new BlockPos(to), 0);

        PoseStack pose = BlockEntityRenderers.pose();
        VertexConsumer consumer = BlockEntityRenderers.buffers()
            .getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT);
        pose.pushPose();
        pose.translate(from.x - camera.x, from.y - camera.y, from.z - camera.z);
        SuperByteBufferCache.partial(AllPartialModels.TRAIN_COUPLING_HEAD)
            .rotate(-yaw, EnumFacing.Axis.Y)
            .rotate(pitch, EnumFacing.Axis.X)
            .light(light)
            .renderInto(pose, consumer);

        double length = span.length() - 2 * MARGIN;
        int segments = (int) Math.round(length * 4);
        float stretch = (float) (length * 4 / segments);
        for (int i = 0; i < segments; i++) {
            SuperByteBufferCache.partial(AllPartialModels.TRAIN_COUPLING_CABLE)
                .rotate(-yaw + (float) Math.PI, EnumFacing.Axis.Y)
                .rotate(-pitch, EnumFacing.Axis.X)
                .translate(0, 0, MARGIN + 2 / 16.0F)
                .scale(1, 1, stretch)
                .translate(0, 0, i / 4.0F)
                .light(light)
                .renderInto(pose, consumer);
        }
        pose.popPose();

        pose.pushPose();
        pose.translate(to.x - camera.x, to.y - camera.y, to.z - camera.z);
        SuperByteBufferCache.partial(AllPartialModels.TRAIN_COUPLING_HEAD)
            .rotate(-yaw + (float) Math.PI, EnumFacing.Axis.Y)
            .rotate(-pitch, EnumFacing.Axis.X)
            .light(farLight)
            .renderInto(pose, consumer);
        pose.popPose();
    }

    /** The point on a carriage's front or back bogey that a coupling hangs from, in the world. */
    private static @Nullable Vec3d anchor(CarriageContraptionEntity carriage, boolean front,
                                          float partialTick) {
        if (!(carriage.getContraption() instanceof CarriageContraption contraption)) {
            return null;
        }
        EnumFacing back = contraption.getAssemblyDirection();
        if (back == null) {
            return null;
        }
        BlockPos bogey = null;
        AbstractBogeyBlock type = null;
        int furthest = 0;
        for (var block : contraption.getBlocks()
            .entrySet()) {
            if (block.getValue()
                .state()
                .getBlock() instanceof AbstractBogeyBlock found) {
                BlockPos pos = block.getKey();
                int along = pos.getX() * back.getXOffset() + pos.getZ() * back.getZOffset();
                if (front) {
                    along = -along;
                }
                if (bogey == null || along > furthest) {
                    bogey = pos;
                    type = found;
                    furthest = along;
                }
            }
        }
        if (bogey == null) {
            return null;
        }
        Vec3d offset = type.getConnectorAnchorOffset();
        double reach = front ? -offset.z : offset.z;
        Vec3d local = new Vec3d(bogey.getX() + 0.5 + back.getXOffset() * reach, bogey.getY() + offset.y,
            bogey.getZ() + 0.5 + back.getZOffset() * reach);
        StructureBlockInfo leading = contraption.getBlocks().get(BlockPos.ORIGIN);
        boolean upsideDown = type.isUpsideDown(contraption.getBlocks().get(bogey).state());
        if (leading != null && leading.state().getBlock() instanceof AbstractBogeyBlock first
            && first.isUpsideDown(leading.state()) != upsideDown) {
            local = local.add(0, upsideDown ? -2 : 2, 0);
        }
        Vec3d before = carriage.toGlobalVector(local, partialTick, true);
        return before.add(carriage.toGlobalVector(local, partialTick, false)
            .subtract(before)
            .scale(partialTick));
    }
}
