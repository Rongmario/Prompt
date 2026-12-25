/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.actors.roller;

import java.util.LinkedHashSet;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import zone.rong.prompt.content.contraptions.actors.AttachedActorBlock;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.content.trains.bogey.AbstractBogeyBlock;
import zone.rong.prompt.content.trains.entity.Carriage;
import zone.rong.prompt.content.trains.entity.CarriageContraptionEntity;
import zone.rong.prompt.content.trains.entity.TravellingPoint;

/** On a train, a roller paves along the track ahead rather than where the carriage happens to be. */
final class TrackProfile {

    private static final Vec3d UP = new Vec3d(0, 1, 0);
    private static final double STEP = 0.25;

    private TrackProfile() {}

    /** The blocks to pave this roller's part of the next two blocks of track, or null off a train. */
    static @Nullable Set<BlockPos> below(MovementContext context) {
        if (!(context.contraption.entity instanceof CarriageContraptionEntity entity)) {
            return null;
        }
        Carriage carriage = entity.getCarriage();
        if (carriage == null || carriage.train == null || carriage.train.graph == null) {
            return null;
        }

        TravellingPoint from = carriage.leadingBogey.trailing();
        TravellingPoint scout = new TravellingPoint();
        scout.node1 = from.node1;
        scout.node2 = from.node2;
        scout.edge = from.edge;
        scout.position = from.position;

        IBlockState bogey = context.contraption.getBlocks().get(BlockPos.ORIGIN) == null ? null
            : context.contraption.getBlocks().get(BlockPos.ORIGIN).state();
        EnumFacing.Axis axis = bogey != null && bogey.getBlock() instanceof AbstractBogeyBlock
            ? bogey.getValue(AbstractBogeyBlock.AXIS) : EnumFacing.Axis.X;
        EnumFacing orientation = entity.getInitialOrientation();
        int step = orientation.getAxisDirection().getOffset();
        BlockPos local = context.localPos;
        int across = (axis == EnumFacing.Axis.X ? -local.getZ() : -local.getX()) * step;
        double along = (axis == EnumFacing.Axis.X ? -local.getX() : local.getZ()) * step - 1;
        if (context.state.getValue(AttachedActorBlock.FACING) == orientation.rotateY()) {
            along++;
        }

        var steering = scout.steer(TravellingPoint.SteerDirection.NONE, UP);
        scout.travel(carriage.train.graph, along + 1, steering);

        Set<BlockPos> columns = new LinkedHashSet<>();
        for (double travelled = 0; travelled < 2 && scout.edge != null; travelled += STEP) {
            Vec3d point = scout.getPosition();
            Vec3d tangent = scout.edge.getDirection(true);
            Vec3d normal = tangent.crossProduct(UP).normalize();
            double height = point.y - (tangent.y != 0 ? 1 : 0.5);
            // A diagonal line of blocks has notches beside it, so it is paved a little wider.
            double spread = Math.abs(tangent.x) > 0.1 && Math.abs(tangent.z) > 0.1 ? 0.35 : 0;
            for (double offset : new double[] { across - spread, across, across + spread }) {
                Vec3d target = point.add(normal.scale(offset));
                columns.add(new BlockPos(MathHelper.floor(target.x), MathHelper.floor(height) + local.getY(),
                    MathHelper.floor(target.z)));
            }
            scout.travel(carriage.train.graph, STEP, steering);
        }
        return columns;
    }
}
