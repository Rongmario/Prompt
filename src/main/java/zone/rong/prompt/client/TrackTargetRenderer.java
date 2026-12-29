/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import zone.rong.prompt.backport.render.PartialModel;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.content.trains.track.BezierConnection;
import zone.rong.prompt.content.trains.track.BezierTrackPointLocation;
import zone.rong.prompt.content.trains.track.ITrackBlock;
import zone.rong.prompt.content.trains.track.TrackBlockEntity;
import zone.rong.prompt.content.trains.track.TrackTargetingBehaviour;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;

/** Draws the marker a station, signal or observer leaves on the track it is bound to. */
public final class TrackTargetRenderer<T extends SmartBlockEntity> extends BlockEntityRenderer<T> {

    private final PartialModel marker;

    public TrackTargetRenderer(PartialModel marker) {
        this.marker = marker;
    }

    @Override
    public void render(T tile, float partialTick, PoseStack pose, MultiBufferSource buffer,
                       int packedLight, int packedOverlay) {
        TrackTargetingBehaviour<?> target = tile.getBehaviour(TrackTargetingBehaviour.TYPE);
        if (target == null || !target.hasValidTrack()) {
            return;
        }
        BlockPos pos = target.getGlobalPosition();
        IBlockState state = target.getTrackBlockState();
        ITrackBlock track = target.getTrack();
        BlockPos offset = pos.subtract(tile.getPos());

        pose.pushPose();
        pose.translate(offset.getX(), offset.getY(), offset.getZ());

        BezierTrackPointLocation curve = target.getTargetCurve();
        if (curve == null) {
            Vec3d axis = track.getTrackAxes(tile.getWorld(), pos, state).get(0);
            double step = target.getTargetDirection().getOffset();
            turn(pose, new Vec3d(0.5D, 0.5D, 0.5D), axis.scale(step));
            pose.translate(-0.5F, -0.5F, -0.5F);
            if (axis.y != 0) {
                pose.translate(0, 7 / 16.0F, (float) (step * 2.5D / 16));
            }
            if (tile.getWorld().getTileEntity(pos) instanceof TrackBlockEntity leaning
                && leaning.getSmoothingAngle() != null) {
                double raise = 0;
                for (BezierConnection connection : leaning.getConnections().values()) {
                    raise += connection.starts.first().y - pos.getY();
                }
                pose.translate(0.5F, 0.5F, 0.5F);
                pose.mulPose(new Quaternionf().rotationX(
                    (float) Math.toRadians(-step * leaning.getSmoothingAngle())));
                pose.translate(-0.5F, -0.5F + (float) raise / 2, -0.5F);
            }
        } else {
            BezierConnection connection = tile.getWorld().getTileEntity(pos)
                instanceof TrackBlockEntity be
                ? be.getConnections().get(curve.curveTarget()) : null;
            if (connection == null) {
                pose.popPose();
                return;
            }
            double t = connection.getSegmentT(curve.segment());
            Vec3d at = connection.getPosition(t)
                .subtract(pos.getX() + 0.5D, pos.getY() + 4 / 16.0D, pos.getZ() + 0.5D);
            Vec3d heading = connection.getPosition(Math.min(1, t + 0.01D))
                .subtract(connection.getPosition(Math.max(0, t - 0.01D))).normalize();
            turn(pose, at.add(0.5D, 0.5D, 0.5D), heading);
            pose.translate(-0.5F, -0.5F, -0.5F);
        }

        SuperByteBufferCache.partial(this.marker)
            .light(tile.getWorld().getCombinedLight(pos, 0))
            .renderInto(pose, buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT));
        pose.popPose();
    }

    /** Moves to {@code at} and turns the Z axis along {@code heading}. */
    private static void turn(PoseStack pose, Vec3d at, Vec3d heading) {
        double flat = Math.sqrt(heading.x * heading.x + heading.z * heading.z);
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(new Quaternionf().rotationY((float) MathHelper.atan2(heading.x, heading.z)));
        pose.mulPose(new Quaternionf()
            .rotationX((float) (MathHelper.atan2(flat, heading.y) - Math.PI / 2)));
    }
}
