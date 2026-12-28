/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.bearing;

import zone.rong.prompt.foundation.utility.ServerSpeedProvider;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import java.util.List;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour;
import zone.rong.prompt.content.contraptions.MoverValueBox;
import zone.rong.prompt.content.contraptions.IDisplayAssemblyExceptions;
import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.AssemblyException;
import zone.rong.prompt.content.contraptions.ControlledContraptionEntity;
import zone.rong.prompt.content.contraptions.bearing.ClockworkContraption.HandType;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/**
 * A bearing that turns two structures at once and points them at the time of day.
 *
 * <p>Each hand chases its own target angle rather than turning freely, so the arms settle on the
 * hour and the minute and then stop. The network's speed is how fast they are allowed to chase,
 * not how far they go.
 */
public class ClockworkBearingBlockEntity extends KineticBlockEntity
    implements IBearingBlockEntity, IDisplayAssemblyExceptions {

    protected @Nullable ControlledContraptionEntity hourHand;
    protected @Nullable ControlledContraptionEntity minuteHand;

    protected float hourAngle;
    protected float minuteAngle;
    protected float clientHourAngleDiff;
    protected float clientMinuteAngleDiff;

    protected boolean running;
    public boolean assembleNextTick;
    protected ScrollOptionBehaviour<ClockHands> operationMode;
    protected @Nullable AssemblyException lastException;

    public ClockworkBearingBlockEntity() {
        this.setLazyTickRate(3);
    }

    @Override
    public boolean isWoodenTop() {
        return false;
    }

    public boolean isRunning() {
        return this.running;
    }

    @Override
    public @Nullable AssemblyException getLastAssemblyException() {
        return this.lastException;
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        this.registerAwardables(behaviours,
            AllAdvancements.CLOCKWORK_BEARING, AllAdvancements.CONTRAPTION_ACTORS);
        behaviours.add(this.operationMode = new ScrollOptionBehaviour<>(ClockHands.class,
            "prompt.contraptions.clockwork.clock_hands", this,
            MoverValueBox.behind(BearingBlock.FACING, (state, side) -> true)));
    }

    @Override
    public BlockPos getBlockPosition() {
        return this.pos;
    }

    @Override
    public void setAngle(float forcedAngle) {
        this.hourAngle = forcedAngle;
    }

    @Override
    public float getInterpolatedAngle(float partialTicks) {
        return this.hourAngle + this.getHourArmSpeed() * partialTicks;
    }

    @Override
    public void tick() {
        super.tick();

        if (this.world.isRemote) {
            this.clientHourAngleDiff /= 2;
            this.clientMinuteAngleDiff /= 2;
        }

        if (!this.world.isRemote && this.assembleNextTick) {
            this.assembleNextTick = false;
            if (this.running) {
                if (this.getSpeed() == 0) {
                    this.stopHands();
                    this.disassemble();
                }
            } else {
                this.assemble();
            }
            return;
        }

        if (!this.running) {
            return;
        }

        if (this.hourHand == null || !this.hourHand.isStalled()) {
            this.hourAngle = (this.hourAngle + this.getHourArmSpeed()) % 360;
        }
        if (this.minuteHand == null || !this.minuteHand.isStalled()) {
            this.minuteAngle = (this.minuteAngle + this.getMinuteArmSpeed()) % 360;
        }
        this.applyRotations();
    }

    /** Negative, because a clock's hands run the other way round from the bearing's own angle. */
    public float getAngularSpeed() {
        float speed = -Math.abs(this.getSpeed() * 3 / 10.0F);
        return this.world.isRemote ? speed * ServerSpeedProvider.get() : speed;
    }

    public float getHourArmSpeed() {
        float speed = this.getAngularSpeed() / 2.0F;
        if (speed != 0) {
            float target = switch (this.operationMode.get()) {
                case HOUR_FIRST -> this.getHourTarget(false);
                case MINUTE_FIRST -> this.getMinuteTarget();
                case HOUR_FIRST_24 -> this.getHourTarget(true);
            };
            speed = this.approach(speed, this.hourAngle, target);
        }
        return speed + this.clientHourAngleDiff / 3.0F;
    }

    public float getMinuteArmSpeed() {
        float speed = this.getAngularSpeed();
        if (speed != 0) {
            float target = this.operationMode.get() == ClockHands.MINUTE_FIRST
                ? this.getHourTarget(false) : this.getMinuteTarget();
            speed = this.approach(speed, this.minuteAngle, target);
        }
        return speed + this.clientMinuteAngleDiff / 3.0F;
    }

    /** Never overshoots the target, so a hand stops on the hour rather than oscillating. */
    private float approach(float speed, float current, float target) {
        float diff = AngleHelper.shortestAngleDiff(current, target);
        return diff < 0 ? Math.max(speed, diff) : Math.min(-speed, diff);
    }

    protected float getHourTarget(boolean cycle24) {
        int dayTime = (int) (this.world.getWorldTime() % 24000);
        int hours = (dayTime / 1000 + 6) % 24;
        int divisions = cycle24 ? 24 : 12;
        return this.facingStep() * -360.0F / divisions * (hours % divisions);
    }

    protected float getMinuteTarget() {
        int dayTime = (int) (this.world.getWorldTime() % 24000);
        int minutes = (dayTime % 1000) * 60 / 1000;
        return this.facingStep() * -360.0F / 60.0F * minutes;
    }

    /** A bearing facing the negative way along its axis reads the clock mirrored. */
    private int facingStep() {
        return this.getBlockState().getValue(BearingBlock.FACING).getAxisDirection().getOffset();
    }

    public void assemble() {
        if (!(this.getBlockState().getBlock() instanceof ClockworkBearingBlock)) {
            return;
        }

        EnumFacing direction = this.getBlockState().getValue(BearingBlock.FACING);
        ClockworkContraption.Hands hands;
        try {
            hands = ClockworkContraption.assembleClockworkAt(this.world, this.pos, direction);
            this.lastException = null;
        } catch (AssemblyException e) {
            this.lastException = e;
            this.sendData();
            return;
        }
        if (hands == null || hands.hourHand().getBlocks().isEmpty()) {
            return;
        }

        this.hourHand = this.spawnHand(hands.hourHand(), direction, 0);
        if (hands.minuteHand() != null) {
            this.minuteHand =
                this.spawnHand(hands.minuteHand(), direction, hands.minuteHand().offset + 1);
        }

        this.running = true;
        this.hourAngle = 0;
        this.minuteAngle = 0;
        this.sendData();

        this.award(AllAdvancements.CLOCKWORK_BEARING);
        if (hands.hourHand().containsBlockBreakers()
            || hands.minuteHand() != null && hands.minuteHand().containsBlockBreakers()) {
            this.award(AllAdvancements.CONTRAPTION_ACTORS);
        }
    }

    private ControlledContraptionEntity spawnHand(ClockworkContraption hand, EnumFacing direction,
                                                  int offset) {
        hand.removeBlocksFromWorld(this.world, BlockPos.ORIGIN);
        ControlledContraptionEntity entity =
            ControlledContraptionEntity.create(this.world, this, hand);
        BlockPos anchor = this.pos.offset(direction, Math.max(offset, 1));
        entity.setPosition(anchor.getX(), anchor.getY(), anchor.getZ());
        entity.setRotationAxis(direction.getAxis());
        this.world.spawnEntity(entity);
        return entity;
    }

    public void disassemble() {
        if (!this.running && this.hourHand == null && this.minuteHand == null) {
            return;
        }

        this.hourAngle = 0;
        this.minuteAngle = 0;
        this.applyRotations();

        if (this.hourHand != null) {
            this.hourHand.disassemble();
        }
        if (this.minuteHand != null) {
            this.minuteHand.disassemble();
        }

        this.hourHand = null;
        this.minuteHand = null;
        this.running = false;
        this.assembleNextTick = false;
        this.sendData();
    }

    private void stopHands() {
        if (this.hourHand != null && this.hourHand.getContraption() != null) {
            this.hourHand.getContraption().stop(this.world);
        }
        if (this.minuteHand != null && this.minuteHand.getContraption() != null) {
            this.minuteHand.getContraption().stop(this.world);
        }
    }

    protected void applyRotations() {
        if (this.hourHand != null) {
            this.hourHand.setAngle(this.hourAngle);
        }
        if (this.minuteHand != null) {
            this.minuteHand.setAngle(this.minuteAngle);
        }

        // The block is already gone when breaking it brings the hands down.
        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof BearingBlock)) {
            return;
        }
        EnumFacing.Axis axis = state.getValue(BearingBlock.FACING).getAxis();
        if (this.hourHand != null) {
            this.hourHand.setRotationAxis(axis);
        }
        if (this.minuteHand != null) {
            this.minuteHand.setRotationAxis(axis);
        }
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (this.hourHand != null && !this.world.isRemote) {
            this.sendData();
        }
    }

    @Override
    public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);
        this.assembleNextTick = true;
    }

    @Override
    public void remove() {
        if (!this.world.isRemote) {
            this.disassemble();
        }
        super.remove();
    }

    @Override
    public void onStall() {}

    @Override
    public boolean isValid() {
        return !this.isInvalid();
    }

    @Override
    public boolean isAttachedTo(AbstractContraptionEntity contraption) {
        return this.hourHand == contraption || this.minuteHand == contraption;
    }

    /**
     * A hand that was saved separately from the bearing finds its way back here, which is what
     * happens when the chunk reloads.
     */
    @Override
    public void attach(ControlledContraptionEntity contraption) {
        if (!(contraption.getContraption() instanceof ClockworkContraption hand)) {
            return;
        }

        this.markDirty();
        EnumFacing facing = this.getBlockState().getValue(BearingBlock.FACING);
        BlockPos anchor = this.pos.offset(facing, hand.offset + 1);
        if (hand.handType == HandType.HOUR) {
            this.hourHand = contraption;
        } else {
            this.minuteHand = contraption;
        }
        contraption.setPosition(anchor.getX(), anchor.getY(), anchor.getZ());

        if (!this.world.isRemote) {
            this.running = true;
            this.sendData();
        }
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setBoolean("Running", this.running);
        tag.setFloat("HourAngle", this.hourAngle);
        tag.setFloat("MinuteAngle", this.minuteAngle);
        if (this.lastException != null) {
            tag.setTag("LastException", this.lastException.serialize());
        }
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        float hourBefore = this.hourAngle;
        float minuteBefore = this.minuteAngle;

        this.running = tag.getBoolean("Running");
        this.hourAngle = tag.getFloat("HourAngle");
        this.minuteAngle = tag.getFloat("MinuteAngle");
        this.lastException = tag.hasKey("LastException")
            ? AssemblyException.deserialize(tag.getCompoundTag("LastException")) : null;
        super.read(tag, clientPacket);

        if (!clientPacket) {
            return;
        }
        if (!this.running) {
            this.hourHand = null;
            this.minuteHand = null;
            return;
        }
        // Close the gap over the next few ticks rather than snapping to what the server sent.
        this.clientHourAngleDiff = AngleHelper.shortestAngleDiff(hourBefore, this.hourAngle);
        this.clientMinuteAngleDiff = AngleHelper.shortestAngleDiff(minuteBefore, this.minuteAngle);
        this.hourAngle = hourBefore;
        this.minuteAngle = minuteBefore;
    }
}
