/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.track;

import net.minecraft.util.math.MathHelper;
import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumFacing.AxisDirection;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.content.trains.GlobalRailwayManager;
import zone.rong.prompt.content.trains.graph.EdgeData;
import zone.rong.prompt.content.trains.graph.EdgePointType;
import zone.rong.prompt.content.trains.graph.TrackEdge;
import zone.rong.prompt.content.trains.graph.TrackGraph;
import zone.rong.prompt.content.trains.graph.TrackGraphHelper;
import zone.rong.prompt.content.trains.graph.TrackGraphLocation;
import zone.rong.prompt.content.trains.graph.TrackNode;
import zone.rong.prompt.content.trains.signal.SingleBlockEntityEdgePoint;
import zone.rong.prompt.content.trains.signal.TrackEdgePoint;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BehaviourType;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * Ties a block entity to a piece of track and to the edge point standing on it.
 *
 * <p>The block remembers its target as an offset, so it survives being moved, and which way along
 * the track it faces. The edge point itself lives on the graph, not here, so this only holds its
 * id and looks it back up.
 *
 * <p>Create picks the target when the block is placed, by clicking a track up to eight blocks
 * away. Prompt looks for track next to the block instead, because that needs no item of its own.
 */
public class TrackTargetingBehaviour<T extends TrackEdgePoint> extends BlockEntityBehaviour {

    public static final BehaviourType<TrackTargetingBehaviour<?>> TYPE = new BehaviourType<>();

    private final EdgePointType<T> edgePointType;

    private BlockPos targetTrack = BlockPos.ORIGIN;
    private AxisDirection targetDirection = AxisDirection.POSITIVE;
    /** Set when the target is a point on a curve. The curve's far end is relative too. */
    private @Nullable BezierTrackPointLocation targetCurve;
    private UUID id = UUID.randomUUID();

    private @Nullable NBTTagCompound migrationData;
    private @Nullable T edgePoint;
    private boolean searchedForTrack;

    public TrackTargetingBehaviour(SmartBlockEntity blockEntity, EdgePointType<T> edgePointType) {
        super(blockEntity);
        this.edgePointType = edgePointType;
    }

    @Override
    public BehaviourType<?> getType() {
        return TYPE;
    }

    public @Nullable T getEdgePoint() {
        return this.edgePoint;
    }

    public void invalidateEdgePoint(NBTTagCompound migrationData) {
        this.migrationData = migrationData;
        this.edgePoint = null;
        this.blockEntity.sendData();
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.searchedForTrack && this.targetTrack.equals(BlockPos.ORIGIN)) {
            this.searchedForTrack = true;
            this.findTrack();
        }
        if (this.edgePoint == null) {
            this.edgePoint = this.createEdgePoint();
        }
    }

    /** Takes the target picked with the item. {@code curve} is given in world positions. */
    public void setTarget(BlockPos track, boolean front,
                          @Nullable BezierTrackPointLocation curve) {
        this.targetTrack = track.subtract(this.getPos());
        this.targetDirection = front ? AxisDirection.POSITIVE : AxisDirection.NEGATIVE;
        this.targetCurve = curve == null ? null : new BezierTrackPointLocation(
            curve.curveTarget().subtract(this.getPos()), curve.segment());
        this.blockEntity.notifyUpdate();
    }

    public @Nullable BezierTrackPointLocation getTargetCurve() {
        return this.targetCurve == null ? null : new BezierTrackPointLocation(
            this.targetCurve.curveTarget().add(this.getPos()), this.targetCurve.segment());
    }

    /** The nearest track the block is touching becomes its target. */
    private void findTrack() {
        World world = this.getWorld();
        BlockPos pos = this.getPos();
        for (BlockPos candidate : new BlockPos[] { pos.down(), pos.north(), pos.east(), pos.south(),
            pos.west(), pos.north().down(), pos.east().down(), pos.south().down(),
            pos.west().down(), pos.up() }) {
            if (world.getBlockState(candidate).getBlock() instanceof ITrackBlock track
                && track.supportsEdgePoints()) {
                this.targetTrack = candidate.subtract(pos);
                this.blockEntity.notifyUpdate();
                return;
            }
        }
    }

    /** Turns the block around, which is the side of the track it watches. */
    public void flipDirection() {
        T point = this.edgePoint;
        if (point != null && !this.getWorld().isRemote) {
            NBTTagCompound kept = new NBTTagCompound();
            point.write(kept);
            point.blockEntityRemoved(this.getPos(),
                this.targetDirection == AxisDirection.POSITIVE);
            // A shared point stays for the other blocks on it, so this one asks for its own.
            if (point.canMerge()) {
                this.id = UUID.randomUUID();
            } else {
                this.migrationData = kept;
            }
        }
        this.targetDirection = this.targetDirection == AxisDirection.POSITIVE
            ? AxisDirection.NEGATIVE : AxisDirection.POSITIVE;
        this.edgePoint = null;
        this.blockEntity.notifyUpdate();
    }

    public AxisDirection getTargetDirection() {
        return this.targetDirection;
    }

    public boolean hasValidTrack() {
        return this.getTrackBlockState().getBlock() instanceof ITrackBlock;
    }

    public ITrackBlock getTrack() {
        return (ITrackBlock) this.getTrackBlockState().getBlock();
    }

    public IBlockState getTrackBlockState() {
        return this.getWorld().getBlockState(this.getGlobalPosition());
    }

    public BlockPos getGlobalPosition() {
        return this.targetTrack.add(this.getPos());
    }

    /** The point on the track itself, which may lie along a curve away from the targeted block. */
    public BlockPos getPositionForMapMarker() {
        BlockPos target = this.getGlobalPosition();
        BezierTrackPointLocation curve = this.getTargetCurve();
        if (curve != null && this.getWorld().getTileEntity(target) instanceof TrackBlockEntity track) {
            BezierConnection connection = track.getConnections().get(curve.curveTarget());
            if (connection != null) {
                int length = MathHelper.floor(connection.getLength() * 2);
                return new BlockPos(connection.getPosition((curve.segment() + 1) / (double) length));
            }
        }
        return target;
    }

    public @Nullable TrackGraphLocation determineGraphLocation() {
        World world = this.getWorld();
        BlockPos pos = this.getGlobalPosition();
        if (!this.hasValidTrack()) {
            return null;
        }
        BezierTrackPointLocation curve = this.getTargetCurve();
        if (curve != null) {
            return TrackGraphHelper.getCurveGraphLocationAt(world, pos, this.targetDirection,
                curve);
        }
        List<Vec3d> axes = this.getTrack().getTrackAxes(world, pos, this.getTrackBlockState());
        return TrackGraphHelper.getGraphLocationAt(world, pos, this.targetDirection, axes.get(0));
    }

    /**
     * Finds the point this block owns, or puts a new one on the graph. A point already at the same
     * spot is either shared, when its kind allows it, or refuses the new one outright.
     */
    @SuppressWarnings("unchecked")
    private @Nullable T createEdgePoint() {
        World world = this.getWorld();
        boolean client = world.isRemote;

        if (this.migrationData == null || client) {
            for (TrackGraph graph : GlobalRailwayManager.get().getTrackNetworks()) {
                T point = graph.getPoint(this.edgePointType, this.id);
                if (point != null) {
                    return point;
                }
            }
        }

        if (client || !this.hasValidTrack()) {
            return null;
        }

        TrackGraphLocation location = this.determineGraphLocation();
        if (location == null) {
            return null;
        }

        TrackGraph graph = location.graph;
        TrackNode node1 = graph.locateNode(location.node1);
        TrackNode node2 = graph.locateNode(location.node2);
        if (node1 == null || node2 == null) {
            return null;
        }
        TrackEdge edge = graph.getConnection(node1, node2);
        if (edge == null) {
            return null;
        }

        boolean front = this.targetDirection == AxisDirection.POSITIVE;

        EdgeData data = edge.getEdgeData();
        if (data.hasPoints()) {
            for (EdgePointType<?> otherType : EdgePointType.TYPES.values()) {
                TrackEdgePoint other = data.get(otherType, location.position);
                if (other == null) {
                    continue;
                }
                if (otherType != this.edgePointType) {
                    if (!other.canCoexistWith(this.edgePointType, front)) {
                        return null;
                    }
                    continue;
                }
                if (!other.canMerge()) {
                    return null;
                }
                other.blockEntityAdded(this.blockEntity, front);
                this.id = other.getId();
                this.blockEntity.notifyUpdate();
                return (T) other;
            }
        }

        T point = this.edgePointType.create();
        if (this.migrationData != null) {
            point.read(this.migrationData, true);
            this.migrationData = null;
        }

        point.setId(this.id);
        // A point that one block entity owns always faces the way it was placed, so its position
        // is never measured from the other end of the edge.
        boolean forward = front || point instanceof SingleBlockEntityEdgePoint;
        point.setLocation(forward ? location.node1 : location.node2,
            forward ? location.node2 : location.node1,
            forward ? location.position : edge.getLength() - location.position);
        point.blockEntityAdded(this.blockEntity, front);
        graph.addPoint(this.edgePointType, point);
        this.blockEntity.sendData();
        return point;
    }

    @Override
    public void destroy() {
        super.destroy();
        if (this.edgePoint != null && !this.getWorld().isRemote) {
            this.edgePoint.blockEntityRemoved(this.getPos(),
                this.targetDirection == AxisDirection.POSITIVE);
        }
    }

    @Override
    public void write(NBTTagCompound tag, boolean clientPacket) {
        tag.setUniqueId("Id", this.id);
        tag.setTag("TargetTrack", NBTUtil.createPosTag(this.targetTrack));
        tag.setBoolean("TargetDirection", this.targetDirection == AxisDirection.POSITIVE);
        if (this.targetCurve != null) {
            tag.setTag("TargetCurve", NBTUtil.createPosTag(this.targetCurve.curveTarget()));
            tag.setInteger("TargetSegment", this.targetCurve.segment());
        }
        if (this.migrationData != null && !clientPacket) {
            tag.setTag("Migrate", this.migrationData);
        }
        super.write(tag, clientPacket);
    }

    @Override
    public void read(NBTTagCompound tag, boolean clientPacket) {
        if (tag.hasUniqueId("Id")) {
            this.id = tag.getUniqueId("Id");
        }
        this.targetTrack = NBTUtil.getPosFromTag(tag.getCompoundTag("TargetTrack"));
        this.targetDirection = tag.getBoolean("TargetDirection")
            ? AxisDirection.POSITIVE : AxisDirection.NEGATIVE;
        this.targetCurve = tag.hasKey("TargetCurve")
            ? new BezierTrackPointLocation(
                NBTUtil.getPosFromTag(tag.getCompoundTag("TargetCurve")),
                tag.getInteger("TargetSegment"))
            : null;
        if (tag.hasKey("Migrate")) {
            this.migrationData = tag.getCompoundTag("Migrate");
        }
        if (clientPacket) {
            this.edgePoint = null;
        }
        this.searchedForTrack = !this.targetTrack.equals(BlockPos.ORIGIN);
        super.read(tag, clientPacket);
    }

    /** Which way the track at the target runs, as a facing. */
    public @Nullable EnumFacing getTrackDirection() {
        if (!this.hasValidTrack()) {
            return null;
        }
        World world = this.getWorld();
        BlockPos pos = this.getGlobalPosition();
        Vec3d axis = this.getTrack().getTrackAxes(world, pos, this.getTrackBlockState()).get(0)
            .normalize().scale(this.targetDirection.getOffset());
        return EnumFacing.getFacingFromVector((float) axis.x, (float) axis.y, (float) axis.z);
    }
}
