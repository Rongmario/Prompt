/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.speedController;

import zone.rong.prompt.foundation.advancement.AllAdvancements;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueBoxTransform;
import zone.rong.prompt.foundation.blockEntity.behaviour.scrollValue.SignedScrollValueBehaviour;
import java.util.List;
import net.minecraft.util.EnumFacing;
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

    private SignedScrollValueBehaviour targetSpeed;

    /** Client only, so the bracket is drawn only when a cogwheel is actually up there. */
    public boolean hasBracket;

    public SpeedControllerBlockEntity() {
        this.setLazyTickRate(20);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        this.registerAwardables(behaviours, AllAdvancements.SPEED_CONTROLLER);
        ValueBoxTransform slot = new ValueBoxTransform.Sided(8, 11, 15.5) {
            @Override
            public boolean isSideActive(IBlockState state, EnumFacing side) {
                return state.getBlock() instanceof SpeedControllerBlock
                    && side.getAxis().isHorizontal()
                    && state.getValue(SpeedControllerBlock.HORIZONTAL_AXIS) != side.getAxis();
            }
        };
        behaviours.add(this.targetSpeed = new SignedScrollValueBehaviour(
            "prompt.kinetics.speed_controller.rotation_speed", this, slot,
            (int) KineticsConfig.MAX_ROTATION_SPEED, DEFAULT_SPEED, 32, ""));
        this.targetSpeed.withCallback(speed -> this.updateTargetRotation());
    }

    public int getTargetSpeed() {
        return this.targetSpeed.getValue();
    }

    public void setTargetSpeed(int speed) {
        this.targetSpeed.setValue(speed);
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
        if (this.isCogwheelPresent() && this.getSpeed() != 0) {
            this.award(AllAdvancements.SPEED_CONTROLLER);
        }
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
        float target = speedController.getTargetSpeed();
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
        this.targetSpeed.readFormerKey(tag, "TargetSpeed");
    }

    /**
     * The bracket reaches into the block above.
     */
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.pos, this.pos.add(1, 2, 1));
    }

}
