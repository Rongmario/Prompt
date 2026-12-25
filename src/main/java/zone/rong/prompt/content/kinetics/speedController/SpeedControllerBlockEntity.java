/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.speedController;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import zone.rong.prompt.content.kinetics.RotationPropagator;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.kinetics.simpleRelays.CogWheelBlock;
import zone.rong.prompt.content.kinetics.simpleRelays.ICogWheel;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/**
 * Holds a network at a chosen speed. A large cogwheel sitting on top reads the target instead of
 * the incoming speed, so one side of the controller runs fast and the other slow.
 */
public class SpeedControllerBlockEntity extends KineticBlockEntity {

    public static final int DEFAULT_SPEED = 16;

    /**
     * Create scrolls the target freely between the speed limits. Prompt has no value box UI, so
     * clicking doubles or halves it instead, down to this and up to the limit. See
     * {@code docs/divergences.md}.
     */
    private static final int LOWEST_SPEED = 4;

    private int targetSpeed = DEFAULT_SPEED;

    /** Client only, so the bracket is drawn only when a cogwheel is actually up there. */
    public boolean hasBracket;

    public SpeedControllerBlockEntity() {
        this.setLazyTickRate(20);
    }

    public int getTargetSpeed() {
        return this.targetSpeed;
    }

    /**
     * Steps the target one rung and rebuilds the network from here, which is what makes the new
     * speed reach both sides.
     */
    public int cycleTargetSpeed(boolean down) {
        int limit = (int) KineticsConfig.MAX_ROTATION_SPEED;
        int rising = MathHelper.clamp(down ? -this.targetSpeed : this.targetSpeed, -limit, limit);
        int next = rising > limit / 2 ? limit
            : rising > 0 ? rising * 2
            : rising > -2 * LOWEST_SPEED ? (rising > -LOWEST_SPEED - 1 ? LOWEST_SPEED : -LOWEST_SPEED)
            : rising / 2;
        this.targetSpeed = down ? -next : next;
        this.updateTargetRotation();
        return this.targetSpeed;
    }

    private void updateTargetRotation() {
        if (this.hasNetwork()) {
            this.getOrCreateNetwork().remove(this);
        }
        RotationPropagator.handleRemoved(this.world, this.pos, this);
        this.removeSource();
        this.attachKinetics();
        this.markDirty();
        this.sendData();
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        this.updateBracket();
    }

    public void updateBracket() {
        if (this.world != null && this.world.isRemote) {
            this.hasBracket = this.isCogwheelPresent();
        }
    }

    private boolean isCogwheelPresent() {
        IBlockState above = this.world.getBlockState(this.pos.up());
        return above.getBlock() instanceof CogWheelBlock && ICogWheel.isLargeCog(above)
            && above.getValue(CogWheelBlock.AXIS).isHorizontal();
    }

    /**
     * What one of the pair sees as its speed. Whichever of the target and the other side is faster
     * wins, so the controller never slows a network that is already quicker.
     */
    public static float getConveyedSpeed(KineticBlockEntity cogWheel, KineticBlockEntity controller,
                                         boolean targetingController) {
        if (!(controller instanceof SpeedControllerBlockEntity)) {
            return 0;
        }

        float speed = controller.getTheoreticalSpeed();
        float wheelSpeed = cogWheel.getTheoreticalSpeed();
        float desired = getDesiredOutputSpeed(cogWheel, controller, targetingController);

        float compare = targetingController ? speed : wheelSpeed;
        if (desired >= 0 && compare >= 0) {
            return Math.max(desired, compare);
        }
        if (desired < 0 && compare < 0) {
            return Math.min(desired, compare);
        }
        return desired;
    }

    public static float getDesiredOutputSpeed(KineticBlockEntity cogWheel, KineticBlockEntity controller,
                                              boolean targetingController) {
        SpeedControllerBlockEntity speedController = (SpeedControllerBlockEntity) controller;
        float target = speedController.targetSpeed;
        float speed = controller.getTheoreticalSpeed();
        float wheelSpeed = cogWheel.getTheoreticalSpeed();

        if (target == 0) {
            return 0;
        }
        if (targetingController && wheelSpeed == 0) {
            return 0;
        }
        if (!speedController.hasSource()) {
            return targetingController ? target : 0;
        }

        if (speedController.source.equals(cogWheel.getPos())) {
            return targetingController ? target : wheelSpeed;
        }
        return targetingController ? speed : target;
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        if (tag.hasKey("TargetSpeed")) {
            this.targetSpeed = MathHelper.clamp(tag.getInteger("TargetSpeed"),
                (int) -KineticsConfig.MAX_ROTATION_SPEED, (int) KineticsConfig.MAX_ROTATION_SPEED);
        }
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("TargetSpeed", this.targetSpeed);
        return super.write(tag, clientPacket);
    }

    /**
     * The bracket reaches into the block above.
     */
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.pos, this.pos.add(1, 2, 1));
    }

}
