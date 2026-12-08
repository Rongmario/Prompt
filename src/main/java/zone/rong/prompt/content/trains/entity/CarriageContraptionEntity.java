/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.trains.entity;

import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import zone.rong.prompt.content.contraptions.OrientedContraptionEntity;

/**
 * One carriage, as it exists in the world. It is drawn and collided with like any other
 * structure, but nothing it does comes from the block it was built on: a train walks the track
 * graph and tells its carriages where to be.
 *
 * <p>Until the train exists, a carriage entity holds still. That is why {@link #tickContraption}
 * is empty rather than deferring to the oriented entity, which would try to follow a vehicle the
 * carriage does not have.
 */
public class CarriageContraptionEntity extends OrientedContraptionEntity {

    public @Nullable UUID trainId;
    public int carriageIndex;

    /** Set once the carriage has been placed by its train, so a half-built one is not drawn. */
    public boolean validForRender;

    public CarriageContraptionEntity(World world) {
        super(world);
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
        if (this.nonDamageTicks > 0) {
            this.nonDamageTicks--;
        }
        this.tickActors();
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
}
