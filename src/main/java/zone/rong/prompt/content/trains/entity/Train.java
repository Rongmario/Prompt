/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.entity;

import zone.rong.prompt.content.trains.track.TrackBlockEntity;
import zone.rong.prompt.content.trains.track.BezierTrackPointLocation;
import zone.rong.prompt.content.trains.track.BezierConnection;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import zone.rong.prompt.content.trains.graph.TrackGraphHelper;
import zone.rong.prompt.content.trains.track.ITrackBlock;
import net.minecraft.util.EnumFacing.AxisDirection;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraftforge.fluids.capability.IFluidTankProperties;
import net.minecraftforge.fluids.FluidStack;
import zone.rong.prompt.content.logistics.filter.FilterItemStack;
import zone.rong.prompt.Prompt;
import net.minecraft.util.ResourceLocation;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemHandlerHelper;
import java.util.ArrayList;
import java.util.Collection;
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
import net.minecraftforge.common.DimensionManager;
import zone.rong.prompt.content.trains.GlobalRailwayManager;
import zone.rong.prompt.content.trains.entity.TravellingPoint.IEdgePointListener;
import zone.rong.prompt.content.trains.entity.TravellingPoint.SteerDirection;
import zone.rong.prompt.content.trains.graph.DiscoveredPath;
import zone.rong.prompt.content.trains.graph.EdgeData;
import zone.rong.prompt.content.trains.graph.EdgePointType;
import zone.rong.prompt.content.trains.graph.TrackEdge;
import zone.rong.prompt.content.trains.graph.TrackGraph;
import zone.rong.prompt.content.trains.graph.TrackGraphLocation;
import zone.rong.prompt.content.trains.graph.TrackNode;
import zone.rong.prompt.content.trains.observer.TrackObserver;
import zone.rong.prompt.content.trains.schedule.ScheduleRuntime;
import zone.rong.prompt.content.trains.signal.SignalBoundary;
import zone.rong.prompt.content.trains.signal.SignalEdgeGroup;
import zone.rong.prompt.content.trains.signal.TrackEdgePoint;
import zone.rong.prompt.content.trains.station.GlobalStation;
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

    /** How far past a portal the nearest wheel lands, so that the carriage body clears it. */
    private static final double PORTAL_CLEARANCE = 3;

    public final UUID id;
    public final @Nullable UUID owner;

    public @Nullable TrackGraph graph;
    public @Nullable World world;

    public final Navigation navigation;
    public final TrainStatus status;
    public final ScheduleRuntime runtime;

    public final List<Carriage> carriages;
    public final List<Integer> carriageSpacing;
    public final boolean doubleEnded;

    public double speed;
    public double targetSpeed;
    /** Ticks of powered running left from the last piece of fuel. */
    public int fuelTicks;
    /** Empty until someone names the train. */
    public String name = "";
    public ResourceLocation iconType = new ResourceLocation(Prompt.ID, "traditional");
    public int mapColorIndex;
    private int fuelSearchCooldown;
    public double throttle = 1;

    /** Held while a carriage is stalled, so the train picks its speed back up afterwards. */
    public @Nullable Double speedBeforeStall;

    public SteerDirection manualSteer = SteerDirection.NONE;
    public boolean manualTick;

    /** Who is reversing this tick, to blame for a crash. */
    public @Nullable EntityPlayer backwardsDriver;

    public boolean currentlyBackwards;
    public boolean derailed;
    public boolean invalid;

    /** The station the train is standing at, if any. */
    public @Nullable UUID currentStation;

    private int ticksSinceMail;

    /** Signal block id to the boundary the train entered it through. */
    public final Map<UUID, UUID> occupiedSignalBlocks = new HashMap<>();

    /** Blocks claimed ahead of the train but not yet entered. */
    public final Set<UUID> reservedSignalBlocks = new HashSet<>();

    /** Observers the train is currently sitting over, so they stay powered while it passes. */
    public final Set<UUID> occupiedObservers = new HashSet<>();

    /** Whether the cargo passes each occupied observer's filter, looked up again every second. */
    private final Map<UUID, Boolean> observerMatches = new HashMap<>();
    private int observerRecheck;

    /** Set when the track under the train was re-grouped, so it re-reads what it occupies. */
    public boolean updateSignalBlocks;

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
        this.runtime = new ScheduleRuntime(this);

        carriages.forEach(carriage -> carriage.setTrain(this));
    }

    /**
     * Puts the train back on a graph before anything asks where its carriages are, and re-enters
     * itself into the signal blocks it occupies. The groups are cleared every tick, so a train
     * that fails to do this stops holding its block.
     */
    public void earlyTick(World world) {
        this.world = world;
        this.status.tick(world);
        if (this.graph == null && !this.migratingPoints.isEmpty()) {
            this.reattachToTracks();
        }
        if (this.graph == null) {
            this.addToSignalGroups(this.occupiedSignalBlocks.keySet());
            return;
        }

        if (this.updateSignalBlocks) {
            this.updateSignalBlocks = false;
            this.collectInitiallyOccupiedSignalBlocks();
        }

        this.addToSignalGroups(this.occupiedSignalBlocks.keySet());
        this.addToSignalGroups(this.reservedSignalBlocks);
        this.tickOccupiedObservers();
    }

    private void addToSignalGroups(Collection<UUID> groups) {
        Map<UUID, SignalEdgeGroup> all = GlobalRailwayManager.get().getSignalEdgeGroups();
        for (Iterator<UUID> iterator = groups.iterator(); iterator.hasNext();) {
            SignalEdgeGroup group = all.get(iterator.next());
            if (group == null) {
                iterator.remove();
            } else {
                group.trains.add(this);
            }
        }
    }

    private void tickOccupiedObservers() {
        if (--this.observerRecheck < 0) {
            this.observerMatches.clear();
            this.observerRecheck = 20;
        }
        for (Iterator<UUID> iterator = this.occupiedObservers.iterator(); iterator.hasNext();) {
            TrackObserver observer = this.graph.getPoint(EdgePointType.OBSERVER, iterator.next());
            if (observer == null) {
                iterator.remove();
                continue;
            }
            FilterItemStack filter = observer.getFilter();
            if (filter.isEmpty() || this.observerMatches.computeIfAbsent(observer.getId(),
                id -> this.carries(filter))) {
                observer.keepAlive(this);
            }
        }
    }

    private boolean carries(FilterItemStack filter) {
        boolean[] found = new boolean[1];
        for (Carriage carriage : this.carriages) {
            carriage.withStorage(storage -> {
                IItemHandlerModifiable items = storage.getItems();
                for (int slot = 0; slot < items.getSlots() && !found[0]; slot++) {
                    ItemStack stack = items.getStackInSlot(slot);
                    found[0] = !stack.isEmpty() && filter.test(stack);
                }
                for (IFluidTankProperties tank : storage.getFluids().getTankProperties()) {
                    FluidStack fluid = tank.getContents();
                    found[0] |= fluid != null && filter.test(fluid, false);
                }
            });
            if (found[0]) {
                return true;
            }
        }
        return false;
    }

    public void tick(World world) {
        this.world = world;
        GlobalRailwayManager.get().markTracksDirty();

        if (this.graph == null) {
            this.carriages.forEach(Carriage::manageEntity);
            for (Carriage carriage : this.carriages) {
                CarriageContraptionEntity entity = carriage.getEntity();
                if (entity != null && entity.getContraption() != null) {
                    carriage.presentConductors = entity.checkConductors();
                }
            }
            return;
        }

        this.runtime.tick(world);
        this.navigation.tick(world);
        this.tickMail();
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
        boolean atPortal = false;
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

            double actual = carriage.travel(this.graph, distance + totalStress,
                toFollowForward, toFollowBackward, carriageType);
            blocked |= carriage.blocked || carriage.isOnIncompatibleTrack();
            atPortal |= carriage.atPortal;

            maxStress = Math.max(maxStress, carriage.isOnTwoBogeys()
                ? Math.abs(carriage.bogeySpacing - carriage.getAnchorDiff()) : 0);
            maxStress = Math.max(maxStress, Math.abs(carriage.leadingBogey().getStress()));
            if (carriage.isOnTwoBogeys()) {
                maxStress = Math.max(maxStress, Math.abs(carriage.trailingBogey().getStress()));
            }

            if (index == 0) {
                distance = actual;
                this.collideWithOtherTrains(carriage);
                this.backwardsDriver = null;
                if (this.graph == null) {
                    return;
                }
            }
        }

        if (atPortal) {
            if (!this.jumpThroughPortal(iterateFromBack)) {
                this.speed = 0;
            }
        } else if (blocked) {
            this.speed = 0;
            this.navigation.cancelNavigation();
            this.runtime.tick(world);
            this.status.endOfTrack();
        } else if (maxStress > MAX_STRESS) {
            this.speed = 0;
            this.navigation.cancelNavigation();
            this.runtime.tick(world);
            this.derailed = true;
            this.status.highStress();
        } else if (this.speed != 0) {
            this.status.trackOK();
        }

        this.updateNavigationTarget(world, distance);
        this.updateBogeyAngles(distance);
    }

    /**
     * What the leading end of the train does as it crosses an edge point: arrive at its
     * destination, hold at a red signal, or claim the block beyond a green one.
     */
    public IEdgePointListener frontSignalListener() {
        return (distance, point, node1, node2) -> {
            if (point instanceof GlobalStation station) {
                if (!station.canApproachFrom(node2) || this.navigation.destination != station) {
                    return false;
                }
                this.speed = 0;
                this.navigation.distanceToDestination = 0;
                this.navigation.currentPath.clear();
                this.arriveAt(station);
                this.navigation.destination = null;
                return true;
            }

            if (point instanceof TrackObserver observer) {
                this.occupiedObservers.add(observer.getId());
                return false;
            }

            if (!(point instanceof SignalBoundary signal)) {
                return false;
            }
            if (this.navigation.waitingForSignal != null
                && this.navigation.waitingForSignal.id.equals(signal.getId())) {
                this.speed = 0;
                this.navigation.distanceToSignal = 0;
                return true;
            }

            UUID groupId = signal.getGroup(node2);
            SignalEdgeGroup group =
                groupId == null ? null : GlobalRailwayManager.get().getSignalEdgeGroups().get(groupId);
            if (group == null) {
                return false;
            }
            if ((this.runtime.getSchedule() == null || this.runtime.paused) && group.isOccupiedUnless(this)) {
                for (Carriage carriage : this.carriages) {
                    CarriageContraptionEntity entity = carriage.getEntity();
                    if (entity != null) {
                        AllAdvancements.RED_SIGNAL.awardTo(entity.getDriver());
                    }
                }
            }
            group.reserved = signal;
            this.occupy(groupId, signal.getId());
            return false;
        };
    }

    /** The trailing end gives a signal block back as it leaves it. */
    public IEdgePointListener backSignalListener() {
        return (distance, point, node1, node2) -> {
            if (point instanceof TrackObserver observer) {
                this.occupiedObservers.remove(observer.getId());
                return false;
            }
            if (!(point instanceof SignalBoundary signal)) {
                return false;
            }
            UUID groupId = signal.getGroup(node1);
            if (groupId != null) {
                this.occupiedSignalBlocks.remove(groupId);
            }
            return false;
        };
    }

    private boolean occupy(UUID groupId, @Nullable UUID boundaryId) {
        this.reservedSignalBlocks.remove(groupId);
        if (boundaryId != null && boundaryId.equals(this.occupiedSignalBlocks.get(groupId))) {
            return false;
        }
        return this.occupiedSignalBlocks.put(groupId, boundaryId) == null;
    }

    /**
     * Takes the distance just travelled off what is left, and asks the schedule for a fresh route
     * once every hundred blocks, so a train under way reacts to a station filling up or a signal
     * turning red. A signal it is slowing down for is looked at again every fifty.
     */
    private void updateNavigationTarget(World world, double distance) {
        Navigation navigation = this.navigation;
        if (navigation.destination == null) {
            return;
        }

        double toSubtract = navigation.destinationBehindTrain ? -distance : distance;
        double previousDistance = navigation.distanceToDestination;
        navigation.distanceToDestination -= toSubtract;

        if (navigation.waitingForSignal != null) {
            double previousToSignal = navigation.distanceToSignal;
            navigation.distanceToSignal -= toSubtract;
            if (previousToSignal % 50 > 5 && navigation.distanceToSignal % 50 < 5) {
                navigation.waitingForSignal = null;
            }
        }

        if (this.runtime.paused || !this.reservedSignalBlocks.isEmpty()) {
            return;
        }
        if (previousDistance <= 100 || previousDistance % 100 <= 20
            || navigation.distanceToDestination % 100 > 20) {
            return;
        }
        DiscoveredPath preferred = this.runtime.startCurrentInstruction(world);
        if (preferred != null) {
            navigation.startNavigation(preferred);
        }
    }

    /** Works out which signal blocks the train is standing in from scratch. */
    public void collectInitiallyOccupiedSignalBlocks() {
        if (this.graph == null) {
            return;
        }
        TravellingPoint trailingPoint =
            this.carriages.get(this.carriages.size() - 1).getTrailingPoint();
        TrackEdge edge = trailingPoint.edge;
        if (edge == null) {
            return;
        }

        this.occupiedSignalBlocks.clear();
        this.reservedSignalBlocks.clear();
        this.occupiedObservers.clear();

        EdgeData data = edge.getEdgeData();
        UUID[] previousGroup = { null };

        if (data.hasSignalBoundaries()) {
            UUID group = data.getGroupAtPosition(this.graph, trailingPoint.position);
            if (group != null
                && GlobalRailwayManager.get().getSignalEdgeGroups().containsKey(group)) {
                this.occupy(group, null);
                previousGroup[0] = group;
            }
        } else {
            UUID group = data.getEffectiveEdgeGroupId(this.graph);
            if (group != null
                && GlobalRailwayManager.get().getSignalEdgeGroups().containsKey(group)) {
                this.occupy(group, null);
                previousGroup[0] = group;
            }
        }

        // Walk from the trailing point up to the leading one, collecting everything in between.
        TravellingPoint scout = new TravellingPoint(trailingPoint.node1, trailingPoint.node2,
            edge, trailingPoint.position);
        TravellingPoint leading = this.carriages.get(0).getLeadingPoint();
        IEdgePointListener listener = (distance, point, node1, node2) -> {
            if (point instanceof TrackObserver observer) {
                this.occupiedObservers.add(observer.getId());
                return false;
            }
            if (!(point instanceof SignalBoundary signal)) {
                return false;
            }
            for (TrackNode side : new TrackNode[] { node1, node2 }) {
                UUID id = signal.getGroup(side);
                if (id == null || id.equals(previousGroup[0])
                    || !GlobalRailwayManager.get().getSignalEdgeGroups().containsKey(id)) {
                    continue;
                }
                this.occupy(id, null);
                previousGroup[0] = id;
            }
            return false;
        };
        scout.travel(this.graph, this.getTotalLength(), scout.follow(leading), listener);
    }

    public void leaveStation() {
        GlobalStation station = this.getCurrentStation();
        if (station != null) {
            station.trainDeparted(this);
        }
        this.currentStation = null;
    }

    public void arriveAt(GlobalStation station) {
        this.setCurrentStation(station);
        this.reservedSignalBlocks.clear();
        this.runtime.destinationReached();
        station.runMailTransfer(this);
    }

    /** A train that waits keeps trading, so that mail posted after it arrived still leaves. */
    private void tickMail() {
        GlobalStation station = this.getCurrentStation();
        if (station != null && ++this.ticksSinceMail > 20) {
            this.ticksSinceMail = 0;
            station.runMailTransfer(this);
        }
    }

    public void setCurrentStation(GlobalStation station) {
        this.currentStation = station.getId();
    }

    public @Nullable GlobalStation getCurrentStation() {
        if (this.currentStation == null || this.graph == null) {
            return null;
        }
        return this.graph.getPoint(EdgePointType.STATION, this.currentStation);
    }

    /** Both ends of the train, as the node pairs they are travelling along. */
    public List<TrackNode[]> getEndpointEdges() {
        List<TrackNode[]> list = new ArrayList<>();
        for (TravellingPoint point : new TravellingPoint[] {
            this.carriages.get(0).getLeadingPoint(),
            this.carriages.get(this.carriages.size() - 1).getTrailingPoint() }) {
            list.add(new TrackNode[] { point.node1, point.node2 });
        }
        return list;
    }

    /** What another train routing past this one should add to its cost. */
    public int getNavigationPenalty() {
        if (this.manualTick) {
            return Penalties.MANUAL_TRAIN;
        }
        if (this.runtime.getSchedule() == null || this.runtime.paused) {
            return Penalties.IDLE_TRAIN;
        }
        if (this.navigation.waitingForSignal != null
            && this.navigation.ticksWaitingForSignal > 0) {
            return Penalties.WAITING_TRAIN
                + Math.min(this.navigation.ticksWaitingForSignal / 20, 1000);
        }
        if (this.navigation.destination != null && this.navigation.distanceToDestination < 50
            || this.navigation.distanceToSignal < 20) {
            return Penalties.ARRIVING_TRAIN;
        }
        return Penalties.ANY_TRAIN;
    }

    /** What the pathfinder adds to a route for each thing standing in the way. */
    public static final class Penalties {

        public static final int STATION = 50;
        public static final int STATION_WITH_TRAIN = 300;
        public static final int MANUAL_TRAIN = 200;
        public static final int IDLE_TRAIN = 700;
        public static final int ARRIVING_TRAIN = 50;
        public static final int WAITING_TRAIN = 50;
        public static final int ANY_TRAIN = 25;
        public static final int RED_SIGNAL = 25;
        public static final int REDSTONE_RED_SIGNAL = 400;

        private Penalties() {}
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
        if (!this.manualTick && !this.navigation.isActive() && this.speed != 0) {
            double acceleration = this.acceleration();
            this.speed = this.speed > 0
                ? Math.max(this.speed - acceleration, 0) : Math.min(this.speed + acceleration, 0);
        }
        this.manualTick = false;
    }

    public void approachTargetSpeed(float accelerationMod) {
        if (Math.abs(this.targetSpeed - this.speed) < 1.0E-5D) {
            return;
        }
        if (this.manualTick) {
            this.leaveStation();
        }
        double acceleration = this.acceleration() * accelerationMod;
        this.speed = this.speed < this.targetSpeed
            ? Math.min(this.speed + acceleration, this.targetSpeed)
            : Math.max(this.speed - acceleration, this.targetSpeed);
    }

    /**
     * Two trains meeting on the same stretch of track. The carriage's own span is tested against
     * every other train on the same graph and every wreck, and a fast enough meeting explodes.
     */
    private void collideWithOtherTrains(Carriage carriage) {
        if (this.derailed || this.graph == null) {
            return;
        }
        TravellingPoint leading = carriage.getLeadingPoint();
        TravellingPoint trailing = carriage.getTrailingPoint();
        if (leading.edge == null || trailing.edge == null) {
            return;
        }
        int dimension = leading.node1.getLocation().getDimension();
        if (dimension != trailing.node1.getLocation().getDimension()) {
            return;
        }

        Vec3d start = (this.speed < 0 ? trailing : leading).getPosition();
        Vec3d end = (this.speed < 0 ? leading : trailing).getPosition();

        Train other = null;
        Vec3d at = null;
        for (Train candidate : GlobalRailwayManager.get().getTrains()) {
            // A wreck has no graph, and it is still in the way.
            if (candidate == this
                || candidate.graph != null && candidate.graph != this.graph) {
                continue;
            }
            Vec3d hit = candidate.findCollisionWith(start, end, dimension);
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
        World world = DimensionManager.getWorld(dimension);
        if (combinedSpeed > 0.2D && world != null) {
            world.createExplosion(null, at.x, at.y, at.z,
                (float) Math.min(3 * combinedSpeed, 5), false);
        }

        this.crash();
        other.crash();
    }

    /** Where the given span crosses this train, either a carriage or the gap before one. */
    private @Nullable Vec3d findCollisionWith(Vec3d start, Vec3d end, int dimension) {
        double maxDistanceSqr = TrainsConfig.MAX_ASSEMBLY_LENGTH * TrainsConfig.MAX_ASSEMBLY_LENGTH;
        Vec3d previousEnd = null;

        for (Carriage carriage : this.carriages) {
            TravellingPoint otherLeading = carriage.getLeadingPoint();
            TravellingPoint otherTrailing = carriage.getTrailingPoint();
            if (otherLeading.edge == null || otherTrailing.edge == null
                || otherLeading.node1.getLocation().getDimension() != dimension
                || otherTrailing.node1.getLocation().getDimension() != dimension) {
                continue;
            }

            Vec3d start2 = otherLeading.getPosition();
            Vec3d end2 = otherTrailing.getPosition();
            if (Math.min(start2.squareDistanceTo(start), end2.squareDistanceTo(start))
                > maxDistanceSqr) {
                return null;
            }

            Vec3d hit = previousEnd == null
                ? null : findIntersection(start, end, previousEnd, start2);
            if (hit == null) {
                hit = findIntersection(start, end, start2, end2);
            }
            if (hit != null) {
                return hit;
            }
            previousEnd = end2;
        }

        return null;
    }

    private static @Nullable Vec3d findIntersection(Vec3d start, Vec3d end, Vec3d start2,
                                                    Vec3d end2) {
        // Three blocks apart vertically is a bridge over a line, not a collision.
        if ((end.y < end2.y - 3 || end2.y < end.y - 3)
            && (start.y < start2.y - 3 || start2.y < start.y - 3)) {
            return null;
        }

        Vec3d diff = end.subtract(start);
        Vec3d diff2 = end2.subtract(start2);
        Vec3d direction = diff.normalize();
        Vec3d direction2 = diff2.normalize();
        double[] intersect =
            VecHelper.intersect(start, start2, direction, direction2, EnumFacing.Axis.Y);

        if (intersect == null) {
            // Parallel, so the two only meet if one span's start lies on the other.
            Vec3d onLine = VecHelper.intersectSphere(start2, direction2, start, 0.125F);
            if (onLine == null || Math.abs(
                direction2.dotProduct(onLine.subtract(start2).normalize()) - 1) > 1.0E-4D) {
                return null;
            }
            intersect = new double[] {
                onLine.distanceTo(start) - 0.125D,
                onLine.distanceTo(start2) - 0.125D,
            };
        }

        if (intersect[0] < 0 || intersect[1] < 0
            || intersect[0] > diff.length() || intersect[1] > diff2.length()) {
            return null;
        }
        return start.add(direction.scale(intersect[0]));
    }

    /** How many players are aboard, seated or at the controls. */
    public int countPlayerPassengers() {
        int count = 0;
        for (Carriage carriage : this.carriages) {
            CarriageContraptionEntity entity = carriage.getEntity();
            if (entity == null) {
                continue;
            }
            for (Entity passenger : entity.getPassengers()) {
                if (passenger instanceof EntityPlayer) {
                    count++;
                }
            }
        }
        return count;
    }

    public boolean hasForwardConductor() {
        return this.hasConductor(CarriageContraption.FORWARD);
    }

    public boolean hasBackwardConductor() {
        return this.hasConductor(CarriageContraption.BACKWARD);
    }

    private boolean hasConductor(int side) {
        for (Carriage carriage : this.carriages) {
            if ((carriage.presentConductors & side) != 0) {
                return true;
            }
        }
        return false;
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

        for (Carriage carriage : this.carriages) {
            CarriageContraptionEntity entity = carriage.getEntity();
            if (entity == null) {
                continue;
            }
            for (Entity rider : entity.getRecursivePassengers()) {
                if (rider instanceof EntityPlayer player && player != entity.getDriver()) {
                    AllAdvancements.TRAIN_CRASH.awardTo(player);
                }
            }
        }
        AllAdvancements.TRAIN_CRASH_BACKWARDS.awardTo(this.backwardsDriver);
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
                    backwards ? offset + carriage.bogeySpacing : offset)
                .down(carriage.leadingBogey().isUpsideDown() ? 2 : 0);
            entity.setPosition(target.getX(), target.getY(), target.getZ());
            entity.disassemble();

            offset += carriage.bogeySpacing;
            if (i < this.carriageSpacing.size()) {
                offset += this.carriageSpacing.get(
                    backwards ? this.carriageSpacing.size() - i - 1 : i);
            }
        }

        this.leaveStation();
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

        if (this.runtime.getSchedule() != null
            && this.runtime.state == ScheduleRuntime.State.IN_TRANSIT) {
            this.runtime.state = ScheduleRuntime.State.PRE_TRANSIT;
        }
        GlobalStation station = this.getCurrentStation();
        if (station != null) {
            station.reserveFor(this);
        }
        this.updateSignalBlocks = true;
    }

    /**
     * Puts the whole train down on another stretch of track, its rear at the clicked block and the
     * rest running on the way the player looks. Refused where the track ends too soon or another
     * train is in the way.
     */
    public boolean relocate(World world, BlockPos pos, Vec3d look, boolean simulate) {
        return this.relocate(world, pos, null, look, simulate, null);
    }

    /**
     * {@code curve} picks a point along a curve from the block at {@code pos}. {@code path}, when
     * given, collects where each wheel would land for as far as they fit.
     */
    public boolean relocate(World world, BlockPos pos, @Nullable BezierTrackPointLocation curve,
                            Vec3d look, boolean simulate, @Nullable List<Vec3d> path) {
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof ITrackBlock track)) {
            return false;
        }
        TrackGraphLocation location = curve == null ? straightLocation(world, pos, state, track, look)
            : curveLocation(world, pos, curve, look);
        if (location == null) {
            return false;
        }
        TrackGraph target = location.graph;
        TrackNode node1 = target.locateNode(location.node1);
        TrackNode node2 = target.locateNode(location.node2);
        if (node1 == null || node2 == null) {
            return false;
        }
        TrackEdge edge = target.getConnectionsFrom(node1).get(node2);
        if (edge == null) {
            return false;
        }

        List<TravellingPoint> wheels = new ArrayList<>();
        List<Double> gaps = new ArrayList<>();
        this.measureWheels(wheels, gaps);

        TravellingPoint probe = new TravellingPoint(node1, node2, edge, location.position);
        TravellingPoint.ITrackSelector straight =
            probe.steer(TravellingPoint.SteerDirection.NONE, track.getUpNormal(world, pos, state));
        TravellingPoint[] places = this.placeWheels(target, probe, straight, gaps, true, path);
        if (places == null) {
            return false;
        }
        if (simulate) {
            return true;
        }

        this.leaveStation();
        this.navigation.cancelNavigation();
        this.navigation.waitingForSignal = null;
        this.graph = target;
        this.speed = 0;
        this.speedBeforeStall = null;
        this.migratingPoints.clear();
        this.moveWheels(wheels, places);
        this.carriages.forEach(carriage -> {
            carriage.stalled = false;
            carriage.updateContraptionAnchors();
            carriage.manageEntity();
        });
        if (this.derailed) {
            this.derailed = false;
            this.status.successfulMigration();
        }
        this.recollectSignalBlocks();
        GlobalRailwayManager.get().markTracksDirty();
        return true;
    }

    private static @Nullable TrackGraphLocation straightLocation(World world, BlockPos pos, IBlockState state,
                                                                 ITrackBlock track, Vec3d look) {
        Vec3d axis = null;
        double best = -1;
        for (Vec3d candidate : track.getTrackAxes(world, pos, state)) {
            double alignment = Math.abs(candidate.normalize().dotProduct(look));
            if (alignment > best) {
                best = alignment;
                axis = candidate;
            }
        }
        return axis == null ? null : TrackGraphHelper.getGraphLocationAt(world, pos,
            axis.dotProduct(look) < 0 ? AxisDirection.NEGATIVE : AxisDirection.POSITIVE, axis);
    }

    private static @Nullable TrackGraphLocation curveLocation(World world, BlockPos pos,
                                                              BezierTrackPointLocation point, Vec3d look) {
        if (!(world.getTileEntity(pos) instanceof TrackBlockEntity tile)) {
            return null;
        }
        BezierConnection curve = tile.getConnections().get(point.curveTarget());
        if (curve == null) {
            return null;
        }
        double t = curve.getSegmentT(point.segment());
        Vec3d along = curve.getPosition(Math.min(1, t + 0.01D)).subtract(curve.getPosition(Math.max(0, t - 0.01D)));
        return TrackGraphHelper.getCurveGraphLocationAt(world, pos,
            along.dotProduct(look) > 0 ? AxisDirection.POSITIVE : AxisDirection.NEGATIVE, point);
    }

    /**
     * Sets the whole train down beyond the portal its leading end stands against. False where
     * there is no room yet, which leaves it waiting.
     *
     * <p>Create slides each carriage through, half in each dimension.
     */
    private boolean jumpThroughPortal(boolean backwards) {
        List<TravellingPoint> wheels = new ArrayList<>();
        List<Double> gaps = new ArrayList<>();
        this.measureWheels(wheels, gaps);

        TravellingPoint front = wheels.get(backwards ? wheels.size() - 1 : 0);
        TravellingPoint probe =
            new TravellingPoint(front.node1, front.node2, front.edge, front.position);
        if (backwards) {
            probe.reverse(this.graph);
        }
        List<TrackNode[]> path = new ArrayList<>(this.navigation.currentPath);
        TravellingPoint.ITrackSelector selector = this.navigation.control(path, probe);
        probe.travel(this.graph, PORTAL_CLEARANCE, selector);
        if (probe.blocked) {
            return false;
        }
        TravellingPoint[] places =
            this.placeWheels(this.graph, probe, selector, gaps, !backwards, null);
        if (places == null) {
            return false;
        }

        this.leaveStation();
        this.moveWheels(wheels, places);
        this.navigation.waitingForSignal = null;
        this.navigation.currentPath.clear();
        this.navigation.currentPath.addAll(path);
        if (this.navigation.destination != null) {
            double jumped = PORTAL_CLEARANCE;
            for (int i = 1; i < gaps.size(); i++) {
                jumped += gaps.get(i);
            }
            this.navigation.distanceToDestination -= jumped;
            if (this.navigation.distanceToDestination <= 0) {
                // The station is nearer the portal than the train is long.
                this.speed = 0;
                this.navigation.distanceToDestination = 0;
                this.navigation.currentPath.clear();
                this.arriveAt(this.navigation.destination);
                this.navigation.destination = null;
            }
        }
        this.carriages.forEach(carriage -> {
            carriage.updateContraptionAnchors();
            carriage.sendRidersThrough();
            carriage.manageEntity();
        });
        this.recollectSignalBlocks();
        return true;
    }

    /** Every wheel point front to back, with the distance from each to the one in front of it. */
    private void measureWheels(List<TravellingPoint> wheels, List<Double> gaps) {
        double half = 0;
        for (int i = 0; i < this.carriages.size(); i++) {
            Carriage carriage = this.carriages.get(i);
            for (int b = 0; b < (carriage.isOnTwoBogeys() ? 2 : 1); b++) {
                CarriageBogey bogey =
                    b == 0 ? carriage.leadingBogey() : carriage.trailingBogey();
                double spacing = bogey.getType().getWheelPointSpacing();
                int apart = b == 1 ? carriage.bogeySpacing
                    : i == 0 ? 0 : this.carriageSpacing.get(i - 1);
                wheels.add(bogey.leading());
                gaps.add(apart - half - spacing / 2);
                wheels.add(bogey.trailing());
                gaps.add(spacing);
                half = spacing / 2;
            }
        }
    }

    /**
     * Where each wheel would stand if the train were laid out from {@code probe} on, starting
     * with its rear or its front. Null where the track runs out or another train is there.
     */
    private @Nullable TravellingPoint[] placeWheels(TrackGraph target, TravellingPoint probe,
                                                     TravellingPoint.ITrackSelector selector,
                                                     List<Double> gaps, boolean rearFirst,
                                                     @Nullable List<Vec3d> path) {
        TravellingPoint[] places = new TravellingPoint[gaps.size()];
        int dimension = probe.node1.getLocation().getDimension();
        Vec3d previous = null;
        for (int laid = 0; laid < places.length; laid++) {
            int i = rearFirst ? places.length - 1 - laid : laid;
            if (laid > 0) {
                probe.travel(target, gaps.get(rearFirst ? i + 1 : i), selector);
                if (probe.blocked || probe.node1.getLocation().getDimension() != dimension) {
                    return null;
                }
            }
            places[i] = new TravellingPoint(probe.node1, probe.node2, probe.edge, probe.position);
            if (!rearFirst) {
                places[i].reverse(target);
            }
            Vec3d here = places[i].getPosition();
            if (path != null) {
                path.add(here);
            }
            if (previous != null) {
                for (Train other : GlobalRailwayManager.get().getTrains()) {
                    if (other != this && (other.graph == null || other.graph == target)
                        && other.findCollisionWith(previous, here, dimension) != null) {
                        return null;
                    }
                }
            }
            previous = here;
        }
        return places;
    }

    private void moveWheels(List<TravellingPoint> wheels, TravellingPoint[] places) {
        for (int i = 0; i < places.length; i++) {
            TravellingPoint wheel = wheels.get(i);
            wheel.node1 = places[i].node1;
            wheel.node2 = places[i].node2;
            wheel.edge = places[i].edge;
            wheel.position = places[i].position;
        }
    }

    private void recollectSignalBlocks() {
        this.occupiedSignalBlocks.clear();
        this.reservedSignalBlocks.clear();
        this.occupiedObservers.clear();
        this.collectInitiallyOccupiedSignalBlocks();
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
        return this.owner == null ? null
            : world.getMinecraftServer().getPlayerList().getPlayerByUUID(this.owner);
    }

    /** Burns one tick of fuel, taking the next item out of the cargo when the last is spent. */
    public void burnFuel() {
        if (this.fuelTicks > 0) {
            this.fuelTicks--;
            return;
        }
        // Reaching the cargo of an unloaded carriage rebuilds its storage, so a train without
        // fuel does not look every tick.
        if (this.fuelSearchCooldown-- > 0) {
            return;
        }
        for (Carriage carriage : this.carriages) {
            carriage.withCargo(this::takeFuel);
            if (this.fuelTicks > 0) {
                return;
            }
        }
        this.fuelSearchCooldown = 20;
    }

    private void takeFuel(IItemHandlerModifiable items) {
        if (this.fuelTicks > 0) {
            return;
        }
        for (int slot = 0; slot < items.getSlots(); slot++) {
            ItemStack found = items.extractItem(slot, 1, true);
            int burnTime = found.isEmpty() ? 0 : ForgeEventFactory.getItemBurnTime(found);
            if (burnTime == 0) {
                burnTime = TileEntityFurnace.getItemBurnTime(found);
            }
            if (burnTime <= 0) {
                continue;
            }
            ItemStack stack = items.extractItem(slot, 1, false);
            this.fuelTicks += burnTime;
            ItemStack container = ForgeHooks.getContainerItem(stack);
            if (!container.isEmpty()) {
                ItemHandlerHelper.insertItemStacked(items, container, false);
            }
            return;
        }
    }

    public float maxTurnSpeed() {
        return (this.fuelTicks > 0 ? TrainsConfig.POWERED_TURNING_TOP_SPEED
            : TrainsConfig.TURNING_TOP_SPEED) / 20;
    }

    public float maxSpeed() {
        return (this.fuelTicks > 0 ? TrainsConfig.POWERED_TOP_SPEED : TrainsConfig.TOP_SPEED) / 20;
    }

    public float acceleration() {
        return (this.fuelTicks > 0 ? TrainsConfig.POWERED_ACCELERATION
            : TrainsConfig.ACCELERATION) / 400;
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
        tag.setInteger("Fuel", this.fuelTicks);
        tag.setString("Name", this.name);
        tag.setString("IconType", this.iconType.toString());
        tag.setInteger("MapColorIndex", this.mapColorIndex);
        if (this.speedBeforeStall != null) {
            tag.setDouble("SpeedBeforeStall", this.speedBeforeStall);
        }
        tag.setBoolean("Backwards", this.currentlyBackwards);
        tag.setBoolean("Derailed", this.derailed);
        if (this.currentStation != null) {
            tag.setUniqueId("Station", this.currentStation);
        }
        tag.setBoolean("UpdateSignals", this.updateSignalBlocks);

        NBTTagList signalBlocks = new NBTTagList();
        this.occupiedSignalBlocks.forEach((group, boundary) -> {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setUniqueId("Id", group);
            if (boundary != null) {
                entry.setUniqueId("Boundary", boundary);
            }
            signalBlocks.appendTag(entry);
        });
        tag.setTag("SignalBlocks", signalBlocks);

        NBTTagList reserved = new NBTTagList();
        for (UUID group : this.reservedSignalBlocks) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setUniqueId("Id", group);
            reserved.appendTag(entry);
        }
        tag.setTag("ReservedSignalBlocks", reserved);

        NBTTagList observers = new NBTTagList();
        for (UUID observer : this.occupiedObservers) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setUniqueId("Id", observer);
            observers.appendTag(entry);
        }
        tag.setTag("OccupiedObservers", observers);
        tag.setTag("Runtime", this.runtime.write());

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
        train.fuelTicks = tag.getInteger("Fuel");
        train.name = tag.getString("Name");
        if (tag.hasKey("IconType")) {
            train.iconType = new ResourceLocation(tag.getString("IconType"));
        }
        train.mapColorIndex = tag.getInteger("MapColorIndex");
        if (tag.hasKey("SpeedBeforeStall")) {
            train.speedBeforeStall = tag.getDouble("SpeedBeforeStall");
        }
        train.currentlyBackwards = tag.getBoolean("Backwards");
        train.derailed = tag.getBoolean("Derailed");
        train.currentStation = tag.hasUniqueId("Station") ? tag.getUniqueId("Station") : null;
        train.updateSignalBlocks = tag.getBoolean("UpdateSignals");

        NBTTagList signalBlocks = tag.getTagList("SignalBlocks", 10);
        for (int i = 0; i < signalBlocks.tagCount(); i++) {
            NBTTagCompound entry = signalBlocks.getCompoundTagAt(i);
            train.occupiedSignalBlocks.put(entry.getUniqueId("Id"),
                entry.hasUniqueId("Boundary") ? entry.getUniqueId("Boundary") : null);
        }

        NBTTagList reserved = tag.getTagList("ReservedSignalBlocks", 10);
        for (int i = 0; i < reserved.tagCount(); i++) {
            train.reservedSignalBlocks.add(reserved.getCompoundTagAt(i).getUniqueId("Id"));
        }

        NBTTagList observers = tag.getTagList("OccupiedObservers", 10);
        for (int i = 0; i < observers.tagCount(); i++) {
            train.occupiedObservers.add(observers.getCompoundTagAt(i).getUniqueId("Id"));
        }
        train.runtime.read(tag.getCompoundTag("Runtime"));

        NBTTagList migrationList = tag.getTagList("MigratingPoints", 10);
        for (int i = 0; i < migrationList.tagCount(); i++) {
            train.migratingPoints.add(TrainMigration.read(migrationList.getCompoundTagAt(i)));
        }
        train.navigation.read(tag.getCompoundTag("Navigation"), graph);

        GlobalStation station = train.getCurrentStation();
        if (station != null) {
            station.reserveFor(train);
        }
        return train;
    }
}
