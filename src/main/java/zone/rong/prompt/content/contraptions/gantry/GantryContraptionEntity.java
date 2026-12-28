/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.gantry;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.contraptions.ContraptionCollider;
import zone.rong.prompt.content.contraptions.StructureTransform;
import zone.rong.prompt.content.contraptions.sync.GantryContraptionUpdatePacket;
import zone.rong.prompt.content.kinetics.gantry.GantryShaftBlock;
import zone.rong.prompt.content.kinetics.gantry.GantryShaftBlockEntity;
import zone.rong.prompt.foundation.utility.ServerSpeedProvider;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * A structure riding a gantry shaft. It never turns, so all it has is a position along one axis and
 * the speed its shaft dictates.
 *
 * <p>The shaft is re-read every tick rather than remembered. A shaft that was broken, powered or
 * reversed stops being a valid rail, and the structure comes apart where it stands.
 */
public class GantryContraptionEntity extends AbstractContraptionEntity {

    /** Negative means no limit, which is every assembly that came from nothing sequenced. */
    public double sequencedOffsetLimit = -1;

    private @Nullable EnumFacing movementAxis;
    private double clientOffsetDiff;
    private double axisMotion;

    public GantryContraptionEntity(World world) {
        super(world);
    }

    public static GantryContraptionEntity create(World world, Contraption contraption,
                                                 EnumFacing movementAxis) {
        GantryContraptionEntity entity = new GantryContraptionEntity(world);
        entity.setContraption(contraption);
        entity.movementAxis = movementAxis;
        return entity;
    }

    public void limitMovement(double maxOffset) {
        this.sequencedOffsetLimit = maxOffset;
    }

    @Override
    protected void tickContraption() {
        if (!(this.contraption instanceof GantryContraption)) {
            return;
        }

        double prevAxisMotion = this.axisMotion;
        if (this.world.isRemote) {
            this.clientOffsetDiff *= 0.75D;
            this.updateClientMotion();
        }

        this.checkPinionShaft();
        this.tickActors();
        Vec3d movement = this.getContraptionMotion();

        if (ContraptionCollider.collideBlocks(this)) {
            if (!this.world.isRemote) {
                this.disassemble();
            }
            return;
        }

        // The first couple of ticks are skipped, because the structure is still being placed.
        if (!this.isStalled() && this.ticksExisted > 2) {
            if (this.sequencedOffsetLimit >= 0) {
                movement = clampComponentWise(movement, (float) this.sequencedOffsetLimit);
            }
            this.move(movement.x, movement.y, movement.z);
            if (this.sequencedOffsetLimit > 0) {
                this.sequencedOffsetLimit =
                    Math.max(0, this.sequencedOffsetLimit - movement.length());
            }
        }

        if (Math.signum(prevAxisMotion) != Math.signum(this.axisMotion) && prevAxisMotion != 0) {
            this.contraption.stop(this.world);
        }
        if (!this.world.isRemote && (prevAxisMotion != this.axisMotion
            || this.ticksExisted % 3 == 0)) {
            this.sendPacket();
        }
    }

    @Override
    public void disassemble() {
        this.sequencedOffsetLimit = -1;
        super.disassemble();
    }

    /**
     * Reads the speed off the shaft behind the carriage, and ends the travel where the shaft no
     * longer carries it: broken, powered, stopped, or run out at an end.
     */
    protected void checkPinionShaft() {
        EnumFacing facing = ((GantryContraption) this.contraption).getFacing();
        if (facing == null) {
            return;
        }

        Vec3d currentPosition = this.getAnchorVec().add(0.5D, 0.5D, 0.5D);
        BlockPos shaftPos = new BlockPos(currentPosition).offset(facing.getOpposite());

        if (!(this.world.getTileEntity(shaftPos) instanceof GantryShaftBlockEntity shaft)
            || !GantryShaftBlock.isGantryShaft(shaft.getBlockState())) {
            this.stopAndDisassemble();
            return;
        }

        float pinionMovementSpeed = shaft.getPinionMovementSpeed();
        if (shaft.getBlockState().getValue(GantryShaftBlock.POWERED) || pinionMovementSpeed == 0) {
            this.stopAndDisassemble();
            return;
        }

        EnumFacing direction = shaft.getBlockState().getValue(GantryShaftBlock.FACING);
        if (this.sequencedOffsetLimit >= 0) {
            pinionMovementSpeed = MathHelper.clamp(pinionMovementSpeed,
                (float) -this.sequencedOffsetLimit, (float) this.sequencedOffsetLimit);
        }
        Vec3d movement = new Vec3d(direction.getDirectionVec()).scale(pinionMovementSpeed);

        // Crossing into the next block of the run checks whether that block still carries a
        // carriage going this way, which is what stops the structure at the end of the shaft.
        Vec3d nextPosition = currentPosition.add(movement);
        double currentCoord = component(currentPosition, direction.getAxis());
        double nextCoord = component(nextPosition, direction.getAxis());
        boolean crossing = MathHelper.floor(currentCoord) + 0.5D < nextCoord
            != pinionMovementSpeed * direction.getAxisDirection().getOffset() < 0;
        if (crossing && !shaft.canAssembleOn()) {
            this.stopAndDisassemble();
            return;
        }

        if (this.world.isRemote) {
            return;
        }
        this.axisMotion = pinionMovementSpeed;
        this.setContraptionMotion(movement);
    }

    private void stopAndDisassemble() {
        this.setContraptionMotion(Vec3d.ZERO);
        if (!this.world.isRemote) {
            this.disassemble();
        }
    }

    public void updateClientMotion() {
        if (this.movementAxis == null) {
            return;
        }
        float modifier = this.movementAxis.getAxisDirection().getOffset();
        Vec3d motion = new Vec3d(this.movementAxis.getDirectionVec())
            .scale((this.axisMotion + this.clientOffsetDiff * modifier / 2.0D) * ServerSpeedProvider.get());
        if (this.sequencedOffsetLimit >= 0) {
            motion = clampComponentWise(motion, (float) this.sequencedOffsetLimit);
        }
        this.setContraptionMotion(motion);
    }

    public double getAxisCoord() {
        return this.movementAxis == null ? 0
            : component(this.getAnchorVec(), this.movementAxis.getAxis());
    }

    public void sendPacket() {
        PromptNetwork.sendToClientsTracking(this, new GantryContraptionUpdatePacket(this.getEntityId(),
            this.getAxisCoord(), this.axisMotion, this.sequencedOffsetLimit));
    }

    /** The server owns the coordinate, so the client closes whatever gap it is told about. */
    public void handleUpdate(double coord, double motion, double sequenceLimit) {
        this.axisMotion = motion;
        this.clientOffsetDiff = coord - this.getAxisCoord();
        this.sequencedOffsetLimit = sequenceLimit;
    }

    @Override
    public Vec3d applyRotation(Vec3d localPos, float partialTicks) {
        return localPos;
    }

    @Override
    public Vec3d reverseRotation(Vec3d globalPos, float partialTicks) {
        return globalPos;
    }

    @Override
    public ContraptionRotationState getRotationState() {
        return ContraptionRotationState.NONE;
    }

    @Override
    protected StructureTransform makeStructureTransform() {
        return new StructureTransform(new BlockPos(this.getAnchorVec().add(0.5D, 0.5D, 0.5D)),
            0.0F, 0.0F, 0.0F);
    }

    @Override
    protected float getStalledAngle() {
        return 0;
    }

    @Override
    protected void handleStallInformation(double x, double y, double z, float angle) {
        this.setPosition(x, y, z);
        this.clientOffsetDiff = 0;
    }

    @Override
    protected void writeAdditional(NBTTagCompound tag, boolean spawnPacket) {
        if (this.movementAxis != null) {
            tag.setInteger("GantryAxis", this.movementAxis.getIndex());
        }
        if (this.sequencedOffsetLimit >= 0) {
            tag.setDouble("SequencedOffsetLimit", this.sequencedOffsetLimit);
        }
        super.writeAdditional(tag, spawnPacket);
    }

    @Override
    protected void readAdditional(NBTTagCompound tag, boolean spawnPacket) {
        this.movementAxis = EnumFacing.byIndex(tag.getInteger("GantryAxis"));
        this.sequencedOffsetLimit = tag.hasKey("SequencedOffsetLimit")
            ? tag.getDouble("SequencedOffsetLimit") : -1;
        super.readAdditional(tag, spawnPacket);
    }

    /** Vanilla's own interpolation is ignored, because the shaft decides where the structure is. */
    @Override
    public void setPositionAndRotationDirect(double x, double y, double z, float yaw, float pitch,
                                             int steps, boolean teleport) {}

    private static double component(Vec3d vec, EnumFacing.Axis axis) {
        return switch (axis) {
            case X -> vec.x;
            case Y -> vec.y;
            case Z -> vec.z;
        };
    }

    private static Vec3d clampComponentWise(Vec3d vec, float maximum) {
        return new Vec3d(MathHelper.clamp(vec.x, -maximum, maximum),
            MathHelper.clamp(vec.y, -maximum, maximum),
            MathHelper.clamp(vec.z, -maximum, maximum));
    }
}
