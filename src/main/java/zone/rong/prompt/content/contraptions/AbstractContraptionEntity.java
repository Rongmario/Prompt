/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions;

import net.minecraft.entity.passive.EntityTameable;
import zone.rong.prompt.content.contraptions.actors.seat.SeatBlock;
import zone.rong.prompt.content.contraptions.actors.seat.SeatEntity;
import zone.rong.prompt.content.contraptions.sync.ContraptionSeatMappingPacket;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.contraptions.actors.psi.PortableStorageInterfaceMovement;
import java.io.IOException;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;

import javax.annotation.Nullable;

import com.google.common.base.Optional;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufInputStream;

import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTSizeTracker;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData;
import zone.rong.collision.Matrix3d;
import zone.rong.prompt.content.contraptions.storage.MountedStorageInventory;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.api.behaviour.MovementBehaviour;
import zone.rong.prompt.api.behaviour.MovingInteractionBehaviour;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.content.contraptions.glue.SuperGlueEntity;
import zone.rong.prompt.content.contraptions.mounted.MountedContraption;
import zone.rong.prompt.content.contraptions.sync.ContraptionBlockChangedPacket;
import zone.rong.prompt.content.contraptions.sync.ContraptionDisassemblyPacket;
import zone.rong.prompt.content.contraptions.sync.ContraptionStallPacket;
import zone.rong.prompt.foundation.utility.AngleHelper;
import zone.rong.prompt.foundation.utility.BlockFace;
import zone.rong.prompt.foundation.utility.VecHelper;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * The entity side of a moving structure: a position, a rotation, and the {@link Contraption} whose
 * blocks are drawn around it.
 *
 * <p>Subclasses say how the structure moves. This class owns what every mover shares, which is the
 * mapping between a block's position inside the structure and where it actually is in the world,
 * and the round trip that gets the whole structure to a client.
 *
 * <p>The structure's own blocks are sent once, at spawn, through
 * {@link IEntityAdditionalSpawnData}. Create sends them in its own packet and sends later block
 * changes too; nothing here changes a block mid-flight yet, so one payload at spawn is enough.
 */
public abstract class AbstractContraptionEntity extends Entity
    implements IEntityAdditionalSpawnData {

    private static final DataParameter<Boolean> STALLED =
        EntityDataManager.createKey(AbstractContraptionEntity.class, DataSerializers.BOOLEAN);

    /**
     * Where the rider at the controls sits, in the structure's own coordinates. Both sides place
     * passengers themselves, so the seat has to be watched rather than kept on the server.
     */
    private static final DataParameter<Optional<BlockPos>> CONTROLS_SEAT = EntityDataManager
        .createKey(AbstractContraptionEntity.class, DataSerializers.OPTIONAL_BLOCK_POS);

    /** The size of one custom payload packet, less some room for the rest of the spawn packet. */
    private static final int SPAWN_DATA_LIMIT = 1_048_576 - 20_000;

    protected @Nullable Contraption contraption;

    /** Set once the entity has a contraption and has been placed, which is what rendering waits for. */
    protected boolean initialized;

    /** True on the tick the entity appeared, when there is no previous position to interpolate from. */
    protected boolean prevPosInvalid = true;

    /** Set while disassembling, so removing the entity does not also stop the actors twice. */
    protected boolean skipActorStop;

    /**
     * Who is standing on the structure, and for how many ticks they have not been seen colliding.
     * Dropped after three, so an entity that steps off is not carried along by disassembly.
     */
    public final Map<Entity, Integer> collidingEntities = new IdentityHashMap<>();

    /** Riders who got up, placed once vanilla has finished dismounting them. */
    private final Map<Entity, Vec3d> dismounted = new IdentityHashMap<>();

    protected AbstractContraptionEntity(World world) {
        super(world);
        this.setSize(1.0F, 1.0F);
        this.noClip = true;
        this.isImmuneToFire = true;
    }

    protected abstract void tickContraption();

    /** Turns a vector in the structure's own coordinates by however far the structure has turned. */
    public abstract Vec3d applyRotation(Vec3d localPos, float partialTicks);

    public abstract Vec3d reverseRotation(Vec3d globalPos, float partialTicks);

    public abstract ContraptionRotationState getRotationState();

    /** The transform disassembly puts the blocks back through. */
    protected abstract StructureTransform makeStructureTransform();

    /** Puts the structure exactly where the server says it stopped. */
    protected abstract void handleStallInformation(double x, double y, double z, float angle);

    /** Where the structure visually stops when it is stalled, in degrees. */
    protected abstract float getStalledAngle();

    public void setContraption(@Nullable Contraption contraption) {
        this.contraption = contraption;
        if (contraption == null) {
            return;
        }
        contraption.onEntityCreated(this);
        if (this.contraption.bounds != null) {
            this.setEntityBoundingBox(this.contraption.bounds.offset(this.getAnchorVec()));
        }
    }

    public @Nullable Contraption getContraption() {
        return this.contraption;
    }

    /** Where the structure's own origin sits in the world. */
    public Vec3d getAnchorVec() {
        return this.getPositionVector();
    }

    public Vec3d getPrevAnchorVec() {
        return this.prevPosInvalid ? this.getPositionVector()
            : new Vec3d(this.prevPosX, this.prevPosY, this.prevPosZ);
    }

    /**
     * An extra yaw a rider is turned by on top of the structure's own, which a bearing uses to keep
     * a mounted contraption's passenger facing the same way.
     */
    public float getYawOffset() {
        return 0.0F;
    }

    public Vec3d toGlobalVector(Vec3d localVec, float partialTicks) {
        return this.toGlobalVector(localVec, partialTicks, false);
    }

    /**
     * @param prevAnchor interpolate from last tick's anchor rather than this tick's, which is what
     *                   a renderer wants and a collision check does not
     */
    public Vec3d toGlobalVector(Vec3d localVec, float partialTicks, boolean prevAnchor) {
        Vec3d anchor = prevAnchor ? this.getPrevAnchorVec() : this.getAnchorVec();
        // Rotation is about the anchor block's centre, not its corner.
        Vec3d offset = VecHelper.CENTER_OF_ORIGIN;
        return this.applyRotation(localVec.subtract(offset), partialTicks).add(offset).add(anchor);
    }

    public Vec3d toLocalVector(Vec3d globalVec, float partialTicks) {
        return this.toLocalVector(globalVec, partialTicks, false);
    }

    public Vec3d toLocalVector(Vec3d globalVec, float partialTicks, boolean prevAnchor) {
        Vec3d anchor = prevAnchor ? this.getPrevAnchorVec() : this.getAnchorVec();
        Vec3d offset = VecHelper.CENTER_OF_ORIGIN;
        return this.reverseRotation(globalVec.subtract(anchor).subtract(offset), partialTicks)
            .add(offset);
    }

    @Override
    protected void entityInit() {
        this.dataManager.register(STALLED, false);
        this.dataManager.register(CONTROLS_SEAT, Optional.absent());
    }

    public @Nullable BlockPos getControlsSeat() {
        return this.dataManager.get(CONTROLS_SEAT).orNull();
    }

    public void setControlsSeat(@Nullable BlockPos localPos) {
        this.dataManager.set(CONTROLS_SEAT, Optional.fromNullable(localPos));
    }

    /** Any number of stabilized sub-structures fit, and one other rider at the controls. */
    @Override
    public boolean canFitPassenger(Entity passenger) {
        return passenger instanceof OrientedContraptionEntity
            || this.getPassengers().stream().allMatch(OrientedContraptionEntity.class::isInstance);
    }

    public void addSittingPassenger(Entity passenger, int seatIndex) {
        Entity occupant = this.getSeated(seatIndex);
        if (occupant != null) {
            if (occupant instanceof EntityPlayer || !(passenger instanceof EntityPlayer)) {
                return;
            }
            occupant.dismountRidingEntity();
        }
        passenger.startRiding(this, true);
        if (passenger instanceof EntityTameable tameable) {
            tameable.setSitting(true);
        }
        this.contraption.getSeatMapping().put(passenger.getUniqueID(), seatIndex);
        this.syncSeats();
    }

    public @Nullable Entity getSeated(int seatIndex) {
        for (Entity passenger : this.getPassengers()) {
            Integer seat = this.contraption.getSeatMapping().get(passenger.getUniqueID());
            if (seat != null && seat == seatIndex) {
                return passenger;
            }
        }
        return null;
    }

    /** Gets a rider up and puts them at the given spot. */
    public void ejectPassenger(Entity passenger, Vec3d to) {
        passenger.dismountRidingEntity();
        this.dismounted.put(passenger, to);
    }

    private void syncSeats() {
        PromptNetwork.sendToClientsTracking(this,
            new ContraptionSeatMappingPacket(this.getEntityId(), this.contraption.getSeatMapping()));
    }

    private void placeDismounted() {
        this.dismounted.forEach((entity, position) -> {
            if (!entity.isDead && !entity.isRiding()) {
                entity.setPositionAndUpdate(position.x, position.y, position.z);
            }
        });
        this.dismounted.clear();
    }

    @Override
    public void removePassenger(Entity passenger) {
        BlockPos seat = this.getControlsSeat();
        if (!this.world.isRemote && this.contraption != null
            && this.contraption.getSeatOf(passenger.getUniqueID()) != null) {
            this.dismounted.put(passenger, this.getPassengerPosition(passenger, 1.0F));
            this.contraption.getSeatMapping().remove(passenger.getUniqueID());
            this.syncSeats();
            if (passenger instanceof EntityTameable tameable) {
                tameable.setSitting(false);
            }
        }
        super.removePassenger(passenger);
        if (seat != null && !(passenger instanceof AbstractContraptionEntity)) {
            this.setControlsSeat(null);
        }
    }

    @Override
    public void onUpdate() {
        this.placeDismounted();
        if (this.contraption == null) {
            this.setDead();
            return;
        }

        for (Iterator<Map.Entry<Entity, Integer>> iterator =
                this.collidingEntities.entrySet().iterator(); iterator.hasNext();) {
            Map.Entry<Entity, Integer> entry = iterator.next();
            if (entry.getValue() > 3) {
                iterator.remove();
            } else {
                entry.setValue(entry.getValue() + 1);
            }
        }

        this.prevPosInvalid = false;
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;

        if (!this.initialized) {
            this.initialized = true;
            this.contraptionInitialize();
        }

        this.tickContraption();
        if (!this.world.isRemote && this.contraption != null) {
            this.contraption.getStorage().tick(this);
        }
        super.onUpdate();
    }

    /** Run once, on the first tick the entity has both a world and a contraption. */
    protected void contraptionInitialize() {
        if (this.contraption != null) {
            this.contraption.onEntityInitialize(this.world, this);
        }
    }

    /**
     * A stabilized sub-structure sits where its bearing is, not where the parent's origin is, so
     * the parent places it rather than letting vanilla centre it.
     */
    @Override
    public void updatePassenger(Entity passenger) {
        Vec3d position = this.getPassengerPosition(passenger, 1.0F);
        if (position != null) {
            passenger.setPosition(position.x, position.y, position.z);
        }
    }

    public @Nullable Vec3d getPassengerPosition(Entity passenger, float partialTicks) {
        if (this.contraption == null) {
            return null;
        }
        if (!(passenger instanceof OrientedContraptionEntity)) {
            BlockPos taken = this.contraption.getSeatOf(passenger.getUniqueID());
            if (taken != null) {
                // The rider stays upright however the structure is tilted.
                Vec3d centre = this.toGlobalVector(VecHelper.getCenterOf(taken), partialTicks);
                return centre.add(0, SeatEntity.riderHeight(passenger) - 0.5, 0);
            }
            BlockPos seat = this.getControlsSeat();
            return seat == null ? null
                : this.toGlobalVector(VecHelper.getCenterOf(seat), partialTicks)
                    .subtract(0.0D, 0.15D, 0.0D);
        }
        BlockPos localPos = this.contraption.getBearingPosOf(passenger.getUniqueID());
        if (localPos == null) {
            return null;
        }
        return this.toGlobalVector(VecHelper.getCenterOf(localPos), partialTicks)
            .add(VecHelper.CENTER_OF_ORIGIN).subtract(0.5D, 1.0D, 0.5D);
    }

    /**
     * Ticks the blocks inside the structure that do something as it moves: drills, saws, deployers.
     *
     * <p>An actor that stalls stops the whole structure, so the mover has to see the flag the same
     * tick it is set. The server decides and the data watcher carries the answer to the client,
     * which is why the client only reads it back.
     */
    protected void tickActors() {
        if (this.contraption == null) {
            return;
        }
        boolean stalledPreviously = this.contraption.stalled;
        if (!this.world.isRemote) {
            this.contraption.stalled = false;
        }

        // An actor that kills the entity must not also have its stop logic run by setDead, since
        // the loop below already bails out and runs it once.
        this.skipActorStop = true;

        for (Contraption.Actor actor : this.contraption.getActors()) {
            MovementContext context = actor.context;
            MovementBehaviour behaviour = MovementBehaviour.get(actor.info.state());
            if (context == null || behaviour == null) {
                continue;
            }

            Vec3d oldMotion = context.motion;
            Vec3d actorPosition = this.toGlobalVector(VecHelper.getCenterOf(actor.info.pos())
                .add(behaviour.getActiveAreaOffset(context)), 1.0F);
            BlockPos gridPosition = new BlockPos(actorPosition);
            boolean newPosVisited =
                !context.stall && this.shouldActorTrigger(context, behaviour, actorPosition, gridPosition);

            context.rotation = vec -> this.applyRotation(vec, 1.0F);
            context.position = actorPosition;

            if (!behaviour.isActive(context) && !behaviour.mustTickWhileDisabled()) {
                continue;
            }
            if (newPosVisited) {
                behaviour.visitNewPosition(context, gridPosition);
                if (this.isDead) {
                    break;
                }
                context.firstMovement = false;
            }
            if (!oldMotion.equals(context.motion)) {
                behaviour.onSpeedChanged(context, oldMotion, context.motion);
                if (this.isDead) {
                    break;
                }
            }
            behaviour.tick(context);
            if (this.isDead) {
                break;
            }
            this.contraption.stalled |= context.stall;
        }

        if (this.isDead) {
            this.contraption.stop(this.world);
            return;
        }
        this.skipActorStop = false;

        for (Entity passenger : this.getPassengers()) {
            if (passenger instanceof OrientedContraptionEntity sub
                && this.contraption.getBearingPosOf(sub.getUniqueID()) != null
                && sub.contraption != null && sub.contraption.stalled) {
                this.contraption.stalled = true;
                break;
            }
        }

        if (this.world.isRemote) {
            this.contraption.stalled = this.isStalled();
            return;
        }
        if (!stalledPreviously && this.contraption.stalled) {
            this.onContraptionStalled();
        }
        this.setStalled(this.contraption.stalled);
    }

    /** Has every storage interface aboard look for its other half where it stands now. */
    public void refreshInterfaces() {
        if (this.contraption == null) {
            return;
        }
        for (Contraption.Actor actor : this.contraption.getActors()) {
            if (actor.context != null && actor.context.position != null
                && MovementBehaviour.get(actor.info.state()) instanceof PortableStorageInterfaceMovement movement) {
                movement.findInterface(actor.context, new BlockPos(actor.context.position));
            }
        }
    }

    /**
     * Whether the actor has reached somewhere new. Crossing a block boundary counts, and so does
     * the structure's very first movement, so an actor acts on the block it started over.
     */
    protected boolean shouldActorTrigger(MovementContext context, MovementBehaviour behaviour,
                                         Vec3d actorPosition, BlockPos gridPosition) {
        Vec3d previousPosition = context.position;
        if (previousPosition == null) {
            return false;
        }

        context.motion = actorPosition.subtract(previousPosition);
        context.relativeMotion = this.reverseRotation(context.motion, 1.0F);

        return !new BlockPos(previousPosition).equals(gridPosition)
            || context.relativeMotion.length() > 0 && context.firstMovement;
    }

    /**
     * A player has clicked a block inside the structure. The client calls this first, and the
     * server again when the click reaches it.
     */
    public boolean handlePlayerInteraction(EntityPlayer player, EnumHand hand, BlockPos localPos) {
        if (this.contraption == null) {
            return false;
        }
        int seat = this.contraption.getSeats().indexOf(localPos);
        if (seat != -1 && !AllItems.WRENCH.isIn(player.getHeldItem(hand))) {
            Entity occupant = this.getSeated(seat);
            if (player.isRiding() || occupant instanceof EntityPlayer) {
                return false;
            }
            if (!this.world.isRemote) {
                this.addSittingPassenger(SeatBlock.leashedBy(this.world, player), seat);
            }
            return true;
        }
        MovingInteractionBehaviour behaviour = this.contraption.getInteractors().get(localPos);
        return behaviour != null ? behaviour.handlePlayerInteraction(player, hand, localPos, this)
            : this.contraption.getStorage().handleInteraction(player, this, localPos);
    }

    /** Called on the server, this also tells every client tracking the entity. */
    public void setBlock(BlockPos localPos, StructureBlockInfo info) {
        if (this.contraption == null) {
            return;
        }
        this.contraption.setBlock(localPos, info);
        if (!this.world.isRemote) {
            PromptNetwork.sendToClientsTracking(this, new ContraptionBlockChangedPacket(
                this.getEntityId(), localPos, info.state()));
        }
    }

    /** Applied to the structure's own blocks, which is all a block change amounts to here. */
    public void applyBlockChange(BlockPos localPos, IBlockState state) {
        if (this.contraption == null) {
            return;
        }
        StructureBlockInfo info = this.contraption.getBlocks().get(localPos);
        if (info != null) {
            this.contraption.setBlock(localPos, new StructureBlockInfo(info.pos(), state, info.nbt()));
        }
    }

    public void applyStallInformation(double x, double y, double z, float angle) {
        this.handleStallInformation(x, y, z, angle);
    }

    public void applyDisassembly(StructureTransform transform) {
        this.moveCollidedEntitiesOnDisassembly(transform);
    }

    /**
     * The structure has stopped against something it cannot move. The data watcher carries the flag
     * itself, but not where the structure came to rest, and a client interpolating it forward keeps
     * drifting into whatever stopped it until it is told.
     */
    protected void onContraptionStalled() {
        if (!this.world.isRemote) {
            PromptNetwork.sendToClientsTracking(this, new ContraptionStallPacket(this.getEntityId(),
                this.posX, this.posY, this.posZ, this.getStalledAngle()));
        }
    }

    public boolean isStalled() {
        return this.dataManager.get(STALLED);
    }

    protected void setStalled(boolean stalled) {
        this.dataManager.set(STALLED, stalled);
    }

    /**
     * Puts the structure back into the world and removes the entity.
     */
    public void disassemble() {
        if (this.contraption == null || this.isDead) {
            return;
        }

        StructureTransform transform = this.makeStructureTransform();
        this.skipActorStop = true;
        MountedStorageInventory.closeAll(this);
        this.contraption.stop(this.world);
        this.contraption.addBlocksToWorld(this.world, transform);
        this.disassembleSubContraptions(transform);
        this.reseat(transform);
        this.removePassengers();
        this.placeDismounted();
        this.moveCollidedEntitiesOnDisassembly(transform);
        if (!this.world.isRemote) {
            PromptNetwork.sendToClientsTracking(this,
                new ContraptionDisassemblyPacket(this.getEntityId(), transform));
            AllSoundEvents.CONTRAPTION_DISASSEMBLE.playOnServer(this.world, this.getBlockPosition());
        }
        this.setDead();
    }

    /** Riders sit down again on the seats as they now stand in the world. */
    private void reseat(StructureTransform transform) {
        for (Entity passenger : new ArrayList<>(this.getPassengers())) {
            BlockPos seat = this.contraption.getSeatOf(passenger.getUniqueID());
            if (seat == null) {
                continue;
            }
            BlockPos landed = transform.apply(seat);
            if (this.world.getBlockState(landed).getBlock() instanceof SeatBlock
                && !SeatBlock.isOccupied(this.world, landed)) {
                SeatBlock.sitDown(this.world, landed, passenger);
            }
        }
    }

    /** A stabilized sub-structure lands where its own bearing ended up, and comes apart there. */
    private void disassembleSubContraptions(StructureTransform transform) {
        for (Entity passenger : new ArrayList<>(this.getPassengers())) {
            if (!(passenger instanceof AbstractContraptionEntity sub)
                || this.contraption == null) {
                continue;
            }
            BlockFace face = this.contraption.getStabilizedSubContraptions()
                .get(passenger.getUniqueID());
            if (face == null) {
                continue;
            }
            BlockPos at = transform.apply(face.connectedPos());
            sub.setPosition(at.getX(), at.getY(), at.getZ());
            sub.disassemble();
        }
    }

    /**
     * Anyone riding the structure is put where the blocks under them ended up, which on a bearing
     * is somewhere else entirely from where they were standing.
     */
    private void moveCollidedEntitiesOnDisassembly(StructureTransform transform) {
        for (Entity entity : this.collidingEntities.keySet()) {
            Vec3d local = this.toLocalVector(entity.getPositionVector(), 0);
            Vec3d moved = transform.apply(local);
            entity.setPositionAndUpdate(moved.x, moved.y + 1 / 16.0D, moved.z);
        }
    }

    public void registerColliding(Entity entity) {
        this.collidingEntities.put(entity, 0);
    }

    /**
     * Whether the structure's blocks push this entity at all. A projectile or a painting is left
     * alone, and so is anything already riding it. A structure on a cart ignores every cart, so
     * coupled ones never shove each other.
     */
    public boolean canCollideWith(Entity entity) {
        if (entity instanceof EntityPlayer player && player.isSpectator()) {
            return false;
        }
        if (entity.noClip || entity instanceof EntityHanging || entity instanceof IProjectile
            || entity instanceof SuperGlueEntity || entity instanceof AbstractContraptionEntity) {
            return false;
        }
        if (entity instanceof EntityMinecart) {
            return !(this.contraption instanceof MountedContraption);
        }
        if (entity.getRidingEntity() != null) {
            return false;
        }

        for (Entity riding = this.getRidingEntity(); riding != null;
             riding = riding.getRidingEntity()) {
            if (riding == entity) {
                return false;
            }
        }

        return entity.getPushReaction() == EnumPushReaction.NORMAL;
    }

    /** Only a structure that slides along a line can be stopped by the terrain in front of it. */
    public boolean supportsTerrainCollision() {
        return this.contraption instanceof TranslatingContraption;
    }

    /**
     * How fast the structure's surface is moving at that point, which is what carries a rider
     * along. A turning structure moves faster the further out the rider stands, so this is the
     * anchor's own motion plus however far that point swung.
     */
    public Vec3d getContactPointMotion(Vec3d globalContactPoint) {
        if (this.prevPosInvalid) {
            return Vec3d.ZERO;
        }
        Vec3d contactPoint =
            this.toGlobalVector(this.toLocalVector(globalContactPoint, 0, true), 1.0F, true);
        return contactPoint.subtract(globalContactPoint)
            .add(this.getAnchorVec().subtract(this.getPrevAnchorVec()));
    }

    public boolean isReadyForRender() {
        return this.initialized;
    }

    public boolean isPrevPosInvalid() {
        return this.prevPosInvalid;
    }

    @Override
    public void setDead() {
        if (!this.world.isRemote && !this.isDead && this.contraption != null && !this.skipActorStop) {
            this.contraption.stop(this.world);
        }
        super.setDead();
    }

    /**
     * Keeps the bounding box around the structure wherever the entity goes, so culling and entity
     * lookups see the whole thing rather than a one block cube.
     */
    @Override
    public void setPosition(double x, double y, double z) {
        if (this.contraption == null || this.contraption.bounds == null) {
            super.setPosition(x, y, z);
            return;
        }
        this.posX = x;
        this.posY = y;
        this.posZ = z;
        this.setEntityBoundingBox(this.contraption.bounds.offset(this.getAnchorVec()));
    }

    /**
     * The motion a rider inherits and a renderer interpolates from. A mover sets this itself, since
     * it already knows where the structure is going.
     */
    public void setContraptionMotion(Vec3d motion) {
        this.motionX = motion.x;
        this.motionY = motion.y;
        this.motionZ = motion.z;
    }

    public Vec3d getContraptionMotion() {
        return new Vec3d(this.motionX, this.motionY, this.motionZ);
    }

    public void move(double x, double y, double z) {
        this.setPosition(this.posX + x, this.posY + y, this.posZ + z);
    }

    /** A contraption is moved by its mover, never by anything pushing it. */
    @Override
    public void move(MoverType type, double x, double y, double z) {
        if (type == MoverType.SELF) {
            super.move(type, x, y, z);
        }
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean canBePushed() {
        return false;
    }

    @Override
    public boolean doesEntityNotTriggerPressurePlate() {
        return true;
    }

    @Override
    public boolean isInWater() {
        // Fluid pushing on a structure this size costs far more than it is worth, and nothing reads
        // the result.
        return false;
    }

    @Override
    protected void doWaterSplashEffect() {}

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        this.readAdditional(tag, false);
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        this.writeAdditional(tag, false);
    }

    protected void readAdditional(NBTTagCompound tag, boolean spawnPacket) {
        if (tag.isEmpty()) {
            return;
        }
        this.initialized = tag.getBoolean("Initialized");
        this.setContraption(Contraption.fromNBT(this.world, tag.getCompoundTag("Contraption"),
            spawnPacket));
        this.setStalled(tag.getBoolean("Stalled"));
    }

    protected void writeAdditional(NBTTagCompound tag, boolean spawnPacket) {
        if (this.contraption != null) {
            tag.setTag("Contraption", this.contraption.writeNBT(new NBTTagCompound(), spawnPacket));
        }
        tag.setBoolean("Stalled", this.isStalled());
        tag.setBoolean("Initialized", this.initialized);
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        NBTTagCompound tag = new NBTTagCompound();
        this.writeAdditional(tag, true);

        // A structure over the limit is sent as nothing, so the client drops the entity.
        PacketBuffer packet = new PacketBuffer(buffer);
        int start = packet.writerIndex();
        packet.writeCompoundTag(tag);
        if (packet.writerIndex() > SPAWN_DATA_LIMIT) {
            packet.writerIndex(start);
            packet.writeCompoundTag(null);
        }
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        int start = buffer.readerIndex();
        if (buffer.readByte() == 0) {
            return;
        }
        buffer.readerIndex(start);
        try {
            // PacketBuffer's own reader gives up at 2 MiB of tag, which a large structure can pass.
            this.readAdditional(CompressedStreamTools.read(new ByteBufInputStream(buffer),
                NBTSizeTracker.INFINITE), true);
        } catch (IOException e) {
            throw new IllegalStateException("Malformed contraption spawn data", e);
        }
    }

    /**
     * How far the structure has turned, as three angles plus a second yaw a rider is turned by.
     *
     * <p>Create builds a rotation matrix from these for collision. That lives in the collision API
     * and arrives with it, so this only carries the angles.
     */
    public static final class ContraptionRotationState {

        public static final ContraptionRotationState NONE = new ContraptionRotationState();

        public float xRotation;
        public float yRotation;
        public float zRotation;
        public float secondYRotation;

        private @Nullable Matrix3d matrix;

        /**
         * The rotation as a matrix, which is what takes a world vector into the structure's own
         * frame. Negated, because this turns the world rather than the structure.
         */
        public Matrix3d asMatrix() {
            if (this.matrix != null) {
                return this.matrix;
            }
            this.matrix = new Matrix3d().asIdentity();
            if (this.xRotation != 0) {
                this.matrix.multiply(new Matrix3d().asXRotation(AngleHelper.rad(-this.xRotation)));
            }
            if (this.yRotation != 0) {
                this.matrix.multiply(new Matrix3d().asYRotation(AngleHelper.rad(-this.yRotation)));
            }
            if (this.zRotation != 0) {
                this.matrix.multiply(new Matrix3d().asZRotation(AngleHelper.rad(-this.zRotation)));
            }
            return this.matrix;
        }

        public boolean hasVerticalRotation() {
            return this.xRotation != 0.0F || this.zRotation != 0.0F;
        }

        public float getYawOffset() {
            return this.secondYRotation;
        }
    }

    /** The structure's bounding box in world space, which culling and entity lookups read. */
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        if (this.contraption == null || this.contraption.bounds == null) {
            return super.getRenderBoundingBox();
        }
        return this.contraption.bounds.offset(this.getAnchorVec());
    }

    public static float yawFromVector(Vec3d vec) {
        return (float) ((3 * Math.PI / 2 + Math.atan2(vec.z, vec.x)) / Math.PI * 180);
    }

    public static float pitchFromVector(Vec3d vec) {
        return (float) (Math.acos(vec.y) / Math.PI * 180);
    }

    /** The anchor block, for a mover that needs to find the block it is attached to. */
    public BlockPos getBlockPosition() {
        return new BlockPos(this.posX, this.posY, this.posZ);
    }

}
