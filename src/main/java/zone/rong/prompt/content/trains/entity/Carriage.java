/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.entity;

import zone.rong.prompt.content.trains.graph.TrackEdge;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import net.minecraft.entity.player.EntityPlayerMP;
import java.util.UUID;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;
import net.minecraft.nbt.NBTBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.Entity;
import java.util.function.Consumer;
import net.minecraftforge.items.IItemHandlerModifiable;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.contraptions.storage.MountedStorageManager;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.common.DimensionManager;
import zone.rong.prompt.content.trains.entity.TravellingPoint.IEdgePointListener;
import zone.rong.prompt.content.trains.entity.TravellingPoint.ITrackSelector;
import zone.rong.prompt.content.trains.graph.TrackGraph;

/**
 * One carriage of a train, as the train sees it: its bogeys, where its ends are on the track, and
 * the entity that draws it.
 *
 * <p>The entity is not where the carriage lives. The carriage walks the graph on the server and
 * then puts the entity where the result says, which is why the entity's own tick does nothing. An
 * entity in an unloaded chunk is saved back into {@link #serialisedEntity} and rebuilt when the
 * chunk returns.
 */
public class Carriage {

    public static final int FIRST = 0;
    public static final int MIDDLE = 1;
    public static final int LAST = 2;
    public static final int BOTH = 3;

    private static final AtomicInteger NET_ID_GENERATOR = new AtomicInteger();

    public Train train;
    public final int id;

    public boolean blocked;
    public boolean stalled;

    /** Whether the last travel stopped against a portal. */
    boolean atPortal;

    /** Players a jump left behind, waiting to get back on once the carriage is there. */
    private final Map<UUID, Rider> riders = new HashMap<>();

    /** A player sits in a numbered seat, or stands at a block of controls. */
    private record Rider(@Nullable Integer seat, @Nullable BlockPos controls) {}
    /** {@link CarriageContraption#FORWARD} and {@code BACKWARD} bits, kept while unloaded. */
    public int presentConductors;

    public int bogeySpacing;

    /** The dimension the wheels are in, kept while the train is off the graph. */
    private int dimension;

    /** The trailing bogey is null on a one-bogey carriage, which pivots on the leading one. */
    public final CarriageBogey leadingBogey;
    public final @Nullable CarriageBogey trailingBogey;

    /** Where the carriage sits, and the two points its body is drawn between. */
    public @Nullable Vec3d positionAnchor;
    public @Nullable Vec3d leadingAnchor;
    public @Nullable Vec3d trailingAnchor;

    /** Held until it is saved, because the world drops an unloaded entity without a copy. */
    private @Nullable CarriageContraptionEntity entity;

    private NBTTagCompound serialisedEntity = new NBTTagCompound();

    public Carriage(CarriageBogey leadingBogey, @Nullable CarriageBogey trailingBogey,
                    int bogeySpacing) {
        this.leadingBogey = leadingBogey;
        this.trailingBogey = trailingBogey;
        this.bogeySpacing = bogeySpacing;
        this.id = NET_ID_GENERATOR.incrementAndGet();

        leadingBogey.setLeading();
        leadingBogey.carriage = this;
        if (trailingBogey != null) {
            trailingBogey.carriage = this;
        }
    }

    public void setTrain(Train train) {
        this.train = train;
    }

    public boolean isOnTwoBogeys() {
        return this.trailingBogey != null;
    }

    /** Whether either bogey has been led onto track its wheels do not fit. */
    public boolean isOnIncompatibleTrack() {
        for (CarriageBogey bogey : new CarriageBogey[] { this.leadingBogey, this.trailingBogey() }) {
            TrackEdge edge = bogey.leading().edge;
            if (edge != null && !edge.getMaterial().type().equals(bogey.getType().getTrackType(bogey.getStyle()))) {
                return true;
            }
        }
        return false;
    }

    public CarriageBogey leadingBogey() {
        return this.leadingBogey;
    }

    public CarriageBogey trailingBogey() {
        return this.trailingBogey == null ? this.leadingBogey : this.trailingBogey;
    }

    public TravellingPoint getLeadingPoint() {
        return this.leadingBogey().leading();
    }

    public TravellingPoint getTrailingPoint() {
        return this.trailingBogey().trailing();
    }

    public int getDimension() {
        return this.dimension;
    }

    public @Nullable CarriageContraptionEntity getEntity() {
        return this.entity;
    }

    /** Reaches the items aboard, whether or not the carriage is in a loaded world. */
    public void withCargo(Consumer<IItemHandlerModifiable> action) {
        this.withStorage(storage -> action.accept(storage.getItems()));
    }

    /** As {@link #withCargo}, for the fluids as well. */
    public void withStorage(Consumer<MountedStorageManager> action) {
        CarriageContraptionEntity present = this.entity;
        if (present != null) {
            Contraption contraption = present.getContraption();
            if (contraption != null) {
                action.accept(contraption.getStorage());
            }
            return;
        }
        NBTTagCompound saved = this.serialisedEntity.getCompoundTag("Contraption");
        if (!saved.hasKey("Storage")) {
            return;
        }
        MountedStorageManager storage = new MountedStorageManager();
        storage.read(saved.getCompoundTag("Storage"));
        action.accept(storage);
        NBTTagCompound written = new NBTTagCompound();
        storage.write(written, false);
        saved.setTag("Storage", written);
    }

    /** Hands the freshly assembled structure to the carriage, which then owns the entity. */
    public void setContraption(World world, CarriageContraption contraption) {
        CarriageContraptionEntity created = CarriageContraptionEntity.create(world, contraption);
        created.setCarriage(this);
        contraption.startMoving(world);
        contraption.onEntityInitialize(world, created);
        this.updateContraptionAnchors();
        this.alignEntity(created);
        this.removeAndSaveEntity(created);
    }

    /**
     * Moves every wheel point of this carriage by {@code distance}, pulling the points back
     * towards their proper spacing as it goes.
     *
     * <p>Each point follows the one in front of it, so only the very first and very last are free
     * to choose at a junction. Those two ask the train's navigation instead.
     */
    public double travel(TrackGraph graph, double distance,
                         @Nullable TravellingPoint toFollowForward,
                         @Nullable TravellingPoint toFollowBackward, int type) {
        Function<TravellingPoint, ITrackSelector> forwardControl = toFollowForward == null
            ? this.train.navigation::control : point -> point.follow(toFollowForward);
        Function<TravellingPoint, ITrackSelector> backwardControl = toFollowBackward == null
            ? this.train.navigation::control : point -> point.follow(toFollowBackward);

        boolean onTwoBogeys = this.isOnTwoBogeys();
        double stress = this.train.derailed || !onTwoBogeys
            ? 0 : this.bogeySpacing - this.getAnchorDiff();
        this.blocked = false;
        this.atPortal = false;

        double distanceMoved = distance;
        boolean iterateFromBack = distance < 0;

        for (int bogeyIndex = 0; bogeyIndex < (onTwoBogeys ? 2 : 1); bogeyIndex++) {
            boolean firstBogey = bogeyIndex == 0;
            boolean actuallyFirstBogey = !onTwoBogeys || (firstBogey ^ iterateFromBack);
            CarriageBogey bogey = actuallyFirstBogey ? this.leadingBogey : this.trailingBogey();
            double bogeyCorrection = stress * (actuallyFirstBogey ? 0.5D : -0.5D);
            double bogeyStress = bogey.getStress();

            for (int wheelIndex = 0; wheelIndex < 2; wheelIndex++) {
                boolean actuallyFirstWheel = (wheelIndex == 0) ^ iterateFromBack;
                TravellingPoint point = bogey.point(actuallyFirstWheel);

                TravellingPoint previousPoint = !actuallyFirstWheel ? bogey.leading()
                    : !actuallyFirstBogey && onTwoBogeys ? this.leadingBogey.trailing() : null;
                TravellingPoint nextPoint = actuallyFirstWheel ? bogey.trailing()
                    : actuallyFirstBogey && onTwoBogeys ? this.trailingBogey().leading() : null;

                double correction = bogeyStress * (actuallyFirstWheel ? 0.5D : -0.5D);
                double toMove = distanceMoved + correction + bogeyCorrection;

                ITrackSelector selector = toMove > 0
                    ? previousPoint == null ? forwardControl.apply(point)
                        : point.follow(previousPoint)
                    : nextPoint == null ? backwardControl.apply(point) : point.follow(nextPoint);

                // Only the two wheels at the very ends of the train read the signals: the leading
                // one claims each block the train enters, the trailing one gives it back.
                boolean atFront = (type == FIRST || type == BOTH)
                    && actuallyFirstWheel && actuallyFirstBogey;
                boolean atBack = (type == LAST || type == BOTH)
                    && !actuallyFirstWheel && (!actuallyFirstBogey || !onTwoBogeys);

                IEdgePointListener listener = TravellingPoint.ignoreEdgePoints();
                if (atFront) {
                    listener = toMove > 0 ? this.train.frontSignalListener()
                        : this.train.backSignalListener();
                } else if (atBack) {
                    listener = toMove > 0 ? this.train.backSignalListener()
                        : this.train.frontSignalListener();
                }

                distanceMoved = point.travel(graph, toMove, selector, listener);
                this.blocked |= point.blocked;
                this.atPortal |= point.atPortal;
            }
        }

        this.updateContraptionAnchors();
        this.manageEntity();
        return distanceMoved;
    }

    /** How far apart the carriage's two ends actually are, against the spacing they should hold. */
    public double getAnchorDiff() {
        if (this.leadingAnchor == null || this.trailingAnchor == null) {
            return this.bogeySpacing;
        }
        return this.leadingAnchor.distanceTo(this.trailingAnchor);
    }

    /**
     * Reads the carriage's shape back out of its wheel points: where its body sits, and the two
     * ends it is drawn between.
     */
    public void updateContraptionAnchors() {
        if (this.leadingBogey.leading().edge == null
            || this.leadingBogey.trailing().edge == null) {
            return;
        }
        CarriageBogey trailing = this.trailingBogey();
        if (trailing.leading().edge == null || trailing.trailing().edge == null) {
            return;
        }

        this.dimension = this.getLeadingPoint().node1.getLocation().getDimension();
        this.positionAnchor = this.leadingBogey.getAnchorPosition();

        if (this.isOnTwoBogeys()) {
            this.leadingAnchor = this.leadingBogey.getAnchorPosition();
            this.trailingAnchor = trailing.getAnchorPosition(
                trailing.isUpsideDown() != this.leadingBogey.isUpsideDown());
        } else {
            // One bogey, so the carriage lies along that bogey's own two points.
            this.leadingAnchor = this.leadingBogey.leading().getPosition();
            this.trailingAnchor = this.leadingBogey.trailing().getPosition();
        }
    }

    /**
     * Keeps the entity and the carriage in step: spawns one when the chunk is loaded, and saves it
     * away again when the chunk or its dimension goes, or the entity dies.
     */
    public void manageEntity() {
        World world = DimensionManager.getWorld(this.dimension);
        CarriageContraptionEntity present = this.entity;

        if (present == null) {
            if (world != null && this.positionAnchor != null
                && isChunkLoaded(world, this.positionAnchor)) {
                this.createEntity(world);
            }
            return;
        }

        if (present.isDead || present.world != world || !present.isAddedToWorld()
            || !isChunkLoaded(world, present.getPositionVector())) {
            this.removeAndSaveEntity(present);
            return;
        }

        this.alignEntity(present);
        if (!this.riders.isEmpty() && present.ticksExisted > 5) {
            this.seatRiders(present);
        }
    }

    /** Sends the players aboard on ahead, when the carriage has jumped out of their dimension. */
    void sendRidersThrough() {
        CarriageContraptionEntity present = this.entity;
        Vec3d to = this.positionAnchor;
        if (present == null || to == null || present.getContraption() == null
            || present.world.provider.getDimension() == this.dimension) {
            return;
        }
        BlockPos controls = present.getControlsSeat();
        for (Entity passenger : new ArrayList<>(present.getPassengers())) {
            if (!(passenger instanceof EntityPlayerMP player) || player.connection == null) {
                continue;
            }
            Integer seat =
                present.getContraption().getSeatMapping().get(player.getUniqueID());
            this.riders.put(player.getUniqueID(),
                new Rider(seat, seat == null ? controls : null));
            player.dismountRidingEntity();
            player.changeDimension(this.dimension, (world, entity, yaw) ->
                entity.setLocationAndAngles(to.x, to.y + 1, to.z, yaw, entity.rotationPitch));
            AllAdvancements.TRAIN_PORTAL.awardTo(player);
        }
    }

    private void seatRiders(CarriageContraptionEntity present) {
        this.riders.forEach((id, rider) -> {
            EntityPlayer player = present.world.getPlayerEntityByUUID(id);
            if (player == null) {
                return;
            }
            if (rider.seat() != null) {
                present.addSittingPassenger(player, rider.seat());
            } else if (rider.controls() != null) {
                present.setControlsSeat(rider.controls());
                player.startRiding(present, true);
            }
        });
        this.riders.clear();
    }

    private static boolean isChunkLoaded(World world, Vec3d position) {
        BlockPos pos = new BlockPos(position);
        return world.isBlockLoaded(pos);
    }

    private void createEntity(World world) {
        if (this.serialisedEntity.isEmpty()) {
            return;
        }
        CarriageContraptionEntity created = new CarriageContraptionEntity(world);
        created.readFromNBT(this.serialisedEntity);
        created.setCarriage(this);
        if (this.positionAnchor != null) {
            created.setPosition(this.positionAnchor.x, this.positionAnchor.y,
                this.positionAnchor.z);
        }
        this.alignEntity(created);
        if (world.spawnEntity(created)) {
            this.entity = created;
            this.restorePassengers(world, created);
        }
    }

    /** Vanilla saves riders inside the entity's own tag but only a chunk ever reads them back. */
    private void restorePassengers(World world, CarriageContraptionEntity carriageEntity) {
        for (NBTBase tag : this.serialisedEntity.getTagList("Passengers", 10)) {
            Entity passenger = EntityList.createEntityFromNBT((NBTTagCompound) tag, world);
            if (passenger == null || carriageEntity.getContraption() == null) {
                continue;
            }
            Integer seat =
                carriageEntity.getContraption().getSeatMapping().get(passenger.getUniqueID());
            passenger.setPosition(carriageEntity.posX, carriageEntity.posY, carriageEntity.posZ);
            if (world.spawnEntity(passenger) && seat != null) {
                carriageEntity.addSittingPassenger(passenger, seat);
            }
        }
    }

    private void removeAndSaveEntity(CarriageContraptionEntity present) {
        this.serialisedEntity = new NBTTagCompound();
        present.writeToNBT(this.serialisedEntity);
        // Seated mobs travel in the tag, so no copy stays behind. Players are simply let off.
        for (Entity passenger : present.getPassengers()) {
            if (!(passenger instanceof EntityPlayer)) {
                // Gone at once, or the world still holds the UUID when the carriage returns.
                present.world.removeEntityDangerously(passenger);
            }
        }
        present.setDead();
        this.entity = null;
    }

    /** Puts the entity where the carriage's two ends say it should be, and turns it to match. */
    public void alignEntity(CarriageContraptionEntity entity) {
        if (this.positionAnchor == null || this.leadingAnchor == null
            || this.trailingAnchor == null) {
            return;
        }

        double diffX = this.leadingAnchor.x - this.trailingAnchor.x;
        double diffY = this.leadingAnchor.y - this.trailingAnchor.y;
        double diffZ = this.leadingAnchor.z - this.trailingAnchor.z;

        entity.prevYaw = entity.yaw;
        entity.prevPitch = entity.pitch;

        entity.setPosition(this.positionAnchor.x, this.positionAnchor.y, this.positionAnchor.z);
        entity.yaw = (float) (MathHelper.atan2(diffZ, diffX) * 180 / Math.PI) + 180;
        entity.pitch = (float) (Math.atan2(diffY, Math.sqrt(diffX * diffX + diffZ * diffZ))
            * 180 / Math.PI) * -1;

        if (!entity.firstPositionUpdate) {
            return;
        }
        entity.prevPosX = entity.posX;
        entity.prevPosY = entity.posY;
        entity.prevPosZ = entity.posZ;
        entity.prevYaw = entity.yaw;
        entity.prevPitch = entity.pitch;
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("FirstBogey", this.leadingBogey.write());
        if (this.trailingBogey != null) {
            tag.setTag("SecondBogey", this.trailingBogey.write());
        }
        tag.setInteger("Spacing", this.bogeySpacing);
        tag.setBoolean("Stalled", this.stalled);
        tag.setInteger("Conductors", this.presentConductors);
        tag.setInteger("Dimension", this.dimension);

        CarriageContraptionEntity present = this.entity;
        if (present != null) {
            this.serialisedEntity = new NBTTagCompound();
            present.writeToNBT(this.serialisedEntity);
        }
        tag.setTag("Entity", this.serialisedEntity.copy());

        if (this.positionAnchor != null) {
            tag.setTag("PositionAnchor", writeVec(this.positionAnchor));
        }
        if (this.leadingAnchor != null && this.trailingAnchor != null) {
            tag.setTag("LeadingAnchor", writeVec(this.leadingAnchor));
            tag.setTag("TrailingAnchor", writeVec(this.trailingAnchor));
        }
        return tag;
    }

    private static NBTTagCompound writeVec(Vec3d vec) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setDouble("X", vec.x);
        tag.setDouble("Y", vec.y);
        tag.setDouble("Z", vec.z);
        return tag;
    }

    private static Vec3d readVec(NBTTagCompound tag) {
        return new Vec3d(tag.getDouble("X"), tag.getDouble("Y"), tag.getDouble("Z"));
    }

    public static @Nullable Carriage read(NBTTagCompound tag, @Nullable TrackGraph graph) {
        CarriageBogey first = CarriageBogey.read(tag.getCompoundTag("FirstBogey"), graph);
        if (first == null) {
            return null;
        }
        CarriageBogey second = tag.hasKey("SecondBogey")
            ? CarriageBogey.read(tag.getCompoundTag("SecondBogey"), graph) : null;

        Carriage carriage = new Carriage(first, second, tag.getInteger("Spacing"));
        carriage.stalled = tag.getBoolean("Stalled");
        carriage.presentConductors = tag.getInteger("Conductors");
        carriage.dimension = tag.getInteger("Dimension");
        carriage.serialisedEntity = tag.getCompoundTag("Entity").copy();
        if (tag.hasKey("PositionAnchor")) {
            carriage.positionAnchor = readVec(tag.getCompoundTag("PositionAnchor"));
        }
        if (tag.hasKey("LeadingAnchor")) {
            carriage.leadingAnchor = readVec(tag.getCompoundTag("LeadingAnchor"));
            carriage.trailingAnchor = readVec(tag.getCompoundTag("TrailingAnchor"));
        }
        return carriage;
    }
}
