/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.trains.entity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.content.trains.GlobalRailwayManager;
import zone.rong.prompt.content.trains.entity.TravellingPoint.SteerDirection;
import zone.rong.prompt.content.trains.graph.TrackGraph;
import zone.rong.prompt.content.trains.graph.TrackGraphLocation;
import zone.rong.prompt.content.trains.graph.TrackNode;
import zone.rong.prompt.foundation.utility.VecHelper;
import zone.rong.prompt.infrastructure.config.TrainsConfig;

/**
 * A train: a line of carriages that walk the track graph together.
 *
 * <p>Every tick the train hands its speed to its first carriage, which travels and reports how far
 * it actually got. The rest follow that distance, each pulled towards its proper spacing from the
 * one in front. The pull is what keeps a train in one piece through a bend, and a pull too large
 * to correct is what derails it.
 *
 * <p>The train, not the entity, is where a carriage's position comes from. Signals, schedules and
 * stations drive this in Create; here it is driven by the throttle and the driver's steering.
 */
public class Train {

    /** Past this much slack between carriages, the train has come apart. */
    private static final double MAX_STRESS = 4;

    public final UUID id;
    public final @Nullable UUID owner;

    public @Nullable TrackGraph graph;
    public @Nullable World world;

    public final Navigation navigation;
    public final TrainStatus status;

    public final List<Carriage> carriages;
    public final List<Integer> carriageSpacing;
    public final boolean doubleEnded;

    public double speed;
    public double targetSpeed;
    public double throttle = 1;

    /** Held while a carriage is stalled, so the train picks its speed back up afterwards. */
    public @Nullable Double speedBeforeStall;

    public SteerDirection manualSteer = SteerDirection.NONE;
    public boolean manualTick;

    public boolean currentlyBackwards;
    public boolean derailed;
    public boolean invalid;

    /** Where every wheel point was when the graph went away, until a graph takes them back. */
    private final List<TrainMigration> migratingPoints = new ArrayList<>();

    private int migrationCooldown;

    /** The slack between each pair of neighbouring carriages, positive when they are too close. */
    private final double[] stress;

    public Train(UUID id, @Nullable UUID owner, @Nullable TrackGraph graph, List<Carriage> carriages,
                 List<Integer> carriageSpacing, boolean doubleEnded) {
        this.id = id;
        this.owner = owner;
        this.graph = graph;
        this.carriages = carriages;
        this.carriageSpacing = carriageSpacing;
        this.doubleEnded = doubleEnded;
        this.stress = new double[carriageSpacing.size()];
        this.status = new TrainStatus(this);
        this.navigation = new Navigation(this);

        carriages.forEach(carriage -> carriage.setTrain(this));
    }

    /** Puts the train back on a graph before anything asks where its carriages are. */
    public void earlyTick(World world) {
        this.world = world;
        if (this.graph == null && !this.migratingPoints.isEmpty()) {
            this.reattachToTracks();
        }
    }

    public void tick(World world) {
        this.world = world;
        GlobalRailwayManager.get().markTracksDirty();

        if (this.graph == null) {
            this.carriages.forEach(carriage -> carriage.manageEntity(world));
            return;
        }

        this.navigation.tick();
        this.tickPassiveSlowdown();
        if (this.derailed) {
            this.tickDerailedSlowdown();
        }

        double distance = this.speed;
        boolean stalled = false;
        double maxStress = this.measureCarriageSpacing();

        for (Carriage carriage : this.carriages) {
            if (!carriage.stalled) {
                continue;
            }
            if (this.speedBeforeStall == null) {
                this.speedBeforeStall = this.speed;
            }
            distance = 0;
            this.speed = 0;
            stalled = true;
        }

        if (!stalled && this.speedBeforeStall != null) {
            this.speed = MathHelper.clamp(this.speedBeforeStall, -1, 1);
            this.speedBeforeStall = null;
        }

        // Positive stress means the carriages should move apart, negative that they should close
        // up. The leading carriage gives way more than the trailing one, so the slack is taken up
        // from the front rather than the whole train shuffling.
        boolean approachingDestination = this.navigation.distanceToDestination < 5;
        double leadingModifier = approachingDestination ? 0.75D : 0.5D;
        double trailingModifier = approachingDestination ? 0 : 0.125D;

        boolean blocked = false;
        boolean iterateFromBack = this.speed < 0;
        int carriageCount = this.carriages.size();

        for (int index = 0; index < carriageCount; index++) {
            int i = iterateFromBack ? carriageCount - 1 - index : index;
            double leadingStress = i == 0 ? 0
                : this.stress[i - 1] * -(iterateFromBack ? trailingModifier : leadingModifier);
            double trailingStress = i == this.stress.length ? 0
                : this.stress[i] * (iterateFromBack ? leadingModifier : trailingModifier);

            Carriage carriage = this.carriages.get(i);
            TravellingPoint toFollowForward =
                i == 0 ? null : this.carriages.get(i - 1).getTrailingPoint();
            TravellingPoint toFollowBackward =
                i == carriageCount - 1 ? null : this.carriages.get(i + 1).getLeadingPoint();

            double totalStress = this.derailed ? 0 : leadingStress + trailingStress;
            boolean first = i == 0;
            boolean last = i == carriageCount - 1;
            int carriageType = first
                ? last ? Carriage.BOTH : Carriage.FIRST
                : last ? Carriage.LAST : Carriage.MIDDLE;

            double actual = carriage.travel(world, this.graph, distance + totalStress,
                toFollowForward, toFollowBackward, carriageType);
            blocked |= carriage.blocked;

            maxStress = Math.max(maxStress, carriage.isOnTwoBogeys()
                ? Math.abs(carriage.bogeySpacing - carriage.getAnchorDiff()) : 0);
            maxStress = Math.max(maxStress, Math.abs(carriage.leadingBogey().getStress()));
            if (carriage.isOnTwoBogeys()) {
                maxStress = Math.max(maxStress, Math.abs(carriage.trailingBogey().getStress()));
            }

            if (index == 0) {
                distance = actual;
                this.collideWithOtherTrains(world, carriage);
                if (this.graph == null) {
                    return;
                }
            }
        }

        if (blocked) {
            this.speed = 0;
            this.navigation.cancelNavigation();
            this.status.endOfTrack();
        } else if (maxStress > MAX_STRESS) {
            this.speed = 0;
            this.navigation.cancelNavigation();
            this.derailed = true;
            this.status.highStress();
        } else if (this.speed != 0) {
            this.status.trackOK();
        }

        this.navigation.travelled(distance);
        this.updateBogeyAngles(distance);
    }

    /** Fills in the slack between neighbouring carriages, and reports the worst of it. */
    private double measureCarriageSpacing() {
        double maxStress = 0;
        Carriage previous = null;

        for (int i = 0; i < this.carriages.size(); i++) {
            Carriage carriage = this.carriages.get(i);
            if (previous != null) {
                int target = this.carriageSpacing.get(i - 1);
                Vec3d leading = carriage.leadingAnchor;
                Vec3d trailing = previous.trailingAnchor;
                double actual = leading == null || trailing == null
                    ? target : leading.distanceTo(trailing);
                this.stress[i - 1] = target - actual;
                maxStress = Math.max(maxStress, Math.abs(target - actual));
            }
            previous = carriage;
        }

        return maxStress;
    }

    /** The wheels and the bogey frames follow the distance just travelled. */
    private void updateBogeyAngles(double distance) {
        for (Carriage carriage : this.carriages) {
            CarriageContraptionEntity entity = carriage.getEntity();
            if (entity == null) {
                continue;
            }
            carriage.leadingBogey().updateAngles(entity, distance);
            if (carriage.isOnTwoBogeys()) {
                carriage.trailingBogey().updateAngles(entity, distance);
            }
            entity.firstPositionUpdate = false;
        }
    }

    private void tickDerailedSlowdown() {
        this.speed /= 3;
        if (Math.abs(this.speed) < 1.0E-5D) {
            this.speed = 0;
        }
    }

    /** With nobody driving and nowhere to be, a train rolls to a stop. */
    private void tickPassiveSlowdown() {
        if (this.manualTick || this.navigation.isActive() || this.speed == 0) {
            return;
        }
        double acceleration = this.acceleration();
        this.speed = this.speed > 0
            ? Math.max(this.speed - acceleration, 0) : Math.min(this.speed + acceleration, 0);
    }

    public void approachTargetSpeed(float accelerationMod) {
        if (Math.abs(this.targetSpeed - this.speed) < 1.0E-5D) {
            return;
        }
        double acceleration = this.acceleration() * accelerationMod;
        this.speed = this.speed < this.targetSpeed
            ? Math.min(this.speed + acceleration, this.targetSpeed)
            : Math.max(this.speed - acceleration, this.targetSpeed);
    }

    /**
     * Two trains meeting on the same stretch of track. The carriage's own span is tested against
     * every carriage of every other train on the same graph, and a fast enough meeting explodes.
     */
    private void collideWithOtherTrains(World world, Carriage carriage) {
        if (this.derailed || this.graph == null) {
            return;
        }
        TravellingPoint leading = carriage.getLeadingPoint();
        TravellingPoint trailing = carriage.getTrailingPoint();
        if (leading.edge == null || trailing.edge == null) {
            return;
        }

        Vec3d start = (this.speed < 0 ? trailing : leading).getPosition();
        Vec3d end = (this.speed < 0 ? leading : trailing).getPosition();

        Train other = null;
        Vec3d at = null;
        for (Train candidate : GlobalRailwayManager.get().getTrains()) {
            if (candidate == this || candidate.graph != this.graph) {
                continue;
            }
            Vec3d hit = candidate.findCollisionWith(start, end);
            if (hit != null) {
                other = candidate;
                at = hit;
                break;
            }
        }

        if (other == null) {
            return;
        }

        double combinedSpeed = Math.abs(this.speed) + Math.abs(other.speed);
        if (combinedSpeed > 0.2D) {
            world.createExplosion(null, at.x, at.y, at.z,
                (float) Math.min(3 * combinedSpeed, 5), false);
        }

        this.crash();
        other.crash();
    }

    /** Where the given span crosses one of this train's carriages, if it does. */
    private @Nullable Vec3d findCollisionWith(Vec3d start, Vec3d end) {
        Vec3d diff = end.subtract(start);
        Vec3d direction = diff.normalize();
        double maxDistanceSqr = TrainsConfig.MAX_ASSEMBLY_LENGTH * TrainsConfig.MAX_ASSEMBLY_LENGTH;

        for (Carriage carriage : this.carriages) {
            TravellingPoint otherLeading = carriage.getLeadingPoint();
            TravellingPoint otherTrailing = carriage.getTrailingPoint();
            if (otherLeading.edge == null || otherTrailing.edge == null) {
                continue;
            }

            Vec3d start2 = otherLeading.getPosition();
            Vec3d end2 = otherTrailing.getPosition();
            if (Math.min(start2.squareDistanceTo(start), end2.squareDistanceTo(start))
                > maxDistanceSqr) {
                continue;
            }

            // Three blocks apart vertically is a bridge over a line, not a collision.
            if ((end.y < end2.y - 3 || end2.y < end.y - 3)
                && (start.y < start2.y - 3 || start2.y < start.y - 3)) {
                continue;
            }

            Vec3d diff2 = end2.subtract(start2);
            Vec3d direction2 = diff2.normalize();
            double[] intersect =
                VecHelper.intersect(start, start2, direction, direction2, EnumFacing.Axis.Y);

            if (intersect == null) {
                // Parallel, so the two only meet if one span's start lies on the other.
                Vec3d onLine = VecHelper.intersectSphere(start2, direction2, start, 0.125F);
                if (onLine == null) {
                    continue;
                }
                if (Math.abs(direction2.dotProduct(onLine.subtract(start2).normalize()) - 1)
                    > 1.0E-4D) {
                    continue;
                }
                intersect = new double[] {
                    onLine.distanceTo(start) - 0.125D,
                    onLine.distanceTo(start2) - 0.125D,
                };
            }

            if (intersect[0] < 0 || intersect[1] < 0) {
                continue;
            }
            if (intersect[0] > diff.length() || intersect[1] > diff2.length()) {
                continue;
            }

            return start.add(direction.scale(intersect[0]));
        }

        return null;
    }

    public void crash() {
        this.navigation.cancelNavigation();
        if (this.derailed) {
            return;
        }
        this.speed = -MathHelper.clamp(this.speed, -0.5D, 0.5D);
        this.derailed = true;
        this.graph = null;
        this.status.crash();
    }

    /**
     * Puts the carriages back down as blocks, ahead of the given position along the assembly
     * direction, and takes the train out of the world.
     */
    public boolean disassemble(EnumFacing assemblyDirection, BlockPos pos) {
        if (!this.canDisassemble()) {
            return false;
        }

        int offset = 1;
        boolean backwards = this.currentlyBackwards;
        int count = this.carriages.size();

        for (int i = 0; i < count; i++) {
            Carriage carriage = this.carriages.get(backwards ? count - i - 1 : i);
            CarriageContraptionEntity entity = carriage.getEntity();
            if (entity == null) {
                return false;
            }

            BlockPos target = pos.offset(assemblyDirection,
                backwards ? offset + carriage.bogeySpacing : offset);
            entity.setPosition(target.getX(), target.getY(), target.getZ());
            entity.disassemble();

            offset += carriage.bogeySpacing;
            if (i < this.carriageSpacing.size()) {
                offset += this.carriageSpacing.get(
                    backwards ? this.carriageSpacing.size() - i - 1 : i);
            }
        }

        GlobalRailwayManager.get().removeTrain(this.id);
        return true;
    }

    /** A carriage mid-bend cannot be put back down, because its blocks would not line up. */
    public boolean canDisassemble() {
        for (Carriage carriage : this.carriages) {
            CarriageContraptionEntity entity = carriage.getEntity();
            if (entity == null) {
                return false;
            }
            if (Math.abs(entity.pitch) > 1.0E-5D) {
                return false;
            }
            if (Math.abs(((entity.yaw % 90) + 360) % 90) > 1.0E-5D) {
                return false;
            }
        }
        return true;
    }

    public boolean isTravellingOn(TrackNode node) {
        Set<TrackNode> nodes = new HashSet<>();
        this.forEachTravellingPoint(point -> {
            nodes.add(point.node1);
            nodes.add(point.node2);
        });
        return nodes.contains(node);
    }

    /** Lifts the train off the graph, remembering where each wheel point was. */
    public void detachFromTracks() {
        this.migratingPoints.clear();
        this.navigation.cancelNavigation();
        this.forEachTravellingPoint(point -> {
            if (point.edge != null && point.node1 != null && point.node2 != null) {
                this.migratingPoints.add(new TrainMigration(point));
            }
        });
        this.graph = null;
    }

    /**
     * Looks for a graph that covers every remembered point. All of them have to land in the same
     * graph, or the train would be split across two networks.
     */
    public void reattachToTracks() {
        if (this.migrationCooldown > 0) {
            this.migrationCooldown--;
            return;
        }

        List<TrackGraph> candidates =
            new ArrayList<>(GlobalRailwayManager.get().getTrackNetworks());
        Map<TrackGraph, List<TrackGraphLocation>> migrations = new HashMap<>();

        for (TrainMigration migration : this.migratingPoints) {
            for (Iterator<TrackGraph> iterator = candidates.iterator(); iterator.hasNext();) {
                TrackGraph graph = iterator.next();
                TrackGraphLocation location = migration.tryMigratingTo(graph);
                if (location == null) {
                    iterator.remove();
                    migrations.remove(graph);
                    continue;
                }
                migrations.computeIfAbsent(graph, key -> new ArrayList<>()).add(location);
            }
        }

        if (candidates.isEmpty()) {
            this.migrationCooldown = 40;
            this.status.failedMigration();
            this.derailed = true;
            return;
        }

        TrackGraph graph = candidates.get(0);
        List<TrackGraphLocation> locations = migrations.get(graph);
        this.graph = graph;
        this.forEachTravellingPoint(point -> point.migrateTo(locations));
        this.migratingPoints.clear();
        if (this.derailed) {
            this.status.successfulMigration();
        }
        this.derailed = false;
        this.migrationCooldown = 0;
    }

    public void forEachTravellingPoint(Consumer<TravellingPoint> callback) {
        for (Carriage carriage : this.carriages) {
            callback.accept(carriage.leadingBogey().leading());
            callback.accept(carriage.leadingBogey().trailing());
            if (carriage.isOnTwoBogeys()) {
                callback.accept(carriage.trailingBogey().leading());
                callback.accept(carriage.trailingBogey().trailing());
            }
        }
    }

    public int getTotalLength() {
        int length = 0;
        for (int i = 0; i < this.carriages.size(); i++) {
            Carriage carriage = this.carriages.get(i);
            if (i == 0) {
                length += carriage.leadingBogey().getType().getWheelPointSpacing() / 2;
            }
            if (i == this.carriages.size() - 1) {
                length += carriage.trailingBogey().getType().getWheelPointSpacing() / 2;
            }
            length += carriage.bogeySpacing;
            if (i < this.carriageSpacing.size()) {
                length += this.carriageSpacing.get(i);
            }
        }
        return length;
    }

    public @Nullable EntityPlayer getOwner(World world) {
        return this.owner == null ? null : world.getPlayerEntityByUUID(this.owner);
    }

    public float maxSpeed() {
        return TrainsConfig.TOP_SPEED / 20;
    }

    public float acceleration() {
        return TrainsConfig.ACCELERATION / 400;
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setUniqueId("Id", this.id);
        if (this.owner != null) {
            tag.setUniqueId("Owner", this.owner);
        }
        if (this.graph != null) {
            tag.setUniqueId("Graph", this.graph.id);
        }

        NBTTagList carriageList = new NBTTagList();
        for (Carriage carriage : this.carriages) {
            carriageList.appendTag(carriage.write());
        }
        tag.setTag("Carriages", carriageList);

        int[] spacing = new int[this.carriageSpacing.size()];
        for (int i = 0; i < spacing.length; i++) {
            spacing[i] = this.carriageSpacing.get(i);
        }
        tag.setIntArray("CarriageSpacing", spacing);

        tag.setBoolean("DoubleEnded", this.doubleEnded);
        tag.setDouble("Speed", this.speed);
        tag.setDouble("TargetSpeed", this.targetSpeed);
        tag.setDouble("Throttle", this.throttle);
        if (this.speedBeforeStall != null) {
            tag.setDouble("SpeedBeforeStall", this.speedBeforeStall);
        }
        tag.setBoolean("Backwards", this.currentlyBackwards);
        tag.setBoolean("Derailed", this.derailed);

        NBTTagList migrationList = new NBTTagList();
        for (TrainMigration migration : this.migratingPoints) {
            migrationList.appendTag(migration.write());
        }
        tag.setTag("MigratingPoints", migrationList);
        tag.setTag("Navigation", this.navigation.write());
        return tag;
    }

    public static @Nullable Train read(NBTTagCompound tag, Map<UUID, TrackGraph> trackNetworks) {
        UUID id = tag.getUniqueId("Id");
        UUID owner = tag.hasUniqueId("Owner") ? tag.getUniqueId("Owner") : null;
        TrackGraph graph =
            tag.hasUniqueId("Graph") ? trackNetworks.get(tag.getUniqueId("Graph")) : null;

        List<Carriage> carriages = new ArrayList<>();
        NBTTagList carriageList = tag.getTagList("Carriages", 10);
        for (int i = 0; i < carriageList.tagCount(); i++) {
            Carriage carriage = Carriage.read(carriageList.getCompoundTagAt(i), graph);
            if (carriage == null) {
                return null;
            }
            carriages.add(carriage);
        }
        if (carriages.isEmpty()) {
            return null;
        }

        List<Integer> carriageSpacing = new ArrayList<>();
        for (int value : tag.getIntArray("CarriageSpacing")) {
            carriageSpacing.add(value);
        }

        Train train = new Train(id, owner, graph, carriages, carriageSpacing,
            tag.getBoolean("DoubleEnded"));
        train.speed = tag.getDouble("Speed");
        train.targetSpeed = tag.getDouble("TargetSpeed");
        train.throttle = tag.getDouble("Throttle");
        if (tag.hasKey("SpeedBeforeStall")) {
            train.speedBeforeStall = tag.getDouble("SpeedBeforeStall");
        }
        train.currentlyBackwards = tag.getBoolean("Backwards");
        train.derailed = tag.getBoolean("Derailed");

        NBTTagList migrationList = tag.getTagList("MigratingPoints", 10);
        for (int i = 0; i < migrationList.tagCount(); i++) {
            train.migratingPoints.add(TrainMigration.read(migrationList.getCompoundTagAt(i)));
        }
        train.navigation.read(tag.getCompoundTag("Navigation"), graph);
        return train;
    }
}
