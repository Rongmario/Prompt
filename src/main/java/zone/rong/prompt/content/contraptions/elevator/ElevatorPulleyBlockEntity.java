/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.elevator;

import zone.rong.prompt.foundation.advancement.AllAdvancements;
import zone.rong.prompt.infrastructure.network.PromptNetwork;
import java.util.List;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.content.contraptions.AssemblyException;
import zone.rong.prompt.content.contraptions.ControlledContraptionEntity;
import zone.rong.prompt.content.contraptions.MovementMode;
import zone.rong.prompt.content.contraptions.elevator.ElevatorColumn.ColumnCoords;
import zone.rong.prompt.content.contraptions.pulley.PulleyBlockEntity;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/**
 * The elevator pulley's own block entity. Where the rope pulley travels while it is driven, this
 * one travels towards a floor and then holds position.
 *
 * <p>Its speed is a chase rather than a rate. The distance to the target sets the direction, the
 * network's own speed caps it, and a square-root term brakes into the stop so the platform settles
 * rather than overshooting and bouncing.
 */
public class ElevatorPulleyBlockEntity extends PulleyBlockEntity {

    private static final float ARRIVAL_WINDOW = 0.5F;

    private float prevSpeed;
    private boolean arrived = true;
    private int clientOffsetTarget;
    private boolean initialOffsetReceived;

    /** The platform never goes back into the world until it is taken apart on purpose. */
    @Override
    protected MovementMode getMovementMode() {
        return MovementMode.MOVE_NEVER_PLACE;
    }

    @Override
    protected boolean shouldCreateRopes() {
        return false;
    }

    public void clicked() {
        if (this.getMirrorParent() != null
            && this.world.getTileEntity(this.getMirrorParent()) instanceof ElevatorPulleyBlockEntity parent) {
            parent.clicked();
        } else if (this.running) {
            this.disassemble();
        } else {
            this.assembleNextTick = true;
        }
    }

    private int getTargetOffset() {
        if (this.world.isRemote) {
            return this.clientOffsetTarget;
        }
        if (!(this.movedContraption != null
            && this.movedContraption.getContraption() instanceof ElevatorContraption elevator)) {
            return (int) this.offset;
        }
        Integer target = elevator.getCurrentTargetY(this.world);
        if (target == null) {
            return (int) this.offset;
        }
        return this.pos.getY() - target + elevator.getContactYOffset() - 1;
    }

    @Override
    public void attach(ControlledContraptionEntity contraption) {
        super.attach(contraption);
        if (this.offset >= 0) {
            this.resetContraptionToOffset();
        }
        if (!this.world.isRemote
            && contraption.getContraption() instanceof ElevatorContraption elevator
            && elevator.getGlobalColumn() != null) {
            ElevatorColumn.getOrCreate(this.world, elevator.getGlobalColumn()).setActive(true);
        }
    }

    @Override
    public void tick() {
        boolean wasArrived = this.arrived;
        super.tick();

        if (this.movedContraption == null
            || !(this.movedContraption.getContraption() instanceof ElevatorContraption elevator)) {
            return;
        }

        if (this.world.isRemote) {
            elevator.setClientYTarget(
                this.pos.getY() - this.clientOffsetTarget + elevator.getContactYOffset() - 1);
        }

        // The pulley is never held by a movement mode: it stops by arriving, not by being told to.
        this.waitingForSpeedChange = false;
        elevator.arrived = wasArrived;
        if (!this.arrived) {
            return;
        }

        int contactYOffset = elevator.getContactYOffset();
        double y = this.movedContraption.posY;
        int targetLevel = MathHelper.floor(0.5F + y) + contactYOffset;

        Integer currentTarget = this.world.isRemote ? null : elevator.getCurrentTargetY(this.world);
        if (currentTarget != null) {
            targetLevel = currentTarget;
        }
        if (this.world.isRemote) {
            targetLevel = this.pos.getY() - this.clientOffsetTarget + contactYOffset - 1;
        }

        if (!wasArrived && !this.world.isRemote) {
            this.triggerContact(elevator, targetLevel - contactYOffset);
            AllSoundEvents.CONTRAPTION_DISASSEMBLE.playOnServer(this.world, this.pos.down((int) this.offset),
                0.75F, 0.8F);
        }

        // Eased rather than snapped, because arrival happens half a block out.
        double diff = targetLevel - y - contactYOffset;
        if (Math.abs(diff) > 1.0D / 128) {
            diff *= 0.25D;
        }
        this.movedContraption.setPosition(this.movedContraption.posX,
            this.movedContraption.posY + diff, this.movedContraption.posZ);
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (!this.world.isRemote && this.movedContraption != null
            && this.movedContraption.getContraption() instanceof ElevatorContraption elevator) {
            List<ElevatorContraption.Floor> floors = elevator.updateFloors(this.world);
            if (floors != null) {
                PromptNetwork.sendToClientsTracking(this.movedContraption,
                    new ElevatorFloorListPacket(this.movedContraption.getEntityId(), floors));
            }
        }
        if (this.world.isRemote || !this.arrived || this.movedContraption == null
            || !this.movedContraption.isEntityAlive()
            || !(this.movedContraption.getContraption() instanceof ElevatorContraption elevator)
            || this.getTargetOffset() != (int) this.offset) {
            return;
        }
        this.triggerContact(elevator, MathHelper.floor(0.5F + this.movedContraption.posY));
    }

    private void triggerContact(ElevatorContraption elevator, int targetLevel) {
        ColumnCoords coords = elevator.getGlobalColumn();
        ElevatorColumn column = ElevatorColumn.get(this.world, coords);
        if (column == null) {
            return;
        }

        BlockPos contactPos = column.contactAt(targetLevel + elevator.getContactYOffset());
        if (!this.world.isBlockLoaded(contactPos)) {
            return;
        }
        if (this.world.getTileEntity(contactPos) instanceof ElevatorContactBlockEntity contact) {
            column.floorReached(contact.getShortName());
        }
        IBlockState contactState = this.world.getBlockState(contactPos);
        if (!(contactState.getBlock() instanceof ElevatorContactBlock contactBlock)
            || contactState.getValue(ElevatorContactBlock.POWERING)) {
            return;
        }
        elevator.triggerFloor(this.world, contactPos);
        contactBlock.scheduleActivation(this.world, contactPos);
    }

    @Override
    public float getMovementSpeed() {
        int currentTarget = this.getTargetOffset();
        if (!this.world.isRemote && currentTarget != this.clientOffsetTarget) {
            this.clientOffsetTarget = currentTarget;
            this.sendData();
        }

        float diff = currentTarget - this.offset;
        float rpmLimit = Math.abs(MathHelper.clamp(convertToLinear(this.getSpeed() * 2),
            -1.99F, 1.99F));
        float acceleration = rpmLimit * 0.01F + 0.0075F;
        float braking = (float) Math.sqrt(2 * Math.abs(diff) * acceleration);

        float speed = MathHelper.clamp(diff, -rpmLimit, rpmLimit);
        speed = MathHelper.clamp(speed, this.prevSpeed - acceleration,
            this.prevSpeed + acceleration);
        speed = MathHelper.clamp(speed, -braking, braking);

        this.arrived = Math.abs(diff) < ARRIVAL_WINDOW;
        if (speed > 1 / 1024.0F && !this.world.isRemote) {
            this.markDirty();
        }
        return this.prevSpeed = speed;
    }

    /** Arrived, the platform holds where it is rather than reporting a collision. */
    @Override
    protected boolean moveContraption() {
        if (this.arrived) {
            return false;
        }
        super.moveContraption();
        return false;
    }

    @Override
    protected void assemble() throws AssemblyException {
        if (!(this.getBlockState().getBlock() instanceof ElevatorPulleyBlock)
            || this.getSpeed() == 0) {
            return;
        }

        int length = this.measureCableLength();
        this.offset = length;
        this.forceMove = true;

        if (this.world.isRemote) {
            this.finishAssembly();
            return;
        }

        this.needsContraption = false;
        BlockPos anchor = this.pos.down(length + 1);
        ElevatorContraption contraption = new ElevatorContraption(length);

        this.offset = 0;
        boolean assembled = contraption.assemble(this.world, anchor);
        if (!assembled && this.getSpeed() > 0) {
            return;
        }
        if (contraption.getBlocks().isEmpty()) {
            this.finishAssembly();
            return;
        }

        this.offset = length;
        contraption.removeBlocksFromWorld(this.world, BlockPos.ORIGIN);
        this.movedContraption = ControlledContraptionEntity.create(this.world, this, contraption);
        this.movedContraption.setPosition(anchor.getX(), anchor.getY(), anchor.getZ());
        int maxContactY = this.pos.getY() + contraption.getContactYOffset() - 1;
        contraption.setContactRange(maxContactY, maxContactY - KineticsConfig.MAX_ROPE_LENGTH);
        this.world.spawnEntity(this.movedContraption);
        this.mirrorOtherPulleys(contraption, anchor);
        this.needsContraption = true;
        AllSoundEvents.CONTRAPTION_ASSEMBLE.playOnServer(this.world, this.pos);
        if (contraption.containsBlockBreakers()) {
            this.award(AllAdvancements.CONTRAPTION_ACTORS);
        }

        ColumnCoords coords = contraption.getGlobalColumn();
        if (coords == null) {
            this.finishAssembly();
            return;
        }
        ElevatorColumn column = ElevatorColumn.getOrCreate(this.world, coords);
        int target = maxContactY - length;
        column.target(target);
        column.gatherAll();
        column.setActive(true);
        column.markDirty();
        contraption.triggerFloor(this.world, column.contactAt(target));

        this.clientOffsetTarget = column.getTargetedYLevel();
        this.arrived = true;
        this.finishAssembly();
    }

    private void finishAssembly() {
        this.clientOffsetDiff = 0;
        this.running = true;
        this.sendData();
    }

    /** How far down the shaft is clear, which is where the platform is picked up from. */
    private int measureCableLength() {
        int length = 1;
        while (length <= KineticsConfig.MAX_ROPE_LENGTH) {
            BlockPos cablePos = this.pos.down(length);
            IBlockState state = this.world.getBlockState(cablePos);
            if (state.getCollisionBoundingBox(this.world, cablePos) != null) {
                break;
            }
            length++;
        }
        return length - 1;
    }

    @Override
    public void disassemble() {
        if (this.movedContraption != null
            && this.movedContraption.getContraption() instanceof ElevatorContraption elevator) {
            ElevatorColumn column = ElevatorColumn.get(this.world, elevator.getGlobalColumn());
            if (column != null) {
                column.setActive(false);
            }
        }
        super.disassemble();
        this.offset = -1;
        this.sendData();
    }

    @Override
    public void onSpeedChanged(float previousSpeed) {
        this.markDirty();
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        NBTTagCompound written = super.write(tag, clientPacket);
        if (clientPacket) {
            written.setInteger("ClientTarget", this.clientOffsetTarget);
        }
        return written;
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        if (!clientPacket) {
            return;
        }

        this.clientOffsetTarget = tag.getInteger("ClientTarget");
        if (this.initialOffsetReceived) {
            return;
        }
        // The first packet is where the platform actually is, not a step to interpolate towards.
        this.offset = tag.getFloat("Offset");
        this.initialOffsetReceived = true;
        this.resetContraptionToOffset();
    }

    /** An elevator never places its cabin, so it has no mode to pick. */
    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        behaviours.remove(this.movementMode);
    }
}
