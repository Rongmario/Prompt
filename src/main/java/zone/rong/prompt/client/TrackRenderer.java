/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBuffer;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.backport.render.VertexConsumer;
import zone.rong.prompt.content.trains.track.BezierConnection;
import zone.rong.prompt.content.trains.track.TrackBlockEntity;
import zone.rong.prompt.foundation.utility.VecHelper;

/** Lays a tie and two lengths of rail along every half block of a curve. */
public final class TrackRenderer extends BlockEntityRenderer<TrackBlockEntity> {

    private static final double GAUGE = 0.965D;

    @Override
    public void render(TrackBlockEntity track, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        VertexConsumer consumer = buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT);
        for (BezierConnection curve : track.getConnections().values()) {
            curve(curve, pose, (model, lit) -> model.light(track.getWorld().getCombinedLight(lit, 0))
                .renderInto(pose, consumer));
        }
    }

    /** One model of a curve, to be drawn under the pose as it stands at the call. */
    @FunctionalInterface
    public interface Piece {

        /**
         * @param lit the block whose light the model takes
         */
        void draw(SuperByteBuffer model, BlockPos lit);
    }

    /** Walks everything a curve is drawn from, under a pose at its first block. */
    public static void curve(BezierConnection curve, PoseStack pose, Piece piece) {
        if (curve.primary) {
            renderCurve(curve, pose, piece);
            if (curve.girder) {
                renderGirder(curve, pose, piece);
            }
        }
    }

    /** A girder under each rail, a beam with a cap above and below it. */
    private static void renderGirder(BezierConnection curve, PoseStack pose, Piece piece) {
        BlockPos origin = curve.positions.first();
        Vec3d[][] previous = null;
        for (BezierConnection.Segment segment : curve) {
            Vec3d drop = segment.derivative().normalize().crossProduct(segment.normal());
            Vec3d[][] ends = new Vec3d[2][3];
            for (int rail = 0; rail < 2; rail++) {
                Vec3d top = segment.position().add(segment.normal().scale(rail == 0 ? 1 : -1))
                    .add(drop.scale(-8 / 16.0D));
                Vec3d bottom = top.add(drop.scale(-10 / 16.0D));
                ends[rail] = new Vec3d[] { top.add(bottom).scale(0.5D), top, bottom };
            }
            if (previous != null) {
                BlockPos lit = origin.add(new BlockPos(ends[0][0].add(ends[1][0]).scale(0.5D)));
                float stretch = segment.index() == curve.getSegmentCount() ? 2.3F : 2.2F;
                // Neighbouring pieces overlap, so every other one sits a hair higher.
                float lift = 2 / 16.0F + (segment.index() % 2 == 0 ? 1 : -1) / 2048.0F - 1 / 1024.0F;
                for (int rail = 0; rail < 2; rail++) {
                    for (int part = 0; part < 3; part++) {
                        Vec3d along = ends[rail][part].subtract(previous[rail][part]);
                        pose.pushPose();
                        orient(pose, previous[rail][part], segment.normal(), along);
                        pose.translate(0, lift, -1 / 32.0F);
                        pose.scale(1, 1, (float) along.length() * stretch);
                        piece.draw(SuperByteBufferCache.partial(part == 0 ? AllPartialModels.GIRDER_SEGMENT_MIDDLE
                                : part == 1 ? AllPartialModels.GIRDER_SEGMENT_TOP
                                : AllPartialModels.GIRDER_SEGMENT_BOTTOM), lit);
                        pose.popPose();
                    }
                }
            }
            previous = ends;
        }
    }

    private static void renderCurve(BezierConnection curve, PoseStack pose, Piece piece) {
        BlockPos origin = curve.positions.first();
        Vec3d[] previous = null;
        for (BezierConnection.Segment segment : curve) {
            Vec3d[] rails = {
                segment.position().add(segment.normal().scale(GAUGE)),
                segment.position().subtract(segment.normal().scale(GAUGE))
            };
            if (previous != null) {
                Vec3d middle = rails[0].add(rails[1]).scale(0.5D);
                Vec3d previousMiddle = previous[0].add(previous[1]).scale(0.5D);
                BlockPos lit = origin.add(new BlockPos(middle));

                pose.pushPose();
                orient(pose, previousMiddle, segment.normal(), middle.subtract(previousMiddle));
                pose.translate(-0.5F, -2 / 16.0F - 1 / 256.0F, 0);
                piece.draw(SuperByteBufferCache.partial(AllPartialModels.TRACK_TIE), lit);
                pose.popPose();

                float stretch = segment.index() == curve.getSegmentCount() ? 2.2F : 2.1F;
                for (int rail = 0; rail < 2; rail++) {
                    Vec3d along = rails[rail].subtract(previous[rail]);
                    pose.pushPose();
                    orient(pose, previous[rail], segment.normal(), along);
                    pose.translate(0, -2 / 16.0F - 1 / 256.0F, -1 / 32.0F);
                    pose.scale(1, 1, (float) along.length() * stretch);
                    piece.draw(SuperByteBufferCache.partial(rail == 0
                        ? AllPartialModels.TRACK_SEGMENT_LEFT
                        : AllPartialModels.TRACK_SEGMENT_RIGHT), lit);
                    pose.popPose();
                }
            }
            previous = rails;
        }
    }

    /** Moves to {@code at} and turns the Z axis along {@code heading}, rolled to {@code up}. */
    private static void orient(PoseStack pose, Vec3d at, Vec3d up, Vec3d heading) {
        double flat = Math.sqrt(heading.x * heading.x + heading.z * heading.z);
        double yaw = MathHelper.atan2(heading.x, heading.z);
        double pitch = MathHelper.atan2(flat, heading.y) - Math.PI / 2;

        Vec3d rolled = VecHelper.rotate(VecHelper.rotate(new Vec3d(0, 1, 0),
            Math.toDegrees(pitch), EnumFacing.Axis.X), Math.toDegrees(yaw), EnumFacing.Axis.Y);
        double sign = Math.signum(rolled.dotProduct(up));
        if (Math.abs(sign) < 0.5D) {
            sign = rolled.squareDistanceTo(up) < 0.5D ? -1 : 1;
        }
        double dot = heading.crossProduct(up).normalize().dotProduct(rolled);
        double roll = Math.acos(MathHelper.clamp(dot, -1, 1)) * sign;

        pose.translate(at.x, at.y, at.z);
        pose.mulPose(new Quaternionf().rotationY((float) yaw));
        pose.mulPose(new Quaternionf().rotationX((float) pitch));
        pose.mulPose(new Quaternionf().rotationZ((float) roll));
    }
}
