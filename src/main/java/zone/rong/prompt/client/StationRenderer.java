/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;

import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.content.trains.station.StationBlock;
import zone.rong.prompt.content.trains.station.StationBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/** The mark on a station's track, and the flag beside it, raised while a train stands there. */
@SideOnly(Side.CLIENT)
public final class StationRenderer extends BlockEntityRenderer<StationBlockEntity> {

    private final TrackTargetRenderer<StationBlockEntity> marker =
        new TrackTargetRenderer<>(AllPartialModels.TRACK_STATION_OVERLAY);

    @Override
    public void render(StationBlockEntity station, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        this.marker.render(station, partialTick, pose, buffer, packedLight, packedOverlay);
        IBlockState state = station.getBlockState();
        if (!(state.getBlock() instanceof StationBlock)
            || !station.edgePoint.hasValidTrack()) {
            return;
        }
        BlockPos track = station.edgePoint.getGlobalPosition();
        if (station.isAssembling() && !station.isTrainPresent()) {
            renderAssembly(station, track, pose, buffer);
        }
        Vec3d axis = station.edgePoint.getTrack().getTrackAxes(station.getWorld(), track,
            station.edgePoint.getTrackBlockState()).get(0)
            .scale(station.edgePoint.getTargetDirection().getOffset());
        EnumFacing along = EnumFacing.getFacingFromVector((float) axis.x, 0, (float) axis.z);
        // The flag hangs on the side of the station away from the track.
        BlockPos toTrack = track.subtract(station.getPos());
        EnumFacing clockwise = along.rotateY();
        boolean flipped = toTrack.getX() * clockwise.getXOffset()
            + toTrack.getZ() * clockwise.getZOffset() > 0;

        float value = station.flag.getValue(partialTick);
        float progress = (float) Math.pow(Math.min(value * 5, 1), 2);
        if (station.flag.getChaseTarget() > 0 && !station.flag.settled() && progress == 1) {
            float wiggle = (value - 0.2F) / 0.8F;
            progress += (float) ((Math.sin(wiggle * 2 * Math.PI * 4) / 8) / Math.max(1, 8 * wiggle));
        }

        float nudge = 1 / 512.0F;
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf()
            .rotationY((float) Math.toRadians(-along.getHorizontalAngle() - 90)));
        pose.translate(nudge, 9.5F / 16, flipped ? 14.0F / 16 - nudge : 2.0F / 16 + nudge);
        pose.translate(-0.5F, -0.5F, -0.5F);
        pose.mulPose(new Quaternionf().rotationX(
            (float) Math.toRadians((flipped ? 1 : -1) * (progress * 90 + 270))));
        pose.translate(0.5F / 16, 0, 0);
        pose.mulPose(new Quaternionf().rotationY(flipped ? 0 : (float) Math.PI));
        pose.translate(-0.5F / 16, 0, 0);
        SuperByteBufferCache.partial(station.isAssembling() ? AllPartialModels.STATION_ASSEMBLE
                : value > 0.75F ? AllPartialModels.STATION_ON : AllPartialModels.STATION_OFF)
            .light(packedLight)
            .renderInto(pose, buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT));
        pose.popPose();
    }

    /** Marks where bogeys stand on the assembly track and where one more may go. */
    private static void renderAssembly(StationBlockEntity station, BlockPos track, PoseStack pose,
                                       MultiBufferSource buffer) {
        EnumFacing direction = station.getAssemblyDirection();
        if (direction == null) {
            return;
        }
        for (int i = 0; i < station.getAssemblyLength(); i++) {
            boolean taken = station.hasBogeyAt(i);
            if (!taken && !station.isValidBogeyOffset(i)) {
                continue;
            }
            BlockPos at = track.offset(direction, i + 1);
            BlockPos local = at.subtract(station.getPos());
            pose.pushPose();
            pose.translate(local.getX() + 0.5F, local.getY(), local.getZ() + 0.5F);
            pose.mulPose(new Quaternionf().rotationY(AngleHelper.rad(AngleHelper.horizontalAngle(direction))));
            pose.translate(-0.5F, 0, -0.5F);
            SuperByteBufferCache.partial(AllPartialModels.TRACK_ASSEMBLING_OVERLAY)
                .color(taken ? 0xCAFF96 : 0x96B5FF)
                .light(station.getWorld().getCombinedLight(at, 0))
                .renderInto(pose, buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT));
            pose.popPose();
        }
    }

    @Override
    public int getViewDistance() {
        return 192;
    }
}
