/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.bearing;

import zone.rong.prompt.foundation.utility.ServerSpeedProvider;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour;
import zone.rong.prompt.content.contraptions.MoverValueBox;
import java.util.List;
import net.minecraft.util.text.ITextComponent;
import zone.rong.prompt.foundation.item.TooltipHelper;
import zone.rong.prompt.content.contraptions.IDisplayAssemblyExceptions;
import zone.rong.prompt.content.kinetics.transmission.sequencer.SequencerInstructions;
import net.minecraft.util.math.MathHelper;
import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.AssemblyException;
import zone.rong.prompt.content.contraptions.ControlledContraptionEntity;
import zone.rong.prompt.content.contraptions.RotationMode;
import zone.rong.prompt.content.kinetics.base.GeneratingKineticBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/**
 * The bearing's own half of the mover: an angle it advances every tick from the network's speed,
 * and the structure it hands that angle to.
 *
 * <p>The angle is the single source of truth and the entity is told it rather than integrating its
 * own. A client that falls behind closes the gap through {@link #clientAngleDiff} over the next few
 * ticks instead of snapping.
 */
public class MechanicalBearingBlockEntity extends GeneratingKineticBlockEntity
    implements IBearingBlockEntity, IDisplayAssemblyExceptions {

    /** How far off the start a structure may be and still count as returned, in degrees. */
    private static final float RETURN_TOLERANCE = 22.5F;

    public boolean assembleNextTick;

    protected @Nullable ControlledContraptionEntity movedContraption;
    protected float angle;

    /** Degrees a sequenced drive still allows, or negative when nothing limits it. */
    private double sequencedAngleLimit = -1;
    protected boolean running;
    protected float clientAngleDiff;
    protected ScrollOptionBehaviour<RotationMode> rotationMode;
    protected @Nullable AssemblyException lastException;

    public MechanicalBearingBlockEntity() {
        this.setLazyTickRate(3);
    }

    @Override
    public boolean isWoodenTop() {
        return false;
    }

    protected boolean isWindmill() {
        return false;
    }

    public boolean isRunning() {
        return this.running;
    }

    public @Nullable ControlledContraptionEntity getMovedContraption() {
        return this.movedContraption;
    }

    /** A powered bearing with something in front that never became a structure wants a hint. */
    @Override
    public boolean addToTooltip(List<ITextComponent> tooltip, boolean isPlayerSneaking) {
        if (super.addToTooltip(tooltip, isPlayerSneaking)) {
            return true;
        }
        if (isPlayerSneaking || this.running || !this.isWindmill() && this.getSpeed() == 0
            || !(this.getBlockState().getBlock() instanceof BearingBlock)) {
            return false;
        }
        BlockPos ahead = this.pos.offset(this.getBlockState().getValue(BearingBlock.FACING));
        if (this.world.getBlockState(ahead).getBlock().isReplaceable(this.world, ahead)) {
            return false;
        }
        TooltipHelper.addHint(tooltip, "hint.empty_bearing");
        return true;
    }

    @Override
    public @Nullable AssemblyException getLastAssemblyException() {
        return this.lastException;
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        this.registerAwardables(behaviours, AllAdvancements.CONTRAPTION_ACTORS);
        behaviours.add(this.rotationMode = new ScrollOptionBehaviour<>(RotationMode.class,
            "prompt.contraptions.movement_mode", this,
            MoverValueBox.behind(BearingBlock.FACING, (state, side) -> true)));
    }

    @Override
    public void setAngle(float forcedAngle) {
        this.angle = forcedAngle;
    }

    @Override
    public float getInterpolatedAngle(float partialTicks) {
        if (this.movedContraption == null || this.movedContraption.isStalled() || !this.running) {
            partialTicks = 0;
        }
        float speed = this.getAngularSpeed();
        if (this.sequencedAngleLimit >= 0) {
            float limit = (float) this.sequencedAngleLimit;
            speed = MathHelper.clamp(speed, -limit, limit);
        }
        return this.angle + speed * partialTicks;
    }

    public float getAngularSpeed() {
        if (this.getSpeed() == 0) {
            return 0;
        }
        float speed = convertToAngular(this.isWindmill() ? this.getGeneratedSpeed()
            : this.getSpeed());
        return this.world.isRemote ? speed * ServerSpeedProvider.get() + this.clientAngleDiff / 3.0F : speed;
    }

    @Override
    public BlockPos getBlockPosition() {
        return this.pos;
    }

    public void assemble() {
        if (!(this.getBlockState().getBlock() instanceof BearingBlock)) {
            return;
        }

        EnumFacing direction = this.getBlockState().getValue(BearingBlock.FACING);
        BearingContraption contraption = new BearingContraption(this.isWindmill(), direction);
        try {
            if (!contraption.assemble(this.world, this.pos)) {
                return;
            }
            this.lastException = null;
        } catch (AssemblyException e) {
            this.lastException = e;
            this.sendData();
            return;
        }

        contraption.removeBlocksFromWorld(this.world, BlockPos.ORIGIN);
        this.movedContraption = ControlledContraptionEntity.create(this.world, this, contraption);
        BlockPos anchor = this.pos.offset(direction);
        this.movedContraption.setPosition(anchor.getX(), anchor.getY(), anchor.getZ());
        this.movedContraption.setRotationAxis(direction.getAxis());
        this.world.spawnEntity(this.movedContraption);
        AllSoundEvents.CONTRAPTION_ASSEMBLE.playOnServer(this.world, this.pos);

        if (this.isWindmill()) {
            this.award(AllAdvancements.WINDMILL);
        }
        if (contraption.getSailBlocks() >= 16 * 8) {
            this.award(AllAdvancements.WINDMILL_MAXED);
        }
        if (contraption.containsBlockBreakers()) {
            this.award(AllAdvancements.CONTRAPTION_ACTORS);
        }

        this.running = true;
        this.angle = 0;
        this.sendData();
        this.updateGeneratedRotation();
    }

    public void disassemble() {
        if (!this.running && this.movedContraption == null) {
            return;
        }
        this.angle = 0;
        if (this.isWindmill()) {
            this.applyRotation();
        }
        if (this.movedContraption != null) {
            this.movedContraption.disassemble();
            AllSoundEvents.CONTRAPTION_DISASSEMBLE.playOnServer(this.world, this.pos);
        }

        this.movedContraption = null;
        this.running = false;
        this.updateGeneratedRotation();
        this.assembleNextTick = false;
        this.sendData();
    }

    @Override
    public void tick() {
        super.tick();

        if (this.world.isRemote) {
            this.clientAngleDiff /= 2;
        }

        if (!this.world.isRemote && this.assembleNextTick) {
            this.assembleNextTick = false;
            if (this.runAssemblyTick()) {
                return;
            }
        }

        if (!this.running) {
            return;
        }

        if (this.movedContraption == null || !this.movedContraption.isStalled()) {
            float speed = this.getAngularSpeed();
            if (this.sequencedAngleLimit >= 0) {
                speed = (float) MathHelper.clamp(speed, -this.sequencedAngleLimit,
                    this.sequencedAngleLimit);
                this.sequencedAngleLimit = Math.max(0, this.sequencedAngleLimit - Math.abs(speed));
            }
            this.angle = (this.angle + speed) % 360;
        }
        this.applyRotation();
    }

    /** @return true when the bearing stopped and the rest of the tick has nothing to do */
    private boolean runAssemblyTick() {
        if (!this.running) {
            if (this.getSpeed() == 0 && !this.isWindmill()) {
                return true;
            }
            this.assemble();
            return false;
        }

        boolean canPlace = this.rotationMode.get() == RotationMode.ROTATE_PLACE
            || this.isNearInitialAngle()
            && this.rotationMode.get() == RotationMode.ROTATE_PLACE_RETURNED;
        boolean empty = this.movedContraption == null
            || this.movedContraption.getContraption() == null
            || this.movedContraption.getContraption().getBlocks().isEmpty();
        if (this.getSpeed() != 0 || !(canPlace || empty)) {
            return false;
        }

        if (this.movedContraption != null && this.movedContraption.getContraption() != null) {
            this.movedContraption.getContraption().stop(this.world);
        }
        this.disassemble();
        return true;
    }

    public boolean isNearInitialAngle() {
        return Math.abs(this.angle) < RETURN_TOLERANCE
            || Math.abs(this.angle) > 360 - RETURN_TOLERANCE;
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (this.movedContraption != null && !this.world.isRemote) {
            this.sendData();
        }
    }

    protected void applyRotation() {
        if (this.movedContraption == null) {
            return;
        }
        this.movedContraption.setAngle(this.angle);

        // The block is already gone when breaking it brings the structure down.
        IBlockState state = this.getBlockState();
        if (state.getBlock() instanceof BearingBlock) {
            this.movedContraption.setRotationAxis(state.getValue(BearingBlock.FACING).getAxis());
        }
    }

    @Override
    public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);
        this.assembleNextTick = true;
        this.sequencedAngleLimit = !this.isWindmill() && this.sequenceContext != null
            && this.sequenceContext.instruction() == SequencerInstructions.TURN_ANGLE
            ? this.sequenceContext.getEffectiveValue(this.getTheoreticalSpeed()) : -1;

        if (this.movedContraption == null || previousSpeed == 0
            || Math.signum(previousSpeed) == Math.signum(this.getSpeed())) {
            return;
        }
        // Reversing snaps to the nearest whole degree, so the structure is not left between
        // positions when it is eventually put back.
        if (!this.movedContraption.isStalled()) {
            this.angle = Math.round(this.angle);
            this.applyRotation();
        }
        if (this.movedContraption.getContraption() != null) {
            this.movedContraption.getContraption().stop(this.world);
        }
    }

    @Override
    public void remove() {
        if (!this.world.isRemote) {
            this.disassemble();
        }
        super.remove();
    }

    @Override
    public void attach(ControlledContraptionEntity contraption) {
        if (!(contraption.getContraption() instanceof BearingContraption)) {
            return;
        }
        this.movedContraption = contraption;
        this.markDirty();
        BlockPos anchor = this.pos.offset(this.getBlockState().getValue(BearingBlock.FACING));
        contraption.setPosition(anchor.getX(), anchor.getY(), anchor.getZ());
        if (!this.world.isRemote) {
            this.running = true;
            this.sendData();
        }
    }

    @Override
    public void onStall() {
        if (!this.world.isRemote) {
            this.sendData();
        }
    }

    @Override
    public boolean isValid() {
        return !this.isInvalid();
    }

    @Override
    public boolean isAttachedTo(AbstractContraptionEntity contraption) {
        return this.movedContraption == contraption;
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setBoolean("Running", this.running);
        tag.setFloat("Angle", this.angle);
        tag.setDouble("SequencedAngleLimit", this.sequencedAngleLimit);
        if (this.lastException != null) {
            tag.setTag("LastException", this.lastException.serialize());
        }
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        if (this.wasMoved) {
            super.read(tag, clientPacket);
            return;
        }

        float angleBefore = this.angle;
        this.running = tag.getBoolean("Running");
        this.angle = tag.getFloat("Angle");
        this.sequencedAngleLimit =
            tag.hasKey("SequencedAngleLimit") ? tag.getDouble("SequencedAngleLimit") : -1;
        this.lastException = tag.hasKey("LastException")
            ? AssemblyException.deserialize(tag.getCompoundTag("LastException")) : null;
        super.read(tag, clientPacket);

        if (!clientPacket) {
            return;
        }
        if (!this.running) {
            this.movedContraption = null;
            return;
        }
        if (this.movedContraption == null || !this.movedContraption.isStalled()) {
            this.clientAngleDiff = AngleHelper.shortestAngleDiff(angleBefore, this.angle);
            this.angle = angleBefore;
        }
    }
}
