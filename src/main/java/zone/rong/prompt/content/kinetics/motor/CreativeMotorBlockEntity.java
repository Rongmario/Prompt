/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.motor;

import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueBoxTransform;
import zone.rong.prompt.foundation.blockEntity.behaviour.scrollValue.SignedScrollValueBehaviour;
import java.util.List;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.Vec3d;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import zone.rong.prompt.content.kinetics.base.GeneratingKineticBlockEntity;

/**
 * Drives its network at a set speed.
 */
public class CreativeMotorBlockEntity extends GeneratingKineticBlockEntity {

    public static final int DEFAULT_SPEED = 16;

    private static final int MAX_SPEED = 256;

    private SignedScrollValueBehaviour generatedSpeed;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        ValueBoxTransform slot = new ValueBoxTransform.Sided(8, 8, 12.5) {
            @Override
            public Vec3d getLocalOffset(IBlockState state, EnumFacing side) {
                Vec3d offset = super.getLocalOffset(state, side);
                return state.getBlock() instanceof CreativeMotorBlock
                    ? offset.add(new Vec3d(state.getValue(CreativeMotorBlock.FACING).getDirectionVec())
                        .scale(-1 / 16.0)) : offset;
            }

            @Override
            public boolean isSideActive(IBlockState state, EnumFacing side) {
                if (!(state.getBlock() instanceof CreativeMotorBlock)) {
                    return false;
                }
                EnumFacing.Axis axis = state.getValue(CreativeMotorBlock.FACING).getAxis();
                return side.getAxis() != axis
                    && (axis == EnumFacing.Axis.Y || side != EnumFacing.DOWN);
            }
        };
        behaviours.add(this.generatedSpeed = new SignedScrollValueBehaviour(
            "prompt.kinetics.creative_motor.rotation_speed", this, slot, MAX_SPEED, DEFAULT_SPEED,
            32, ""));
        this.generatedSpeed.withCallback(speed -> this.updateGeneratedRotation());
    }

    @Override
    public void initialize() {
        super.initialize();
        // Nothing else would ever start a generator turning, since the propagator only reads a
        // component's speed and never asks what it generates.
        if (!this.hasSource() || this.getGeneratedSpeed() > this.getTheoreticalSpeed()) {
            this.updateGeneratedRotation();
        }
    }

    /**
     * Signed by which way the motor faces, so two motors pointing at each other fight rather than
     * agree.
     */
    @Override
    public float getGeneratedSpeed() {
        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof CreativeMotorBlock)) {
            return 0;
        }
        return convertToDirection(this.generatedSpeed.getValue(), state.getValue(CreativeMotorBlock.FACING));
    }

    /** The speed it is set to, whichever way it faces. */
    public int getSpeedSetting() {
        return this.generatedSpeed.getValue();
    }

    public void setGeneratedSpeed(int speed) {
        this.generatedSpeed.setValue(speed);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.generatedSpeed.readFormerKey(tag, "GeneratedSpeed");
    }
}
