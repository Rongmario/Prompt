/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.entity;

import net.minecraft.entity.Entity;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.content.contraptions.OrientedContraptionEntity;
import zone.rong.prompt.content.trains.GlobalRailwayManager;
import zone.rong.prompt.content.trains.schedule.ScheduleHandler;

/**
 * One carriage, as it exists in the world. It is drawn and collided with like any other
 * structure, but nothing it does comes from the block it was built on: a train walks the track
 * graph and tells its carriages where to be.
 *
 * <p>The train also decides whether the entity exists. One that no train on the railway owns takes
 * itself out of the world. The position never comes from {@link #tickContraption}, because the
 * oriented entity would try to follow a vehicle the carriage does not have.
 */
public class CarriageContraptionEntity extends OrientedContraptionEntity {

    /**
     * Create sends the carriage's wheel points and lets the client walk them itself. Prompt sends
     * the two angles the structure is drawn at, because the position already arrives with the
     * entity every tick.
     */
    private static final DataParameter<Float> CARRIAGE_YAW = EntityDataManager
        .createKey(CarriageContraptionEntity.class, DataSerializers.FLOAT);
    private static final DataParameter<Float> CARRIAGE_PITCH = EntityDataManager
        .createKey(CarriageContraptionEntity.class, DataSerializers.FLOAT);

    public @Nullable UUID trainId;
    public int carriageIndex;

    /** Set once the carriage has been placed by its train, so a half-built one is not drawn. */
    public boolean validForRender;

    /** True until the train has told the carriage where it is, so no angle is interpolated from. */
    public boolean firstPositionUpdate = true;

    private @Nullable Carriage carriage;

    public CarriageContraptionEntity(World world) {
        super(world);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(CARRIAGE_YAW, 0.0F);
        this.dataManager.register(CARRIAGE_PITCH, 0.0F);
    }

    public @Nullable Carriage getCarriage() {
        return this.carriage;
    }

    /** Called by the carriage that owns this entity, on both sides. */
    public void setCarriage(Carriage carriage) {
        this.carriage = carriage;
        this.trainId = carriage.train == null ? null : carriage.train.id;
        this.carriageIndex = carriage.train == null
            ? 0 : carriage.train.carriages.indexOf(carriage);
    }

    public static CarriageContraptionEntity create(World world, CarriageContraption contraption) {
        CarriageContraptionEntity entity = new CarriageContraptionEntity(world);
        entity.setContraption(contraption);
        EnumFacing assemblyDirection = contraption.getAssemblyDirection();
        entity.setInitialOrientation(assemblyDirection == null
            ? EnumFacing.SOUTH : assemblyDirection.rotateY());
        entity.startAtInitialYaw();
        return entity;
    }

    @Override
    protected void tickContraption() {
        if (!this.world.isRemote && (this.carriage == null
            || GlobalRailwayManager.get().getTrain(this.trainId) != this.carriage.train)) {
            this.setDead();
            return;
        }
        if (this.nonDamageTicks > 0) {
            this.nonDamageTicks--;
        }
        this.tickActors();

        if (!this.world.isRemote) {
            this.carriage.stalled = this.isStalled();
            this.dataManager.set(CARRIAGE_YAW, this.yaw);
            this.dataManager.set(CARRIAGE_PITCH, this.pitch);
            return;
        }

        this.prevYaw = this.yaw;
        this.prevPitch = this.pitch;
        this.yaw = this.dataManager.get(CARRIAGE_YAW);
        this.pitch = this.dataManager.get(CARRIAGE_PITCH);
        if (this.firstPositionUpdate) {
            this.prevYaw = this.yaw;
            this.prevPitch = this.pitch;
            this.firstPositionUpdate = false;
        }
        this.validForRender = true;
    }

    /** Whatever no block of the carriage has a use for is a click on its train. */
    @Override
    public boolean handlePlayerInteraction(EntityPlayer player, EnumHand hand, BlockPos localPos) {
        return super.handlePlayerInteraction(player, hand, localPos)
            || ScheduleHandler.interact(player, hand, this);
    }

    /** The railway data already holds every carriage, so a chunk must not keep a second copy. */
    @Override
    public boolean writeToNBTOptional(NBTTagCompound tag) {
        return false;
    }

    @Override
    protected void writeAdditional(NBTTagCompound tag, boolean spawnPacket) {
        super.writeAdditional(tag, spawnPacket);
        if (this.trainId != null) {
            tag.setUniqueId("TrainId", this.trainId);
        }
        tag.setInteger("CarriageIndex", this.carriageIndex);
    }

    @Override
    protected void readAdditional(NBTTagCompound tag, boolean spawnPacket) {
        super.readAdditional(tag, spawnPacket);
        this.trainId = tag.hasUniqueId("TrainId") ? tag.getUniqueId("TrainId") : null;
        this.carriageIndex = tag.getInteger("CarriageIndex");
    }

    /** The ways this carriage can be driven right now, by blaze burners and seated mobs. */
    public int checkConductors() {
        if (!(this.getContraption() instanceof CarriageContraption contraption)) {
            return 0;
        }
        int sides = contraption.getBlockConductors();
        for (Entity passenger : this.getPassengers()) {
            BlockPos seat = passenger instanceof EntityPlayer
                ? null : contraption.getSeatOf(passenger.getUniqueID());
            if (seat != null) {
                sides |= contraption.getConductorSides(seat);
            }
        }
        return sides;
    }
}
