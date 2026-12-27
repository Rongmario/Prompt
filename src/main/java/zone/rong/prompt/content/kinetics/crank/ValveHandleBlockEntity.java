/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.crank;

import net.minecraft.world.World;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueBoxTransform;
import zone.rong.prompt.foundation.blockEntity.behaviour.scrollValue.SignedScrollValueBehaviour;
import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import zone.rong.prompt.content.kinetics.transmission.sequencer.SequenceContext;
import zone.rong.prompt.content.kinetics.transmission.sequencer.SequencerInstructions;
import net.minecraft.nbt.NBTTagCompound;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;

/**
 * Turns a quarter and stops. The handle's angle is driven from the click rather than from the
 * network, so it lines up with the quarter it was asked for.
 */
public class ValveHandleBlockEntity extends HandCrankBlockEntity {

    private static final int QUARTER = 90;
    private static final int DEFAULT_ANGLE = 45;

    private SignedScrollValueBehaviour angleInput;

    /** Clicks within this many ticks of the last one are ignored. */
    public int cooldown;

    protected int startAngle;
    protected int targetAngle;
    protected int totalUseTicks;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        behaviours.add(this.angleInput = new SignedScrollValueBehaviour(
            "prompt.kinetics.valve_handle.rotated_angle", this, new AngleBox(), 180, DEFAULT_ANGLE, 45,
            "\u00b0") {
            @Override
            public void onShortInteract(EntityPlayer player, EnumHand hand, EnumFacing side) {
                ValveHandleBlockEntity.this.activate(player.isSneaking());
            }

            @Override
            public boolean bypassesInput(ItemStack held) {
                return held.getItem() == Items.DYE;
            }
        });
        this.angleInput.onlyActiveWhen(() -> this.inUse == 0);
    }

    public void setAngle(int degrees) {
        this.angleInput.setValue(degrees);
    }

    /** A negative angle turns the handle the other way. */
    @Override
    protected boolean clockwise() {
        return this.angleInput.getValue() < 0 ^ this.backwards;
    }

    @Override
    protected void copySequenceContextFrom(KineticBlockEntity source) {}

    @Override
    public void tick() {
        super.tick();
        if (this.inUse == 0 && this.cooldown > 0) {
            this.cooldown--;
        }
        this.independentAngle = this.world.isRemote ? this.getIndependentAngle(0) : 0;
    }

    @Override
    public float getIndependentAngle(float partialTicks) {
        // Driven by someone else, so it follows the network like any other kinetic model.
        if (this.inUse == 0 && this.hasSource() && this.getSpeed() != 0) {
            return (float) (AnimationTickHolder.getRenderTime(partialTicks) * this.getSpeed()
                * 3.0D / 10.0D % 360.0D);
        }

        int step = this.getBlockState().getValue(ValveHandleBlock.FACING).getAxisDirection().getOffset();
        float angle = this.inUse > 0 && this.totalUseTicks > 0
            ? this.startAngle + (this.targetAngle - this.startAngle)
                * Math.min(this.totalUseTicks, this.totalUseTicks - this.inUse + partialTicks) / this.totalUseTicks
            : this.targetAngle;
        return angle * (this.backwards ? -1 : 1) * step;
    }

    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
        return !(newState.getBlock() instanceof ValveHandleBlock)
            && super.shouldRefresh(world, pos, oldState, newState);
    }

    public boolean activate(boolean sneak) {
        if (this.getTheoreticalSpeed() != 0 || this.inUse > 0 || this.cooldown > 0) {
            return false;
        }
        if (this.world.isRemote) {
            return true;
        }

        int value = this.angleInput.getValue();
        int angle = Math.abs(value);
        int rotationSpeed = this.getRotationSpeed();
        double degreesPerTick = KineticBlockEntity.convertToAngular(rotationSpeed);
        // Always overshoots by two ticks; the sequence context stops what it drives on the angle.
        this.inUse = (int) Math.ceil(angle / degreesPerTick) + 2;
        this.startAngle = ((int) this.independentAngle % QUARTER + 360) % QUARTER;
        int sweep = (angle > 135 ? 2 * QUARTER : QUARTER) * Integer.signum(value);
        this.targetAngle = Math.round((this.startAngle + sweep) / (float) QUARTER) * QUARTER;
        this.totalUseTicks = this.inUse;
        this.backwards = sneak;

        this.sequenceContext =
            SequenceContext.fromGearshift(SequencerInstructions.TURN_ANGLE, rotationSpeed, angle);
        this.updateGeneratedRotation();
        this.cooldown = 4;
        return true;
    }

    private int getRotationSpeed() {
        return this.getBlockState().getBlock() instanceof HandCrankBlock crank ? crank.getRotationSpeed() : 32;
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("TotalUseTicks", this.totalUseTicks);
        tag.setInteger("StartAngle", this.startAngle);
        tag.setInteger("TargetAngle", this.targetAngle);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        this.totalUseTicks = tag.getInteger("TotalUseTicks");
        this.startAngle = tag.getInteger("StartAngle");
        this.targetAngle = tag.getInteger("TargetAngle");
        super.read(tag, clientPacket);
    }

    private static final class AngleBox extends ValueBoxTransform.Sided {

        private AngleBox() {
            super(8, 8, 4.5);
        }

        @Override
        public boolean isSideActive(IBlockState state, EnumFacing side) {
            return state.getBlock() instanceof ValveHandleBlock
                && side == state.getValue(ValveHandleBlock.FACING);
        }
    }
}
